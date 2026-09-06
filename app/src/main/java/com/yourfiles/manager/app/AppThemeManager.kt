package com.yourfiles.manager.app

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import com.yourfiles.manager.app.uim3.theme.ItemLayoutStyle
import com.yourfiles.manager.app.uim3.theme.ThemeColors

/**
 * Manages user-selectable visual themes.
 *
 * Each [AppThemeOption] defines a COMPLETE visual template — chromatic palette,
 * neutral surface overrides, shape roundness, card style, header treatment,
 * AND layout parameters that change the actual UI structure (item height,
 * icon sizes, card style, dividers, spacing, etc.).
 *
 * Theme indexes are persisted; never reorder, only refresh contents.
 */
object AppThemeManager {

    private const val PREFS_NAME = "yourfiles_settings"
    private const val KEY_THEME = "app_theme"

    data class AppThemeOption(
        val name: String,
        val description: String,
        val previewColor: Color,
        val colors: ThemeColors,
    )

    val themes: List<AppThemeOption> = listOf(

        // ═══════════════════════════════════════════════════════════════════
        // 0. Calm — the flagship soft-premium identity.
        // Warm paper surfaces, soft indigo brand, quiet contrast, 60dp rows,
        // rounded-but-controlled geometry. (Default.)
        // ═══════════════════════════════════════════════════════════════════
        AppThemeOption(
            name = "Calm",
            description = "Soft premium default — spacious rows, quiet contrast",
            previewColor = Color(0xFF4F5BD5),
            colors = ThemeColors(
                primaryLight = Color(0xFF4F5BD5), onPrimaryLight = Color(0xFFFFFFFF),
                primaryContainerLight = Color(0xFFE0E2F9), onPrimaryContainerLight = Color(0xFF1A1D4D),
                secondaryLight = Color(0xFF5B8DEF), onSecondaryLight = Color(0xFFFFFFFF),
                secondaryContainerLight = Color(0xFFDEE9FC), onSecondaryContainerLight = Color(0xFF0F3057),
                tertiaryLight = Color(0xFFDE7E54), onTertiaryLight = Color(0xFFFFFFFF),
                tertiaryContainerLight = Color(0xFFFCE4D8), onTertiaryContainerLight = Color(0xFF4A1F0A),
                primaryDark = Color(0xFFB9BFF0), onPrimaryDark = Color(0xFF24275C),
                primaryContainerDark = Color(0xFF3B3F8F), onPrimaryContainerDark = Color(0xFFE0E2F9),
                secondaryDark = Color(0xFFA9C8F5), onSecondaryDark = Color(0xFF0F3057),
                secondaryContainerDark = Color(0xFF2C4E86), onSecondaryContainerDark = Color(0xFFDEE9FC),
                tertiaryDark = Color(0xFFF5B896), onTertiaryDark = Color(0xFF4A1F0A),
                tertiaryContainerDark = Color(0xFF8F4629), onTertiaryContainerDark = Color(0xFFFCE4D8),
                // Layout: soft premium rows
                cornerRadius = 16,
                cardElevation = 0f,
                coloredHeader = false,
                itemLayoutStyle = ItemLayoutStyle.LIST_ROW,
                listItemHeight = 60,
                fileIconSize = 24,
                thumbnailSize = 44,
                folderGridIconSize = 48,
                showDividers = false,
                showDateInList = true,
                itemCornerRadius = 12,
                listHorizontalPadding = 8,
                folderIconColor = Color(0xFFE8A13C),
                highlightItems = true,
                showSizeInList = true,
            ),
        ),

        // ═══════════════════════════════════════════════════════════════════
        // 1. Cards — each file in its own rounded card, no dividers,
        // soft blue accents, spacious and minimal.
        // ═══════════════════════════════════════════════════════════════════
        AppThemeOption(
            name = "Cards",
            description = "Roomy rounded cards, minimal chrome, soft blue",
            previewColor = Color(0xFF4C8DD6),
            colors = ThemeColors(
                primaryLight = Color(0xFF4C8DD6), onPrimaryLight = Color(0xFFFFFFFF),
                primaryContainerLight = Color(0xFFD8E6F7), onPrimaryContainerLight = Color(0xFF0D3055),
                secondaryLight = Color(0xFF58B368), onSecondaryLight = Color(0xFFFFFFFF),
                secondaryContainerLight = Color(0xFFDBF0DE), onSecondaryContainerLight = Color(0xFF1C4D26),
                tertiaryLight = Color(0xFFE8A13C), onTertiaryLight = Color(0xFF3D2A05),
                tertiaryContainerLight = Color(0xFFFAE8C8), onTertiaryContainerLight = Color(0xFF5C3D00),
                primaryDark = Color(0xFFA3C8EC), onPrimaryDark = Color(0xFF0D3055),
                primaryContainerDark = Color(0xFF2C5A8C), onPrimaryContainerDark = Color(0xFFD8E6F7),
                secondaryDark = Color(0xFF9FD4AA), onSecondaryDark = Color(0xFF1C4D26),
                secondaryContainerDark = Color(0xFF2E7A3C), onSecondaryContainerDark = Color(0xFFDBF0DE),
                tertiaryDark = Color(0xFFF5C878), onTertiaryDark = Color(0xFF5C3D00),
                tertiaryContainerDark = Color(0xFF9C6A1A), onTertiaryContainerDark = Color(0xFFFAE8C8),
                backgroundLight = Color(0xFFF7F8FA),
                surfaceLight = Color(0xFFFFFFFF),
                surfaceVariantLight = Color(0xFFEFF1F5),
                surfaceContainerLowLight = Color(0xFFFFFFFF),
                backgroundDark = Color(0xFF15171B),
                surfaceDark = Color(0xFF1D2025),
                surfaceContainerLowDark = Color(0xFF1D2025),
                // Layout: card style
                cornerRadius = 18,
                cardElevation = 0f,
                coloredHeader = false,
                itemLayoutStyle = ItemLayoutStyle.CARD,
                listItemHeight = 64,
                fileIconSize = 28,
                thumbnailSize = 44,
                folderGridIconSize = 52,
                showDividers = false,
                showDateInList = false,
                itemCornerRadius = 14,
                listHorizontalPadding = 12,
                folderIconColor = Color(0xFF4C8DD6),
                highlightItems = true,
                showSizeInList = true,
            ),
        ),

        // ═══════════════════════════════════════════════════════════════════
        // 2. Compact — ultra-dense rows, small icons, deep navy accents,
        // maximum information density for power users.
        // ═══════════════════════════════════════════════════════════════════
        AppThemeOption(
            name = "Compact",
            description = "Dense rows, small icons, maximum information",
            previewColor = Color(0xFF35548A),
            colors = ThemeColors(
                primaryLight = Color(0xFF35548A), onPrimaryLight = Color(0xFFFFFFFF),
                primaryContainerLight = Color(0xFFD6E1F2), onPrimaryContainerLight = Color(0xFF12253F),
                secondaryLight = Color(0xFF5E6AD2), onSecondaryLight = Color(0xFFFFFFFF),
                secondaryContainerLight = Color(0xFFE0E2FA), onSecondaryContainerLight = Color(0xFF1D2570),
                tertiaryLight = Color(0xFF3BA55D), onTertiaryLight = Color(0xFFFFFFFF),
                tertiaryContainerLight = Color(0xFFD4F0DD), onTertiaryContainerLight = Color(0xFF124D26),
                primaryDark = Color(0xFFA8BEE0), onPrimaryDark = Color(0xFF12253F),
                primaryContainerDark = Color(0xFF2A4166), onPrimaryContainerDark = Color(0xFFD6E1F2),
                secondaryDark = Color(0xFFBEC2F2), onSecondaryDark = Color(0xFF1D2570),
                secondaryContainerDark = Color(0xFF4249A8), onSecondaryContainerDark = Color(0xFFE0E2FA),
                tertiaryDark = Color(0xFF8FD4A8), onTertiaryDark = Color(0xFF124D26),
                tertiaryContainerDark = Color(0xFF2A7A45), onTertiaryContainerDark = Color(0xFFD4F0DD),
                backgroundLight = Color(0xFFF3F4F6),
                surfaceLight = Color(0xFFFFFFFF),
                surfaceVariantLight = Color(0xFFE4E7EC),
                surfaceContainerLowLight = Color(0xFFF7F8FA),
                backgroundDark = Color(0xFF101418),
                surfaceDark = Color(0xFF171C22),
                surfaceVariantDark = Color(0xFF232B34),
                surfaceContainerLowDark = Color(0xFF171C22),
                // Layout: ultra compact
                cornerRadius = 8,
                cardElevation = 0f,
                coloredHeader = false,
                itemLayoutStyle = ItemLayoutStyle.COMPACT,
                listItemHeight = 42,
                fileIconSize = 20,
                thumbnailSize = 34,
                folderGridIconSize = 38,
                showDividers = false,
                showDateInList = true,
                itemCornerRadius = 6,
                listHorizontalPadding = 4,
                folderIconColor = Color(0xFF9DBBE3),
                highlightItems = false,
                showSizeInList = true,
            ),
        ),

        // ═══════════════════════════════════════════════════════════════════
        // 3. Material You — standard Material 3 baseline palette, expressive
        // rounded shapes, tonal surfaces, large touch targets.
        // ═══════════════════════════════════════════════════════════════════
        AppThemeOption(
            name = "Material You",
            description = "Standard Material 3 pastels, expressive roundness",
            previewColor = Color(0xFF6750A4),
            colors = ThemeColors(
                primaryLight = Color(0xFF6750A4), onPrimaryLight = Color(0xFFFFFFFF),
                primaryContainerLight = Color(0xFFEADDFF), onPrimaryContainerLight = Color(0xFF21005D),
                secondaryLight = Color(0xFF625B71), onSecondaryLight = Color(0xFFFFFFFF),
                secondaryContainerLight = Color(0xFFE8DEF8), onSecondaryContainerLight = Color(0xFF1D192B),
                tertiaryLight = Color(0xFF7D5260), onTertiaryLight = Color(0xFFFFFFFF),
                tertiaryContainerLight = Color(0xFFFFD8E4), onTertiaryContainerLight = Color(0xFF31111D),
                primaryDark = Color(0xFFD0BCFF), onPrimaryDark = Color(0xFF381E72),
                primaryContainerDark = Color(0xFF4F378B), onPrimaryContainerDark = Color(0xFFEADDFF),
                secondaryDark = Color(0xFFCCC2DC), onSecondaryDark = Color(0xFF332D41),
                secondaryContainerDark = Color(0xFF4A4458), onSecondaryContainerDark = Color(0xFFE8DEF8),
                tertiaryDark = Color(0xFFEFB8C8), onTertiaryDark = Color(0xFF492532),
                tertiaryContainerDark = Color(0xFF633B48), onTertiaryContainerDark = Color(0xFFFFD8E4),
                backgroundLight = Color(0xFFFFFBFE),
                surfaceLight = Color(0xFFFFFBFE),
                surfaceVariantLight = Color(0xFFE7E0EC),
                surfaceContainerLowLight = Color(0xFFF7F2FA),
                backgroundDark = Color(0xFF1C1B1F),
                surfaceDark = Color(0xFF262229),
                surfaceVariantDark = Color(0xFF49454F),
                surfaceContainerLowDark = Color(0xFF262229),
                // Layout: spacious M3
                cornerRadius = 24,
                cardElevation = 0f,
                coloredHeader = false,
                itemLayoutStyle = ItemLayoutStyle.LIST_ROW,
                listItemHeight = 64,
                fileIconSize = 28,
                thumbnailSize = 44,
                folderGridIconSize = 52,
                showDividers = false,
                showDateInList = true,
                itemCornerRadius = 16,
                listHorizontalPadding = 8,
                folderIconColor = Color(0xFFD0BCFF),
                highlightItems = true,
                showSizeInList = true,
            ),
        ),

        // ═══════════════════════════════════════════════════════════════════
        // 4. Vibrant — colorful card items with gentle elevation, teal
        // brand, warm amber folders, energetic community feel.
        // ═══════════════════════════════════════════════════════════════════
        AppThemeOption(
            name = "Vibrant",
            description = "Colorful cards with gentle elevation, teal brand",
            previewColor = Color(0xFF2A9D8F),
            colors = ThemeColors(
                primaryLight = Color(0xFF2A9D8F), onPrimaryLight = Color(0xFFFFFFFF),
                primaryContainerLight = Color(0xFFC8EFE9), onPrimaryContainerLight = Color(0xFF0D443D),
                secondaryLight = Color(0xFF5C6BC0), onSecondaryLight = Color(0xFFFFFFFF),
                secondaryContainerLight = Color(0xFFE0E3F6), onSecondaryContainerLight = Color(0xFF283593),
                tertiaryLight = Color(0xFFE8A13C), onTertiaryLight = Color(0xFF3D2A05),
                tertiaryContainerLight = Color(0xFFFAE8C8), onTertiaryContainerLight = Color(0xFF5C3D00),
                primaryDark = Color(0xFF8FD4C9), onPrimaryDark = Color(0xFF0D443D),
                primaryContainerDark = Color(0xFF1F7A6E), onPrimaryContainerDark = Color(0xFFC8EFE9),
                secondaryDark = Color(0xFFB4C0EC), onSecondaryDark = Color(0xFF283593),
                secondaryContainerDark = Color(0xFF4650A8), onSecondaryContainerDark = Color(0xFFE0E3F6),
                tertiaryDark = Color(0xFFF5C878), onTertiaryDark = Color(0xFF5C3D00),
                tertiaryContainerDark = Color(0xFF9C6A1A), onTertiaryContainerDark = Color(0xFFFAE8C8),
                backgroundLight = Color(0xFFFAF9F7),
                surfaceLight = Color(0xFFFFFFFF),
                surfaceContainerLowLight = Color(0xFFFFFFFF),
                backgroundDark = Color(0xFF131517),
                surfaceDark = Color(0xFF1C2023),
                surfaceContainerLowDark = Color(0xFF1C2023),
                // Layout: vibrant cards
                cornerRadius = 14,
                cardElevation = 2f,
                coloredHeader = true,
                itemLayoutStyle = ItemLayoutStyle.CARD,
                listItemHeight = 60,
                fileIconSize = 26,
                thumbnailSize = 42,
                folderGridIconSize = 48,
                showDividers = false,
                showDateInList = true,
                itemCornerRadius = 10,
                listHorizontalPadding = 8,
                folderIconColor = Color(0xFFE8A13C),
                highlightItems = true,
                showSizeInList = true,
            ),
        ),

        // ═══════════════════════════════════════════════════════════════════
        // 5. Spacious — extra-large touch targets, generous spacing,
        // refined blue, maximum comfort.
        // ═══════════════════════════════════════════════════════════════════
        AppThemeOption(
            name = "Spacious",
            description = "Extra-large touch targets, generous spacing",
            previewColor = Color(0xFF3D6FD6),
            colors = ThemeColors(
                primaryLight = Color(0xFF3D6FD6), onPrimaryLight = Color(0xFFFFFFFF),
                primaryContainerLight = Color(0xFFD8E3FA), onPrimaryContainerLight = Color(0xFF0F2E66),
                secondaryLight = Color(0xFF565F71), onSecondaryLight = Color(0xFFFFFFFF),
                secondaryContainerLight = Color(0xFFDAE2F0), onSecondaryContainerLight = Color(0xFF131C2B),
                tertiaryLight = Color(0xFF9D6BD8), onTertiaryLight = Color(0xFFFFFFFF),
                tertiaryContainerLight = Color(0xFFEADDFA), onTertiaryContainerLight = Color(0xFF2E1352),
                primaryDark = Color(0xFFA8C6F5), onPrimaryDark = Color(0xFF0F2E66),
                primaryContainerDark = Color(0xFF2450A0), onPrimaryContainerDark = Color(0xFFD8E3FA),
                secondaryDark = Color(0xFFBEC6DC), onSecondaryDark = Color(0xFF283141),
                secondaryContainerDark = Color(0xFF3E4759), onSecondaryContainerDark = Color(0xFFDAE2F0),
                tertiaryDark = Color(0xFFD0B8F0), onTertiaryDark = Color(0xFF2E1352),
                tertiaryContainerDark = Color(0xFF5C3D96), onTertiaryContainerDark = Color(0xFFEADDFA),
                backgroundLight = Color(0xFFF9FAFC),
                surfaceLight = Color(0xFFFFFFFF),
                surfaceVariantLight = Color(0xFFE7EAF2),
                surfaceContainerLowLight = Color(0xFFF5F6FA),
                backgroundDark = Color(0xFF15181C),
                surfaceDark = Color(0xFF1E2228),
                surfaceVariantDark = Color(0xFF343A44),
                surfaceContainerLowDark = Color(0xFF1E2228),
                // Layout: extra spacious
                cornerRadius = 20,
                cardElevation = 0f,
                coloredHeader = false,
                itemLayoutStyle = ItemLayoutStyle.LIST_ROW,
                listItemHeight = 68,
                fileIconSize = 30,
                thumbnailSize = 48,
                folderGridIconSize = 56,
                showDividers = false,
                showDateInList = true,
                itemCornerRadius = 16,
                listHorizontalPadding = 12,
                folderIconColor = Color(0xFF3D6FD6),
                highlightItems = true,
                showSizeInList = true,
            ),
        ),
    )

    /** Currently selected theme index. Read in Composable for recomposition. */
    val currentThemeIndex = mutableStateOf(0)

    /** Shorthand to get the current theme's colors. */
    val currentThemeColors = mutableStateOf(themes[0].colors)

    fun load(context: Context) {
        val idx = context
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_THEME, 0)
            .coerceIn(0, themes.size - 1)
        currentThemeIndex.value = idx
        currentThemeColors.value = themes[idx].colors
    }

    fun selectTheme(context: Context, index: Int) {
        val idx = index.coerceIn(0, themes.size - 1)
        currentThemeIndex.value = idx
        currentThemeColors.value = themes[idx].colors
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_THEME, idx)
            .apply()
    }
}
