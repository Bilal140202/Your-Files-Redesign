package com.yourfiles.manager.presentation.ui.pages

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.yourfiles.manager.R
import com.yourfiles.manager.app.AppThemeManager
import com.yourfiles.manager.app.LocalNavController
import com.yourfiles.manager.app.Routes
import com.yourfiles.manager.app.uim3.theme.FolderColor
import com.yourfiles.manager.app.uim3.theme.ItemLayoutStyle
import com.yourfiles.manager.app.uim3.theme.categoryColorForExtension
import com.yourfiles.manager.domain.model.FileItem
import com.yourfiles.manager.presentation.ui.components.common.EmptyStateView
import com.yourfiles.manager.presentation.ui.components.common.thumbnail.FileThumbnailCompose
import com.yourfiles.manager.presentation.vm.ClipboardMode
import com.yourfiles.manager.presentation.vm.ExplorerEvent
import com.yourfiles.manager.presentation.vm.ExplorerState
import com.yourfiles.manager.presentation.vm.FileExplorerViewModel
import com.yourfiles.manager.presentation.vm.PasteConflict
import com.yourfiles.manager.presentation.vm.SearchScope
import com.yourfiles.manager.presentation.vm.SortType
import com.yourfiles.manager.presentation.vm.ViewMode
import com.yourfiles.manager.utils.formatBytes
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged

/** Resource-backed label for a [SortType] (single phrasing everywhere — FM-202). */
@Composable
fun sortTypeLabel(sort: SortType): String = when (sort) {
    SortType.NAME_ASC -> stringResource(R.string.sort_name_asc)
    SortType.NAME_DESC -> stringResource(R.string.sort_name_desc)
    SortType.SIZE_ASC -> stringResource(R.string.sort_size_asc)
    SortType.SIZE_DESC -> stringResource(R.string.sort_size_desc)
    SortType.DATE_ASC -> stringResource(R.string.sort_date_asc)
    SortType.DATE_DESC -> stringResource(R.string.sort_date_desc)
    SortType.TYPE_ASC -> stringResource(R.string.sort_type_asc)
    SortType.TYPE_DESC -> stringResource(R.string.sort_type_desc)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, FlowPreview::class)
@Composable
fun FileBrowserScreen(
    initialPath: String? = null,
    startInSearch: Boolean = false,
    startInGlobalSearch: Boolean = false,
    onOpenDrawer: () -> Unit,
    viewModel: FileExplorerViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val navController = LocalNavController.current
    val displayItems = state.displayItems
    val snackbarHostState = remember { SnackbarHostState() }

    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    var createFolderError by remember { mutableStateOf<String?>(null) }

    // Search state
    var isSearchActive by remember { mutableStateOf(false) }
    var searchTextInput by remember { mutableStateOf("") }
    val searchFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    // Rename dialog
    var showRenameDialog by remember { mutableStateOf(false) }
    var renamePath by remember { mutableStateOf("") }
    var renameInput by remember { mutableStateOf("") }
    var renameError by remember { mutableStateOf<String?>(null) }

    // Paste conflict
    var pasteConflictCollisions by remember { mutableStateOf<List<String>?>(null) }

    // More bottom sheet
    var showMoreSheet by remember { mutableStateOf(false) }
    val moreSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Info bottom sheet
    var showInfoSheet by remember { mutableStateOf(false) }

    // Details loaded from the VM (off the main thread — FM-106)
    data class DetailRow(val label: String, val value: String)
    var detailRows by remember { mutableStateOf<List<DetailRow>>(emptyList()) }

    // Overflow + sort menus
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }

    val listScrollState = rememberLazyListState()
    val gridScrollState = rememberLazyGridState()

    LaunchedEffect(Unit) {
        viewModel.initWithNavPath(initialPath)
        if (startInGlobalSearch) {
            // Home/drawer "Search files" entry: everywhere scope (FM-304)
            viewModel.setSearchScope(SearchScope.EVERYWHERE)
        }
        if (startInSearch) isSearchActive = true
    }

    // Scroll to top when the folder changes (works for grid too — FM-116)
    LaunchedEffect(state.currentPath) {
        listScrollState.scrollToItem(0)
        gridScrollState.scrollToItem(0)
    }

    // Debounce search
    LaunchedEffect(Unit) {
        snapshotFlow { searchTextInput }
            .debounce(150)
            .distinctUntilChanged()
            .collect { viewModel.setSearchQuery(it) }
    }

    // Auto-focus keyboard when search activates
    LaunchedEffect(isSearchActive) {
        if (isSearchActive) {
            delay(100)
            searchFocusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    // ===== OPERATION EVENTS (snackbars / conflict dialogs) =====

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is ExplorerEvent.PasteDone -> {
                    val failedCount = event.result.failed.size
                    when {
                        event.result.isFullSuccess -> snackbarHostState.showSnackbar(
                            context.getString(R.string.browser_paste_done, event.result.succeeded.size)
                        )
                        event.result.hasPartialFailure -> snackbarHostState.showSnackbar(
                            context.getString(
                                R.string.browser_op_partial_failure,
                                event.result.succeeded.size, failedCount,
                            )
                        )
                        else -> snackbarHostState.showSnackbar(
                            context.getString(R.string.browser_paste_failed)
                        )
                    }
                }
                is ExplorerEvent.DeleteDone -> {
                    val failedCount = event.result.failed.size
                    val message = when {
                        event.result.isFullSuccess ->
                            context.getString(R.string.browser_delete_done, event.result.moved.size)
                        event.result.hasPartialFailure ->
                            context.getString(R.string.browser_op_partial_failure, event.result.moved.size, failedCount)
                        else -> event.result.failed.values.firstOrNull()
                            ?: context.getString(R.string.browser_delete_failed)
                    }
                    if (event.result.moved.isNotEmpty()) {
                        val undoLabel = context.getString(R.string.trash_undo)
                        val result = snackbarHostState.showSnackbar(
                            message = message,
                            actionLabel = undoLabel,
                            duration = SnackbarDuration.Long,
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            viewModel.undoDelete(event.undoEntries)
                        }
                    } else {
                        snackbarHostState.showSnackbar(message)
                    }
                }
                is ExplorerEvent.PasteConflict -> pasteConflictCollisions = event.colliding
                is ExplorerEvent.RenameDone -> {
                    if (event.success) {
                        showRenameDialog = false
                        renameInput = ""
                    } else {
                        renameError = event.error
                    }
                }
                is ExplorerEvent.CreateFolderDone -> {
                    if (event.success) {
                        showCreateFolderDialog = false
                        newFolderName = ""
                    } else {
                        createFolderError = event.error
                    }
                }
                is ExplorerEvent.DetailsLoaded -> detailRows = listOf(
                    DetailRow(context.getString(R.string.details_name), event.name),
                    DetailRow(context.getString(R.string.details_type), event.type),
                    DetailRow(context.getString(R.string.details_size), event.size),
                    DetailRow(context.getString(R.string.details_modified), event.modified),
                    DetailRow(context.getString(R.string.details_path), event.path),
                )
                null -> Unit
            }
            viewModel.consumeEvent()
        }
    }

    // Single BackHandler handling ALL back logic internally.
    BackHandler(enabled = true) {
        when {
            showMoreSheet -> showMoreSheet = false
            showInfoSheet -> showInfoSheet = false
            showSortMenu -> showSortMenu = false
            showOverflowMenu -> showOverflowMenu = false
            showDeleteDialog || showRenameDialog || showCreateFolderDialog -> {
                showDeleteDialog = false
                showRenameDialog = false
                showCreateFolderDialog = false
                newFolderName = ""
                renameError = null
                createFolderError = null
            }
            isSearchActive -> {
                isSearchActive = false
                searchTextInput = ""
                viewModel.setSearchQuery("")
                keyboardController?.hide()
            }
            state.isMultiSelectMode -> viewModel.exitMultiSelect()
            !viewModel.isAtRoot() -> viewModel.navigateUp()
            else -> navController.popBackStack()
        }
    }

    // ===== DIALOGS =====

    if (showCreateFolderDialog) {
        AlertDialog(
            onDismissRequest = { showCreateFolderDialog = false; createFolderError = null },
            title = { Text(stringResource(R.string.browser_new_folder)) },
            text = {
                Column {
                    OutlinedTextField(
                        value = newFolderName,
                        onValueChange = { newFolderName = it; createFolderError = null },
                        label = { Text(stringResource(R.string.browser_folder_name)) },
                        isError = createFolderError != null,
                        supportingText = { createFolderError?.let { Text(it) } },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.createFolder(newFolderName.trim()) },
                    enabled = newFolderName.isNotBlank(),
                ) { Text(stringResource(R.string.browser_create)) }
            },
            dismissButton = {
                TextButton(onClick = { showCreateFolderDialog = false; createFolderError = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            icon = {
                Icon(
                    Icons.Outlined.Delete, contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                )
            },
            title = { Text(stringResource(R.string.browser_move_to_trash)) },
            text = {
                Text(stringResource(R.string.browser_move_to_trash_confirmation, state.selectedItems.size))
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteSelected { showDeleteDialog = false }
                }) {
                    Text(
                        stringResource(R.string.browser_move_to_trash),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false; renameError = null },
            title = { Text(stringResource(R.string.browser_rename)) },
            text = {
                OutlinedTextField(
                    value = renameInput,
                    onValueChange = { renameInput = it; renameError = null },
                    label = { Text(stringResource(R.string.browser_new_name)) },
                    isError = renameError != null,
                    supportingText = { renameError?.let { Text(it) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.renameItem(renamePath, renameInput.trim()) {} },
                    enabled = renameInput.isNotBlank() && renameInput.trim() != java.io.File(renamePath).name,
                ) { Text(stringResource(R.string.browser_rename)) }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false; renameError = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    // Paste conflict resolution (FM-001: replaces the old silent skip+delete)
    pasteConflictCollisions?.let { collisions ->
        AlertDialog(
            onDismissRequest = { pasteConflictCollisions = null },
            title = { Text(stringResource(R.string.paste_conflict_title)) },
            text = {
                Text(
                    if (collisions.size == 1)
                        stringResource(R.string.paste_conflict_body_one, collisions.first())
                    else
                        stringResource(R.string.paste_conflict_body_many, collisions.size),
                )
            },
            confirmButton = {
                Row {
                    TextButton(onClick = {
                        pasteConflictCollisions = null
                        viewModel.pasteClipboardWith(PasteConflict.RENAME) {}
                    }) { Text(stringResource(R.string.paste_conflict_keep_both)) }
                    TextButton(onClick = {
                        pasteConflictCollisions = null
                        viewModel.pasteClipboardWith(PasteConflict.REPLACE) {}
                    }) { Text(stringResource(R.string.paste_conflict_replace)) }
                }
            },
            dismissButton = {
                TextButton(onClick = { pasteConflictCollisions = null }) {
                    Text(stringResource(R.string.paste_conflict_skip))
                }
            },
        )
    }

    // More bottom sheet
    if (showMoreSheet) {
        ModalBottomSheet(
            onDismissRequest = { showMoreSheet = false },
            sheetState = moreSheetState,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 32.dp),
            ) {
                Text(
                    text = stringResource(R.string.browser_more_options),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 8.dp, start = 8.dp),
                )
                BottomSheetAction(
                    icon = Icons.Outlined.Share,
                    label = stringResource(R.string.browser_share),
                    onClick = {
                        showMoreSheet = false
                        shareSelectedFiles(context, state)
                    },
                )
                BottomSheetAction(
                    icon = Icons.Outlined.Info,
                    label = stringResource(R.string.browser_details),
                    onClick = {
                        showMoreSheet = false
                        val first = state.selectedItems.firstOrNull() ?: return@BottomSheetAction
                        viewModel.loadItemDetails(first)
                        showInfoSheet = true
                    },
                )
            }
        }
    }

    // Info bottom sheet
    if (showInfoSheet) {
        ModalBottomSheet(
            onDismissRequest = { showInfoSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 32.dp),
            ) {
                if (detailRows.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center,
                    ) { CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp) }
                } else {
                    detailRows.forEach { row ->
                        Column(modifier = Modifier.padding(vertical = 8.dp)) {
                            Text(
                                text = row.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = row.value,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    }
                }
            }
        }
    }

    // ===== SCAFFOLD =====

    val rootStorageLabel = stringResource(R.string.home_internal_storage)
    val tc = AppThemeManager.currentThemeColors.value
    val barContainer = if (tc.coloredHeader) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val barContent = if (tc.coloredHeader) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            when {
                state.isMultiSelectMode -> SelectionTopBar(
                    selectedCount = state.selectedItems.size,
                    totalCount = displayItems.size,
                    isRangeMode = state.isIntervalMode,
                    onSelectAll = { viewModel.selectAll() },
                    onRange = { viewModel.enterIntervalMode() },
                    onClose = { viewModel.exitMultiSelect() },
                )
                isSearchActive -> SearchTopBar(
                    query = searchTextInput,
                    onQueryChange = { searchTextInput = it },
                    folderName = viewModel.getCurrentFolderName(rootStorageLabel),
                    isGlobalScope = state.searchScope == SearchScope.EVERYWHERE,
                    focusRequester = searchFocusRequester,
                    onClose = {
                        isSearchActive = false
                        searchTextInput = ""
                        viewModel.setSearchQuery("")
                        keyboardController?.hide()
                    },
                    onClear = {
                        searchTextInput = ""
                        viewModel.setSearchQuery("")
                    },
                )
                else -> BreadcrumbTopBar(
                    viewModel = viewModel,
                    state = state,
                    container = barContainer,
                    content = barContent,
                    onOpenDrawer = onOpenDrawer,
                    onSearch = {
                        // Browser-native search opens in the current-folder scope
                        // (the placeholder advertises "Search in <folder>"); the
                        // scope chips let the user widen it. Home/drawer entries
                        // set EVERYWHERE instead (FM-304 consistency).
                        viewModel.setSearchScope(SearchScope.THIS_FOLDER)
                        isSearchActive = true
                    },
                    onSort = { showSortMenu = true },
                    onToggleView = { viewModel.toggleViewMode() },
                    onOrganise = {
                        showOverflowMenu = false
                        navController.navigate("${Routes.FOLDER_ORGANISER}?path=${Uri.encode(state.currentPath)}")
                    },
                    showOverflowMenu = showOverflowMenu,
                    setShowOverflowMenu = { showOverflowMenu = it },
                    showSortMenu = showSortMenu,
                    setShowSortMenu = { showSortMenu = it },
                    currentSort = state.sortType,
                    onSortSelected = {
                        viewModel.setSortType(it)
                        showSortMenu = false
                    },
                )
            }
        },
        floatingActionButton = {
            if (!state.isMultiSelectMode && !isSearchActive) {
                if (state.hasClipboard) {
                    ExtendedFloatingActionButton(
                        onClick = { viewModel.pasteClipboard() },
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        icon = { Icon(Icons.Filled.ContentPaste, contentDescription = null) },
                        text = {
                            Text(
                                if (state.clipboardMode == ClipboardMode.CUT)
                                    stringResource(R.string.browser_paste_move_here)
                                else
                                    stringResource(R.string.browser_paste_copy_here)
                            )
                        },
                    )
                } else {
                    FloatingActionButton(
                        onClick = { showCreateFolderDialog = true },
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ) {
                        Icon(
                            Icons.Outlined.CreateNewFolder,
                            contentDescription = stringResource(R.string.browser_new_folder),
                        )
                    }
                }
            }
        },
        bottomBar = {
            if (state.isMultiSelectMode) {
                BottomActionBar(
                    onCopy = { viewModel.copySelected() },
                    onCut = { viewModel.cutSelected() },
                    onDelete = { showDeleteDialog = true },
                    onRename = {
                        val firstPath = state.selectedItems.firstOrNull() ?: return@BottomActionBar
                        renamePath = firstPath
                        renameInput = java.io.File(firstPath).name
                        renameError = null
                        showRenameDialog = true
                    },
                    onMore = { showMoreSheet = true },
                    canRename = state.selectedItems.size == 1,
                )
            }
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
        ) {
            // Search status: scope chips + live "searching" indicator (FM-304)
            if (isSearchActive) {
                SearchStatusHeader(
                    state = state,
                    folderName = viewModel.getCurrentFolderName(rootStorageLabel),
                    onSelectScope = { viewModel.setSearchScope(it) },
                )
            }
            if (state.error != null) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyStateView(
                        icon = Icons.Outlined.Info,
                        title = stringResource(R.string.browser_error),
                        subtitle = state.error,
                        actionLabel = stringResource(R.string.browser_retry),
                        onAction = { viewModel.navigateTo(state.currentPath) },
                    )
                }
            } else {
            if (state.viewMode == ViewMode.GRID) {
                LazyVerticalGrid(
                    state = gridScrollState,
                    columns = GridCells.Adaptive(minSize = 100.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (state.isLoading) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }

                    if (!state.isLoading && displayItems.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            EmptyStateView(
                                icon = if (state.searchQuery.isNotEmpty()) Icons.Outlined.Search else Icons.Outlined.Folder,
                                title = if (state.searchQuery.isNotEmpty()) stringResource(R.string.browser_no_matches_found)
                                        else stringResource(R.string.browser_folder_empty),
                                subtitle = if (state.searchQuery.isNotEmpty()) stringResource(R.string.browser_try_different_search) else null,
                            )
                        }
                    }

                    gridItems(displayItems, key = { it.path }) { item ->
                        FileGridItem(
                            item = item,
                            isSelected = state.selectedItems.contains(item.path),
                            isMultiSelectMode = state.isMultiSelectMode,
                            onClick = {
                                if (state.isMultiSelectMode) {
                                    viewModel.toggleSelection(item.path)
                                } else if (item.isDirectory) {
                                    viewModel.navigateTo(item.path)
                                } else {
                                    navController.navigate(
                                        "${Routes.FILE_DETAIL_VIEWER}?url=${Uri.encode(item.path)}&category=file"
                                    )
                                }
                            },
                            onLongClick = { viewModel.toggleSelection(item.path) },
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listScrollState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                ) {
                    if (state.isLoading) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }

                    if (!state.isLoading && displayItems.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = if (state.searchQuery.isNotEmpty()) Icons.Outlined.Search else Icons.Outlined.Folder,
                                title = if (state.searchQuery.isNotEmpty()) stringResource(R.string.browser_no_matches_found)
                                        else stringResource(R.string.browser_folder_empty),
                                subtitle = if (state.searchQuery.isNotEmpty()) stringResource(R.string.browser_try_different_search) else null,
                            )
                        }
                    }

                    items(displayItems, key = { it.path }) { item ->
                        FileListItem(
                            item = item,
                            isSelected = state.selectedItems.contains(item.path),
                            isMultiSelectMode = state.isMultiSelectMode,
                            isIntervalMode = state.isIntervalMode,
                            dateFormatter = { viewModel.formatDate(it) },
                            onClick = {
                                if (state.isMultiSelectMode) {
                                    viewModel.toggleSelection(item.path)
                                } else if (item.isDirectory) {
                                    viewModel.navigateTo(item.path)
                                } else {
                                    navController.navigate(
                                        "${Routes.FILE_DETAIL_VIEWER}?url=${Uri.encode(item.path)}&category=file"
                                    )
                                }
                            },
                            onLongClick = { viewModel.toggleSelection(item.path) },
                        )
                        if (tc.showDividers) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 64.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

// ===== SHARE (all selected files — FM-108) =====

private fun shareSelectedFiles(context: android.content.Context, state: ExplorerState) {
    val files = state.selectedItems.map { java.io.File(it) }.filter { it.exists() }
    if (files.isEmpty()) return
    val uris = ArrayList<android.net.Uri>(files.size)
    files.forEach { file ->
        runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
        }.getOrNull()?.let { uris.add(it) }
    }
    if (uris.isEmpty()) return
    val title = context.getString(R.string.browser_share)
    val intent = if (uris.size == 1) {
        Intent(Intent.ACTION_SEND).apply {
            type = "*/*"
            putExtra(Intent.EXTRA_STREAM, uris.first())
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    } else {
        Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "*/*"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
    context.startActivity(Intent.createChooser(intent, title))
}

// ===== SEARCH STATUS HEADER (scope chips + live progress — FM-304) =====

@Composable
private fun SearchStatusHeader(
    state: ExplorerState,
    folderName: String,
    onSelectScope: (SearchScope) -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.searchScope == SearchScope.THIS_FOLDER,
                    onClick = { onSelectScope(SearchScope.THIS_FOLDER) },
                    label = {
                        Text(
                            stringResource(R.string.browser_scope_this_folder, folderName),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    modifier = Modifier.weight(1f, fill = false),
                )
                FilterChip(
                    selected = state.searchScope == SearchScope.EVERYWHERE,
                    onClick = { onSelectScope(SearchScope.EVERYWHERE) },
                    label = { Text(stringResource(R.string.browser_scope_everywhere)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    ),
                )
            }
            if (state.isSearching) {
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LinearProgressIndicator(
                        modifier = Modifier.weight(1f).height(3.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.browser_searching, state.searchScannedDirs),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

// ===== SELECTION TOP BAR =====

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectionTopBar(
    selectedCount: Int,
    totalCount: Int,
    isRangeMode: Boolean,
    onSelectAll: () -> Unit,
    onRange: () -> Unit,
    onClose: () -> Unit,
) {
    TopAppBar(
        title = {
            Text(
                text = stringResource(R.string.browser_selected_count, selectedCount),
                style = MaterialTheme.typography.titleMedium,
            )
        },
        navigationIcon = {
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.action_cancel))
            }
        },
        actions = {
            IconButton(onClick = onSelectAll) {
                Icon(
                    Icons.Outlined.SelectAll,
                    contentDescription = stringResource(R.string.action_select_all),
                )
            }
            IconButton(onClick = onRange, enabled = selectedCount >= 1) {
                Icon(
                    Icons.Outlined.SwapHoriz,
                    contentDescription = stringResource(R.string.cd_select_range),
                    tint = if (isRangeMode) MaterialTheme.colorScheme.tertiary
                           else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    )
}

// ===== SEARCH TOP BAR =====

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchTopBar(
    query: String,
    onQueryChange: (String) -> Unit,
    folderName: String,
    isGlobalScope: Boolean,
    focusRequester: FocusRequester,
    onClose: () -> Unit,
    onClear: () -> Unit,
) {
    TopAppBar(
        title = {
            TextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = {
                    Text(
                        // Scope-honest placeholder (FM-304): the scope chips
                        // below the bar control where search actually looks.
                        if (isGlobalScope)
                            stringResource(R.string.browser_search_everywhere)
                        else
                            stringResource(R.string.browser_search_in, folderName),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { }),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                colors = androidx.compose.material3.TextFieldDefaults.colors(
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    cursorColor = MaterialTheme.colorScheme.primary,
                ),
                textStyle = MaterialTheme.typography.bodyLarge,
            )
        },
        navigationIcon = {
            IconButton(onClick = onClose) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.cd_close_search),
                )
            }
        },
        actions = {
            if (query.isNotEmpty()) {
                IconButton(onClick = onClear) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_clear))
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    )
}

// ===== BREADCRUMB TOP BAR =====

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BreadcrumbTopBar(
    viewModel: FileExplorerViewModel,
    state: ExplorerState,
    container: Color,
    content: Color,
    onOpenDrawer: () -> Unit,
    onSearch: () -> Unit,
    onSort: () -> Unit,
    onToggleView: () -> Unit,
    onOrganise: () -> Unit,
    showOverflowMenu: Boolean,
    setShowOverflowMenu: (Boolean) -> Unit,
    showSortMenu: Boolean,
    setShowSortMenu: (Boolean) -> Unit,
    currentSort: SortType,
    onSortSelected: (SortType) -> Unit,
) {
    val rootLabel = stringResource(R.string.home_internal_storage)
    val sdLabel = stringResource(R.string.home_sd_card)
    TopAppBar(
        title = {
            val segments = viewModel.getBreadcrumbSegments(rootLabel, sdLabel)
            Row(verticalAlignment = Alignment.CenterVertically) {
                segments.forEachIndexed { index, (name, path) ->
                    if (index > 0) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = content.copy(alpha = 0.5f),
                        )
                    }
                    TextButton(
                        onClick = { if (path != state.currentPath) viewModel.navigateTo(path) },
                        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 0.dp),
                    ) {
                        Text(
                            text = name,
                            color = if (index == segments.lastIndex) content else content.copy(alpha = 0.65f),
                            style = if (index == segments.lastIndex) MaterialTheme.typography.titleSmall
                                    else MaterialTheme.typography.bodySmall,
                            fontWeight = if (index == segments.lastIndex) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        },
        navigationIcon = {
            IconButton(onClick = onOpenDrawer) {
                Icon(Icons.Filled.Menu, contentDescription = stringResource(R.string.cd_menu), tint = content)
            }
        },
        actions = {
            IconButton(onClick = onSearch) {
                Icon(Icons.Outlined.Search, contentDescription = stringResource(R.string.cd_search), tint = content)
            }
            IconButton(onClick = onSort) {
                Icon(Icons.Outlined.Sort, contentDescription = stringResource(R.string.browser_sort_by), tint = content)
            }
            IconButton(onClick = onToggleView) {
                Icon(
                    if (state.viewMode == ViewMode.GRID) Icons.Outlined.ViewList else Icons.Outlined.GridView,
                    contentDescription = stringResource(R.string.cd_toggle_layout),
                    tint = content,
                )
            }
            Box {
                IconButton(onClick = { setShowOverflowMenu(true) }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.browser_more_options), tint = content)
                }
                DropdownMenu(
                    expanded = showOverflowMenu,
                    onDismissRequest = { setShowOverflowMenu(false) },
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.browser_organize)) },
                        onClick = onOrganise,
                    )
                }
            }
            SortDropdownMenu(
                expanded = showSortMenu,
                onDismiss = { setShowSortMenu(false) },
                currentSort = currentSort,
                onSortSelected = onSortSelected,
            )
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = container,
            titleContentColor = content,
            navigationIconContentColor = content,
            actionIconContentColor = content,
        ),
    )
}

/** Sort menu with real checked states (screen-reader friendly — FM-205). */
@Composable
fun SortDropdownMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    currentSort: SortType,
    onSortSelected: (SortType) -> Unit,
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        SortType.entries.forEach { sort ->
            DropdownMenuItem(
                text = { Text(sortTypeLabel(sort)) },
                onClick = { onSortSelected(sort) },
                trailingIcon = {
                    if (currentSort == sort) {
                        Icon(
                            Icons.Filled.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                },
            )
        }
    }
}

// ===== BOTTOM ACTION BAR =====

@Composable
private fun BottomActionBar(
    onCopy: () -> Unit,
    onCut: () -> Unit,
    onDelete: () -> Unit,
    onRename: () -> Unit,
    onMore: () -> Unit,
    canRename: Boolean,
) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
                .navigationBarsPadding(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BottomActionBtn(
                icon = Icons.Filled.ContentCopy,
                label = stringResource(R.string.browser_copy),
                onClick = onCopy,
                modifier = Modifier.weight(1f, fill = true),
            )
            BottomActionBtn(
                icon = Icons.Filled.ContentCut,
                label = stringResource(R.string.browser_cut),
                onClick = onCut,
                modifier = Modifier.weight(1f, fill = true),
            )
            BottomActionBtn(
                icon = Icons.Outlined.Delete,
                label = stringResource(R.string.browser_delete),
                onClick = onDelete,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.weight(1f, fill = true),
            )
            BottomActionBtn(
                icon = Icons.Outlined.DriveFileRenameOutline,
                label = stringResource(R.string.browser_rename),
                onClick = onRename,
                enabled = canRename,
                modifier = Modifier.weight(1f, fill = true),
            )
            BottomActionBtn(
                icon = Icons.Filled.MoreVert,
                label = stringResource(R.string.browser_more),
                onClick = onMore,
                modifier = Modifier.weight(1f, fill = true),
            )
        }
    }
}

@Composable
private fun BottomActionBtn(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val alpha = if (enabled) 1f else 0.38f
    Column(
        modifier = modifier
            .height(56.dp)
            .clip(CircleShape)
            .combinedClickable(onClick = { if (enabled) onClick() }),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint.copy(alpha = alpha),
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            color = tint.copy(alpha = alpha),
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

// ===== MORE BOTTOM SHEET ACTION =====

@Composable
private fun BottomSheetAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .combinedClickable(onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

// ===== GRID FILE ITEM =====

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileGridItem(
    item: FileItem,
    isSelected: Boolean,
    isMultiSelectMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val context = LocalContext.current
    val tc = remember(item.isDirectory) { AppThemeManager.currentThemeColors.value }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .clip(RoundedCornerShape((tc.itemCornerRadius + 4).dp))
            .background(
                when {
                    isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    else -> Color.Transparent
                }
            )
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(tc.itemCornerRadius.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            if (item.isDirectory) {
                Icon(
                    imageVector = Icons.Outlined.Folder,
                    contentDescription = null,
                    tint = tc.folderIconColor ?: FolderColor,
                    modifier = Modifier.size(tc.folderGridIconSize.dp),
                )
            } else {
                FileThumbnailCompose(
                    model = item.path,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(tc.itemCornerRadius.dp)),
                )
            }

            if (isMultiSelectMode) {
                Box(modifier = Modifier.align(Alignment.TopStart).padding(6.dp)) {
                    Icon(
                        if (isSelected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                        contentDescription = if (isSelected) stringResource(R.string.cd_selected)
                                             else stringResource(R.string.cd_not_selected),
                        tint = if (isSelected) MaterialTheme.colorScheme.primary
                               else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = item.name,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )

        Text(
            text = if (item.isDirectory) {
                stringResource(R.string.browser_items_count, item.childCount)
            } else {
                formatBytes(item.size)
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

// ===== FILE LIST ITEM =====

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileListItem(
    item: FileItem,
    isSelected: Boolean,
    isMultiSelectMode: Boolean,
    isIntervalMode: Boolean,
    dateFormatter: (Long) -> String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val tc = AppThemeManager.currentThemeColors.value
    val folderColor = tc.folderIconColor ?: FolderColor
    val icon = getFileIcon(item)
    val iconColor = getFileIconColor(item)

    val itemBg = when {
        isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        isIntervalMode -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.3f)
        else -> Color.Transparent
    }

    val itemModifier = Modifier
        .fillMaxWidth()
        .height(tc.listItemHeight.dp)
        .combinedClickable(onClick = onClick, onLongClick = onLongClick)
        .then(
            if (tc.itemLayoutStyle == ItemLayoutStyle.CARD) {
                Modifier
                    .padding(horizontal = tc.listHorizontalPadding.dp, vertical = 3.dp)
                    .clip(RoundedCornerShape(tc.itemCornerRadius.dp))
                    .background(
                        if (itemBg == Color.Transparent) MaterialTheme.colorScheme.surfaceContainerLow
                        else itemBg,
                        RoundedCornerShape(tc.itemCornerRadius.dp),
                    )
            } else {
                Modifier
                    .background(itemBg)
                    .padding(horizontal = if (tc.itemLayoutStyle == ItemLayoutStyle.COMPACT) 8.dp else 12.dp, vertical = 2.dp)
            }
        )

    Row(modifier = itemModifier, verticalAlignment = Alignment.CenterVertically) {
        if (isMultiSelectMode) {
            Icon(
                if (isSelected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                contentDescription = if (isSelected) stringResource(R.string.cd_selected)
                                     else stringResource(R.string.cd_not_selected),
                modifier = Modifier.size(24.dp),
                tint = if (isSelected) MaterialTheme.colorScheme.primary
                       else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.width(10.dp))
        }

        val ext = item.name.substringAfterLast('.', "").lowercase()
        val hasThumb = !item.isDirectory &&
                (ext in com.yourfiles.manager.utils.IMAGE_EXTENSIONS ||
                 ext in com.yourfiles.manager.utils.VIDEO_EXTENSIONS || ext == "apk")
        if (hasThumb) {
            Box(
                modifier = Modifier
                    .size(tc.thumbnailSize.dp)
                    .clip(RoundedCornerShape((tc.itemCornerRadius * 0.6f).toInt().dp.coerceAtLeast(4.dp))),
                contentAlignment = Alignment.Center,
            ) {
                FileThumbnailCompose(
                    model = item.path,
                    modifier = Modifier.size(tc.thumbnailSize.dp),
                )
            }
        } else {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (item.isDirectory) folderColor else iconColor,
                modifier = Modifier.size(tc.fileIconSize.dp),
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Text(
            text = item.name,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.onSurface,
        )

        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier.padding(start = 8.dp, end = 4.dp),
        ) {
            if (tc.showSizeInList) {
                Text(
                    text = if (item.isDirectory) {
                        stringResource(R.string.browser_items_count, item.childCount)
                    } else {
                        formatBytes(item.size)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            val dateStr = dateFormatter(item.lastModified)
            if (tc.showDateInList && dateStr.isNotEmpty()) {
                Text(
                    text = dateStr,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

// ===== ICON HELPERS (single source of truth via FileUtil sets) =====

private fun getFileIcon(item: FileItem): ImageVector {
    return if (item.isDirectory) {
        Icons.Outlined.Folder
    } else {
        val ext = item.name.substringAfterLast('.', "").lowercase()
        when {
            ext in com.yourfiles.manager.utils.IMAGE_EXTENSIONS -> Icons.Outlined.Image
            ext in com.yourfiles.manager.utils.VIDEO_EXTENSIONS -> Icons.Outlined.Movie
            ext in com.yourfiles.manager.utils.AUDIO_EXTENSIONS -> Icons.Outlined.MusicNote
            else -> Icons.AutoMirrored.Outlined.InsertDriveFile
        }
    }
}

private fun getFileIconColor(item: FileItem): Color {
    return if (item.isDirectory) {
        FolderColor
    } else {
        val ext = item.name.substringAfterLast('.', "")
        categoryColorForExtension(".$ext")
    }
}
