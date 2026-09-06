package com.yourfiles.manager.presentation.vm

import androidx.annotation.StringRes
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewModelScope
import com.yourfiles.manager.R
import com.yourfiles.manager.data.model.LocalFile
import com.yourfiles.manager.utils.TrashManager
import com.yourfiles.manager.utils.getMimeType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.GraphicEq

/**
 * Roots scanned for WhatsApp media. Modern WhatsApp stores media under
 * Android/media; the legacy top-level folder is checked as a fallback
 * (FM-112 — previously only the pre-2021 path was scanned).
 */
private val WHATSAPP_MEDIA_ROOTS = listOf(
    "/storage/emulated/0/Android/media/com.whatsapp/WhatsApp/Media",
    "/storage/emulated/0/WhatsApp/WhatsApp Media",
)

enum class WhatsAppCategory(
    @StringRes val labelRes: Int,
    val icon: ImageVector,
    val relativePath: String,
    val extensions: Set<String>,
) {
    IMAGES(
        labelRes = R.string.category_images,
        icon = Icons.Filled.Image,
        relativePath = "WhatsApp Images",
        extensions = setOf("jpg", "jpeg", "png", "gif", "webp", "bmp"),
    ),
    VIDEOS(
        labelRes = R.string.category_videos,
        icon = Icons.Filled.VideoFile,
        relativePath = "WhatsApp Video",
        extensions = setOf("mp4", "3gp", "avi", "mkv", "webm"),
    ),
    DOCUMENTS(
        labelRes = R.string.category_documents,
        icon = Icons.Outlined.Description,
        relativePath = "WhatsApp Documents",
        extensions = setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "csv", "zip", "rar"),
    ),
    VOICE_NOTES(
        labelRes = R.string.whatsapp_voice_notes,
        icon = Icons.Outlined.GraphicEq,
        relativePath = "WhatsApp Audio",
        extensions = setOf("opus", "mp3", "aac", "m4a", "ogg", "wav"),
    ),
}

/**
 * WhatsApp media cleaner VM. Scans both the modern and legacy WhatsApp media
 * roots and categorises files by type. WhatsApp files are not in the app's
 * Room index, so delete skips the DB and rescans afterwards; undo is wired
 * through the shared trash entries (FM-109).
 */
class WhatsAppCleanerVM : SelectableDeletableVM() {

    var activeCategory by mutableStateOf(WhatsAppCategory.IMAGES)
        private set

    fun selectCategory(category: WhatsAppCategory) {
        activeCategory = category
    }

    private val _allFiles = MutableStateFlow<Map<WhatsAppCategory, List<LocalFile>>>(emptyMap())
    val allFiles: StateFlow<Map<WhatsAppCategory, List<LocalFile>>> = _allFiles.asStateFlow()

    /** Files for the currently selected category. */
    val currentCategoryFiles: List<LocalFile>
        get() = _allFiles.value[activeCategory] ?: emptyList()

    /** Whether the initial scan is still running. */
    val isScanning = mutableStateOf(true)

    /** WhatsApp media exists on this device. */
    val whatsappExists = mutableStateOf(true)

    init {
        scanMedia()
    }

    override fun confirmDeleteFiles() {
        val filesToDelete = pendingDeleteFiles
        showDeleteDialog.value = false

        viewModelScope.launch(Dispatchers.IO) {
            withContext(Dispatchers.Main) { isDeleting.value = true }

            val result = TrashManager.moveToTrash(filesToDelete)
            // WhatsApp files are not indexed in Room — rescan instead.
            scanMediaInternal()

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

    private fun scanMedia() {
        viewModelScope.launch(Dispatchers.IO) {
            scanMediaInternal()
        }
    }

    private suspend fun scanMediaInternal() {
        withContext(Dispatchers.Main) { isScanning.value = true }

        val baseDir = WHATSAPP_MEDIA_ROOTS
            .map(::File)
            .firstOrNull { it.exists() && it.isDirectory }

        if (baseDir == null) {
            withContext(Dispatchers.Main) {
                whatsappExists.value = false
                isScanning.value = false
            }
            return
        }
        withContext(Dispatchers.Main) { whatsappExists.value = true }

        val result = mutableMapOf<WhatsAppCategory, List<LocalFile>>()

        for (category in WhatsAppCategory.entries) {
            val categoryDir = File(baseDir, category.relativePath)
            val files = mutableListOf<LocalFile>()

            if (categoryDir.exists() && categoryDir.isDirectory) {
                // Recursively scan subdirectories (e.g., Sent, Private)
                scanDirectoryRecursive(categoryDir, category.extensions, files)
            }

            result[category] = files.sortedByDescending { it.modifiedTime ?: 0L }
        }

        _allFiles.value = result
        withContext(Dispatchers.Main) { isScanning.value = false }
    }

    private fun scanDirectoryRecursive(
        dir: File,
        allowedExtensions: Set<String>,
        accumulator: MutableList<LocalFile>,
    ) {
        val children = dir.listFiles() ?: return
        for (child in children) {
            if (child.isDirectory) {
                scanDirectoryRecursive(child, allowedExtensions, accumulator)
            } else if (child.isFile) {
                val ext = child.extension.lowercase()
                if (ext in allowedExtensions) {
                    accumulator.add(
                        LocalFile(
                            fileType = getMimeType(child.absolutePath),
                            modifiedTime = child.lastModified(),
                            fileName = child.name,
                            size = child.length(),
                            md5CheckSum = null,
                            id = child.absolutePath,
                        )
                    )
                }
            }
        }
    }
}
