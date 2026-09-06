package com.yourfiles.manager.presentation.ui.pages

import android.content.res.Configuration
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.yourfiles.manager.R
import com.yourfiles.manager.presentation.ui.components.CATEGORY_IMAGES
import com.yourfiles.manager.presentation.ui.components.common.flatFileManager.FlatMediaManagerScreen
import com.yourfiles.manager.presentation.vm.FlatImagesFileManagerVM

/** Images cleaner: JPEGs above the meaningful size threshold (5 MB). */
@Composable
fun FlatImagesFileManager(
    onOpenDrawer: () -> Unit = {},
    vm: FlatImagesFileManagerVM = viewModel(),
) {
    val filesState by remember { vm.getImageFiles() }.collectAsState(initial = null)
    val configuration = LocalConfiguration.current
    val columns = if (configuration.orientation == Configuration.ORIENTATION_PORTRAIT) 3 else 6
    val thumbnailSize = configuration.screenWidthDp.dp / columns

    FlatMediaManagerScreen(
        title = stringResource(R.string.category_large_images),
        icon = Icons.Outlined.Image,
        emptyTitle = stringResource(R.string.optimise_no_images_found),
        emptySubtitle = stringResource(R.string.optimise_all_done_subtitle),
        files = filesState,
        columns = columns,
        thumbnailSize = thumbnailSize,
        vm = vm,
        category = CATEGORY_IMAGES,
        onOpenDrawer = onOpenDrawer,
    )
}
