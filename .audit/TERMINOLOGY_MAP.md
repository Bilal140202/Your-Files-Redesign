# TERMINOLOGY_MAP (user-facing vocabulary, unified)

Rule: user intent language, US English, sentence case, one concept = one word.

| Current (where) | Actual function | Problem | NEW |
|---|---|---|---|
| Recycle Bin / Trash / Bin / "Move to Bin" (home, drawer, dialogs) | Soft-delete w/ 30-day restore | 3 names, mixed in one sentence | **Trash** / "Move to Trash" |
| Music (home, drawer, categories) | Audio bucket | Analyzer says "Audio" | **Audio** |
| Optimise / Image Optimiser (UK) | JPEG recompress | US elsewhere | **Optimize / Image Optimizer** |
| Organise / Organiser (UK) | Sort & group view | | **Organize / Organizer** |
| Cleaner (home tool → duplicates) | Duplicate cleaner | Vague | **Duplicates** |
| Analyzer (home tool) | Storage usage breakdown | OK | **Storage** (title: "Storage analyzer" kept? — keep "Storage analyzer") |
| Recycle Bin tool label | Trash browser | | **Trash** |
| "Select Interval" (CD) | Range select | Jargon | **Select range** |
| "View" (view-mode CD) | List/grid toggle | Vague | **Toggle layout** |
| "Large videos" screen listing ALL videos | video cleaner | Lie | **Videos** (honest) or filter ≥50MB; DECISION: title "Videos", no fake "large" |
| "Large images" (>5KB) | image cleaner | Threshold meaningless | **Images** w/ size>1MB filter; title "Images" |
| "Large files" (>5KB) | files cleaner | | **Large files** w/ >10MB filter (honest threshold) |
| "Properties" + "Details" (browser menu, identical) | file info | Duplicate items | **Details** (single) |
| "Home" fake search pill | opens browser | Affordance lie | Real search field look → navigates to browser search; labeled "Search your files" |
| "Internal Storage"/"SD Card" breadcrumbs (VM hardcoded EN) | nav | Untranslated | resource strings |
| Sort "Size (small first)" vs "(smallest first)" vs "(Largest)" | sort | 3 phrasings | Size (smallest first) / Size (largest first) / Name (A–Z) / Name (Z–A) / Newest first / Oldest first / Type (A–Z) / Type (Z–A) |
| "File Manager v1.0" (drawer) | brand | stale | "Version 1.3.0" via BuildConfig |
| "Your Files v1.3.0" (settings) | version | hardcoded | "Version %s" |
| BROWSE/CATEGORIES/TOOLS/GENERAL (drawer) | sections | hardcoded | Browse / Categories / Tools / General (resources) |
| "Found So Far" etc | scanning | Title case | sentence case |
| "Empty" (trash button) | empty trash | ambiguous | "Empty Trash" |
| ApkInfo "Min SDK/Target SDK" | tech jargon | | "Requires Android %d+" |
| onboarding_* (46 keys), legacy funnel (~43 keys) | dead | | DELETE |

Localization: add all missing keys to ja/ko/zh-CN (155 keys each) — machine-quality translations acceptable baseline, `app_name` stays "Your Files" in all locales (brand).
