package com.yourfiles.manager.presentation.ui.pages

import android.os.Environment
import android.os.StatFs
import android.os.storage.StorageManager
import android.util.Log
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Topic
import androidx.compose.material.icons.outlined.PhotoSizeSelectLarge
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.getSystemService
import com.yourfiles.manager.R
import com.yourfiles.manager.app.AppThemeManager
import com.yourfiles.manager.app.Routes
import com.yourfiles.manager.app.uim3.theme.CATEGORY_COLORS
import com.yourfiles.manager.app.uim3.theme.CATEGORY_ICONS
import com.yourfiles.manager.presentation.vm.CategoryType
import com.yourfiles.manager.presentation.vm.StorageCategory
import com.yourfiles.manager.utils.formatBytes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// ═══════════════════════════════════════════════════════════════════════════
// Data classes
// ═══════════════════════════════════════════════════════════════════════════

/** Storage volume info for home screen cards. */
data class VolumeInfo(
    val name: String,
    val path: String,
    val totalBytes: Long,
    val freeBytes: Long,
    val usedPercent: Int,
    val isRemovable: Boolean,
)

private data class CategoryItem(
    val label: String,
    val icon: ImageVector,
    val color: Color,
    val categoryType: CategoryType,
)

private data class ToolItem(
    val label: String,
    val icon: ImageVector,
    val route: String,
)

// ═══════════════════════════════════════════════════════════════════════════
// Storage detection (runs on IO — StatFs is disk I/O, FM-106)
// ═══════════════════════════════════════════════════════════════════════════

fun getVolumeInfos(context: android.content.Context): List<VolumeInfo> {
    val volumes = mutableListOf<VolumeInfo>()
    val storageManager = context.getSystemService<StorageManager>() ?: return volumes

    val storageVolumes = storageManager.storageVolumes
    for (volume in storageVolumes) {
        if (volume.state != Environment.MEDIA_MOUNTED &&
            volume.state != Environment.MEDIA_MOUNTED_READ_ONLY
        ) continue

        val dir = volume.directory
        if (dir == null) {
            Log.w("ESHome", "Volume '${volume.getDescription(context)}' has null directory, skipping")
            continue
        }

        val path = dir.absolutePath
        val stat = try { StatFs(path) } catch (e: Exception) { continue }
        val total = stat.totalBytes
        val free = stat.availableBytes
        val used = total - free
        val pct = if (total > 0) (used * 100 / total).toInt() else 0

        volumes.add(
            VolumeInfo(
                name = if (volume.isPrimary)
                    context.getString(R.string.home_internal_storage)
                else
                    context.getString(R.string.home_sd_card),
                path = path,
                totalBytes = total,
                freeBytes = free,
                usedPercent = pct,
                isRemovable = !volume.isPrimary,
            )
        )
    }
    return volumes
}

// ═══════════════════════════════════════════════════════════════════════════
// Home screen — the soft-premium identity moment
// ═══════════════════════════════════════════════════════════════════════════

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ESHomeScreen(
    onNavigateToExplorer: (path: String) -> Unit,
    onSearchFiles: () -> Unit,
    onNavigateToRoute: (route: String) -> Unit,
    onOpenDrawer: () -> Unit,
) {
    val context = LocalContext.current
    val primaryPath = Environment.getExternalStorageDirectory().absolutePath
    val themeColors = AppThemeManager.currentThemeColors.value
    val useColoredHeader = themeColors.coloredHeader

    val categories = listOf(
        CategoryItem(stringResource(R.string.category_images), CATEGORY_ICONS[StorageCategory.IMAGES]!!, CATEGORY_COLORS[StorageCategory.IMAGES]!!, CategoryType.IMAGES),
        CategoryItem(stringResource(R.string.category_videos), CATEGORY_ICONS[StorageCategory.VIDEOS]!!, CATEGORY_COLORS[StorageCategory.VIDEOS]!!, CategoryType.VIDEOS),
        CategoryItem(stringResource(R.string.category_documents), CATEGORY_ICONS[StorageCategory.DOCUMENTS]!!, CATEGORY_COLORS[StorageCategory.DOCUMENTS]!!, CategoryType.DOCUMENTS),
        CategoryItem(stringResource(R.string.category_audio), CATEGORY_ICONS[StorageCategory.AUDIO]!!, CATEGORY_COLORS[StorageCategory.AUDIO]!!, CategoryType.AUDIO),
        CategoryItem(stringResource(R.string.category_apks), CATEGORY_ICONS[StorageCategory.APK]!!, CATEGORY_COLORS[StorageCategory.APK]!!, CategoryType.APK),
    )

    val tools = listOf(
        ToolItem(stringResource(R.string.home_tool_duplicates), Icons.Outlined.CleaningServices, Routes.FLAT_DUPLICATES_FILE_MANAGER),
        ToolItem(stringResource(R.string.home_tool_analyzer), Icons.Outlined.Analytics, Routes.ANALYZER),
        ToolItem(stringResource(R.string.drawer_folder_organizer), Icons.Outlined.Topic, Routes.FOLDER_ORGANISER),
        ToolItem(stringResource(R.string.home_tool_optimise), Icons.Outlined.PhotoSizeSelectLarge, Routes.OPTIMISE_IMAGES),
        ToolItem(stringResource(R.string.home_tool_recycle_bin), Icons.Outlined.DeleteOutline, Routes.TRASH),
    )

    // Volumes load off the main thread; recomputed when the screen re-enters.
    var volumes by remember { mutableStateOf<List<VolumeInfo>>(emptyList()) }
    LaunchedEffect(Unit) {
        volumes = withContext(Dispatchers.IO) { getVolumeInfos(context) }
    }
    val internalVol = volumes.firstOrNull { !it.isRemovable }
    val sdVol = volumes.firstOrNull { it.isRemovable }

    val barContainer = if (useColoredHeader) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val barContent = if (useColoredHeader) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        color = barContent,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onOpenDrawer) {
                        Icon(
                            imageVector = Icons.Filled.Menu,
                            contentDescription = stringResource(R.string.cd_menu),
                            tint = barContent,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = barContainer,
                    titleContentColor = barContent,
                    navigationIconContentColor = barContent,
                    actionIconContentColor = barContent,
                ),
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
        ) {
            // ── Search entry — looks like search, goes to search (FM-122) ──
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SpacingHome.screenPadding, vertical = 8.dp)
                    .height(52.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .clickable(onClick = onSearchFiles),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(26.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.home_search_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // ── Storage cards ────────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SpacingHome.screenPadding, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (internalVol != null) {
                    StorageCardCircular(
                        volume = internalVol,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateToExplorer(internalVol.path) },
                    )
                }
                if (sdVol != null) {
                    StorageCardCircular(
                        volume = sdVol,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateToExplorer(sdVol.path) },
                    )
                }
            }

            // ── Categories ───────────────────────────────────────────────
            SectionHeader(stringResource(R.string.drawer_section_categories_res))
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SpacingHome.screenPadding),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = themeColors.cardElevation.dp),
                shape = MaterialTheme.shapes.large,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp, horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    categories.forEach { cat ->
                        CategoryButton(
                            label = cat.label,
                            icon = cat.icon,
                            color = cat.color,
                            onClick = { onNavigateToRoute("${Routes.MEDIA_STORE_CATEGORY}/${cat.categoryType.key}") },
                        )
                    }
                }
            }

            // ── Tools ────────────────────────────────────────────────────
            SectionHeader(stringResource(R.string.drawer_section_tools_res))
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SpacingHome.screenPadding),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = themeColors.cardElevation.dp),
                shape = MaterialTheme.shapes.large,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp, horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    tools.take(4).forEach { tool ->
                        ToolIcon(
                            label = tool.label,
                            icon = tool.icon,
                            onClick = { onNavigateToRoute(tool.route) },
                        )
                    }
                }
                tools.drop(4).forEach { tool ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        ToolIcon(
                            label = tool.label,
                            icon = tool.icon,
                            onClick = { onNavigateToRoute(tool.route) },
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

/** Local spacing for the home screen. */
private object SpacingHome {
    val screenPadding = 16.dp
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .padding(horizontal = SpacingHome.screenPadding + 4.dp)
            .padding(top = 16.dp, bottom = 8.dp),
    )
}

// ═══════════════════════════════════════════════════════════════════════════
// Storage card with animated circular progress
// ═══════════════════════════════════════════════════════════════════════════

@Composable
private fun StorageCardCircular(
    volume: VolumeInfo,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val usedBytes = volume.totalBytes - volume.freeBytes
    val progressColor = if (volume.usedPercent > 85) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary

    // The app's single signature effect: the ring sweeps in once (600ms).
    // Respect reduced motion (animator scale disabled) by skipping animation.
    val context = LocalContext.current
    val reduceMotion = remember {
        android.provider.Settings.Global.getFloat(
            context.contentResolver,
            android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f,
        ) == 0f
    }
    var targetProgress by remember(volume.path) { mutableStateOf(if (reduceMotion) volume.usedPercent / 100f else 0f) }
    LaunchedEffect(volume.usedPercent) {
        if (!reduceMotion) {
            targetProgress = volume.usedPercent / 100f
        }
    }
    val animated by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "storageRing",
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = AppThemeManager.currentThemeColors.value.cardElevation.dp),
        shape = MaterialTheme.shapes.large,
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(64.dp),
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.foundation.Canvas(modifier = Modifier.size(64.dp)) {
                    val strokeWidth = 6.dp.toPx()
                    val diameter = size.minDimension - strokeWidth
                    val topLeft = Offset(strokeWidth / 2, strokeWidth / 2)
                    drawCircle(
                        color = progressColor.copy(alpha = 0.15f),
                        radius = diameter / 2,
                        center = topLeft + Offset(diameter / 2, diameter / 2),
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = progressColor,
                        startAngle = -90f,
                        sweepAngle = 360f * animated,
                        useCenter = false,
                        topLeft = topLeft,
                        size = Size(diameter, diameter),
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                }
                Text(
                    text = "${volume.usedPercent}%",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = volume.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                // Honest copy: what is shown is USED (FM-102)
                Text(
                    text = stringResource(
                        R.string.home_used_of,
                        formatBytes(usedBytes),
                        formatBytes(volume.totalBytes),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.home_free_remaining, formatBytes(volume.freeBytes)),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (volume.usedPercent > 85) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════
// Category + tool buttons — full 48dp+ targets (FM-205)
// ═══════════════════════════════════════════════════════════════════════════

@Composable
private fun CategoryButton(
    label: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(64.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
            .semantics { contentDescription = label },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .background(color = color.copy(alpha = 0.16f), shape = CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ToolIcon(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(72.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp)
            .semantics { contentDescription = label },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .background(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
