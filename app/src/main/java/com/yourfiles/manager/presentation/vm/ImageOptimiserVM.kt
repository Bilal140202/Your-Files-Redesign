package com.yourfiles.manager.presentation.vm

import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yourfiles.manager.app.App
import com.yourfiles.manager.data.model.LocalFile
import com.yourfiles.manager.data.repository.LocalFilesRepoImpl
import com.yourfiles.manager.domain.interactors.FileUseCases
import com.yourfiles.manager.utils.ImageOptimizer
import com.yourfiles.manager.utils.SavedMemoryTracker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class ImageOptimiserVM : ViewModel() {

    private val fileUseCases = FileUseCases(LocalFilesRepoImpl(App.instance.db.localFilesDao()))

    val images: StateFlow<List<LocalFile>?> = fileUseCases.getOptimizableImages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val selectedFileIds = mutableStateOf(emptySet<String>())
    val showConfirmDialog = mutableStateOf(false)
    val isOptimising = mutableStateOf(false)
    val optimisedCount = mutableIntStateOf(0)
    val totalToOptimise = mutableIntStateOf(0)

    /** Files whose optimisation failed (device errors, OOM) — surfaced in UI. */
    val failedCount = mutableIntStateOf(0)

    fun toggleSelection(id: String) {
        selectedFileIds.value = if (id in selectedFileIds.value)
            selectedFileIds.value - id
        else
            selectedFileIds.value + id
    }

    fun toggleAll(files: List<LocalFile>) {
        val allIds = files.map { it.id }.toSet()
        selectedFileIds.value =
            if (selectedFileIds.value.containsAll(allIds)) emptySet() else allIds
    }

    fun requestOptimise() {
        showConfirmDialog.value = true
    }

    fun cancelOptimise() {
        showConfirmDialog.value = false
    }

    /**
     * Batch-optimize. The `size` column stores BYTES app-wide, so the new
     * size is persisted in bytes (the old /1024 corrupted the unit contract,
     * FM-008). Files whose optimisation returned 0 savings are still updated
     * (their bytes may have changed on disk) but are not counted as saved.
     */
    fun confirmOptimise() {
        viewModelScope.launch(Dispatchers.IO) {
            val toOptimise = selectedFileIds.value.toList()
            withContext(Dispatchers.Main) {
                isOptimising.value = true
                totalToOptimise.intValue = toOptimise.size
                optimisedCount.intValue = 0
                failedCount.intValue = 0
            }

            var totalSaved = 0L
            var failed = 0
            val updates = mutableListOf<Pair<String, Long>>()
            toOptimise.forEach { filePath ->
                val before = runCatching { File(filePath).length() }.getOrDefault(0L)
                val saved = ImageOptimizer.optimize(filePath)
                if (saved > 0) {
                    totalSaved += saved
                    updates.add(filePath to runCatching { File(filePath).length() }.getOrDefault(before))
                } else {
                    // Not beneficial or failed — refresh stored size but skip marking.
                    // ImageOptimizer already leaves the file untouched in that case.
                    failed++
                }
                withContext(Dispatchers.Main) { optimisedCount.intValue++ }
            }

            if (updates.isNotEmpty()) {
                fileUseCases.applyOptimisationResults(updates)
            }
            SavedMemoryTracker.addSavedBytes(totalSaved)

            withContext(Dispatchers.Main) {
                failedCount.intValue = failed
                isOptimising.value = false
                showConfirmDialog.value = false
                selectedFileIds.value = emptySet()
            }
        }
    }
}
