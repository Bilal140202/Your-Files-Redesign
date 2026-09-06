package com.yourfiles.manager.presentation.ui.pages

import android.content.res.Configuration
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.yourfiles.manager.R
import com.yourfiles.manager.presentation.ui.components.CATEGORY_LARGE_FILES
import com.yourfiles.manager.presentation.ui.components.common.flatFileManager.FlatMediaManagerScreen
import com.yourfiles.manager.presentation.vm.FlatLargeFileManagerVM

/** Large files cleaner: files above 10 MB, largest first. */
@Composable
fun FlatLargeFilesManager(
    onOpenDrawer: () -> Unit = {},
    vm: FlatLargeFileManagerVM = viewModel(),
) {
    val filesState by remember { vm.getLargeFiles() }.collectAsState(initial = null)
    val configuration = LocalConfiguration.current
    val columns = if (configuration.orientation == Configuration.ORIENTATION_PORTRAIT) 3 else 6
    val thumbnailSize = configuration.screenWidthDp.dp / columns

    FlatMediaManagerScreen(
        title = stringResource(R.string.category_large_files),
        icon = Icons.Outlined.FolderOpen,
        emptyTitle = stringResource(R.string.category_large_files),
        emptySubtitle = stringResource(R.string.media_empty_large),
        files = filesState,
        columns = columns,
        thumbnailSize = thumbnailSize,
        vm = vm,
        category = CATEGORY_LARGE_FILES,
        onOpenDrawer = onOpenDrawer,
    )
}
