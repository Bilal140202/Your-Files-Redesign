package com.yourfiles.manager.presentation.ui.pages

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yourfiles.manager.R
import com.yourfiles.manager.presentation.ui.components.BackNavigationIconCompose
import com.yourfiles.manager.presentation.ui.components.common.EmptyStateView
import com.yourfiles.manager.utils.TrashManager
import com.yourfiles.manager.utils.formatBytes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import androidx.compose.material3.TextButton

/**
 * Trash: items deleted with a 30-day safety net.
 *
 * All filesystem work happens on IO; restore/empty results are reported
 * honestly instead of being swallowed (FM-215). Per-item permanent delete is
 * intentionally not offered — restoring then deleting is the clearer path.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrashPage() {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var trashFiles by remember { mutableStateOf(emptyList<File>()) }
    var totalSize by remember { mutableStateOf(0L) }
    var isLoading by remember { mutableStateOf(true) }
    var isEmptyingTrash by remember { mutableStateOf(false) }
    var showEmptyTrashDialog by remember { mutableStateOf(false) }
    var showRestoreDialog by remember { mutableStateOf<File?>(null) }
    var isRestoring by remember { mutableStateOf(false) }
    var busyFile by remember { mutableStateOf<File?>(null) }

    suspend fun reloadTrash() {
        val (files, size) = withContext(Dispatchers.IO) {
            val f = TrashManager.getTrashFiles(context)
            f to f.sumOf { TrashManager.sizeOf(it) }
        }
        trashFiles = files
        totalSize = size
        isLoading = false
    }

    LaunchedEffect(Unit) { reloadTrash() }

    // Empty trash
    LaunchedEffect(isEmptyingTrash) {
        if (isEmptyingTrash) {
            val deleted = withContext(Dispatchers.IO) {
                TrashManager.emptyTrash(context)
            }
            isEmptyingTrash = false
            reloadTrash()
            snackbarHostState.showSnackbar(
                context.getString(R.string.trash_emptied_done_count, deleted)
            )
        }
    }

    // Restore
    LaunchedEffect(isRestoring) {
        val file = busyFile ?: return@LaunchedEffect
        if (!isRestoring) return@LaunchedEffect
        val ok = withContext(Dispatchers.IO) {
            TrashManager.restoreFile(file)
        }
        isRestoring = false
        busyFile = null
        reloadTrash()
        snackbarHostState.showSnackbar(
            if (ok) context.getString(R.string.trash_restored_done)
            else context.getString(R.string.trash_restore_failed)
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.trash_title)) },
                navigationIcon = { BackNavigationIconCompose() },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            when {
                isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                trashFiles.isEmpty() -> {
                    EmptyStateView(
                        icon = Icons.Outlined.DeleteOutline,
                        title = stringResource(R.string.trash_empty),
                        subtitle = stringResource(R.string.trash_empty_description),
                    )
                }
                else -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Summary row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.trash_items_summary,
                                    trashFiles.size, formatBytes(totalSize),
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            FilledTonalButton(
                                onClick = { showEmptyTrashDialog = true },
                                enabled = !isEmptyingTrash && !isRestoring,
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                ),
                            ) {
                                Text(stringResource(R.string.trash_empty_trash))
                            }
                        }

                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            items(trashFiles, key = { it.absolutePath }) { file ->
                                TrashFileItem(
                                    file = file,
                                    isBusy = busyFile == file && (isRestoring || isEmptyingTrash),
                                    onRestore = { showRestoreDialog = file },
                                )
                            }
                            item { Spacer(modifier = Modifier.height(24.dp)) }
                        }
                    }
                }
            }

            // Restore confirmation
            showRestoreDialog?.let { file ->
                AlertDialog(
                    onDismissRequest = { showRestoreDialog = null },
                    title = { Text(stringResource(R.string.trash_restore_file)) },
                    text = { Text(stringResource(R.string.trash_restore_confirmation)) },
                    confirmButton = {
                        TextButton(onClick = {
                            busyFile = file
                            showRestoreDialog = null
                            isRestoring = true
                        }) { Text(stringResource(R.string.trash_restore)) }
                    },
                    dismissButton = {
                        TextButton(onClick = { showRestoreDialog = null }) {
                            Text(stringResource(R.string.action_cancel))
                        }
                    },
                )
            }

            // Empty-trash confirmation (now with size context)
            if (showEmptyTrashDialog) {
                AlertDialog(
                    onDismissRequest = { showEmptyTrashDialog = false },
                    icon = {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                        )
                    },
                    title = { Text(stringResource(R.string.trash_empty_trash)) },
                    text = {
                        Text(
                            stringResource(
                                R.string.trash_empty_trash_confirmation,
                                trashFiles.size,
                            )
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                showEmptyTrashDialog = false
                                isEmptyingTrash = true
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                            ),
                        ) { Text(stringResource(R.string.trash_empty_button)) }
                    },
                    dismissButton = {
                        OutlinedButton(onClick = { showEmptyTrashDialog = false }) {
                            Text(stringResource(R.string.action_cancel))
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun TrashFileItem(
    file: File,
    isBusy: Boolean,
    onRestore: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        shape = MaterialTheme.shapes.medium,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.DeleteOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    // Trash names are "<timestamp>_<original>"; show the original
                    text = file.name.substringAfter('_', file.name),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = formatBytes(TrashManager.sizeOf(file)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (isBusy) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
            } else {
                OutlinedButton(onClick = onRestore) {
                    Icon(
                        Icons.Outlined.Restore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.trash_restore))
                }
            }
        }
    }
}
