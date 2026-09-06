# FINDINGS — normalized issue backlog (FM-XXX)
Severity: P0 data-loss/broken core · P1 major user-visible defect · P2 UX/consistency · P3 polish.
Status: OPEN → FIXED (see REGRESSION_MATRIX.md for verification). GitHub issues: NOT CREATED (no valid token provided; redacted). This file is the authoritative local backlog.

## P0 — Data loss / core operations broken
- **FM-001** Cut+Paste deletes source without copying when destination file exists (`FileExplorerViewModel.pasteClipboard` skips copy on `dest.exists()` then deletes source in CUT mode). No overwrite prompt. FIX: full copy semantics (copyRecursively for dirs), never delete unless every item copied, conflict policy dialog (Replace/Skip) on first collision, guard paste-into-own-subtree.
- **FM-002** Folder copy/move impossible: `File.copyTo` throws EISDIR on directories; swallowed. FIX: `copyRecursively(overwrite)` + progress; move = copy+delete with verification.
- **FM-003** Silent delete failures: `TrashManager.moveToTrash` uses `renameTo` (cross-volume fail); all 6 delete call sites ignore result map. FIX: copy+delete fallback across volumes; propagate failures to a shared UI error channel (snackbar); report partial failures with counts.
- **FM-004** Browser delete doesn't remove Room rows → duplicates/analyzer list trashed files until next rescan. FIX: route all deletes through shared pipeline that also updates DB.
- **FM-005** Duplicates VM deletes DB row BEFORE trash move succeeds (`FlatDuplicatesFileManagerVM.deleteFile` order inversion) + counts saved bytes that weren't. FIX: trash first, then DB, only count real savings.
- **FM-006** Trashed folders can never be purged: `File.delete()` fails on non-empty dirs (`emptyTrash`/`cleanupOldTrash`). FIX: `deleteRecursively()`.
- **FM-007** 1024× size inflation: DB stores bytes; 6 screens multiply by 1024 (FlatImages/Videos/Screenshots/Large/Dup pages, ImageOptimiser estimate). FIX: single `FileUtil.formatBytes`, delete ×1024.
- **FM-008** Optimiser writes KB into bytes column post-optimisation (`updateSizeAndMarkAsOptimised` gets length()/1024) corrupting DB unit contract. FIX: store bytes.

## P1 — Major defects
- **FM-101** Video player unusable: `hideController()`, REPEAT_MODE_ALL, cropped scaling → cannot pause/seek. FIX: ControllerVisible, once playback, FIT.
- **FM-102** Home storage card says "%s free of %s" but shows USED bytes. FIX: pass free bytes.
- **FM-103** "Large files" threshold = 5000 **bytes** (5KB) everywhere + "Large videos" actually lists ALL videos. FIX: thresholds ≥ meaningful (e.g. >100MB large files, >50MB videos/images) + fix query/title mismatch.
- **FM-104** navigateTo race: no job cancel/staleness guard → stale folder overwrite. FIX: track loadJob per path, apply only if current.
- **FM-105** Folder LruCache stores childCount=0 forever (cache never updated after async count). FIX: update cached list too; invalidate on paste/delete/rename.
- **FM-106** Main-thread I/O: properties `listFiles()` (VM.getItemDetails), Home StatFs in remember, APK thumbnail zip parse per item, viewer File.exists/length in composition, TrashPage dir listing in composition. FIX: move to IO/LaunchedEffect + states.
- **FM-107** Permission flow: SDK_INT order bug makes Android 13 granular branch unreachable; onboarding dead code; PermissionRequiredPage wraps its own MaterialTheme (ignores app dark mode). FIX: reorder checks, delete onboarding, inherit AppTheme.
- **FM-108** Share only sends first selected file. FIX: share all selected (EXTRA_STREAM multiple / share paths via FileProvider list).
- **FM-109** Undo exists only on duplicates screen; base VM sets flag but 4 pages never observe; WhatsApp override never populates. FIX: unified delete pipeline + undo snackbar everywhere.
- **FM-110** ZipBrowser: nested entries filtered out (header count lies); Retry button no-op; extract not supported (out of scope to add? — brief says preserve, not expand; keep read-only, fix filter+retry, show correct count).
- **FM-111** Trash filename restore mangles names containing "_" (`substringAfter("_")`). FIX: store/restore via records (already persisted), fallback uses first-underscore only as last resort — keep original name in record.
- **FM-112** WhatsAppCleaner scans pre-2021 path; modern WhatsApp under Android/media/com.whatsapp. FIX: check both roots. (Screen orphaned — see FM-201.)
- **FM-113** ImageOptimizer loses EXIF orientation; marks file optimised even when 0 bytes saved. FIX: copy EXIF matrix to output; skip marking when no savings; error surfacing.
- **FM-114** DB wiped on every launch-ish (clearAllTables + REPLACE on every permission re-check). FIX: ExistingWorkPolicy.KEEP + incremental scan (skip existing rows with matching size+time) — keeps checksums/isOptimised durable.
- **FM-115** Interval-select misfires: anchor from unordered Set firstOrNull; indexOf coerceAtLeast(0) selects from 0. FIX: anchor = first selected in display order; no-op when missing.
- **FM-116** Grid mode never scrolls to top on navigation (scrollState only on list). FIX: LazyGridState + LaunchedEffect(path).
- **FM-117** TextViewer UTF-8 only + full-file load OOM risk; truncation marker can split a multibyte char. FIX: stream remainder, safe decode (errors=replace), cap with dialog (keep 500KB initial).
- **FM-118** AudioPlayer: fake album art (Info icon), seekTo on every drag frame. FIX: local-only placeholder art w/ filename+mime, onValueChangeFinished seek. (Foreground service = feature expansion; out of scope.)
- **FM-119** SQL built by string interpolation (getFilesByMd5, HomeUseCases) — injection-ready pattern. FIX: parameterized queries for any value derived from data (md5), constants stay inlined.
- **FM-120** Drawer says "File Manager v1.0"; settings version hardcoded v1.3.0. FIX: BuildConfig.VERSION_NAME everywhere.
- **FM-121** Unbounded parallel recursion in countFiles/traverseDir (coroutine per dir). FIX: semaphore cap (e.g. 8) or sequential walk with batching.
- **FM-122** Search icon/pill on Home don't search (just open browser). FIX: make them a real search entry (global search over current index is a feature expansion — instead open browser with search focused; label honestly).
- **FM-123** partial-MD5 duplicates offered for deletion without full-hash confirmation. FIX: on delete-confirm for duplicates, verify full MD5 of members before trashing (cheap enough at confirm time), skip mismatched.
- **FM-124** StorageAnalyzer fake progress (×20 heuristic stalls at 99%), recent-files cap 200 mid-scan, dead 1h cache. FIX: honest indeterminate phase + count, rescan clears cache correctly (keep simple).

## P2 — UX / IA / terminology / a11y
- **FM-201** 5 orphaned screens (flat-images/videos/screenshots/large + WhatsApp) with working functionality = hidden features. DECISION: implement a **Media dedupe/hub**? NO — preserve, don't expand: integrate the 3 distinct capabilities into IA: (a) "Large files" → reachable from Analyzer suggestions + Home tools rename, (b) Screenshots/Images/Videos flat managers → replace unreachable-by-design, fold "clean by category" into existing Categories screens? — Simplest correct move: wire flat screens into Home Tools section (Clean hub) and keep WhatsApp cleaner reachable from tools; fix their title/query mismatches (FM-103). Actually per "no feature creep + fix discoverability": add them to Drawer TOOLS with honest names.
- **FM-202** Terminology: Trash/Recycle Bin/Bin → **Trash**; Music vs Audio → **Audio**; UK/US mixed → **US** (Optimize/Organize/Analyzer); "%d Duplicates" no plurals; three sort phrasings → wire enums to resources.
- **FM-203** ~89 dead strings (43 legacy + 46 onboarding + dead flat/sort/view keys); dead code: UpdateChecksumWorker, WorkerUIState, MediaItem, HomeUseCases, PdfViewerScreen, ApkInfoScreen, activity_main.xml, theme knobs showBreadcrumb/gridSpacing/outlinedCards, unused FileItemCompose imports, unused navController params. FIX: delete all; keep PdfViewer/ApkInfo? They're complete features that are better than system chooser — wiring them = restoring documented functionality (docs claim them). DECISION: wire PdfViewer + ApkInfo into dispatcher (fixes false advertising, low risk), else delete. Wire them.
- **FM-204** ~200 hardcoded English literals across 20 files. FIX: migrate to strings.xml (delete-confirm family, viewer screens, flat pages, VM-rendered labels via UiMessage pattern), plurals for counts.
- **FM-205** A11y: sub-48dp targets (viewer info/delete icons, home tool buttons 44dp, checkbox 40, 36dp search pill), non-localized CDs, "✓" text as check indicator, progress bar w/o semantics. FIX: IconButton/minimumInteractiveComponentSize, localized CDs, MenuItem checked state, progress semantics.
- **FM-206** Details vs Properties duplicate menu items. FIX: single "Details".
- **FM-207** Drawer section headers hardcoded; stale v1.0 subtitle; fake divider items. FIX: resources + BuildConfig + HorizontalDivider.
- **FM-208** Rename/create-folder failure silent (dialog stays open). FIX: inline dialog error text (exists / invalid name), validation of illegal chars.
- **FM-209** Sort/view mode not persisted (lost on exit). FIX: persist to prefs (behavior setting in Settings).
- **FM-210** Properties sheet on main thread + plain text. FIX: async load + redesigned sheet.
- **FM-211** No splash; launcher foreground is PNG (not adaptive-crisp). FIX: values-v31 splash theme + vector foreground + monochrome.
- **FM-212** Dark mode flash: window theme always light. FIX: apply dark window background via AppCompatDelegate or theme overlay on attach.
- **FM-213** MediaStoreCategory sort/view lost on rotation (remember not rememberSaveable). FIX: rememberSaveable + hoist to VM.
- **FM-214** FileProvider root-path "." exposes entire filesystem. FIX: scope to cache/external paths used (files-path + cache-path + external-path Download? keep minimal: external-files + cache).
- **FM-215** No error states on Flat/Optimiser/Trash/Duplicates/viewer screens. FIX: shared ErrorState + retry.
- **FM-216** Duplicates page auto-selects ALL copies on load — one tap = mass trash. FIX: keep auto-select (it is the feature) but delete confirm must show size+count clearly (already does) + undo (FM-109). Acceptable with undo everywhere.
- **FM-217** Empty-trash confirm lacks size; no per-item permanent delete. FIX: include size; add per-item remove (uses same pipeline).  — per-item permanent delete = small, matches existing TrashManager.empty? Keep: size only (avoid expansion).
- **FM-218** Settings lacks: nothing functional missing (only 2 real settings) — reorganize semantically + add nothing fake; version from BuildConfig; follow-system dark option = restoring documented behavior (strings/README claim it). DECISION: implement system-follow (DarkModeSetting gains SYSTEM) — restores advertised behavior, small change.

## P3 — Polish (folded into redesign)
- FM-301 unify 3 extension→kind tables (FileUtil single source). FM-302 remember icon computation. FM-303 shimmer ×3 → one component. FM-304 confirm dialogs ×4 → ConfirmDialog everywhere. FM-305 category enum ×2 → one. FM-306 MIME map ×2 → FileUtil. FM-307 LocalFilesRepo.fileAlreadyExists broken API (WHERE id=:md5) → delete. FM-308 routes interface→object. FM-309 zip double top bar → embedded content variant. FM-310 ExoPlayer seek polling loop breaks only on exception → structured loop.

## Cross-cutting accepted risks
- requestLegacyExternalStorage + MANAGE_EXTERNAL_STORAGE architecture kept (core product decision, Play-policy domain, not UI scope).
- fallbackToDestructiveMigration kept (v6 schema, single entity; changing = risk without test harness).
- Paging3 declared but unused: no regression impact.
