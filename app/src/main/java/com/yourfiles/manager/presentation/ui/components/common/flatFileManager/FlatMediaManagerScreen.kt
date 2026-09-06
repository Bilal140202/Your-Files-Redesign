package com.yourfiles.manager.presentation.ui.components.common.flatFileManager

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yourfiles.manager.R
import com.yourfiles.manager.app.itemSpacing
import com.yourfiles.manager.data.model.LocalFile
import com.yourfiles.manager.presentation.ui.components.SelectableFileItem
import com.yourfiles.manager.presentation.ui.components.common.EmptyStateView
import com.yourfiles.manager.presentation.ui.components.common.ScreenScaffold
import com.yourfiles.manager.presentation.vm.SelectableDeletableVM

/**
 * Shared select-and-delete grid screen used by every flat media manager
 * (images / videos / screenshots / large files / WhatsApp). One implementation
 * replaces five near-identical page copies.
 *
 * Undo is rendered here for every host screen (FM-109); delete failures are
 * surfaced as a snackbar instead of being swallowed.
 */
@Composable
fun FlatMediaManagerScreen(
    title: String,
    icon: ImageVector,
    emptyTitle: String,
    emptySubtitle: String?,
    files: List<LocalFile>?,
    columns: Int,
    thumbnailSize: Dp,
    vm: SelectableDeletableVM,
    category: String = "",
    onOpenDrawer: () -> Unit = {},
) {
    val context = LocalContext.current
    val selectedModeOn by vm.selectedModeOn
    val selectedFiles by vm.selectedFiles
    val snackbarHostState = remember { SnackbarHostState() }

    val showUndo by vm.showUndoSnackbar
    val lastTrashed by vm.lastTrashedEntries
    val deleteResult by vm.lastDeleteResult

    LaunchedEffect(deleteResult) {
        val result = deleteResult ?: return@LaunchedEffect
        if (result.failed.isNotEmpty()) {
            val message = when {
                result.moved.isEmpty() ->
                    result.failed.values.firstOrNull()
                        ?: context.getString(R.string.browser_delete_failed)
                else -> context.getString(
                    R.string.browser_op_partial_failure, result.moved.size, result.failed.size
                )
            }
            snackbarHostState.showSnackbar(message)
        }
        vm.lastDeleteResult.value = null
    }
    LaunchedEffect(showUndo) {
        if (showUndo && lastTrashed.isNotEmpty()) {
            val result = snackbarHostState.showSnackbar(
                message = context.getString(R.string.trash_deleted_moved_count, lastTrashed.size),
                actionLabel = context.getString(R.string.trash_undo),
                duration = SnackbarDuration.Long,
            )
            if (result == SnackbarResult.ActionPerformed) vm.undoDelete() else vm.dismissUndo()
        }
    }

    val allIds = files?.map { it.id }?.toSet() ?: emptySet()
    // Keep select-all + selection in sync with the live data set
    LaunchedEffect(allIds) {
        if (allIds.isNotEmpty()) vm.updateAvailableIds(allIds)
    }
    // Bytes come from the live file — the DB value is only a fallback (FM-007).
    val selectedSize = files
        ?.filter { it.id in selectedFiles }
        ?.sumOf { runCatching { java.io.File(it.id).length() }.getOrDefault(it.size) }
        ?: 0L

    ScreenScaffold(
        title = title,
        onOpenDrawer = onOpenDrawer,
        snackbarHostState = snackbarHostState,
        actions = {
            if (!selectedModeOn) {
                TextButton(onClick = { vm.selectedModeOn.value = true }) {
                    Text(stringResource(R.string.action_select))
                }
            } else {
                TextButton(onClick = { vm.toggleSelectAll() }) {
                    Text(
                        if (allIds.isNotEmpty() && selectedFiles.containsAll(allIds))
                            stringResource(R.string.action_deselect_all)
                        else
                            stringResource(R.string.action_select_all)
                    )
                }
                IconButton(
                    onClick = {
                        vm.selectedModeOn.value = false
                        vm.selectedFiles.value = emptySet()
                    },
                ) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.action_cancel))
                }
            }
        },
        floatingActionButton = {
            if (selectedModeOn) {
                FlatFileManagerDeleteComposable(vm, selectedSize)
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when {
                files == null -> FlatFileManagerShimmer(columns, thumbnailSize)
                files.isEmpty() -> EmptyStateView(
                    icon = icon,
                    title = emptyTitle,
                    subtitle = emptySubtitle,
                )
                else -> FlatFileManagerContent(
                    files = files,
                    columns = columns,
                    thumbnailSize = thumbnailSize,
                    vm = vm,
                    category = category,
                )
            }
        }
    }
}

/** Selectable grid shared by all flat managers. */
@Composable
fun FlatFileManagerContent(
    files: List<LocalFile>,
    columns: Int,
    thumbnailSize: Dp,
    vm: SelectableDeletableVM,
    category: String = "",
) {
    val selectedModeOn by vm.selectedModeOn
    val selectedFiles by vm.selectedFiles

    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(itemSpacing),
    ) {
        items(files.size, key = { files[it].id }) { index ->
            val file = files[index]
            SelectableFileItem(
                file = file,
                thumbnailSize = thumbnailSize,
                isSelected = selectedFiles.contains(file.id),
                selectionModeOn = selectedModeOn,
                onCheckedChangeListener = { checked ->
                    if (checked) vm.selectedFiles.value += file.id
                    else vm.selectedFiles.value -= file.id
                },
                onLongClickOnItem = {
                    if (!selectedModeOn) {
                        vm.selectedModeOn.value = true
                    }
                },
                category = category,
            )
        }
    }
}

/** Shimmer placeholder while the index loads. Respects reduced motion. */
@Composable
fun FlatFileManagerShimmer(columns: Int, thumbnailSize: Dp) {
    val context = LocalContext.current
    val reduceMotion = remember {
        android.provider.Settings.Global.getFloat(
            context.contentResolver,
            android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f,
        ) == 0f
    }
    val alpha: Float = if (reduceMotion) {
        0.3f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "shimmer")
        val animated by infiniteTransition.animateFloat(
            initialValue = 0.15f,
            targetValue = 0.4f,
            animationSpec = infiniteRepeatable(
                animation = tween(700, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "shimmerAlpha",
        )
        animated
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(itemSpacing),
    ) {
        items(30) {
            Box(
                modifier = Modifier
                    .padding(2.dp)
                    .size(thumbnailSize)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = alpha)),
            )
        }
    }
}
