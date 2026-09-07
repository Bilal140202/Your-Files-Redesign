package com.yourfiles.manager.presentation.ui.pages

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Topic
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhotoSizeSelectLarge
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yourfiles.manager.BuildConfig
import com.yourfiles.manager.R
import com.yourfiles.manager.app.AppThemeManager
import com.yourfiles.manager.app.DarkModePref
import com.yourfiles.manager.app.DarkModeSetting
import com.yourfiles.manager.app.LocalNavController
import com.yourfiles.manager.app.Routes
import com.yourfiles.manager.presentation.ui.components.BackNavigationIconCompose

private const val PRIVACY_POLICY_URL = "https://bilal140202.github.io/Your-Files-Android/privacy-policy.html"
private const val PREFS_NAME = "yourfiles_settings"
private const val KEY_VIEW = "browser_view"
private const val KEY_SHOW_HIDDEN = "browser_show_hidden"

/**
 * Settings (FM-303): rebuilt information architecture —
 *   Appearance (how it looks) · Browsing (how files behave) ·
 *   Tools (shortcuts) · About.
 * Every row answers "what will happen if I change this?" via its subtitle.
 * Browsing prefs write the SAME keys the file browser reads, so changes
 * apply on the next folder load without any sync glue.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsPage() {
    val context = LocalContext.current
    val navController = LocalNavController.current

    val darkMode by remember { DarkModeSetting.mode }
    val currentThemeIndex by remember { AppThemeManager.currentThemeIndex }
    val themes = remember { AppThemeManager.themes }
    var showThemePicker by remember { mutableStateOf(false) }

    val prefs = remember { context.getSharedPreferences(PREFS_NAME, 0) }
    var showHidden by remember { mutableStateOf(prefs.getBoolean(KEY_SHOW_HIDDEN, false)) }
    var gridView by remember { mutableStateOf(prefs.getBoolean(KEY_VIEW, false)) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.settings_title)) },
                navigationIcon = { BackNavigationIconCompose() },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            // ── Appearance ─────────────────────────────────────────────
            SettingGroupHeader(stringResource(R.string.settings_appearance))

            SettingGroup {
                SettingRow(
                    icon = Icons.Outlined.Contrast,
                    title = stringResource(R.string.settings_dark_mode),
                    subtitle = when (darkMode) {
                        DarkModePref.LIGHT -> stringResource(R.string.settings_dark_mode_light)
                        DarkModePref.DARK -> stringResource(R.string.settings_dark_mode_dark)
                        DarkModePref.SYSTEM -> stringResource(R.string.settings_dark_mode_system)
                    },
                ) {
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier.fillMaxWidth().padding(end = 8.dp),
                    ) {
                        val options = listOf(
                            DarkModePref.LIGHT to R.string.settings_dark_mode_light,
                            DarkModePref.DARK to R.string.settings_dark_mode_dark,
                            DarkModePref.SYSTEM to R.string.settings_dark_mode_system,
                        )
                        options.forEachIndexed { index, (pref, labelRes) ->
                            SegmentedButton(
                                selected = darkMode == pref,
                                onClick = { DarkModeSetting.setMode(context, pref) },
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                                label = {
                                    Text(
                                        stringResource(labelRes),
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                    )
                                },
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            SettingGroup {
                SettingRow(
                    icon = Icons.Outlined.Palette,
                    title = stringResource(R.string.settings_app_theme),
                    subtitle = stringResource(
                        R.string.settings_app_theme_current,
                        themes[currentThemeIndex].name,
                    ),
                    onClick = { showThemePicker = true },
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .border(2.dp, MaterialTheme.colorScheme.outline, CircleShape),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .padding(2.dp)
                                .background(themes[currentThemeIndex].previewColor),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ── Browsing ───────────────────────────────────────────────
            SettingGroupHeader(stringResource(R.string.settings_browsing))

            SettingGroup {
                // Default file layout — writes the browser's persisted pref
                SettingRow(
                    icon = if (gridView) Icons.Outlined.GridView else Icons.Outlined.ViewList,
                    title = stringResource(R.string.settings_file_layout),
                    subtitle = stringResource(R.string.settings_file_layout_hint),
                ) {
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier.fillMaxWidth().padding(end = 8.dp),
                    ) {
                        val options = listOf(false to R.string.settings_layout_list, true to R.string.settings_layout_grid)
                        options.forEachIndexed { index, (isGrid, labelRes) ->
                            SegmentedButton(
                                selected = gridView == isGrid,
                                onClick = {
                                    gridView = isGrid
                                    prefs.edit().putBoolean(KEY_VIEW, isGrid).apply()
                                },
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                                label = {
                                    Text(
                                        stringResource(labelRes),
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                    )
                                },
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            SettingGroup {
                SettingRow(
                    icon = Icons.Outlined.Topic,
                    title = stringResource(R.string.settings_show_hidden),
                    subtitle = stringResource(R.string.settings_show_hidden_hint),
                ) {
                    Switch(
                        checked = showHidden,
                        onCheckedChange = { checked ->
                            showHidden = checked
                            prefs.edit().putBoolean(KEY_SHOW_HIDDEN, checked).apply()
                        },
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ── Tools ──────────────────────────────────────────────────
            SettingGroupHeader(stringResource(R.string.drawer_section_tools_res))

            SettingGroup {
                SettingRow(
                    icon = Icons.Outlined.Topic,
                    title = stringResource(R.string.drawer_folder_organizer),
                    subtitle = stringResource(R.string.settings_organizer_hint),
                    onClick = { navController.navigate(Routes.FOLDER_ORGANISER) },
                )
                SettingRow(
                    icon = Icons.Outlined.Analytics,
                    title = stringResource(R.string.drawer_storage_analyzer),
                    subtitle = stringResource(R.string.settings_analyzer_hint),
                    onClick = { navController.navigate(Routes.ANALYZER) },
                )
                SettingRow(
                    icon = Icons.Outlined.PhotoSizeSelectLarge,
                    title = stringResource(R.string.drawer_image_optimiser),
                    subtitle = stringResource(R.string.settings_optimiser_hint),
                    onClick = { navController.navigate(Routes.OPTIMISE_IMAGES) },
                )
                SettingRow(
                    icon = Icons.Outlined.DeleteOutline,
                    title = stringResource(R.string.home_tool_recycle_bin),
                    subtitle = stringResource(R.string.settings_trash_hint),
                    onClick = { navController.navigate(Routes.TRASH) },
                )
                SettingRow(
                    icon = Icons.Outlined.ChatBubbleOutline,
                    title = stringResource(R.string.cleaner_whatsapp),
                    subtitle = stringResource(R.string.settings_whatsapp_hint),
                    onClick = { navController.navigate(Routes.FLAT_WHATSAPP_FILE_MANAGER) },
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ── About ──────────────────────────────────────────────────
            SettingGroupHeader(stringResource(R.string.settings_about))
            SettingGroup {
                SettingRow(
                    icon = Icons.Outlined.Info,
                    title = stringResource(R.string.settings_your_apps_suite),
                    subtitle = stringResource(R.string.settings_about_text),
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            SettingGroup {
                SettingRow(
                    icon = Icons.Outlined.Shield,
                    title = stringResource(R.string.settings_privacy_policy),
                    subtitle = stringResource(R.string.settings_privacy_text),
                    onClick = {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_POLICY_URL)))
                    },
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            SettingGroup {
                SettingRow(
                    icon = Icons.Outlined.Info,
                    title = stringResource(R.string.app_name),
                    subtitle = stringResource(R.string.settings_version_value, BuildConfig.VERSION_NAME),
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // ── Theme picker ──────────────────────────────────────────────────
    if (showThemePicker) {
        AlertDialog(
            onDismissRequest = { showThemePicker = false },
            title = { Text(stringResource(R.string.settings_app_theme)) },
            text = {
                Column {
                    themes.forEachIndexed { index, theme ->
                        val isSelected = index == currentThemeIndex
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable {
                                    AppThemeManager.selectTheme(context, index)
                                    showThemePicker = false
                                },
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected)
                                    MaterialTheme.colorScheme.primaryContainer
                                else
                                    MaterialTheme.colorScheme.surfaceContainerLow,
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(theme.previewColor),
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = theme.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = if (isSelected)
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        else
                                            MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = theme.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = stringResource(R.string.cd_selected),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemePicker = false }) {
                    Text(stringResource(R.string.settings_close))
                }
            },
        )
    }
}

// ────────────────────────────────────────────────────────────────────────────────
// Settings primitives
// ────────────────────────────────────────────────────────────────────────────────

@Composable
private fun SettingGroupHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
    )
}

/** A rounded surface grouping related settings. */
@Composable
private fun SettingGroup(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        shape = MaterialTheme.shapes.large,
    ) {
        Column { content() }
    }
}

/**
 * A settings row: leading icon, title + subtitle, optional trailing control,
 * optional click. The whole row is clickable when [onClick] is provided.
 */
@Composable
private fun SettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: (() -> Unit)? = null,
    control: (@Composable () -> Unit)? = null,
) {
    val rowModifier = if (onClick != null) {
        Modifier.fillMaxWidth().clickable(onClick = onClick)
    } else Modifier.fillMaxWidth()
    Row(
        modifier = rowModifier.padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 16.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        control?.invoke()
    }
}
