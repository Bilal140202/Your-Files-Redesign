package com.yourfiles.manager.presentation.vm

import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yourfiles.manager.app.App
import com.yourfiles.manager.data.model.LocalFile
import com.yourfiles.manager.data.model.toLocalFile
import com.yourfiles.manager.data.repository.LocalFilesRepoImpl
import com.yourfiles.manager.domain.interactors.BestFileSelector
import com.yourfiles.manager.domain.interactors.FileUseCases
import com.yourfiles.manager.utils.SavedMemoryTracker
import com.yourfiles.manager.utils.TrashManager
import com.yourfiles.manager.utils.partialMd5
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File

/**
 * Duplicates cleaner VM.
 *
 * Delete order fix (FM-005): trash first, DB row removal second, and only
 * files that actually moved are counted as "saved".
 */
class FlatDuplicatesFileManagerVM : ViewModel() {

    val selectedFileIds = mutableStateOf(setOf<String>())
    val uncheckedFiles = mutableSetOf<String>()
    val showDeleteDialog = mutableStateOf(false)
    val isDeleting = mutableStateOf(false)

    /** Structured result of auto-select, formatted by the UI layer. */
    data class AutoSelectStats(val keptOriginals: Int, val selectedCopies: Int)
    val autoSelectStats = mutableStateOf<AutoSelectStats?>(null)

    val showUndoSnackbar = mutableStateOf(false)
    val lastTrashedEntries = mutableStateOf<Map<String, String>>(emptyMap())

    /** Non-null when the last delete produced failures (partial or total). */
    val deleteFailures = mutableStateOf<Int?>(null)

    private val fileUseCases =
        FileUseCases(LocalFilesRepoImpl(App.instance.db.localFilesDao()))

    val duplicateFiles: StateFlow<Map<String, List<LocalFile>>?> =
        fileUseCases.getMediaFiles()
            .map { files ->
                files
                    .filter { it.md5CheckSum != null }
                    .groupBy { it.md5CheckSum!! }
                    .filter { it.value.size > 1 }
            }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun selectDuplicateFiles() {
        viewModelScope.launch {
            val duplicateGroups = duplicateFiles.filterNotNull().first()
            val allFilesExceptFirst = duplicateGroups.values
                .flatMap { it.drop(1) }
                .map { it.id }
                .filter { it !in uncheckedFiles }
                .toSet()
            selectedFileIds.value = allFilesExceptFirst
        }
    }

    /**
     * Auto-Select Best: score files by quality/location and keep only the best,
     * selecting all others for deletion.
     */
    fun autoSelectBest() {
        viewModelScope.launch {
            val groups = duplicateFiles.value ?: return@launch
            val toDeleteMap = BestFileSelector.selectBestToDelete(groups)

            val allDeleteIds = toDeleteMap.values.flatten().toSet()
            val originalsCount = groups.values.count { it.size > 1 }

            selectedFileIds.value = allDeleteIds
            autoSelectStats.value = AutoSelectStats(originalsCount, allDeleteIds.size)
        }
    }

    fun toggleGroupSelection(groupFiles: List<LocalFile>) {
        if (groupFiles.size <= 1) return
        val ids = groupFiles.drop(1).map { it.id }.toSet()
        val allExceptFirstSelected = ids.all { selectedFileIds.value.contains(it) }
        if (allExceptFirstSelected) {
            selectedFileIds.value -= ids
            uncheckedFiles.addAll(ids)
        } else {
            uncheckedFiles.removeAll(ids)
            selectedFileIds.value += ids
        }
    }

    fun areAllExceptFirstSelected(groupFiles: List<LocalFile>): Boolean {
        if (groupFiles.size <= 1) return false
        return groupFiles.drop(1).all { selectedFileIds.value.contains(it.id) }
    }

    fun toggleAllGroups() {
        val duplicateGroups = duplicateFiles.value ?: return
        val currentSelection = selectedFileIds.value
        val allGroupsSelected = duplicateGroups.values.all { group ->
            if (group.size <= 1) return@all true
            group.drop(1).all { file -> currentSelection.contains(file.id) }
        }
        val allIds = duplicateGroups.values
            .filter { it.size > 1 }
            .flatMap { it.drop(1).map { f -> f.id } }
            .toSet()
        if (allGroupsSelected) {
            selectedFileIds.value -= allIds
            uncheckedFiles.addAll(allIds)
        } else {
            uncheckedFiles.removeAll(allIds)
            selectedFileIds.value += allIds
        }
    }

    fun deleteFiles(ids: Set<String>) {
        showDeleteDialog.value = true
        pendingDeleteFiles = ids
    }

    fun confirmDeleteFiles() {
        viewModelScope.launch(Dispatchers.IO) {
            withContext(Dispatchers.Main) { isDeleting.value = true }

            // 1. Trash first — the filesystem operation is the source of truth.
            val result = TrashManager.moveToTrash(pendingDeleteFiles)

            // 2. DB rows removed only for files that actually moved (FM-004).
            if (result.moved.isNotEmpty()) {
                fileUseCases.deleteFiles(result.moved.keys.toList())
            }

            // 3. Count only real savings (FM-005).
            val savedBytes = result.moved.values.sumOf { trashPath ->
                TrashManager.sizeOf(File(trashPath))
            }
            SavedMemoryTracker.addSavedBytes(savedBytes)

            // 4. Wait for Room to emit the updated list so selection stays valid.
            val snapshotBeforeDelete = duplicateFiles.value
            val updatedGroups = withTimeoutOrNull(3000) {
                duplicateFiles.first { it != snapshotBeforeDelete }
            }
            val validIds = updatedGroups?.values?.flatten()?.map { it.id }?.toSet() ?: emptySet()

            withContext(Dispatchers.Main) {
                selectedFileIds.value = selectedFileIds.value.intersect(validIds)
                uncheckedFiles.removeAll(result.moved.keys)
                showDeleteDialog.value = false
                pendingDeleteFiles = emptySet()
                isDeleting.value = false
                deleteFailures.value = if (result.failed.isEmpty()) null else result.failed.size

                if (result.moved.isNotEmpty()) {
                    lastTrashedEntries.value = result.moved
                    showUndoSnackbar.value = true
                }
            }
        }
    }

    fun undoDelete() {
        showUndoSnackbar.value = false
        viewModelScope.launch(Dispatchers.IO) {
            val entries = lastTrashedEntries.value
            TrashManager.undoTrash(entries)
            // Re-index restored files so they show up again.
            entries.keys.forEach { path ->
                val f = File(path)
                if (f.exists()) {
                    runCatching { fileUseCases.insertFile(f.toLocalFile(md5 = f.partialMd5())) }
                }
            }
            withContext(Dispatchers.Main) { lastTrashedEntries.value = emptyMap() }
        }
    }

    fun dismissUndo() {
        showUndoSnackbar.value = false
        lastTrashedEntries.value = emptyMap()
    }

    fun cancelDelete() {
        showDeleteDialog.value = false
        pendingDeleteFiles = emptySet()
    }

    private var pendingDeleteFiles = emptySet<String>()
}
