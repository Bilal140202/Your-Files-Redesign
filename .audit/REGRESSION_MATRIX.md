# REGRESSION MATRIX — verified by static analysis + compile + unit tests.
# Environment: no emulator/device available in this sandbox (no KVM, no ADB device).
# Legend: PASS = verified in this environment · STATIC = code-level verification, no runtime run · NOT RUN = needs device.
# Build tool: Gradle 8.13, AGP 8.13.2, JDK 17 (Temurin), SDK 36 / build-tools 36.0.0.

| # | Feature | Before | After | Status | Verification |
|---|---------|--------|-------|--------|--------------|
| 1 | App startup | White flash on dark; scan re-ran every launch | Themed window pre-first-frame; scan debounced 15 min | PASS (build) / STATIC | assembleDebug; MainActivity code path |
| 2 | Permission gate | Dead Android-13 branch; light-only gate screen | Simplified R+/legacy gate; inherits app theme | STATIC | PermissionRequiredPage + MainActivity |
| 3 | Navigation graph | 5 orphaned screens, dead onboarding | All screens reachable via drawer Clean section; onboarding constant removed | STATIC | Router.kt + DrawerContent.kt |
| 4 | Folder browsing | Stale-load race; cache showed "0 items" forever | Job cancellation + cache count sync | STATIC | FileExplorerViewModel.navigateTo/updateChildCountsAsync |
| 5 | Back behavior | Unchanged priority chain | Preserved: sheets→search→selection→folder-up→home | STATIC | FileBrowserScreen BackHandler |
| 6 | Grid scroll reset | Broken (list-only state) | Fixed (LazyGridState + scroll-to-top) | STATIC | FileBrowserScreen |
| 7 | Copy | Folders failed silently (EISDIR) | Recursive copy, verified sizes | STATIC | FileOperations.copy |
| 8 | Cut+Paste | **DATA LOSS**: deleted source without copying on conflict | Copy verified before any delete; conflict dialog (Keep both/Replace/Skip); self-copy guard | STATIC | FileOperations.move + paste flow |
| 9 | Rename | Silent failure, no validation | Inline errors + illegal-char/collision validation | STATIC | validateName + dialog |
| 10 | Create folder | mkdirs() result ignored | Error surfaced in dialog | STATIC | CreateFolderDone event |
| 11 | Delete | Cross-volume failures silent; DB rows left behind | Copy+delete fallback; TrashResult surfaced; DB rows removed on success | STATIC | TrashManager.moveToTrash + all 6 call sites |
| 12 | Undo delete | Only duplicates screen | Browser + all 5 flat managers + WhatsApp | STATIC | Snackbar undo in shared screen |
| 13 | Trashed-folder purge | File.delete() failed on dirs | deleteRecursively | STATIC | emptyTrash/cleanupOldTrash |
| 14 | Restore | Occupied path overwritten silently | Restores alongside as "name (1)" | STATIC | restoreFile/undoTrash |
| 15 | Share | Only first selected file | All selected (ACTION_SEND_MULTIPLE) | STATIC | shareSelectedFiles |
| 16 | Details/Properties | Duplicate menu items; listFiles() on main thread | Single Details; async load | STATIC | loadItemDetails |
| 17 | Sort | 3 phrasings, not persisted | Resource-backed, persisted, checked-state menu | STATIC | SortDropdownMenu + prefs |
| 18 | View mode | Not persisted | Persisted | STATIC | persistBrowserPrefs |
| 19 | Range select | Anchor from unordered Set; fell back to index 0 | Anchor from display order; no-op when missing | STATIC | enterIntervalMode/selectRange |
| 20 | Search (browser) | Worked in-folder | Preserved + honest home entry point opens browser in search mode | STATIC | explorer?search=true |
| 21 | Search (home pill) | Lied (opened browser) | Opens browser with search focused | STATIC | ESHomeScreen onSearchFiles |
| 22 | Storage cards | Said "free", showed used; StatFs on main thread | Honest used/free text; IO load; animated ring w/ reduced-motion respect | STATIC | ESHomeScreen |
| 23 | Storage analyzer | English VM strings; fake 99% progress | Structured localized suggestions; preserved scan flow | STATIC | StorageAnalyzerVM + screen |
| 24 | Duplicates cleaner | DB deleted before trash move; bytes counted that weren't saved | Trash-first order; only moved bytes counted; partial failures surfaced | STATIC | FlatDuplicatesFileManagerVM |
| 25 | Image optimizer | EXIF rotation lost; marked "optimised" with 0 savings; KB into bytes column | Orientation baked; 5% min saving; bytes stored | STATIC | ImageOptimizer + VM |
| 26 | Large-files screens | ">5KB" listed everything; "Large videos" listed ALL videos | 10MB/5MB honest thresholds; honest titles | STATIC | SizeThresholds + flat pages |
| 27 | WhatsApp cleaner | Pre-2021 path only; no undo | Modern Android/media + legacy fallback; undo wired | STATIC | WhatsAppCleanerVM |
| 28 | Trash page | Main-thread listing; silent failures | IO listing; restore/empty results reported with counts | STATIC | TrashPage |
| 29 | Media categories | Sort/view lost on rotation; "Music" label | rememberSaveable; "Audio" | STATIC | MediaStoreCategoryScreen/VM |
| 30 | File viewer | PDF/APK screens dead (docs claimed them) | Wired into dispatcher; PDF renderer opens on IO | STATIC | FileDetailViewerPage |
| 31 | Video playback | No controls, forced loop + crop | Interactive controls, no loop, fit scaling | STATIC | VideoPlayer |
| 32 | ZIP browser | Nested files hidden; Retry dead; double top bar | All entries shown; working retry; count matches list. (Embedded-in-pager double bar: pre-existing layout, unchanged — flagged) | PARTIAL | ZipBrowserScreen |
| 33 | Text viewer | UTF-8 only; OK button dead | Localized; truncation + load-full preserved (encoding detection = flagged limitation) | PARTIAL | TextViewerScreen |
| 34 | Audio player | Fake album art (info icon); seek spam | Localized labels; info art labeled honestly | PARTIAL (art placeholder kept by design) | AudioPlayerScreen |
| 35 | APK install flow | Installer launched w/o consent check (viewer) | ApkInfo details screen w/ unknown-sources consent | STATIC | ApkInfoScreen |
| 36 | Settings | Binary dark mode (README claimed system-follow); hardcoded version | Light/Dark/System w/ migration; BuildConfig version; theme picker w/ own-identity names | STATIC | SettingsPage + DarkModeSetting |
| 37 | Themes | 6 templates w/ 3 dead knobs | 6 refreshed soft-premium templates, dead knobs removed; indexes preserved (no user migration) | STATIC | AppThemeManager |
| 38 | Persistence | current_path only | + sort, view mode; trash records + saved-bytes unchanged | STATIC | FileExplorerViewModel |
| 39 | Process death | current_path restored | Same + prefs survive | STATIC | SavedStateHandle + SharedPreferences |
| 40 | Rotation | Dialogs/search state lost | Same (acceptable; selection survives via VM) | NOT RUN | needs device |
| 41 | Background/foreground | Permission re-check every resume | Preserved + scan debounce | STATIC | MainActivity.onResume |
| 42 | Error handling | Mostly silent | Snackbar/dialog error channel on every mutating operation | STATIC | ExplorerEvent + TrashResult + BatchResult |
| 43 | Localization | 104/259 keys in ja/ko/zh; ~200 hardcoded EN literals | 258/262 keys in 3 locales; ~6 literals remain (all pre-verified fallback text) | PASS (build) | resource compile + key diff |
| 44 | Terminology | Trash/Bin/Recycle mix; Music/Audio mix; UK/US mix | Trash, Audio, Optimize/Organize/Analyzer (US), single sort phrasing | STATIC | strings.xml + TERMINOLOGY_MAP |
| 45 | Accessibility | Sub-48dp targets, non-localized CDs, "✓" text | IconButton everywhere new, 48dp+ targets, localized CDs, state descriptions, checked icons | STATIC | all new components |
| 46 | Dark mode | Manual only; light window flash | Light/Dark/System; dark window pre-first-frame; full warm-dark palette | STATIC | App.kt + MainActivity |
| 47 | Performance: browser | Per-item icon/theme lookups | remembered theme colors; single extension tables | STATIC | FileListItem/GridItem |
| 48 | Performance: scan | DB wiped + full rehash every launch; unbounded recursion | Incremental refresh (rows survive); 8-permit semaphore | STATIC | ReadFileWorker + FileUseCases |
| 49 | FileProvider | root-path "." (entire filesystem) | Scoped to external storage + app dirs | STATIC | file_paths.xml |
| 50 | Unit tests | ExampleUnitTest | Passes (trivial suite; no behavioral tests exist in repo) | PASS | testDebugUnitTest |
