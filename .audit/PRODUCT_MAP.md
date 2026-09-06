# PRODUCT_MAP — Your Files (com.yourfiles.manager v1.3.0)

## Stack
Kotlin 2.1.0 · Compose BOM 2025.12.00 (Material3) · Room 2.8.4 (1 entity `localfile`) · WorkManager · Coil3 · ExoPlayer 2.19.1 (legacy) · Navigation-Compose · Paging3 (unused meaningfully) · No DI (App.instance singleton) · minSdk 24 / target 35 / compile 36 · AGP 8.13.2 / Gradle 8.13 · No INTERNET permission.

## Navigation (flat NavHost, all routes siblings; back trimmed to Home via popUpTo)
| Route | Screen | Entry points |
|---|---|---|
| /home (start) | ESHomeScreen | launcher, drawer |
| /explorer?path= | FileBrowserScreen | home cards/pill, drawer, analyzer rows |
| /optimise-images | ImageOptimiserPage | home tools, drawer |
| /flat-duplicates-file-manager | FlatFileManager (duplicates) | home tools "Cleaner", drawer |
| /flat-{videos,images,large,screenshots,whatsapp}-file-manager | 4 flat pages + WhatsAppCleaner | **ORPHANED — zero callers** |
| /trash | TrashPage | home tools, drawer |
| /analyzer | StorageAnalyzerScreen | home tools, drawer |
| /media-category/{categoryType} | MediaStoreCategoryScreen | home categories, drawer (images, videos, audio, documents, apk) |
| /settings | SettingsPage | drawer only |
| /folder-organiser?path= | FolderOrganiserScreen | browser overflow "Organise" |
| /file-detail-viewer?url&category&md5 | FileDetailViewerPage | file taps |
| (none) | PdfViewerScreen, ApkInfoScreen | **DEAD — never routed** |

## Screens → purpose
1. **ESHomeScreen** — storage rings (internal/SD, StatFs), 5 category shortcuts, 4 tools. No VM, all inline.
2. **FileBrowserScreen** (1263 L) — list/grid, breadcrumbs, in-folder search (150ms debounce), 8 sort types, multi-select (long-press), interval select, copy/cut/paste clipboard, delete→trash, rename, create folder, share, properties, "Organise". VM: FileExplorerViewModel (SavedStateHandle keeps only current_path).
3. **MediaStoreCategoryScreen** — MediaStore-backed grid/list, sort, view toggle. Best-in-class state model (loading/error/empty).
4. **StorageAnalyzerScreen** — filesystem walk (depth≤15), progress %, donut, top-20 largest, recent (7d), cleanup suggestions, rescan. 1h cache (dead).
5. **FlatDuplicatesFileManagerPage** — Room md5-grouped duplicates; auto-select-best (BestFileSelector scoring); delete w/ confirm+progress+undo snackbar (ONLY screen with undo).
6. **ImageOptimiserPage** — Room query jpeg>500B not-optimised; recompress q80; Room update; SavedMemoryTracker.
7. **TrashPage** — trash dir listing; restore/empty. No VM. Main-thread I/O.
8. **Flat{Images,Videos,Screenshots,Large}** — clones of same page over Room queries. Orphaned.
9. **WhatsAppCleanerPage** — legacy path /storage/emulated/0/WhatsApp/... (broken on modern WhatsApp). Orphaned.
10. **FolderOrganiserScreen** — read-only sort/group view of one folder; row click no-op.
11. **FileDetailViewerPage** — pager: image/video/text/audio/zip in-app; APK→installer; else system chooser. Direct mode + DB (swipe category) mode.
12. **SettingsPage** — Dark mode switch (6 themes), about, privacy, version. Only 2 real settings.
13. **PermissionRequiredPage** — MANAGE_EXTERNAL_STORAGE gate (R+), legacy runtime (<R); TIRAMISU branch unreachable.

## Data layer
- `localfile` Room table: id=absolutePath PK, mimeType, modifiedTime, originalFilename, size (**bytes**), md5 (partial head+tail 4KB+size), isOptimised. DB v6, destructive migration.
- **ReadFileWorker** (Syncer.kt): on every permission grant → `db.clearAllTables()` → full rescan w/ MD5. Expedited, REPLACE.
- TrashManager: rename into Android/data/<pkg>/files/Trash (timestamp_name), records in SharedPreferences JSON, 30-day cleanup, restore, undo, empty.
- Viewers: TextViewer (500KB cap, UTF-8 only), ZipBrowser (read-only, nested filter bug), ImageViewer (Coil), VideoPlayer (ExoPlayer, **no controls**), AudioPlayer (ExoPlayer + fake art).

## Theme system (existing feature to preserve)
6 themes by index: ES Explorer(0), Google Files(1), MiXplorer(2), Material You(3), Amaze(4), One UI(5). ThemeColors = palette + layout knobs (itemLayoutStyle LIST_ROW/CARD/COMPACT, listItemHeight, dividers, cornerRadius, coloredHeader, elevations, icon sizes). Persisted `yourfiles_settings/app_theme`. Dark mode: manual toggle only, no system-follow. Font: Arimo (Google Fonts).
