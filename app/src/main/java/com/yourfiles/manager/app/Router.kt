package com.yourfiles.manager.app

import android.net.Uri
import androidx.compose.material3.DrawerState
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.yourfiles.manager.app.Routes.EXPLORER
import com.yourfiles.manager.app.Routes.FILE_DETAIL_VIEWER
import com.yourfiles.manager.app.Routes.FOLDER_ORGANISER
import com.yourfiles.manager.app.Routes.FLAT_DUPLICATES_FILE_MANAGER
import com.yourfiles.manager.app.Routes.FLAT_IMAGES_FILE_MANAGER
import com.yourfiles.manager.app.Routes.FLAT_LARGE_FILE_MANAGER
import com.yourfiles.manager.app.Routes.FLAT_SCREENSHOTS_FILE_MANAGER
import com.yourfiles.manager.app.Routes.FLAT_VIDEOS_FILE_MANAGER
import com.yourfiles.manager.app.Routes.FLAT_WHATSAPP_FILE_MANAGER
import com.yourfiles.manager.app.Routes.HOME
import com.yourfiles.manager.app.Routes.MEDIA_STORE_CATEGORY
import com.yourfiles.manager.app.Routes.OPTIMISE_IMAGES
import com.yourfiles.manager.app.Routes.SETTINGS
import com.yourfiles.manager.app.Routes.TRASH
import com.yourfiles.manager.presentation.ui.components.ESDrawerContent
import com.yourfiles.manager.presentation.ui.pages.ESHomeScreen
import com.yourfiles.manager.presentation.ui.pages.FileBrowserScreen
import com.yourfiles.manager.presentation.ui.pages.FlatFileManager
import com.yourfiles.manager.presentation.ui.pages.FlatImagesFileManager
import com.yourfiles.manager.presentation.ui.pages.FlatLargeFilesManager
import com.yourfiles.manager.presentation.ui.pages.FlatScreenshotsFileManager
import com.yourfiles.manager.presentation.ui.pages.FlatVideosFileManager
import com.yourfiles.manager.presentation.ui.pages.ImageOptimiserPage
import com.yourfiles.manager.presentation.ui.pages.SettingsPage
import com.yourfiles.manager.presentation.ui.pages.StorageAnalyzerScreen
import com.yourfiles.manager.presentation.ui.pages.TrashPage
import com.yourfiles.manager.presentation.ui.pages.WhatsAppCleanerPage
import com.yourfiles.manager.presentation.ui.pages.FileDetailViewerCompose
import com.yourfiles.manager.presentation.ui.pages.FolderOrganiserScreen
import com.yourfiles.manager.presentation.ui.pages.MediaStoreCategoryScreen
import com.yourfiles.manager.presentation.vm.CategoryType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

fun buildAppGraph(
    drawerState: DrawerState,
    scope: CoroutineScope,
    navController: NavHostController,
): NavGraphBuilder.() -> Unit = {
    // Shared lambda — every sidebar-accessible screen gets the hamburger menu
    val openDrawer: () -> Unit = { scope.launch { drawerState.open() } }
    composable(HOME) {
        ESHomeScreen(
            onNavigateToExplorer = { path ->
                navController.navigate("${EXPLORER}?path=${Uri.encode(path)}") {
                    popUpTo(HOME) { inclusive = false }
                    launchSingleTop = true
                }
            },
            onSearchFiles = {
                // Global search entry (FM-304/305): opens the browser at the
                // storage root with search active in EVERYWHERE scope.
                navController.navigate("$EXPLORER?path=&search=true&global=true") {
                    popUpTo(HOME) { inclusive = false }
                    launchSingleTop = true
                }
            },
            onNavigateToRoute = { route ->
                navController.navigate(route)
            },
            onOpenDrawer = {
                scope.launch { drawerState.open() }
            },
        )
    }
    composable(
        route = "$EXPLORER?path={path}&search={search}&global={global}",
        arguments = listOf(
            navArgument("path") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            },
            navArgument("search") {
                type = NavType.BoolType
                defaultValue = false
            },
            navArgument("global") {
                type = NavType.BoolType
                defaultValue = false
            },
        )
    ) { backStackEntry ->
        val path = backStackEntry.arguments?.getString("path")
        val startInSearch = backStackEntry.arguments?.getBoolean("search") ?: false
        val searchGlobal = backStackEntry.arguments?.getBoolean("global") ?: false
        FileBrowserScreen(
            initialPath = path,
            startInSearch = startInSearch,
            startInGlobalSearch = searchGlobal,
            onOpenDrawer = {
                scope.launch { drawerState.open() }
            },
        )
    }
    composable(OPTIMISE_IMAGES) {
        ImageOptimiserPage()
    }
    composable(FLAT_DUPLICATES_FILE_MANAGER) {
        FlatFileManager(onOpenDrawer = openDrawer)
    }
    composable(FLAT_VIDEOS_FILE_MANAGER) {
        FlatVideosFileManager(onOpenDrawer = openDrawer)
    }
    composable(FLAT_IMAGES_FILE_MANAGER) {
        FlatImagesFileManager(onOpenDrawer = openDrawer)
    }
    composable(route = FLAT_LARGE_FILE_MANAGER) {
        FlatLargeFilesManager(onOpenDrawer = openDrawer)
    }
    composable(FLAT_SCREENSHOTS_FILE_MANAGER) {
        FlatScreenshotsFileManager(onOpenDrawer = openDrawer)
    }
    composable(FLAT_WHATSAPP_FILE_MANAGER) {
        WhatsAppCleanerPage(onOpenDrawer = openDrawer)
    }
    composable(TRASH) {
        TrashPage()
    }
    composable(Routes.ANALYZER) {
        StorageAnalyzerScreen(
            onNavigateToExplorer = { path ->
                navController.navigate("${EXPLORER}?path=${Uri.encode(path)}") {
                    popUpTo(HOME) { inclusive = false }
                    launchSingleTop = true
                }
            }
        )
    }
    composable(
        route = "$MEDIA_STORE_CATEGORY/{categoryType}",
        arguments = listOf(
            navArgument("categoryType") {
                type = NavType.StringType
            }
        )
    ) { backStackEntry ->
        val typeStr = backStackEntry.arguments?.getString("categoryType") ?: "images"
        val categoryType = CategoryType.fromKey(typeStr)
        MediaStoreCategoryScreen(
            categoryType = categoryType,
            onOpenDrawer = openDrawer,
        )
    }
    composable(SETTINGS) {
        SettingsPage()
    }
    composable(
        route = "$FOLDER_ORGANISER?path={path}",
        arguments = listOf(
            navArgument("path") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        )
    ) {
        FolderOrganiserScreen()
    }
    composable(
        "$FILE_DETAIL_VIEWER?url={url}&category={category}&md5={md5}",
        arguments = listOf(
            navArgument("url") { type = NavType.StringType },
            navArgument("category") { type = NavType.StringType },
            navArgument("md5") { type = NavType.StringType; nullable = true; defaultValue = null },
        )
    ) { backStackEntry ->
        val url = backStackEntry.arguments?.getString("url") ?: return@composable
        val category = backStackEntry.arguments?.getString("category") ?: ""
        val md5 = backStackEntry.arguments?.getString("md5")
        val resolvedUrl = Uri.decode(url)
        FileDetailViewerCompose(resolvedUrl, category = category, md5 = md5)
    }
}


/** Route constants. */
object Routes {
    const val HOME = "/home"
    const val EXPLORER = "/explorer"
    const val FLAT_DUPLICATES_FILE_MANAGER = "/flat-duplicates-file-manager"
    const val FLAT_IMAGES_FILE_MANAGER = "/flat-images-file-manager"
    const val FLAT_VIDEOS_FILE_MANAGER = "/flat-videos-file-manager"
    const val FLAT_LARGE_FILE_MANAGER = "/flat-large-file-manager"
    const val FLAT_SCREENSHOTS_FILE_MANAGER = "/flat-screenshots-file-manager"
    const val FLAT_WHATSAPP_FILE_MANAGER = "/flat-whatsapp-file-manager"
    const val OPTIMISE_IMAGES = "/optimise-images"
    const val FILE_DETAIL_VIEWER = "/file-detail-viewer"
    const val TRASH = "/trash"
    const val SETTINGS = "/settings"
    const val ANALYZER = "/analyzer"
    const val MEDIA_STORE_CATEGORY = "/media-category"
    const val FOLDER_ORGANISER = "/folder-organiser"
}
