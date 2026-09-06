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
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Shield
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
import com.yourfiles.manager.presentation.ui.components.BackNavigationIconCompose

private const val PRIVACY_POLICY_URL = "https://bilal140202.github.io/Your-Files-Android/privacy-policy.html"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsPage() {
    val context = LocalContext.current

    val darkMode by remember { DarkModeSetting.mode }
    val currentThemeIndex by remember { AppThemeManager.currentThemeIndex }
    val themes = remember { AppThemeManager.themes }
    var showThemePicker by remember { mutableStateOf(false) }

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
                // Dark mode: Light / Dark / Follow system (restores advertised behavior)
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
                    subtitle = themes[currentThemeIndex].name,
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
