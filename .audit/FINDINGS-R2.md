# FINDINGS R2 — Second-pass audit (evidence-based, current tree @ ec15920)

Scope: 8 priorities from the R2 brief. Every finding verified by reading code, not assumed.

---

## FM-301 (P0) — Folder Organizer does not organize anything
**Evidence:** `FolderOrganiserViewModel.kt` / `FolderOrganiserScreen.kt` — the screen lists files,
sorts them, and toggles a "Group by type" display. There is NO category selection, NO move
operation, NO organize action, NO progress/result reporting. `FileOperations.move` is never
referenced.
**Root cause:** previous iteration rebuilt the screen as a viewer; the organizing workflow
described in the product brief (select folder → select categories → scan → move → report) was
never implemented.
**Expected:** real workflow — categories → preview plan → organized moves with collision
handling → progress → results. Cancellable, partial-failure aware.
**Acceptance:** files actually move into category subfolders; report shows moved/skipped/failed;
cancel works; repeated runs are idempotent (files already organized are skipped).

## FM-302 (P0) — Folder Organizer is undiscoverable
**Evidence:** only entry point = browser overflow menu item "Organize" (`FileBrowserScreen.kt`
BreadcrumbTopBar dropdown). Not in drawer (16 items, none is organizer), not in home Tools grid
(4 tiles), not in Settings (5 rows, no organizer).
**Fix:** add organizer to drawer Tools, home Tools grid, and Settings Tools group.

## FM-303 (P1) — Settings is a stub
**Evidence:** `SettingsPage.kt` contains exactly: Dark mode, App theme, About blurb, Privacy
policy, Version. No browsing behavior settings, no tool access.
**Fix:** rebuild IA — Appearance (Dark mode, Theme), Browsing (Default view, Show hidden files —
wired to the real prefs the browser reads), Tools (Folder Organizer + shortcuts), About
(About/Privacy/Version). Every row answers "what happens if I change this".

## FM-304 (P0) — Search cannot find anything outside the current folder
**Evidence:** `FileExplorerViewModel.displayItems` = `items.filter { it.name.contains(query) }`
where `items` is the current directory listing only. No recursive scan exists anywhere in the
codebase (verified: no other search implementation).
**Root cause:** search is a list filter, not a search engine.
**Fix:** implement a real cancellable engine (background dispatcher, stale-query protection,
result cap, progress) with an explicit scope model:
- Browser search: "This folder" (recursive) default + "Everywhere" toggle
- Home/drawer search: opens browser at storage root, search active, scope = Everywhere
Consistent semantics everywhere; no dead scope states.

## FM-305 (P0) — Home search entry lands on an error screen
**Evidence:** `Router.kt` navigates `$EXPLORER?path=&search=true` → `path` argument = ""
(empty string, not null) → `initWithNavPath("")` passes the not-null check → `navigateTo("")`
→ `File("")` does not exist → IllegalArgumentException → error state "Directory not found: ".
**Root cause:** empty-string path is not normalized to storage root.
**Fix:** normalize blank initialPath → root; unit-test the normalization helper.

## FM-306 (P1) — Drawer Clean/Tools labels are misleading
**Evidence:** "Videos" label used twice (Categories section + Clean section);
"Screenshots" (a category name) used for the screenshot cleaner; "Duplicates" could be a
category name. Routes themselves are wired correctly (verified against Router.kt).
**Fix:** action-oriented cleaner labels ("Duplicate cleaner", "Screenshot cleaner",
"Video cleaner", "Large files", "WhatsApp cleaner") + tool labels; add "Search files" and
"Folder organizer" entries.

## FM-307 (P1) — Logo is the banned generic-folder pattern
**Evidence:** `ic_launcher_foreground.xml` = white folder silhouette + amber chevron on indigo
gradient. Exactly matches the brief's rejection list ("like a generic folder").
**Fix:** new brand mark (stacked-sheets concept, not a folder), implemented as adaptive
foreground/background/monochrome vectors + regenerated density PNGs + splash.

## FM-308 (P1) — No regression coverage for the fixed subsystems
**Fix:** pure-logic modules designed for testability + JUnit tests:
search engine (nested dirs, case, extension tokens, cancellation, stale query, caps),
organizer planner (classification, destinations, collisions, idempotency),
path normalization.

## Verified-WORKING (no action)
- Copy/cut/paste pipeline (conflict dialog, safe move semantics) — code path verified.
- Delete→Trash→Undo pipeline in browser + cleaners (TrashManager).
- WhatsApp cleaner roots (modern Android/media + legacy) + recursive scan + undo.
- Drawer routes: every drawer item maps to a registered route (verified against Router.kt).
- Storage analyzer, image optimiser, trash screens exist and are wired.
