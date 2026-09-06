package com.yourfiles.manager.presentation.ui.components.common.flatFileManager

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yourfiles.manager.R
import com.yourfiles.manager.presentation.ui.components.common.ConfirmDialog
import com.yourfiles.manager.presentation.ui.components.common.PopupCompose
import com.yourfiles.manager.presentation.vm.SelectableDeletableVM
import com.yourfiles.manager.utils.formatBytes

/**
 * Shared delete button + confirm + progress flow for the flat managers.
 * Copy describes the Trash accurately (restorable) and sizes are real bytes.
 */
@Composable
fun FlatFileManagerDeleteComposable(vm: SelectableDeletableVM, selectedSize: Long = 0L) {
    val selectedFiles by vm.selectedFiles
    val showDeleteDialog by vm.showDeleteDialog
    val isDeleting by vm.isDeleting
    val count = selectedFiles.size

    Box(modifier = Modifier.fillMaxWidth()) {
        Button(
            onClick = { vm.deleteFiles(selectedFiles) },
            enabled = count > 0 && !isDeleting,
            modifier = Modifier.align(Alignment.Center),
        ) {
            if (count == 0) {
                Text(stringResource(R.string.flat_delete_button))
            } else {
                Text(stringResource(R.string.flat_delete_files_with_size, count, formatBytes(selectedSize)))
            }
        }
    }

    if (showDeleteDialog && !isDeleting) {
        PopupCompose(show = true, onPopupDismissed = { vm.cancelDelete() }) {
            ConfirmDialog(
                title = stringResource(R.string.delete_files_title),
                message = stringResource(R.string.delete_files_confirmation_trash, count, formatBytes(selectedSize)),
                confirmText = stringResource(R.string.browser_move_to_trash),
                dismissText = stringResource(R.string.action_cancel),
                onConfirm = { vm.confirmDeleteFiles() },
                onDismiss = { vm.cancelDelete() },
            )
        }
    }

    if (isDeleting) {
        PopupCompose(show = true, onPopupDismissed = { }) {
            AlertDialog(
                onDismissRequest = { },
                title = { Text(stringResource(R.string.deleting_files_title)) },
                text = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(R.string.deleting_files_progress, count))
                        Spacer(modifier = Modifier.height(16.dp))
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                },
                confirmButton = { },
            )
        }
    }
}
