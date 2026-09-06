package com.yourfiles.manager.presentation.vm

import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yourfiles.manager.app.App
import com.yourfiles.manager.data.repository.LocalFilesRepoImpl
import com.yourfiles.manager.domain.interactors.FileUseCases
import com.yourfiles.manager.utils.SavedMemoryTracker
import com.yourfiles.manager.utils.TrashManager
import com.yourfiles.manager.utils.TrashResult
import com.yourfiles.manager.data.model.toLocalFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Shared select-and-delete workflow used by every flat/grid manager screen.
 *
 * Contract with screens:
 *  - observe [showUndoSnackbar] / [lastTrashedEntries] and render an undo
 *    snackbar (previously 4 of 5 screens silently dropped undo — FM-109);
 *  - observe [lastDeleteResult] to surface per-item failures;
 *  - set [allFileIds] to enable select-all.
 */
open class SelectableDeletableVM : ViewModel() {

    val fileUseCases = FileUseCases(LocalFilesRepoImpl(App.instance.db.localFilesDao()))

    val selectedModeOn = mutableStateOf(false)
    val selectedFiles = mutableStateOf(setOf<String>())
    val showDeleteDialog = mutableStateOf(false)
    val isDeleting = mutableStateOf(false)
    val showUndoSnackbar = mutableStateOf(false)
    val lastTrashedEntries = mutableStateOf<Map<String, String>>(emptyMap())
    val lastDeleteResult = mutableStateOf<TrashResult?>(null)

    /** All current file IDs — subclasses should set this after loading. */
    protected var allFileIds = emptySet<String>()

    /**
     * Register the currently visible ids and prune selections that no longer
     * exist (files deleted elsewhere or filtered out). Red-team fix: keeps
     * select-all and selection state honest across data refreshes.
     */
    fun updateAvailableIds(ids: Set<String>) {
        allFileIds = ids
        val stale = selectedFiles.value - ids
        if (stale.isNotEmpty()) {
            selectedFiles.value = selectedFiles.value - stale
        }
    }

    /** Toggle select all / deselect all files. */
    fun toggleSelectAll() {
        if (selectedFiles.value.size == allFileIds.size) {
            selectedFiles.value = emptySet()
        } else {
            selectedFiles.value = allFileIds
        }
    }

    /** True if all files are currently selected. */
    val isAllSelected: Boolean get() = allFileIds.isNotEmpty() && selectedFiles.value.containsAll(allFileIds)

    fun deleteFiles(ids: Set<String>) {
        showDeleteDialog.value = true
        pendingDeleteFiles = ids
    }

    open fun confirmDeleteFiles() {
        viewModelScope.launch(Dispatchers.IO) {
            // Bytes are counted only for files that actually move to trash —
            // failed moves must never be counted as "saved" (FM-005).
            withContext(Dispatchers.Main) { isDeleting.value = true }

            val result = TrashManager.moveToTrash(pendingDeleteFiles)

            // Only remove index rows for files that actually moved (FM-004).
            if (result.moved.isNotEmpty()) {
                fileUseCases.deleteFiles(result.moved.keys.toList())
            }
            val savedBytes = result.moved.keys.sumOf { path ->
                val trashed = File(result.moved[path] ?: "")
                TrashManager.sizeOf(trashed)
            }
            SavedMemoryTracker.addSavedBytes(savedBytes)

            withContext(Dispatchers.Main) {
                lastDeleteResult.value = result
                selectedFiles.value -= result.moved.keys
                pendingDeleteFiles = emptySet()
                showDeleteDialog.value = false
                selectedModeOn.value = false
                isDeleting.value = false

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
            // Re-index restored files so index-driven lists show them again.
            entries.keys.forEach { path ->
                val f = File(path)
                if (f.exists()) {
                    runCatching { fileUseCases.insertFile(f.toLocalFile(md5 = null)) }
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

    protected var pendingDeleteFiles = emptySet<String>()
}
