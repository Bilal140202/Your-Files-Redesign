package com.yourfiles.manager.presentation.ui.pages

import android.os.Environment
import android.text.format.Formatter
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.yourfiles.manager.R
import com.yourfiles.manager.app.uim3.theme.AppColors
import com.yourfiles.manager.app.uim3.theme.getCategoryColorForFileCategory
import com.yourfiles.manager.presentation.ui.components.common.EmptyStateView
import com.yourfiles.manager.presentation.ui.components.common.ErrorStateView
import com.yourfiles.manager.presentation.ui.components.common.LoadingStateView
import com.yourfiles.manager.presentation.ui.components.common.ScreenScaffold
import com.yourfiles.manager.presentation.vm.FileCategory
import com.yourfiles.manager.presentation.vm.FolderOrganiserState
import com.yourfiles.manager.presentation.vm.FolderOrganiserViewModel
import com.yourfiles.manager.presentation.vm.GroupHeader
import com.yourfiles.manager.presentation.vm.OrganiseCategory
import com.yourfiles.manager.presentation.vm.OrganiserFileItem
import com.yourfiles.manager.presentation.vm.SortOption
import java.io.File

/**
 * Folder Organizer (FM-301): the real workflow —
 *   choose folder → pick categories → see exactly what will move where
 *   → organize with progress → result report.
 */
@Composable
fun FolderOrganiserScreen(
    viewModel: FolderOrganiserViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    var showSortMenu by remember { mutableStateOf(false) }
    var showFolderPicker by remember { mutableStateOf(false) }
    val navController = com.yourfiles.manager.app.LocalNavController.current

    ScreenScaffold(
        title = stringResource(R.string.organise_title),
        onBack = { navController.popBackStack() },
        actions = {
            Box {
                IconButton(onClick = { showSortMenu = true }) {
                    Icon(
                        Icons.AutoMirrored.Outlined.Sort,
                        contentDescription = stringResource(R.string.cd_sort),
                    )
                }
                DropdownMenu(
                    expanded = showSortMenu,
                    onDismissRequest = { showSortMenu = false },
                ) {
                    SortOption.entries.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(stringResource(option.keyRes)) },
                            onClick = {
                                viewModel.setSortOption(option)
                                showSortMenu = false
                            },
                        )
                    }
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            if (state.folderPath.isBlank()) {
                // No folder chosen yet (entered from Tools/Settings) — prompt.
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        Icons.Outlined.CreateNewFolder,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp),
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.organise_pick_prompt_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.organise_pick_prompt_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                    Spacer(Modifier.height(20.dp))
                    Button(onClick = { showFolderPicker = true }) {
                        Text(stringResource(R.string.organise_choose_folder))
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                ) {
                    // ── Folder header ────────────────────────────────────
                    item {
                        FolderHeaderCard(
                            state = state,
                            onChangeFolder = { showFolderPicker = true },
                        )
                    }

                    // ── Workflow card ────────────────────────────────────
                    item {
                        OrganiseWorkflowCard(
                            state = state,
                            context = context,
                            onToggleCategory = viewModel::toggleCategory,
                            onSelectAll = viewModel::selectAllCategories,
                            onOrganise = viewModel::organise,
                            onCancel = viewModel::cancelOrganise,
                            onDismissResult = viewModel::dismissResult,
                        )
                    }

                    // ── Browse files (existing listing) ──────────────────
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.organise_group_by_type),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                            Switch(
                                checked = state.groupByType,
                                onCheckedChange = { viewModel.toggleGroupByType() },
                            )
                        }
                    }

                    when {
                        state.isLoading -> item { LoadingStateView() }
                        state.error != null -> item {
                            ErrorStateView(message = state.error ?: stringResource(R.string.organise_unknown_error))
                        }
                        else -> {
                            val displayItems = state.displayItems
                            if (displayItems.isEmpty()) {
                                item {
                                    EmptyStateView(
                                        icon = Icons.Outlined.FolderOpen,
                                        title = stringResource(R.string.organise_empty_folder),
                                        subtitle = stringResource(R.string.organise_no_files),
                                    )
                                }
                            } else {
                                items(
                                    items = displayItems,
                                    key = { item ->
                                        when (item) {
                                            is OrganiserFileItem -> item.path
                                            is GroupHeader -> "header_${item.labelRes}"
                                            else -> item.toString()
                                        }
                                    },
                                ) { item ->
                                    when (item) {
                                        is GroupHeader -> {
                                            GroupHeaderRow(header = item)
                                        }
                                        is OrganiserFileItem -> {
                                            FileRow(
                                                item = item,
                                                formattedDate = viewModel.formatDate(item.lastModified),
                                                formattedSize = if (item.isDirectory) "" else Formatter.formatFileSize(context, item.size),
                                                onClick = {
                                                    if (!item.isDirectory) {
                                                        navController.navigate(
                                                            com.yourfiles.manager.app.Routes.FILE_DETAIL_VIEWER +
                                                                "?url=${android.net.Uri.encode(item.path)}&category=file"
                                                        )
                                                    }
                                                },
                                            )
                                            HorizontalDivider(
                                                modifier = Modifier.padding(start = 56.dp),
                                                thickness = 0.5.dp,
                                                color = MaterialTheme.colorScheme.outlineVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item { Spacer(Modifier.height(24.dp)) }
                }
            }
        }
    }

    if (showFolderPicker) {
        FolderPickerDialog(
            initialPath = state.folderPath.ifBlank { Environment.getExternalStorageDirectory().absolutePath },
            onDismiss = { showFolderPicker = false },
            onChoose = { chosen ->
                showFolderPicker = false
                viewModel.loadFolder(chosen)
            },
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Folder header card
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun FolderHeaderCard(state: FolderOrganiserState, onChangeFolder: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.large,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Outlined.FolderOpen,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = state.folderName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = state.folderPath,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            TextButton(onClick = onChangeFolder, enabled = !state.isOrganizing) {
                Text(stringResource(R.string.organise_change_folder))
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// The organizing workflow card
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun OrganiseWorkflowCard(
    state: FolderOrganiserState,
    context: android.content.Context,
    onToggleCategory: (OrganiseCategory) -> Unit,
    onSelectAll: () -> Unit,
    onOrganise: () -> Unit,
    onCancel: () -> Unit,
    onDismissResult: () -> Unit,
) {
    val preview = remember(state.allFiles, state.selectedCategories, state.isLoading, state.isOrganizing) {
        state.preview
    }
    val collisions = preview.count { it.collides }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = MaterialTheme.shapes.large,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // What will be organized
            Text(
                text = stringResource(R.string.organise_pick_categories),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.organise_pick_categories_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))

            // Category chips with counts
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OrganiseCategory.entries.forEach { category ->
                    val count = state.perCategoryCounts[category] ?: 0
                    val selected = category in state.selectedCategories
                    FilterChip(
                        selected = selected,
                        onClick = { onToggleCategory(category) },
                        enabled = !state.isOrganizing,
                        label = { Text("$count") },
                        leadingIcon = {
                            Icon(
                                imageVector = organiserCategoryIcon(category),
                                contentDescription = stringResource(category.labelRes),
                                modifier = Modifier.size(18.dp),
                                tint = if (selected) MaterialTheme.colorScheme.primary
                                       else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                    )
                }
            }

            if (!state.isOrganizing && preview.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                // Honest preview: what moves, where it goes, what happens on conflicts
                val totalSize = preview.sumOf { it.size }
                Text(
                    text = stringResource(
                        R.string.organise_preview_summary,
                        preview.size,
                        Formatter.formatFileSize(context, totalSize),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = stringResource(R.string.organise_preview_destinations),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (collisions > 0) {
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.organise_preview_collisions, collisions),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            when {
                // ── Running ──
                state.isOrganizing -> {
                    val progress = state.organiseProgress
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = stringResource(
                                    R.string.organise_running,
                                    progress?.done ?: 0,
                                    progress?.total ?: 0,
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = {
                                val total = progress?.total ?: 0
                                if (total == 0) 0f else (progress!!.done.toFloat() / total)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(10.dp))
                        TextButton(onClick = onCancel) {
                            Text(stringResource(R.string.organise_cancel))
                        }
                    }
                }

                // ── Finished ──
                state.organiseResult != null -> {
                    val result = state.organiseResult!!
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.organise_result_done, result.moved),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                        if (result.failed > 0) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.organise_result_failed, result.failed),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        if (result.cancelled) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.organise_result_cancelled),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = onDismissResult) {
                            Text(stringResource(R.string.organise_result_ok))
                        }
                    }
                }

                // ── Idle ──
                else -> {
                    Button(
                        onClick = onOrganise,
                        enabled = state.hasWork,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            if (state.hasWork)
                                stringResource(R.string.organise_do_organize, preview.size)
                            else
                                stringResource(R.string.organise_nothing_to_move),
                        )
                    }
                }
            }
        }
    }
}

private fun organiserCategoryIcon(category: OrganiseCategory): ImageVector = when (category) {
    OrganiseCategory.IMAGES -> Icons.Outlined.Image
    OrganiseCategory.VIDEOS -> Icons.Outlined.Movie
    OrganiseCategory.AUDIO -> Icons.Outlined.MusicNote
    OrganiseCategory.DOCUMENTS -> Icons.Outlined.Description
    OrganiseCategory.APKS -> Icons.Outlined.Android
    OrganiseCategory.ARCHIVES -> Icons.Outlined.Archive
}

// ─────────────────────────────────────────────────────────────────────────────
// Folder picker (choose which folder to organize)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun FolderPickerDialog(
    initialPath: String,
    onDismiss: () -> Unit,
    onChoose: (String) -> Unit,
) {
    var pickerPath by remember { mutableStateOf(initialPath) }

    // List subdirectories of the picker path (directory-only listing of one
    // level is cheap enough to compute synchronously for a dialog).
    val dirs = remember(pickerPath) {
        val dir = File(pickerPath)
        dir.listFiles()?.filter { it.isDirectory && !it.name.startsWith(".") }
            ?.sortedBy { it.name.lowercase() } ?: emptyList()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.FolderOpen, contentDescription = null) },
        title = { Text(stringResource(R.string.organise_choose_folder)) },
        text = {
            Column {
                Text(
                    text = pickerPath,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(8.dp))
                // Up navigation
                val parent = File(pickerPath).parentFile
                if (parent != null && parent.absolutePath != "/") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { pickerPath = parent.absolutePath }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(stringResource(R.string.organise_up_one_level), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                LazyColumn(modifier = Modifier.height(280.dp)) {
                    items(dirs, key = { it.absolutePath }) { dir ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { pickerPath = dir.absolutePath }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Outlined.Folder,
                                contentDescription = null,
                                tint = AppColors.FolderColor,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = dir.name,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (dirs.isEmpty()) {
                        item {
                            Text(
                                text = stringResource(R.string.organise_no_subfolders),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 12.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onChoose(pickerPath) }) {
                Text(stringResource(R.string.organise_organize_here))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// Existing listing rows (browse section)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun GroupHeaderRow(header: GroupHeader) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(header.labelRes),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.organise_group_header_count, header.count),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun FileRow(
    item: OrganiserFileItem,
    formattedDate: String,
    formattedSize: String,
    onClick: () -> Unit = {},
) {
    val icon = getFileIconFor(item)
    val iconColor = getFileIconColorFor(item)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(32.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (formattedSize.isNotEmpty()) {
                    Text(
                        text = formattedSize,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (formattedDate.isNotEmpty()) {
                    Text(
                        text = formattedDate,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

// ===== ICON HELPERS (consistent with FileBrowserScreen) =====

private fun getFileIconFor(item: OrganiserFileItem): ImageVector {
    return if (item.isDirectory) {
        Icons.Outlined.Folder
    } else {
        when (item.category) {
            FileCategory.IMAGES -> Icons.Outlined.Image
            FileCategory.VIDEOS -> Icons.Outlined.Movie
            FileCategory.AUDIO -> Icons.Outlined.MusicNote
            FileCategory.DOCUMENTS -> Icons.Outlined.Description
            FileCategory.APK -> Icons.Outlined.Android
            FileCategory.ARCHIVES -> Icons.Outlined.Archive
            FileCategory.OTHER -> Icons.AutoMirrored.Outlined.InsertDriveFile
        }
    }
}

private fun getFileIconColorFor(item: OrganiserFileItem): Color {
    return if (item.isDirectory) {
        AppColors.FolderColor
    } else {
        getCategoryColorForFileCategory(item.category)
    }
}
