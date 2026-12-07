# Development and debugging

Start with the feature below. Follow its entry point to its owner and test;
search every caller before changing a shared class. Test design and verification
live in [Testing](TESTING.md); document upkeep lives in
[Documentation management](DOCUMENTATION.md). This map does not imply
every platform behavior is covered on every TV.

For the current feature inventory, open requirements, planned additions and
commit/rollback boundaries, start with the [v1.1 work map](plans/V1.1.md).
This file owns implementation locations and development workflows; the work
map links to the tickets rather than replacing their status.
The [open-effort index](../.scratch/README.md) distinguishes remaining work from
historical evidence. Read a handoff as a saved state, then re-establish current
build/device/controller state before resuming it.

## Local versions

This workspace has two local branches:

- `main`: version 1.0 at `b67189d`, the committed baseline before consolidation.
- `codex/v1.1`: version 1.1, containing the formerly loose Home/Files controller
  splits, launch/accessibility cleanup and unfinished screen-capture work.
  Launcher and standalone Files use versionCode 2 and versionName 1.1 here.
  The separate phone project is version 0.1; see [its guide](../companion/README.md).

The 2026-12-01 cleanup was local only. Owner authorised pushing `codex/v1.1`
on 2026-12-03. GitHub still uses `master`; CI and Pages triggers stay as they are.
`main` tracks `origin/master` for that
reason. Do new work on `codex/v1.1`; do not merge it into the version 1 baseline
as part of workspace cleanup.

Old local branch/tag histories and the pre-cleanup working files are recoverable
from `D:/Workspaces/backups/sonora-before-v1.1-20261201/`. Its `history.bundle`
contains all original refs; `workspace.tar` contains tracked and untracked files.
Retired scratch material lives beside them. Measured evidence, current owner
requirements and unfinished screen-review records remain in this workspace.

## Feature map

Class paths start at `app/src/main/java/com/mitun/sonora/`, unless marked
`files-core` (`com/mitun/files/`).

| Feature | Entry points and implementation | Lifetime and verification |
|---|---|---|
| Home grid and focus | `HomeActivity`, `HomeLayout`, `HomeGrid`, `HomeScroll`, `GridRowSpacing`, `HomeInput`, `HomeFocus`, `HomeArrange`, `Grid`, `ui/AppTileView`, `ui/FocusGlassView` | Activity owns lifecycle and shared hooks; controllers own their part. `HomeInput` applies Android focus; `HomeFocus` owns D-pad decisions. `HomeFocusTest`, `GridTest`, `GridRowSpacingTest`; native `screens`/transition checks. |
| Installed apps/artwork | `HomeGrid.loadApps`, `AppRepository`, `AppChanges`, `AppOrdering` | Repository owns artwork cache/invalidation; Home binds results. Ordering/change JVM tests; native `apps`. |
| Back press lifetime | `BackPress`, `HomeInput`, `HomeActivity`, `ToolActivity`, `ShareActivity` | Each window clears its own tracked press at focus loss. Only a matching device release can navigate. | `BackPressTest`; native `apps` check for Home Search. |
| Wallpaper | `HomeBackdrop.applyWallpaper`, `ui/WallpaperLoader`, `ui/WallpaperCache` | Loader owns decode requests, full-image reuse and worker; release invalidates delivery, close stops worker. `WallpaperLoaderTest`; native `apps` cache race, `screens`/cache. |
| Wallpaper picker | `tools/Pickers`, `ui/ChoiceOverlay`, `ui/WallpaperPreview` | Preview owns one decode worker; picker alone saves the choice. Native `screens`/wallpaper checks cancel and both appearances. |
| Glass/backdrops | `HomeBackdrop.bakeGlass`, `ui/GlassLens`, `ui/BackdropView`, `ui/GlassDrawable`, `ui/Motion`, `ui/Spring` | `Spring` owns frame physics; `Motion` publishes one property value per track. Home owns baking lifetime/geometry; blur shared by key. Lens/blur JVM tests; native transition checks. |
| Search | `HomeOverlays.openSearch`, `ui/SearchOverlay`, `ui/SearchKeyboard`, `AppSearch`, `SearchKeys` | Home attaches overlay; overlay owns input and an `AppSearch.Index` snapshot. Search/key JVM tests; native Home captures. |
| App switcher | `HomeOverlays.openAppSwitcher`, `ui/AppSwitcherView`, `RecentApps` | Home rejects stale loads. Recent-app JVM tests; native Home checks. |
| Screensaver | `HomeScreensaver`, `dream/SonoraDreamService`, `ui/ScreensaverView`, `PhotoLoader`, `SaverTiming`, `SaverKeys`, `SceneChoice` | View owns visible timers/decoding. Timing/key/choice JVM tests and native `screensaver`. |
| Settings/navigation | `tools/ToolActivity`, `tools/SettingsPanel`, `ui/ScreenStack`, `ui/SettingRow`, `ui/Theme`, `Prefs` | Host owns stack; pages own work. Native `apps` identity check; native `screens`, both appearances. |
| Sound | `ui/ControlCenter`, `tools/QuickPanel`, `tools/SoundPanel` | Host refreshes actual media level. Native `sound`; fixed-volume behavior needs suitable hardware. |
| Sony Inputs | `HomeOverlays.runControl`, `tools/QuickPanel`, `tools/ToolActivity.openInputs`, `tools/InputsPanel`, `tools/SonyTv`, `tools/SonyPairing`, `SonyInputs` | Panel owns requests/dialogs; leaving/stopping cancels. `SonyInputsTest`, native `inputs`; live checks require a dedicated TV window. |
| Phone companion bridge | `tools/QuickPanel`, `tools/CompanionPanel`, `CompanionAccess`, `CompanionSession`, `CompanionProvider`, `CompanionConfiguration`; Home/Tool lifecycle and `ui/SearchOverlay.setQuery` | Launcher owns visible opt-in, shell UID + DUMP permission gate, bounded configuration and publication guards. No listener. Configuration/session JVM tests exist; live TV behavior remains unverified. |
| Phone companion app | Separate `companion/` project: `MainActivity`, feature pages, `AdbClient`, `ConnectionTunnel`, `Identity`, `Commands`, `TvApps`, `AdbSync`, `TvFiles`, `SonoraClient`, `History` | Phone feature owners keep bounded work, cancellation and foreground cleanup. Own Gradle build/dependencies; no launcher module dependency. [Ownership and limits](../companion/README.md); [current effort](../.scratch/phone-companion/spec.md). Standalone host checks are separate; device checks remain off. |
| App management/debloat | `tools/AppPanel`, `tools/DebloatPanel`, `AppManager`, `PackageActions` | Panels own displayed state; system mutations keep confirmations. Native `apps`; screenshots do not verify destructive operations. |
| Setup/diagnostics | `tools/SetupGuide`, `tools/SetupWizard`, `tools/DebugPanel`, `SystemInfo` | Visible screens own bounded reads. Process results have request-specific identities. Native `screens`; read logs on demand. |
| Folder browsing | `files-core`: `FilesActivity`, `FilesBrowser`, `FilesWindow`, `FilesSidebar`, `FilesKeys`, `FilesItemAdapter`, `Places`, `FolderLoader`, `FolderSelections`, `FileLogic` | `FolderSelections` owns bounded selection memory. Activity owns lifecycle and shared hooks; controllers own their part. Loader owns requested/listed state and stale-result checks on the existing serial file worker. `FolderLoaderTest`, `FolderSelectionsTest`, `FileLogicTest`; native Files captures. |
| File thumbnails | `files-core`: `Thumbnails`, `ItemCell` | Own decoder, 6 MiB cache and binding lifetime; LOW skips. Clear/close rejects late results. Native `apps` thumbnail checks. |
| File writes | `files-core`: `FilesEdits`, `FileOps`, `ZipOps`, `Sheets` | Serial jobs and cancellation. ZIP creates an exclusive output and removes it after failure or cancel. Archives are limited to 20,000 entries, 64 levels and 8 GiB uncompressed. Check `FileOpsTest`, `ZipOpsTest` and the native flow. |
| Find, pin and checksum | `files-core`: `FilesMenus`, `FilesSidebar`, `FileSearch`, `FileBookmarks`, `FileDigest` | Scan and hash off main. The active sheet owns publication and cancels work when Files stops. Use focused host tests and the native menu flow. |
| Preview/open/share | `files-core`: `FilesMenus`, `QuickLook`, `FilesProvider`; launcher `tools/ShareActivity`, `FileServer` | Preview owns decoder; visible Share screen owns server. `FileServerTest`, native Files/Share captures; preserve URI grants/path validation. |
| Host tooling | `scripts/deploy.sh`, `tv.sh`, `perf.sh`, `bench.py`, `startup.py` | Computer-side tools; Python tests. Measurement method: `scripts/perf-ab.md`. |

## Add or change a feature

Start a non-trivial change from the [feature brief](templates/FEATURE.md).
The roadmap and tickets describe work, not exceptions to these rules.
Use [Testing](TESTING.md) for test design and completion checks.

1. Name the behavior and its existing owner. Reuse rows, pickers, navigation,
   themes and domain rules where they fit. For non-trivial work, record expected
   behavior, affected callers, acceptance checks and data/rollback implications
   in the existing ticket or effort before implementation. A small correction
   needs a clear description, not a new planning document.
2. Put rules outside the Activity. Keep expensive operations and request lifetime
   with their feature; the Activity binds results and routes input.
3. Give guarded pages an owner with `pushSettings(owner, title, rows)`. Check
   `isTop(owner)` on publication. Visible titles are presentation.
4. For a tool page, update the host route, opening row/Control Center action,
   glyph and lifecycle hooks where needed. These few explicit routes do not
   need a feature registry or plugin framework.
5. Extend the nearest behavior test. Hold and release work to reproduce an old
   result arriving after replacement or shutdown. Inject an operation only
   where a real test needs control; keep test constructors package-private.
6. Check LOW, API 23, dark/light, Back/focus, memory release and denied capability.
   Platform pixels/input need native checks.

Keep the change limited to its stated behavior. Separate unrelated cleanup and
behavior-preserving refactors from feature changes. Add a seam or abstraction
only when the actual behavior/test needs it; retain current modules and owners.

## Remove a feature

Search class names, routes, preference keys, labels, resources and manifest
entries across source, tests, docs and scripts. Remove opening routes/callbacks,
then implementation, tests and owned assets. Retain shared symbols/resources/
permissions until every other caller is accounted for.

For example, removing Inputs reaches Control Center and Home routing, Quick
settings, ToolActivity lifecycle/glyph, Sony classes/checks, pairing storage and
docs. Share also needs `INTERNET`, so that permission stays. Cleartext client
traffic is a separate manifest decision. State whether old settings remain
harmless or need migration; never wipe unrelated preferences or user files.

## Debug a failure

1. Record device, tier, build, appearance, exact keys and expected/actual result.
   Decide whether the failure is a rule, platform capability, focus/render or
   timing/performance problem.
2. Run the narrow JVM test first. For races, force the completion order; a
   passing fast run does not prove stale delivery is fixed.
3. App discovery/wallpaper failures use the `Sonora` log tag; Files failures use
   `SonoraFiles`. Log fixed operation names and categories/exception classes,
   never paths, filenames, URIs, server bodies, cookies or PINs. Expected cache
   misses and cancelled/stale work stay quiet.
4. In a dedicated device window, read bounded logs:
   `adb logcat -d -v time -t 200 Sonora:W SonoraFiles:W '*:S'`.
   DebugPanel also exposes the app log on demand. Device permissions can limit it.
5. Fix the owner once and check callers/lifetime edges. Use `scripts/startup.py`
   for startup evidence and `perf` for measurement. Debug timings do not
   establish production performance.

## Finish and commit

1. Review the final diff and affected callers for correctness, user-data safety
   and unnecessary changes. Keep failures and unsupported cases visible.
2. Report exact commands, counts, failures/skips, device/build and unrun checks.
   Separate measured behavior from compilation, source review and hardware gaps.
3. Complete [documentation upkeep](DOCUMENTATION.md#checklist-before-finishing)
   through docs-sync. Keep current facts and append-only history in their owners.
4. Commit one coherent change with its tests/docs. State dependencies and data
   compatibility/removal limits; keep refactors and unrelated features separate.
   Follow [rollback rules](plans/V1.1.md#commits-and-rollback); reverting source
   does not restore user data or undo device actions.
5. Check final Git status. Leave work committed or explicitly account for each
   remaining change. Push, publish, merge or deploy only within the owner's
   requested scope.
