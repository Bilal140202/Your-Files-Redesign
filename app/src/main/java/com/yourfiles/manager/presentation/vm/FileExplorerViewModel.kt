package com.yourfiles.manager.presentation.vm

import android.app.Application
import android.os.Environment
import androidx.collection.LruCache
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.yourfiles.manager.data.repository.LocalFilesRepoImpl
import com.yourfiles.manager.domain.interactors.FileUseCases
import com.yourfiles.manager.domain.model.FileItem
import com.yourfiles.manager.utils.FileOperations
import com.yourfiles.manager.utils.TrashManager
import com.yourfiles.manager.utils.formatBytes
import com.yourfiles.manager.utils.partialMd5
import com.yourfiles.manager.utils.normalizeFolderPath
import com.yourfiles.manager.domain.search.SearchEngine
import com.yourfiles.manager.data.model.toLocalFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.yourfiles.manager.utils.TrashResult

/** Clipboard state for Copy/Cut operations. */
enum class ClipboardMode { COPY, CUT }

/** What to do when pasting onto existing names. */
enum class PasteConflict { ASK, SKIP, REPLACE, RENAME }

/**
 * One-shot UI events for operations (snackbars, dialogs). Consumed by the
 * browser screen and never re-delivered on rotation.
 */
sealed class ExplorerEvent {
    data class PasteDone(val result: FileOperations.BatchResult) : ExplorerEvent()
    data class DeleteDone(val result: TrashResult, val undoEntries: Map<String, String>) : ExplorerEvent()
    data class RenameDone(val success: Boolean, val error: String? = null) : ExplorerEvent()
    data class CreateFolderDone(val success: Boolean, val error: String? = null) : ExplorerEvent()
    data class PasteConflict(val colliding: List<String>) : ExplorerEvent()
    data class DetailsLoaded(
        val name: String, val path: String, val size: String, val modified: String,
        val type: String, val contents: Int,
    ) : ExplorerEvent()
}

/** Sorting options for the file browser. Labels are resolved from resources. */
enum class SortType(val key: String) {
    NAME_ASC("name_asc"),
    NAME_DESC("name_desc"),
    SIZE_ASC("size_asc"),
    SIZE_DESC("size_desc"),
    DATE_ASC("date_asc"),
    DATE_DESC("date_desc"),
    TYPE_ASC("type_asc"),
    TYPE_DESC("type_desc"),
    ;
    companion object {
        val DEFAULT = NAME_ASC
        fun fromKey(key: String): SortType = entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}

/** View mode for file list. */
enum class ViewMode { LIST, GRID }

/**
 * Scope of a filename search (FM-304). The semantic model is explicit and
 * consistent everywhere in the app:
 *  - THIS_FOLDER — recursive search rooted at the folder the user is browsing.
 *  - EVERYWHERE  — recursive search across the primary storage volume; used by
 *    the Home/drawer "Search files" entries.
 */
enum class SearchScope { THIS_FOLDER, EVERYWHERE }

data class ExplorerState(
    val currentPath: String = "",
    val items: List<FileItem> = emptyList(),
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
    val selectedItems: Set<String> = emptySet(),
    val isMultiSelectMode: Boolean = false,
    // Select range state
    val intervalAnchor: String? = null,   // first item path for range selection
    val isIntervalMode: Boolean = false,
    // Clipboard state
    val clipboardPaths: List<String> = emptyList(),
    val clipboardMode: ClipboardMode? = null,
    // Sort & view state
    val sortType: SortType = SortType.DEFAULT,
    val viewMode: ViewMode = ViewMode.LIST,
    // Search engine state (FM-304) — results already folders-first sorted
    val searchScope: SearchScope = SearchScope.THIS_FOLDER,
    val searchResults: List<FileItem> = emptyList(),
    val isSearching: Boolean = false,
    val searchScannedDirs: Int = 0,
) {
    /** Derive display list.
     *
     *  - No query: current folder listing, sorted by sortType, folders first.
     *  - Query active: the search engine's results (recursive, folders first).
     *    While the engine is still running this may be a partial result set —
     *    the UI shows a live "searching" indicator.
     */
    val displayItems: List<FileItem>
        get() {
            if (searchQuery.isNotEmpty()) return searchResults
            val folders = items.filter { it.isDirectory }.sortedWith(sortComparator(sortType))
            val files = items.filter { !it.isDirectory }.sortedWith(sortComparator(sortType))
            return folders + files
        }

    /** True if clipboard has items to paste. */
    val hasClipboard: Boolean get() = clipboardPaths.isNotEmpty()
}

/** Build a comparator for the given [SortType]. Only sorts files, not directories (handled separately). */
private fun sortComparator(sortType: SortType): Comparator<FileItem> = when (sortType) {
    SortType.NAME_ASC  -> compareBy { it.name.lowercase() }
    SortType.NAME_DESC -> compareByDescending { it.name.lowercase() }
    SortType.SIZE_ASC  -> compareBy { it.size }
    SortType.SIZE_DESC -> compareByDescending { it.size }
    SortType.DATE_ASC  -> compareBy { it.lastModified }
    SortType.DATE_DESC -> compareByDescending { it.lastModified }
    SortType.TYPE_ASC  -> compareBy { it.name.substringAfterLast('.', "").lowercase() }
    SortType.TYPE_DESC -> compareByDescending { it.name.substringAfterLast('.', "").lowercase() }
}

class FileExplorerViewModel(
    app: Application,
    private val savedStateHandle: SavedStateHandle,
) : AndroidViewModel(app) {

    private val _state = MutableStateFlow(ExplorerState())
    val state: StateFlow<ExplorerState> = _state

    private val _events = MutableStateFlow<ExplorerEvent?>(null)
    val events: StateFlow<ExplorerEvent?> = _events

    private val fileUseCases = FileUseCases(
        LocalFilesRepoImpl(com.yourfiles.manager.app.App.instance.db.localFilesDao())
    )

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val rootPath = Environment.getExternalStorageDirectory().absolutePath

    /** LRU cache for folder contents — holds up to 20 folders. */
    private val folderCache = LruCache<String, List<FileItem>>(20)

    /** Tracks the in-flight folder load so a slower stale load can never
     *  overwrite a newer navigation (FM-104). */
    private var loadJob: Job? = null
    private var childCountJob: Job? = null

    /** Search engine job + generation counter: cancelling the job stops the
     *  scan and the generation check guarantees a stale run can never publish
     *  over a newer query (FM-304 — brief: "the old operation must not
     *  incorrectly overwrite the new result"). */
    private var searchJob: Job? = null
    private var searchGeneration = 0

    /** Show hidden (dot) files — synced from SharedPreferences on every load
     *  so the Settings toggle takes effect immediately (FM-303). */
    private var showHiddenFiles: Boolean = false

    companion object {
        private const val KEY_CURRENT_PATH = "current_path"
        private const val PREFS_NAME = "yourfiles_settings"
        private const val KEY_SORT = "browser_sort"
        private const val KEY_VIEW = "browser_view"
        private const val KEY_SHOW_HIDDEN = "browser_show_hidden"
    }

    init {
        val prefs = getApplication<Application>().getSharedPreferences(PREFS_NAME, 0)
        val savedSort = SortType.fromKey(prefs.getString(KEY_SORT, null) ?: "")
        val savedView = if (prefs.getBoolean(KEY_VIEW, false)) ViewMode.GRID else ViewMode.LIST
        _state.value = _state.value.copy(sortType = savedSort, viewMode = savedView)

        showHiddenFiles = prefs.getBoolean(KEY_SHOW_HIDDEN, false)

        val savedPath = savedStateHandle.get<String>(KEY_CURRENT_PATH)
        navigateTo(normalizeFolderPath(savedPath, rootPath), saveState = false)
    }

    fun initWithNavPath(navPath: String?) {
        val savedPath = savedStateHandle.get<String>(KEY_CURRENT_PATH)
        if (savedPath == null) {
            // FM-305: blank nav path (Home search entry) must resolve to root.
            navigateTo(normalizeFolderPath(navPath, rootPath))
        }
    }

    /** Consume a one-shot event. */
    fun consumeEvent() {
        _events.value = null
    }

    /**
     * Navigate to a folder. Clears old items immediately (no flash),
     * cancels any stale load, loads from cache or filesystem.
     */
    fun navigateTo(path: String, saveState: Boolean = true) {
        loadJob?.cancel()
        childCountJob?.cancel()
        searchJob?.cancel()
        searchGeneration++
        _state.value = _state.value.copy(
            currentPath = path,
            items = emptyList(),   // clear immediately — no content flash
            isLoading = true,
            error = null,
            selectedItems = emptySet(),
            isMultiSelectMode = false,
            searchQuery = "",
            searchResults = emptyList(),
            isSearching = false,
            searchScannedDirs = 0,
            intervalAnchor = null,
            isIntervalMode = false,
        )
        if (saveState) {
            savedStateHandle[KEY_CURRENT_PATH] = path
        }

        val cached = folderCache.get(cacheKey(path))
        if (cached != null) {
            _state.value = _state.value.copy(
                isLoading = false,
                items = cached,
            )
            updateChildCountsAsync(path, cached)
            return
        }

        loadJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                val items = loadFolderFast(path)
                folderCache.put(cacheKey(path), items)
                if (currentPathIfFresh(path) == null) return@launch
                _state.value = _state.value.copy(
                    isLoading = false,
                    items = items,
                )
                updateChildCountsAsync(path, items)
            } catch (e: Exception) {
                if (currentPathIfFresh(path) == null) return@launch
                _state.value = _state.value.copy(
                    isLoading = false,
                    error = e.message ?: "Cannot read this folder"
                )
            }
        }
    }

    /** Returns the current path only if it still equals [path]; null otherwise. */
    private fun currentPathIfFresh(path: String): String? =
        _state.value.currentPath.takeIf { it == path }

    /** Cache key includes the hidden-files flag so toggling the Settings switch
     *  instantly produces fresh loads (FM-303). */
    private fun cacheKey(path: String): String = "$path|$showHiddenFiles"

    /**
     * Load folder contents WITHOUT counting children (instant).
     */
    private fun loadFolderFast(path: String): List<FileItem> {
        showHiddenFiles = getApplication<Application>().getSharedPreferences(PREFS_NAME, 0)
            .getBoolean(KEY_SHOW_HIDDEN, false) // re-read per load (FM-303)
        val dir = File(path)
        if (!dir.exists() || !dir.isDirectory) {
            throw IllegalArgumentException("Directory not found: $path")
        }
        val entries = dir.listFiles()
        if (entries == null) return emptyList()

        return entries
            .filter { showHiddenFiles || !it.name.startsWith(".") }
            .map { FileItem.fromFile(it) }
            .sortedWith(compareByDescending<FileItem> { it.isDirectory }.thenBy { it.name.lowercase() })
    }

    /**
     * Count children for directories in the background and update BOTH the
     * live state and the cached entry, so cache hits stop showing "0 items"
     * and re-counting forever (FM-105).
     */
    private fun updateChildCountsAsync(path: String, items: List<FileItem>) {
        childCountJob?.cancel()
        childCountJob = viewModelScope.launch(Dispatchers.IO) {
            val dirItems = items.filter { it.isDirectory }
            val updates = mutableMapOf<String, Int>()
            for (item in dirItems) {
                try {
                    val count = File(item.path).list()?.size ?: 0
                    updates[item.path] = count
                } catch (_: Exception) { }
            }
            if (updates.isEmpty()) return@launch

            withContext(Dispatchers.Main) {
                // Update the live list
                val currentItems = _state.value.items.toMutableList()
                var changed = false
                for (i in currentItems.indices) {
                    val count = updates[currentItems[i].path]
                    if (count != null && currentItems[i].childCount != count) {
                        currentItems[i] = currentItems[i].copy(childCount = count)
                        changed = true
                    }
                }
                if (changed) {
                    _state.value = _state.value.copy(items = currentItems)
                    // Keep the cache in sync so cache hits render correct counts.
                    folderCache.put(cacheKey(path), currentItems)
                }
            }
        }
    }

    /**
     * Run a filename search (FM-304). Cancels any in-flight search first —
     * a newer query always wins, and the generation counter makes stale
     * publication impossible even under scheduler races.
     */
    fun setSearchQuery(query: String) {
        searchJob?.cancel()
        val gen = ++searchGeneration
        _state.value = _state.value.copy(searchQuery = query)

        if (query.isBlank()) {
            _state.value = _state.value.copy(
                searchResults = emptyList(),
                isSearching = false,
                searchScannedDirs = 0,
            )
            return
        }

        val scopeRoot = when (_state.value.searchScope) {
            SearchScope.THIS_FOLDER -> _state.value.currentPath.ifBlank { rootPath }
            SearchScope.EVERYWHERE -> rootPath
        }

        searchJob = viewModelScope.launch(Dispatchers.IO) {
            _state.value = _state.value.copy(isSearching = true, searchResults = emptyList(), searchScannedDirs = 0)
            try {
                val hits = SearchEngine.search(File(scopeRoot), query) { progress ->
                    if (searchGeneration == gen) {
                        _state.value = _state.value.copy(searchScannedDirs = progress.directoriesScanned)
                    }
                }
                if (searchGeneration != gen) return@launch // stale run — never publish
                val mapped = hits.map { hit ->
                    FileItem(
                        name = hit.name,
                        path = hit.path,
                        isDirectory = hit.isDirectory,
                        size = hit.size,
                        lastModified = hit.lastModified,
                    )
                }
                _state.value = _state.value.copy(searchResults = mapped, isSearching = false)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e // cancelled by a newer query — correct behaviour
            } catch (e: Exception) {
                if (searchGeneration != gen) return@launch
                _state.value = _state.value.copy(searchResults = emptyList(), isSearching = false)
            }
        }
    }

    /** Switch search scope; re-runs the current query in the new scope. */
    fun setSearchScope(scope: SearchScope) {
        if (_state.value.searchScope == scope) return
        _state.value = _state.value.copy(searchScope = scope)
        val q = _state.value.searchQuery
        if (q.isNotEmpty()) setSearchQuery(q)
    }

    fun setSortType(sortType: SortType) {
        _state.value = _state.value.copy(sortType = sortType)
        persistBrowserPrefs()
    }

    fun toggleViewMode() {
        val current = _state.value.viewMode
        _state.value = _state.value.copy(viewMode = if (current == ViewMode.LIST) ViewMode.GRID else ViewMode.LIST)
        persistBrowserPrefs()
    }

    private fun persistBrowserPrefs() {
        getApplication<Application>().getSharedPreferences(PREFS_NAME, 0).edit()
            .putString(KEY_SORT, _state.value.sortType.key)
            .putBoolean(KEY_VIEW, _state.value.viewMode == ViewMode.GRID)
            .apply()
    }

    /**
     * Check if we're at the root of the current storage tree.
     * For SD card, the root is the SD card mount point itself.
     * For internal, it's /storage/emulated/0.
     */
    fun isAtRoot(): Boolean {
        val current = _state.value.currentPath
        if (current.isEmpty()) return true
        if (current == rootPath) return true
        val parent = File(current).parentFile?.absolutePath ?: return true
        return parent == "/storage" || parent == "/"
    }

    fun navigateUp(): Boolean {
        if (isAtRoot()) return false
        val current = File(_state.value.currentPath)
        val parent = current.parentFile ?: return false
        navigateTo(parent.absolutePath)
        return true
    }

    // ===== SELECTION =====

    fun toggleSelection(path: String) {
        val current = _state.value
        if (current.isIntervalMode && current.intervalAnchor != null) {
            selectRange(current.intervalAnchor!!, path)
            _state.value = _state.value.copy(
                intervalAnchor = null,
                isIntervalMode = false,
            )
            return
        }
        val selected = current.selectedItems.toMutableSet()
        if (selected.contains(path)) {
            selected.remove(path)
        } else {
            selected.add(path)
        }
        _state.value = _state.value.copy(
            selectedItems = selected,
            isMultiSelectMode = selected.isNotEmpty(),
        )
    }

    fun selectAll() {
        val allPaths = _state.value.displayItems.map { it.path }.toSet()
        _state.value = _state.value.copy(
            selectedItems = allPaths,
            isMultiSelectMode = allPaths.isNotEmpty(),
        )
    }

    fun enterIntervalMode() {
        val current = _state.value
        // Anchor on the FIRST selected item in *display* order — a Set has no
        // reliable order, so derive it from the visible list (FM-115).
        val anchor = current.displayItems.firstOrNull { it.path in current.selectedItems }?.path
            ?: current.displayItems.firstOrNull()?.path
        _state.value = current.copy(
            isIntervalMode = anchor != null,
            intervalAnchor = anchor,
        )
    }

    private fun selectRange(fromPath: String, toPath: String) {
        val displayPaths = _state.value.displayItems.map { it.path }
        val fromIdx = displayPaths.indexOf(fromPath)
        val toIdx = displayPaths.indexOf(toPath)
        if (fromIdx < 0 || toIdx < 0) return
        val start = minOf(fromIdx, toIdx)
        val end = maxOf(fromIdx, toIdx)
        val rangePaths = displayPaths.subList(start, end + 1).toSet()
        _state.value = _state.value.copy(
            selectedItems = rangePaths,
            isMultiSelectMode = rangePaths.isNotEmpty(),
        )
    }

    fun exitMultiSelect() {
        _state.value = _state.value.copy(
            selectedItems = emptySet(),
            isMultiSelectMode = false,
            intervalAnchor = null,
            isIntervalMode = false,
        )
    }

    // ===== CLIPBOARD: COPY / CUT / PASTE =====

    fun copySelected() {
        _state.value = _state.value.copy(
            clipboardPaths = _state.value.selectedItems.toList(),
            clipboardMode = ClipboardMode.COPY,
        )
        exitMultiSelect()
    }

    fun cutSelected() {
        _state.value = _state.value.copy(
            clipboardPaths = _state.value.selectedItems.toList(),
            clipboardMode = ClipboardMode.CUT,
        )
        exitMultiSelect()
    }

    /**
     * Paste the clipboard into the current folder.
     * When names collide the caller is asked for a policy first
     * ([ExplorerEvent.PasteConflict]); see [pasteClipboardWith].
     */
    fun pasteClipboard() {
        val clipboard = _state.value
        if (clipboard.clipboardPaths.isEmpty() || clipboard.clipboardMode == null) return
        val targetDir = File(clipboard.currentPath)
        val colliding = FileOperations.collidingNames(clipboard.clipboardPaths, targetDir)
        if (colliding.isNotEmpty()) {
            _events.value = ExplorerEvent.PasteConflict(colliding)
            return
        }
        pasteClipboardWith(PasteConflict.RENAME)
    }

    /**
     * Paste with an explicit conflict policy. Cut sources are deleted only
     * after every item has been copied completely — a failure can never
     * destroy the originals (FM-001, FM-002).
     */
    fun pasteClipboardWith(conflict: PasteConflict, onComplete: () -> Unit = {}) {
        val clipboard = _state.value
        if (clipboard.clipboardPaths.isEmpty() || clipboard.clipboardMode == null) return
        val isCut = clipboard.clipboardMode == ClipboardMode.CUT
        val paths = clipboard.clipboardPaths.toList()
        val targetDir = File(clipboard.currentPath)

        viewModelScope.launch(Dispatchers.IO) {
            val policy = when (conflict) {
                PasteConflict.SKIP -> FileOperations.Conflict.SKIP
                PasteConflict.REPLACE -> FileOperations.Conflict.REPLACE
                else -> FileOperations.Conflict.RENAME
            }
            val result = if (isCut) {
                FileOperations.move(paths, targetDir, policy)
            } else {
                FileOperations.copy(paths, targetDir, policy)
            }
            // Invalidate caches for destination and source folders
            folderCache.remove(cacheKey(targetDir.absolutePath))
            paths.forEach { p -> File(p).parent?.let { folderCache.remove(cacheKey(it)) } }
            // Cut only clears the clipboard when the move fully succeeded;
            // otherwise the user can retry elsewhere.
            if (isCut && result.isFullSuccess) {
                _state.value = _state.value.copy(clipboardPaths = emptyList(), clipboardMode = null)
            }
            _events.value = ExplorerEvent.PasteDone(result)
            withContext(Dispatchers.Main) {
                navigateTo(targetDir.absolutePath)
                onComplete()
            }
        }
    }

    fun clearClipboard() {
        _state.value = _state.value.copy(
            clipboardPaths = emptyList(),
            clipboardMode = null,
        )
    }

    // ===== DELETE =====

    /**
     * Move the selection to Trash via the shared pipeline. Room rows are
     * removed in the same pass so index-driven screens stay consistent
     * (FM-004); failures are reported (FM-003); undo is offered (FM-109).
     */
    fun deleteSelected(onComplete: () -> Unit) {
        val pathsToDelete = _state.value.selectedItems.toSet()
        viewModelScope.launch(Dispatchers.IO) {
            val result = TrashManager.moveToTrash(pathsToDelete)
            if (result.moved.isNotEmpty()) {
                fileUseCases.deleteFiles(result.moved.keys.toList())
            }
            folderCache.remove(cacheKey(_state.value.currentPath))
            pathsToDelete.forEach { p -> File(p).parent?.let { folderCache.remove(cacheKey(it)) } }
            _events.value = ExplorerEvent.DeleteDone(result, result.moved)
            withContext(Dispatchers.Main) {
                navigateTo(_state.value.currentPath)
                onComplete()
            }
        }
    }

    /** Undo a delete: move trashed items back and restore their index rows. */
    fun undoDelete(entries: Map<String, String>) {
        viewModelScope.launch(Dispatchers.IO) {
            TrashManager.undoTrash(entries)
            // Re-index the restored paths so they show up again in
            // index-driven screens.
            entries.keys.forEach { path ->
                val f = File(path)
                if (f.exists()) {
                    fileUseCases.insertFile(f.toLocalFile(md5 = f.partialMd5()))
                }
            }
            folderCache.evictAll()
        }
    }

    // ===== RENAME =====

    fun renameItem(oldPath: String, newName: String, onComplete: () -> Unit) {
        val oldFile = File(oldPath)
        val validationError = validateName(newName, oldFile.parentFile, oldFile.name)
        if (validationError != null) {
            _events.value = ExplorerEvent.RenameDone(false, validationError)
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val newFile = File(oldFile.parentFile, newName)
            val ok = oldFile.renameTo(newFile)
            if (ok) {
                folderCache.remove(cacheKey(_state.value.currentPath))
                _events.value = ExplorerEvent.RenameDone(true)
                withContext(Dispatchers.Main) {
                    navigateTo(_state.value.currentPath)
                    onComplete()
                }
            } else {
                _events.value = ExplorerEvent.RenameDone(false, "Rename failed")
            }
        }
    }

    // ===== CREATE FOLDER =====

    fun createFolder(folderName: String) {
        val validationError = validateName(folderName, File(_state.value.currentPath), null)
        if (validationError != null) {
            _events.value = ExplorerEvent.CreateFolderDone(false, validationError)
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val dir = File(_state.value.currentPath, folderName)
            val ok = dir.mkdirs()
            if (ok) {
                folderCache.remove(cacheKey(_state.value.currentPath))
                _events.value = ExplorerEvent.CreateFolderDone(true)
                withContext(Dispatchers.Main) { navigateTo(_state.value.currentPath) }
            } else {
                _events.value = ExplorerEvent.CreateFolderDone(false, "Could not create folder")
            }
        }
    }

    /**
     * Shared name validation: illegal characters, trailing dots/space,
     * and (when [existingName] != the candidate) name collisions.
     * Returns a user-facing error message or null when valid.
     */
    private fun validateName(name: String, parent: File?, existingName: String?): String? {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return "Name cannot be empty"
        if (trimmed == "." || trimmed == "..") return "This name is not allowed"
        if (trimmed.contains('/') || trimmed.contains('\\')) return "Names cannot contain / or \\"
        if (trimmed.endsWith(".") || trimmed.endsWith(" ")) return "Name cannot end with a dot or space"
        val parentDir = parent ?: return "Folder unavailable"
        if (trimmed != existingName && File(parentDir, trimmed).exists()) {
            return "An item with this name already exists"
        }
        return null
    }

    // ===== DETAILS =====

    /**
     * Load item details off the main thread and deliver them as an event
     * (FM-106: the old version ran listFiles() on the UI thread).
     */
    fun loadItemDetails(path: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val file = File(path)
            if (!file.exists()) {
                _events.value = ExplorerEvent.DetailsLoaded(
                    name = file.name, path = path, size = "—",
                    modified = "—", type = "—", contents = 0,
                )
                return@launch
            }
            val sizeText = if (file.isDirectory) {
                val count = file.listFiles()?.size ?: 0
                "$count items"
            } else formatBytes(file.length())
            _events.value = ExplorerEvent.DetailsLoaded(
                name = file.name,
                path = file.absolutePath,
                size = sizeText,
                modified = dateFormat.format(Date(file.lastModified())),
                type = if (file.isDirectory) "Folder" else file.extension.uppercase().ifEmpty { "File" },
                contents = if (file.isDirectory) file.listFiles()?.size ?: 0 else 0,
            )
        }
    }

    // ===== BREADCRUMBS =====

    /** Human name of the current folder; [fallback] for the storage root. */
    fun getCurrentFolderName(fallback: String): String {
        val path = _state.value.currentPath
        if (path == rootPath || path.isEmpty()) return fallback
        return File(path).name.ifEmpty { fallback }
    }

    fun getBreadcrumbSegments(rootLabel: String, sdCardLabel: String): List<Pair<String, String>> {
        val fullPath = _state.value.currentPath
        val segments = mutableListOf<Pair<String, String>>()

        val isSdCard = fullPath.isNotEmpty() && !fullPath.startsWith(rootPath)

        val effectiveRoot = if (isSdCard) {
            var p = fullPath
            while (p.isNotEmpty() && p != "/" && p != "/storage") {
                val parent = File(p).parentFile?.absolutePath ?: break
                if (parent == "/storage" || parent == "/") break
                p = parent
            }
            p
        } else {
            rootPath
        }

        val rootLabelText = if (isSdCard) sdCardLabel else rootLabel

        val parts = mutableListOf<String>()
        var current = fullPath
        while (current.isNotEmpty() && current != effectiveRoot && current != "/") {
            val file = File(current)
            parts.add(0, file.name)
            val parent = file.parentFile ?: break
            current = parent.absolutePath
        }

        segments.add(rootLabelText to effectiveRoot)
        var buildPath = effectiveRoot
        for (part in parts) {
            buildPath = File(buildPath, part).absolutePath
            segments.add(part to buildPath)
        }
        return segments
    }

    fun formatDate(timestamp: Long): String {
        if (timestamp == 0L) return ""
        return dateFormat.format(Date(timestamp))
    }

    /** Invalidate all cached folders (after external changes). */
    fun clearCache() {
        folderCache.evictAll()
    }
}
