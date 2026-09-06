# DESIGN SYSTEM — "Calm Files" soft-premium direction
Material 3 is the foundation; the app's own identity sits above it. Target: soft, premium, calm, tactile, warm, spacious. NOT childish/neon/glassy/noisy; NOT a Google/Apple clone.

## Effects research decision (brief §9)
ShaderGradient, liquid-logo, liquid-glass-js, react-three-fiber are all React/WebGL web technologies — incompatible with this Android Kotlin/Compose stack; porting would add heavy GPU/battery cost for a productivity app. REJECTED as dependencies. Their *intent* (soft gradient identity moment) is achieved natively: one subtle animated two-tone gradient wash on the Home header + animated storage-ring progress (Canvas, ~0 GPU overhead, respects reduced-motion). This is the app's ONLY signature effect. File lists, settings, dialogs, sheets: zero effects.

## Tokens (uim3/theme)
### Color — semantic + brand
- Brand primary (default theme): **Indigo 600 #4F5BD5** → soft, calm, distinct from Google blue/purple. Dark theme primary: #A5ACE8 tones.
- Neutrals are warm-grey (light bg #FAF9F7 "paper", dark bg #141317) — quiet contrast, never pure black/white.
- Semantic: success #34A853→soft #3BA55D, warning #E8A13C, error #D65B5B (light) / #F09B9B-on-dark-container, info #4C8DD6.
- Category hues (consistent 40% chroma, softened): Images #E0669B, Videos #9D6BD8, Audio #E8A13C, Documents #4C8DD6, APK #58B368, Archives #B0876A, Other #8A93A6, Folder #E8A13C→ folder uses warm amber #E8A13C.
### Typography — Plus Jakarta Sans (Google Fonts, existing downloadable-fonts infra)
- displaySmall 36/44 SemiBold, headlineSmall 24/32 SemiBold, titleLarge 22/28 SemiBold, titleMedium 16/24 *SemiBold* (600 — fixes "everything Bold"), titleSmall 14/20 Medium, bodyLarge 16/24, bodyMedium 14/20, bodySmall 12/16, labelLarge 14/20 Medium, labelMedium 12/16 Medium. Numeric tabular figures for sizes via FontFeatureSettings "tnum" on metadata styles.
### Shape
- cornerRadius base per theme (kept knob). Default theme: xs 8, small 12, medium 16, large 20, extraLarge 28. Pills = 100%.
### Spacing (kept scale)
- 2/4/8/12/16/24/32; screenH 20 (was 16 — more air), cardInner 16, listItemV 8.
### Elevation
- Tonal first: Level0 surface, Level1 surfaceContainerLow, Level2 surfaceContainer, Level3 surfaceContainerHigh. Shadows: 0dp default, 1dp max on dragged FAB. Hairline dividers outlineVariant @ 60%.
### Iconography
- Material outlined set only (existing). Sizes: 20 (inline), 24 (standard), folder 28 list/40 grid, thumb 48 list / adaptive grid.
### Motion tokens
- fast 150ms, normal 220ms, emphasized 320ms; easing: EmphasizedCubicBezier(0.2,0,0,1) for enter, Accelerate(0.3,0,1,1) exit. Nav: fade+slide ⅓ (kept, re-timed 320/240). Sheets: fade+slide-up 280. Selection bar: slide-in 220. Ring progress: tween 600, FastOutSlowIn. list item placement: spring(stiffness=MediumLow, visibleThreshold 0.4). Reduced motion: ALL non-essential animation off (gradient static, ring jumps, shimmer→static placeholder).
### States inventory (every screen)
default / loading (skeleton, not spinner) / empty (icon+title+body+optional action) / error (icon+title+body+retry) / disabled / selected (container tertiary @12% + trailing check) / multi-select (top bar count+actions) / searching / no-results / processing (determinate where countable) / success (snackbar) / cancelled (toast/snackbar) / partial-failure (snackbar "N of M failed" + details).

## Components (primitives to build/refresh — only repeated patterns)
- FileRow(file, layout style per theme) · FileGridItem · SelectionTopBar(count, selectAll, range, close) · SelectionBottomBar(actions) · SortMenu(checked-state menu items) · Breadcrumbs(segments) · StorageRing(anim, reduced-motion safe) · SectionHeader · SettingRow(icon,title,subtitle,control) · EmptyState(icon,title,body,action) · ErrorState(retry) · SkeletonGrid/List · ConfirmDialog(title,body,confirm,danger,isDestructive) · RenameDialog(validation, error) · ProgressOverlay(determinate) · UndoSnackbarHost · DetailsSheet(async content) · CategoryBadge(ext,color) · AppScaffold(title, navIcon, actions) shared by all screens.

## Brand / logo
- Name: **Your Files** (kept). Mark: rounded-square folder glyph with a forward-chevron negative space cut, two-tone soft gradient (primary→secondary), vector (replaces PNG foreground), crisp at all sizes; monochrome layer updated to match geometry. Splash: AndroidX splashscreen-style on API31+ via values-v31 (windowSplashScreenBackground=brand navy-light #FAF9F7 / #141317, icon=adaptive foreground); pre-31: themed windowBackground (kills white flash, FM-212).
- Drawer header: mark + "Your Files" + "Version X" (BuildConfig).

## Light/Dark as two deliberate systems
Light: warm paper #FAF9F7, surfaces white/#FFFFFF containers #F1EFEA→#F5F4F1, text #1B1B1F/#44464A. Dark: bg #141317, surfaces #1D1C21/#232227/#2A292E, text #E4E1E6/#C7C5CC. Both: same hue family, no inverted greys, dividers/selection verified contrast ≥4.5:1 body, 3:1 large.
