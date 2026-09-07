package com.yourfiles.manager.presentation.ui.components

import android.os.Environment
import android.os.StatFs
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.DrawerState
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Topic
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.PhotoSizeSelectLarge
import androidx.compose.material.icons.outlined.SdStorage
import androidx.compose.material.icons.outlined.ScreenRotationAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import com.yourfiles.manager.BuildConfig
import com.yourfiles.manager.R
import com.yourfiles.manager.app.Routes
import com.yourfiles.manager.app.LocalNavController
import com.yourfiles.manager.app.AppThemeManager
import com.yourfiles.manager.utils.formatBytes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class DrawerMenuItem(
    val label: String,
    val icon: ImageVector,
    val route: String? = null,
    val path: String? = null,
    val isDivider: Boolean = false,
    val sectionLabel: String? = null,
)

@Composable
fun ESDrawerContent(drawerState: DrawerState, currentRoute: String? = null) {
    val scope = rememberCoroutineScope()
    val navController = LocalNavController.current
    val context = LocalContext.current
    val primaryPath = Environment.getExternalStorageDirectory().absolutePath
    val themeColors = AppThemeManager.currentThemeColors.value
    val useColoredHeader = themeColors.coloredHeader

    // Resolve the actual explorer path when on an explorer route
    val currentExplorerPath = if (currentRoute?.startsWith(Routes.EXPLORER) == true) {
        navController.currentBackStackEntry?.arguments?.getString("path")
    } else {
        null
    }

    // Storage stats for the footer — off the main thread (FM-106)
    var storageUsed by remember { mutableStateOf(0L) }
    var storageTotal by remember { mutableStateOf(0L) }
    var storageFraction by remember { mutableStateOf(0f) }
    LaunchedEffect(Unit) {
        val (used, total, fraction) = withContext(Dispatchers.IO) {
            try {
                val stat = StatFs(primaryPath)
                val totalB = stat.totalBytes
                val freeB = stat.availableBytes
                val usedB = totalB - freeB
                Triple(usedB, totalB, if (totalB > 0) usedB.toFloat() / totalB else 0f)
            } catch (_: Exception) {
                Triple(0L, 0L, 0f)
            }
        }
        storageUsed = used
        storageTotal = total
        storageFraction = fraction
    }

    fun navigate(routeOrPath: String, isRoute: Boolean) {
        scope.launch { drawerState.close() }
        navController.navigate(
            if (isRoute) routeOrPath
            else "${Routes.EXPLORER}?path=${android.net.Uri.encode(routeOrPath)}"
        ) {
            popUpTo(Routes.HOME) { inclusive = false }
            launchSingleTop = true
        }
    }

    val menuItems = listOf(
        // Browse
        DrawerMenuItem(stringResource(R.string.drawer_home), Icons.Outlined.Home, route = Routes.HOME, sectionLabel = stringResource(R.string.drawer_section_browse)),
        DrawerMenuItem(stringResource(R.string.drawer_search_files), Icons.Outlined.Search, route = "${Routes.EXPLORER}?path=&search=true&global=true"),
        DrawerMenuItem(stringResource(R.string.home_internal_storage), Icons.Outlined.SdStorage, path = primaryPath),
        DrawerMenuItem(stringResource(R.string.drawer_downloads), Icons.Outlined.Download, path = "$primaryPath/Download"),
        DrawerMenuItem(stringResource(R.string.category_images), Icons.Outlined.Image, route = "${Routes.MEDIA_STORE_CATEGORY}/images", sectionLabel = stringResource(R.string.drawer_section_categories_res)),
        DrawerMenuItem(stringResource(R.string.category_videos), Icons.Outlined.Movie, route = "${Routes.MEDIA_STORE_CATEGORY}/videos"),
        DrawerMenuItem(stringResource(R.string.category_documents), Icons.Outlined.Description, route = "${Routes.MEDIA_STORE_CATEGORY}/documents"),
        DrawerMenuItem(stringResource(R.string.category_audio), Icons.Outlined.MusicNote, route = "${Routes.MEDIA_STORE_CATEGORY}/audio"),
        DrawerMenuItem(stringResource(R.string.category_apks), Icons.Outlined.Memory, route = "${Routes.MEDIA_STORE_CATEGORY}/apk"),
        // Clean — action-oriented labels so each cleaner's job is obvious (FM-306)
        DrawerMenuItem(stringResource(R.string.cleaner_duplicates), Icons.Outlined.CleaningServices, route = Routes.FLAT_DUPLICATES_FILE_MANAGER, sectionLabel = stringResource(R.string.drawer_section_clean)),
        DrawerMenuItem(stringResource(R.string.cleaner_screenshots), Icons.Outlined.ScreenRotationAlt, route = Routes.FLAT_SCREENSHOTS_FILE_MANAGER),
        DrawerMenuItem(stringResource(R.string.cleaner_videos), Icons.Outlined.VideoFile, route = Routes.FLAT_VIDEOS_FILE_MANAGER),
        DrawerMenuItem(stringResource(R.string.cleaner_large_files), Icons.Outlined.FolderOpen, route = Routes.FLAT_LARGE_FILE_MANAGER),
        DrawerMenuItem(stringResource(R.string.cleaner_whatsapp), Icons.Outlined.ChatBubbleOutline, route = Routes.FLAT_WHATSAPP_FILE_MANAGER),
        // Tools — includes the recovered Folder Organizer (FM-302)
        DrawerMenuItem(stringResource(R.string.drawer_storage_analyzer), Icons.Outlined.Analytics, route = Routes.ANALYZER, sectionLabel = stringResource(R.string.drawer_section_tools_res)),
        DrawerMenuItem(stringResource(R.string.drawer_folder_organizer), Icons.Outlined.Topic, route = Routes.FOLDER_ORGANISER),
        DrawerMenuItem(stringResource(R.string.drawer_image_optimiser), Icons.Outlined.PhotoSizeSelectLarge, route = Routes.OPTIMISE_IMAGES),
        DrawerMenuItem(stringResource(R.string.home_tool_recycle_bin), Icons.Outlined.DeleteOutline, route = Routes.TRASH),
        // General
        DrawerMenuItem(stringResource(R.string.drawer_settings), Icons.Outlined.Settings, route = Routes.SETTINGS, sectionLabel = stringResource(R.string.drawer_section_general)),
    )

    ModalDrawerSheet {
        // ── Header with brand ───────────────────────────────────────────
        Surface(
            color = if (useColoredHeader)
                MaterialTheme.colorScheme.primary
            else
                MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 24.dp),
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (useColoredHeader) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.drawer_version_subtitle, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (useColoredHeader)
                        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.75f)
                    else
                        MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // ── Scrollable menu items ──────────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .weight(1f),
        ) {
            var lastSection: String? = null
            menuItems.forEach { item ->
                if (item.isDivider) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp, horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    lastSection = null
                } else {
                    if (item.sectionLabel != null && item.sectionLabel != lastSection) {
                        Text(
                            text = item.sectionLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (item.sectionLabel == stringResource(R.string.drawer_section_browse))
                                MaterialTheme.colorScheme.primary
                            else
                                MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 28.dp, top = 16.dp, bottom = 6.dp),
                        )
                        lastSection = item.sectionLabel
                    }

                    val selected = when {
                        item.route != null -> {
                            if (item.route.startsWith("${Routes.MEDIA_STORE_CATEGORY}/")) {
                                currentRoute?.startsWith("${Routes.MEDIA_STORE_CATEGORY}/") == true &&
                                    currentRoute == item.route
                            } else {
                                currentRoute == item.route
                            }
                        }
                        item.path != null -> {
                            currentRoute?.startsWith(Routes.EXPLORER) == true &&
                                currentExplorerPath == item.path
                        }
                        else -> false
                    }
                    NavigationDrawerItem(
                        icon = { Icon(item.icon, contentDescription = null, modifier = Modifier.size(22.dp)) },
                        label = {
                            Text(text = item.label, style = MaterialTheme.typography.bodyMedium)
                        },
                        selected = selected,
                        onClick = {
                            if (item.route != null) navigate(item.route, true)
                            else if (item.path != null) navigate(item.path, false)
                        },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 1.dp),
                        colors = NavigationDrawerItemDefaults.colors(
                            unselectedContainerColor = Color.Transparent,
                        ),
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        // ── Storage footer ─────────────────────────────────────────────
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.home_internal_storage),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "${formatBytes(storageUsed)} / ${formatBytes(storageTotal)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { storageFraction.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
                color = if (storageFraction > 0.85f)
                    MaterialTheme.colorScheme.error
                else
                    MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            )
        }
    }
}
