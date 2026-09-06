package com.yourfiles.manager.presentation.ui.components

import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yourfiles.manager.R
import com.yourfiles.manager.app.LocalNavController
import com.yourfiles.manager.app.Routes
import com.yourfiles.manager.app.ui.iconModifier
import com.yourfiles.manager.data.model.LocalFile
import com.yourfiles.manager.presentation.ui.components.common.FileItemCompose

/**
 * A file tile with an optional selection checkbox.
 *
 * Interaction model (consistent with the browser): while a selection session
 * is active, tapping the tile toggles selection; otherwise it opens the file.
 */
@Composable
fun SelectableFileItem(
    file: LocalFile,
    thumbnailSize: Dp,
    isSelected: Boolean = false,
    selectionModeOn: Boolean = false,
    enabled: Boolean = true,
    showInfo: (() -> Unit)? = null,
    onCheckedChangeListener: ((Boolean) -> Unit)? = null,
    onLongClickOnItem: (() -> Unit)? = null,
    category: String = "",
) {
    val navController = LocalNavController.current
    val selectedLabel = stringResource(R.string.cd_selected)
    val notSelectedLabel = stringResource(R.string.cd_not_selected)

    Box(contentAlignment = Alignment.Center) {
        FileItemCompose(
            file = file,
            thumbnailSize = thumbnailSize,
            onClick = {
                if (selectionModeOn) {
                    onCheckedChangeListener?.invoke(!isSelected)
                } else {
                    val fileUrl = Uri.encode(file.id)
                    val encodedCategory = Uri.encode(category)
                    // For duplicate files, pass the MD5 to show the whole group
                    val duplicateParam = if (category == CATEGORY_DUPLICATES && file.md5CheckSum != null) {
                        "&md5=${Uri.encode(file.md5CheckSum)}"
                    } else ""
                    navController.navigate(Routes.FILE_DETAIL_VIEWER + "?url=$fileUrl&category=$encodedCategory$duplicateParam")
                }
            },
            onLongClick = onLongClickOnItem,
        )
        if (enabled) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .align(Alignment.TopEnd),
                contentAlignment = Alignment.Center,
            ) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { onCheckedChangeListener?.invoke(!isSelected) },
                    modifier = Modifier.size(40.dp),
                )
            }
            // Selection state announced to screen readers over the whole tile
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .semantics { stateDescription = if (isSelected) selectedLabel else notSelectedLabel },
            )
        }
        if (showInfo != null) {
            Icon(
                Icons.Filled.Info,
                contentDescription = stringResource(R.string.cd_info),
                modifier = iconModifier()
                    .clickable(onClick = showInfo)
                    .align(Alignment.BottomEnd),
            )
        }
    }
}
