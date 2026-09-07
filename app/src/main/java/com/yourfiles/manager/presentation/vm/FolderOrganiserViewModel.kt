package com.yourfiles.manager.presentation.vm

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import androidx.annotation.StringRes
import com.yourfiles.manager.R
import com.yourfiles.manager.domain.organiser.OrganizerEngine
import com.yourfiles.manager.utils.FileOperations
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class SortOption(val keyRes: Int) {
    NAME_ASC(R.string.sort_name_asc),
    NAME_DESC(R.string.sort_name_desc),
    SIZE_DESC(R.string.sort_size_desc),
    SIZE_ASC(R.string.sort_size_asc),
    DATE_DESC(R.string.sort_date_desc),
    DATE_ASC(R.string.sort_date_asc),
}

/** File category for grouping — mirrors StorageCategory from StorageAnalyzerVM. */
enum class FileCategory(val labelRes: Int) {
    IMAGES(R.string.category_images),
    VIDEOS(R.string.category_videos),
    AUDIO(R.string.category_audio),
    DOCUMENTS(R.string.category_documents),
    APK(R.string.category_apks),
    ARCHIVES(R.string.category_archives),
    OTHER(R.string.category_other),
}

/**
 * Categories offered by the organizer workflow. Backed by the pure
 * [OrganizerEngine] classification so the planner and the UI agree.
 */
enum class OrganiseCategory(val engine: OrganizerEngine.Category, @StringRes val labelRes: Int) {
    IMAGES(OrganizerEngine.Category.IMAGES, R.string.category_images),
    VIDEOS(OrganizerEngine.Category.VIDEOS, R.string.category_videos),
    AUDIO(OrganizerEngine.Category.AUDIO, R.string.category_audio),
    DOCUMENTS(OrganizerEngine.Category.DOCUMENTS, R.string.category_documents),
    APKS(OrganizerEngine.Category.APKs, R.string.category_apks),
    ARCHIVES(OrganizerEngine.Category.ARCHIVES, R.string.category_archives),
}

/** One planned move for the preview list. */
data class OrganisePreviewEntry(
    val fileName: String,
    val size: Long,
    val category: OrganiseCategory,
    val destinationDirName: String,
    val collides: Boolean,
)

data class OrganiseProgress(val done: Int, val total: Int)

data class OrganiseResult(
    val moved: Int,
    val failed: Int,
    val cancelled: Boolean,
)

data class FolderOrganiserState(
    val folderPath: String = "",
    val folderName: String = "",
    val allFiles: List<OrganiserFileItem> = emptyList(),
    val sortOption: SortOption = SortOption.NAME_ASC,
    val groupByType: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null,
    // ── Organizing workflow (FM-301) ──
    val selectedCategories: Set<OrganiseCategory> = OrganiseCategory.entries.toSet(),
    val isOrganizing: Boolean = false,
    val organiseProgress: OrganiseProgress? = null,
    val organiseResult: OrganiseResult? = null,
) {
    /** Total file count (non-directories). */
    val fileCount: Int get() = allFiles.count { !it.isDirectory }

    /** Total size of all files (non-directories). */
    val totalSize: Long get() = allFiles.filter { !it.isDirectory }.sumOf { it.size }

    /** Loose (top-level) files only — the organizer never touches subfolders. */
    val looseFiles: List<OrganiserFileItem> get() = allFiles.filter { !it.isDirectory }

    /** Preview of what a run with the current selection would move. */
    val preview: List<OrganisePreviewEntry>
        get() {
            if (isLoading || isOrganizing) return emptyList()
            return looseFiles.mapNotNull { f ->
                val category = OrganiseCategory.entries.firstOrNull { it.engine == OrganizerEngine.categoryForExtension(f.name.substringAfterLast('.', "")) }
                    ?: return@mapNotNull null
                if (category !in selectedCategories) return@mapNotNull null
                OrganisePreviewEntry(
                    fileName = f.name,
                    size = f.size,
                    category = category,
                    destinationDirName = category.engine.dirName,
                    collides = File(File(f.path).parentFile, "${category.engine.dirName}/${f.name}").exists(),
                )
            }
        }

    /** Counts per category for the chip badges (loose files only). */
    val perCategoryCounts: Map<OrganiseCategory, Int>
        get() {
            val counts = mutableMapOf<OrganiseCategory, Int>()
            for (f in looseFiles) {
                val cat = OrganiseCategory.entries.firstOrNull {
                    it.engine == OrganizerEngine.categoryForExtension(f.name.substringAfterLast('.', ""))
                } ?: continue
                counts[cat] = (counts[cat] ?: 0) + 1
            }
            return counts
        }

    /** True when a run would move at least one file. */
    val hasWork: Boolean get() = preview.isNotEmpty()

    /** Sorted and optionally grouped display items. */
    val displayItems: List<Any>
        get() {
            val sorted = when (sortOption) {
                SortOption.NAME_ASC -> allFiles.sortedWith(compareBy { it.name.lowercase() })
                SortOption.NAME_DESC -> allFiles.sortedWith(compareByDescending { it.name.lowercase() })
                SortOption.SIZE_DESC -> allFiles.sortedWith(compareByDescending<OrganiserFileItem> { it.size }.thenBy { it.name.lowercase() })
                SortOption.SIZE_ASC -> allFiles.sortedWith(compareBy<OrganiserFileItem> { it.size }.thenBy { it.name.lowercase() })
                SortOption.DATE_DESC -> allFiles.sortedWith(compareByDescending<OrganiserFileItem> { it.lastModified }.thenBy { it.name.lowercase() })
                SortOption.DATE_ASC -> allFiles.sortedWith(compareBy<OrganiserFileItem> { it.lastModified }.thenBy { it.name.lowercase() })
            }

            if (!groupByType) return sorted

            // Group by category, preserving order
            val result = mutableListOf<Any>()
            val groups = sorted.filter { !it.isDirectory }.groupBy { it.category }
            val dirs = sorted.filter { it.isDirectory }

            // Directories first (un-grouped)
            if (dirs.isNotEmpty()) {
                result.add(GroupHeader(R.string.organise_group_folders, dirs.size))
                result.addAll(dirs)
            }

            // Then each category
            for (cat in FileCategory.entries) {
                val items = groups[cat]
                if (!items.isNullOrEmpty()) {
                    result.add(GroupHeader(cat.labelRes, items.size))
                    result.addAll(items)
                }
            }
            return result
        }
}

/** Header item used when grouping by type. */
data class GroupHeader(@StringRes val labelRes: Int, val count: Int)

data class OrganiserFileItem(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val size: Long,
    val lastModified: Long,
    val category: FileCategory,
)

/**
 * ViewModel for the Folder Organizer (FM-301).
 *
 * The workflow:
 *   choose folder → pick categories → live preview ("what moves where")
 *   → Organize → per-category batched moves with progress → result report.
 *
 * Safety properties (verified by tests + red-team pass):
 *  - only loose top-level files move; subfolders are never touched
 *  - collisions are handled by FileOperations' RENAME policy (never overwrite)
 *  - cancellation stops before starting further category batches
 *  - the folder listing reloads after every run, so the UI never lies
 */
class FolderOrganiserViewModel(
    app: Application,
    savedStateHandle: SavedStateHandle,
) : AndroidViewModel(app) {

    private val _state = MutableStateFlow(FolderOrganiserState())
    val state: StateFlow<FolderOrganiserState> = _state.asStateFlow()

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private var organiseJob: Job? = null

    init {
        // Route arg (optional). When absent the screen shows the folder picker.
        val path = savedStateHandle.get<String>("path")
        if (!path.isNullOrBlank()) {
            loadFolder(path)
        }
    }

    fun loadFolder(path: String) {
        val dir = File(path)
        if (!dir.exists() || !dir.isDirectory) {
            _state.value = _state.value.copy(
                isLoading = false,
                error = "Directory not found: $path",
            )
            return
        }

        _state.value = _state.value.copy(
            folderPath = path,
            folderName = dir.name.ifEmpty { "Storage" },
            isLoading = true,
            error = null,
            organiseResult = null,
            organiseProgress = null,
        )

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val entries = dir.listFiles()
                if (entries == null) {
                    withContext(Dispatchers.Main) {
                        _state.value = _state.value.copy(isLoading = false, error = "Cannot read directory")
                    }
                    return@launch
                }

                val items = entries
                    .filter { !it.name.startsWith(".") }
                    .map { file ->
                        OrganiserFileItem(
                            name = file.name,
                            path = file.absolutePath,
                            isDirectory = file.isDirectory,
                            size = file.length(),
                            lastModified = file.lastModified(),
                            category = categorize(file.name),
                        )
                    }

                withContext(Dispatchers.Main) {
                    _state.value = _state.value.copy(
                        allFiles = items,
                        isLoading = false,
                    )
                }
            } catch (e: Exception) {
                Log.e("FolderOrganiser", "Error loading $path", e)
                withContext(Dispatchers.Main) {
                    _state.value = _state.value.copy(isLoading = false, error = e.message)
                }
            }
        }
    }

    fun toggleCategory(category: OrganiseCategory) {
        if (_state.value.isOrganizing) return
        val current = _state.value.selectedCategories.toMutableSet()
        if (!current.remove(category)) current.add(category)
        _state.value = _state.value.copy(selectedCategories = current)
    }

    fun selectAllCategories() {
        if (_state.value.isOrganizing) return
        _state.value = _state.value.copy(selectedCategories = OrganiseCategory.entries.toSet())
    }

    /**
     * Execute the organizing run: build the plan, then move files batched per
     * category so progress is meaningful. RENAME policy guarantees existing
     * destination files are never overwritten.
     */
    fun organise() {
        val state = _state.value
        if (state.isOrganizing || state.folderPath.isBlank()) return

        organiseJob = viewModelScope.launch(Dispatchers.IO) {
            val folder = File(state.folderPath)
            val children = folder.listFiles()?.toList() ?: emptyList()
            val selected = state.selectedCategories.map { it.engine }.toSet()
            val plan = OrganizerEngine.buildPlan(folder, selected, children)

            if (plan.entries.isEmpty()) {
                _state.value = _state.value.copy(
                    organiseResult = OrganiseResult(moved = 0, failed = 0, cancelled = false),
                )
                return@launch
            }

            withContext(Dispatchers.Main) {
                _state.value = _state.value.copy(
                    isOrganizing = true,
                    organiseResult = null,
                    organiseProgress = OrganiseProgress(done = 0, total = plan.totalFiles),
                )
            }

            var done = 0
            var moved = 0
            var failed = 0
            var cancelled = false

            runOuter@ for (category in OrganizerEngine.Category.entries) {
                val group = plan.entries.filter { it.category == category }
                if (group.isEmpty()) continue
                // Cooperative cancellation between batches.
                if (!isActiveSafe()) { cancelled = true; break@runOuter }

                val destDir = File(folder, category.dirName)
                val result = FileOperations.move(
                    group.map { it.sourcePath },
                    destDir,
                    FileOperations.Conflict.RENAME, // never overwrite user files
                )
                moved += result.succeeded.size
                failed += result.failed.size
                done += group.size
                withContext(Dispatchers.Main) {
                    _state.value = _state.value.copy(organiseProgress = OrganiseProgress(done, plan.totalFiles))
                }
            }

            // Refresh the listing so the UI reflects reality.
            withContext(Dispatchers.Main) {
                _state.value = _state.value.copy(
                    isOrganizing = false,
                    organiseResult = OrganiseResult(moved, failed, cancelled),
                    organiseProgress = null,
                )
                loadFolder(state.folderPath)
            }
        }
    }

    private fun isActiveSafe(): Boolean = organiseJob?.isActive == true

    /** Cancel a running organize operation (stops before the next batch). */
    fun cancelOrganise() {
        organiseJob?.cancel()
    }

    /** Clear the finished-run banner. */
    fun dismissResult() {
        _state.value = _state.value.copy(organiseResult = null)
    }

    fun setSortOption(option: SortOption) {
        _state.value = _state.value.copy(sortOption = option)
    }

    fun toggleGroupByType() {
        _state.value = _state.value.copy(groupByType = !_state.value.groupByType)
    }

    fun formatDate(timestamp: Long): String {
        if (timestamp == 0L) return ""
        return dateFormat.format(Date(timestamp))
    }

    /** Categorize a file based on its extension — same logic as StorageAnalyzerVM. */
    private fun categorize(filename: String): FileCategory {
        val dotIndex = filename.lastIndexOf('.')
        if (dotIndex < 0) return FileCategory.OTHER
        val ext = filename.substring(dotIndex + 1).lowercase()
        return when {
            ext in IMG_EXTS -> FileCategory.IMAGES
            ext in VID_EXTS -> FileCategory.VIDEOS
            ext in AUD_EXTS -> FileCategory.AUDIO
            ext in DOC_EXTS -> FileCategory.DOCUMENTS
            ext in ARC_EXTS -> FileCategory.ARCHIVES
            ext == "apk" -> FileCategory.APK
            else -> FileCategory.OTHER
        }
    }

    companion object {
        private val IMG_EXTS = setOf(
            "jpg", "jpeg", "png", "gif", "webp", "bmp", "svg", "heic", "heif", "raw", "tiff"
        )
        private val VID_EXTS = setOf(
            "mp4", "mkv", "avi", "mov", "3gp", "flv", "wmv", "webm", "ts", "m4v"
        )
        private val AUD_EXTS = setOf(
            "mp3", "wav", "flac", "aac", "ogg", "wma", "m4a", "opus", "amr"
        )
        private val DOC_EXTS = setOf(
            "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx",
            "txt", "csv", "rtf", "html", "htm", "xml", "json",
        )
        private val ARC_EXTS = setOf(
            "zip", "rar", "7z", "tar", "gz", "bz2", "xz", "iso", "dmg"
        )
    }
}
