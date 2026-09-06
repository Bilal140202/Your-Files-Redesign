package com.yourfiles.manager.app.uim3.theme

import androidx.compose.ui.graphics.Color

/**
 * Layout style enum — determines how file items are rendered.
 */
enum class ItemLayoutStyle {
    /** Standard Material list rows with icon + text + meta */
    LIST_ROW,
    /** Each item in its own card (roomy, floating) */
    CARD,
    /** Compact rows with no dividers, minimal padding */
    COMPACT,
}

/**
 * Holds the complete per-theme visual tokens — chromatic palette, neutral
 * overrides, shape rounding, card style, header treatment, AND layout
 * parameters that change the actual UI structure (not just colors).
 */
data class ThemeColors(
    // ── Chromatic tokens ───────────────────────────────────────────────
    val primaryLight: Color, val onPrimaryLight: Color,
    val primaryContainerLight: Color, val onPrimaryContainerLight: Color,
    val secondaryLight: Color, val onSecondaryLight: Color,
    val secondaryContainerLight: Color, val onSecondaryContainerLight: Color,
    val tertiaryLight: Color, val onTertiaryLight: Color,
    val tertiaryContainerLight: Color, val onTertiaryContainerLight: Color,
    val primaryDark: Color, val onPrimaryDark: Color,
    val primaryContainerDark: Color, val onPrimaryContainerDark: Color,
    val secondaryDark: Color, val onSecondaryDark: Color,
    val secondaryContainerDark: Color, val onSecondaryContainerDark: Color,
    val tertiaryDark: Color, val onTertiaryDark: Color,
    val tertiaryContainerDark: Color, val onTertiaryContainerDark: Color,
    // ── Per-theme neutral overrides (null = use defaults) ─────────────
    val backgroundLight: Color? = null,
    val surfaceLight: Color? = null,
    val surfaceVariantLight: Color? = null,
    val surfaceContainerLowLight: Color? = null,
    val backgroundDark: Color? = null,
    val surfaceDark: Color? = null,
    val surfaceVariantDark: Color? = null,
    val surfaceContainerLowDark: Color? = null,
    // ── Shape rounding (dp) — null = use AppShapes defaults ────────────
    val cornerRadius: Int? = null,
    // ── Card style hint ────────────────────────────────────────────────
    val cardElevation: Float = 0f,
    // ── Header bar style ───────────────────────────────────────────────
    val coloredHeader: Boolean = true,

    // ═══════════════════════════════════════════════════════════════════
    // LAYOUT PARAMETERS — These change the actual UI structure, not just
    // colors. Each theme template sets these to create a distinct look.
    // ═══════════════════════════════════════════════════════════════════

    /** How file items are rendered: list row, card, or compact */
    val itemLayoutStyle: ItemLayoutStyle = ItemLayoutStyle.LIST_ROW,

    /** List item height in dp (for LIST_ROW and COMPACT) */
    val listItemHeight: Int = 60,

    /** File/folder icon size in dp */
    val fileIconSize: Int = 24,

    /** Thumbnail size in dp (for images/videos in list) */
    val thumbnailSize: Int = 44,

    /** Folder icon size in dp (grid mode) */
    val folderGridIconSize: Int = 48,

    /** Whether to show dividers between list items */
    val showDividers: Boolean = true,

    /** Whether to show date in list items */
    val showDateInList: Boolean = true,

    /** Corner radius for card-style items in dp */
    val itemCornerRadius: Int = 12,

    /** Horizontal padding for the file list in dp */
    val listHorizontalPadding: Int = 0,

    /** Custom folder icon color (null = use default amber) */
    val folderIconColor: Color? = null,

    /** Whether items have a subtle background highlight on hover/press */
    val highlightItems: Boolean = false,

    /** Whether to show file size in the list items */
    val showSizeInList: Boolean = true,
)

// ── Default Light neutral tokens (warm paper) ───────────────────────────
val backgroundLight = Color(0xFFFAF9F7)
val onBackgroundLight = Color(0xFF1B1B1F)
val surfaceLight = Color(0xFFFFFFFF)
val onSurfaceLight = Color(0xFF1B1B1F)
val surfaceVariantLight = Color(0xFFF2F0EC)
val onSurfaceVariantLight = Color(0xFF5C5E66)
val outlineLight = Color(0xFFC8C6C0)
val outlineVariantLight = Color(0xFFE6E4DF)
val scrimLight = Color(0xFF000000)
val inverseSurfaceLight = Color(0xFF30302F)
val inverseOnSurfaceLight = Color(0xFFF2F0EC)
val surfaceDimLight = Color(0xFFDBD9D4)
val surfaceBrightLight = Color(0xFFFBFAF8)
val surfaceContainerLowestLight = Color(0xFFFFFFFF)
val surfaceContainerLowLight = Color(0xFFF5F4F1)
val surfaceContainerLight = Color(0xFFF0EFEB)
val surfaceContainerHighLight = Color(0xFFEAE8E4)
val surfaceContainerHighestLight = Color(0xFFE4E2DE)

// ── Default Dark neutral tokens (deep warm charcoal) ────────────────────
val backgroundDark = Color(0xFF141317)
val onBackgroundDark = Color(0xFFE4E1E6)
val surfaceDark = Color(0xFF1D1C21)
val onSurfaceDark = Color(0xFFE4E1E6)
val surfaceVariantDark = Color(0xFF2A292E)
val onSurfaceVariantDark = Color(0xFFC7C5CC)
val outlineDark = Color(0xFF8F8D95)
val outlineVariantDark = Color(0xFF3A393E)
val scrimDark = Color(0xFF000000)
val inverseSurfaceDark = Color(0xFFE4E1E6)
val inverseOnSurfaceDark = Color(0xFF30302F)
val surfaceDimDark = Color(0xFF141317)
val surfaceBrightDark = Color(0xFF3A393E)
val surfaceContainerLowestDark = Color(0xFF0F0E12)
val surfaceContainerLowDark = Color(0xFF1D1C21)
val surfaceContainerDark = Color(0xFF232227)
val surfaceContainerHighDark = Color(0xFF2A292E)
val surfaceContainerHighestDark = Color(0xFF353439)

// ── Error tokens (soft, calm) ───────────────────────────────────────────
val errorLight = Color(0xFFB3261E)
val onErrorLight = Color(0xFFFFFFFF)
val errorContainerLight = Color(0xFFF9DEDC)
val onErrorContainerLight = Color(0xFF8C1D18)

val errorDark = Color(0xFFF2B8B5)
val onErrorDark = Color(0xFF8C1D18)
val errorContainerDark = Color(0xFF8C1D18)
val onErrorContainerDark = Color(0xFFF9DEDC)

// ── Semantic & Category Colors ──────────────────────────────────────────
object AppColors {
    val Success = Color(0xFF3BA55D)
    val Warning = Color(0xFFE8A13C)
    val Info = Color(0xFF4C8DD6)
    val Error = Color(0xFFD65B5B)

    val DarkNavy = Color(0xFF151422)
    val DarkSurface = Color(0xFF1D1C2B)
    val DarkCard = Color(0xFF232234)

    val CategoryImages = Color(0xFFE0669B)
    val CategoryVideos = Color(0xFF9D6BD8)
    val CategoryAudio = Color(0xFFE8A13C)
    val CategoryDocuments = Color(0xFF4C8DD6)
    val CategoryApk = Color(0xFF58B368)
    val CategoryArchives = Color(0xFFB0876A)
    val CategoryOther = Color(0xFF8A93A6)
    val FolderColor = Color(0xFFE8A13C)
}
