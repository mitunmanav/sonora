# Development and debugging

Start with the feature below. Follow its entry point to its owner and test;
search every caller before changing a shared class. This map does not imply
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
  Both installable apps use versionCode 2 and versionName 1.1 here.

The 2026-12-01 cleanup is local only. GitHub still uses `master`; remote branches,
CI and Pages triggers stay as they are. `main` tracks `origin/master` for that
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
| Home grid and focus | `HomeActivity`, `HomeLayout`, `HomeGrid`, `HomeScroll`, `HomeInput`, `HomeArrange`, `Grid`, `ui/AppTileView`, `ui/FocusGlassView` | Activity owns lifecycle and shared hooks; controllers own their part. `GridTest`; native `screens`/transition checks. |
| Installed apps/artwork | `HomeGrid.loadApps`, `AppRepository`, `AppChanges`, `AppOrdering` | Repository owns artwork cache/invalidation; Home binds results. Ordering/change JVM tests; native `apps`. |
| Wallpaper | `HomeBackdrop.applyWallpaper`, `ui/WallpaperLoader`, `ui/WallpaperCache` | Loader owns decode requests, full-image reuse and worker; release invalidates delivery, close stops worker. `WallpaperLoaderTest`; native `apps` cache race, `screens`/cache. |
| Wallpaper picker | `tools/Pickers`, `ui/ChoiceOverlay`, `ui/WallpaperPreview` | Preview owns one decode worker; picker alone saves the choice. Native `screens`/wallpaper checks cancel and both appearances. |
| Glass/backdrops | `HomeBackdrop.bakeGlass`, `ui/GlassLens`, `ui/BackdropView`, `ui/GlassDrawable` | Home owns baking lifetime/geometry; blur shared by key. Lens/blur JVM tests; native transition checks. |
| Search | `HomeOverlays.openSearch`, `ui/SearchOverlay`, `ui/SearchKeyboard`, `AppSearch`, `SearchKeys` | Home attaches overlay; overlay owns input. Search/key JVM tests; native Home captures. |
| App switcher | `HomeOverlays.openAppSwitcher`, `ui/AppSwitcherView`, `RecentApps` | Home rejects stale loads. Recent-app JVM tests; native Home checks. |
| Screensaver | `HomeScreensaver`, `dream/SonoraDreamService`, `ui/ScreensaverView`, `PhotoLoader`, `SaverTiming`, `SaverKeys`, `SceneChoice` | View owns visible timers/decoding. Timing/key/choice JVM tests and native `screensaver`. |
| Settings/navigation | `tools/ToolActivity`, `tools/SettingsPanel`, `ui/ScreenStack`, `ui/SettingRow`, `ui/Theme`, `Prefs` | Host owns stack; pages own work. Native `apps` identity check; native `screens`, both appearances. |
| Sound | `ui/ControlCenter`, `tools/QuickPanel`, `tools/SoundPanel` | Host refreshes actual media level. Native `sound`; fixed-volume behavior needs suitable hardware. |
| Sony Inputs | `HomeOverlays.runControl`, `tools/QuickPanel`, `tools/ToolActivity.openInputs`, `tools/InputsPanel`, `tools/SonyTv`, `tools/SonyPairing`, `SonyInputs` | Panel owns requests/dialogs; leaving/stopping cancels. `SonyInputsTest`, native `inputs`; live checks require a dedicated TV window. |
| App management/debloat | `tools/AppPanel`, `tools/DebloatPanel`, `AppManager`, `PackageActions` | Panels own displayed state; system mutations keep confirmations. Native `apps`; screenshots do not verify destructive operations. |
| Setup/diagnostics | `tools/SetupGuide`, `tools/SetupWizard`, `tools/DebugPanel`, `SystemInfo` | Visible screens own bounded reads. Process results have request-specific identities. Native `screens`; read logs on demand. |
| Folder browsing | `files-core`: `FilesActivity`, `FilesBrowser`, `FilesWindow`, `FilesSidebar`, `FilesKeys`, `FilesItemAdapter`, `Places`, `FolderLoader`, `FileLogic` | Activity owns lifecycle and shared hooks; controllers own their part. Loader owns requested/listed state and stale-result checks on the existing serial file worker. `FolderLoaderTest`, `FileLogicTest`; native Files captures. |
| File thumbnails | `files-core`: `Thumbnails`, `ItemCell` | Own decoder, 6 MiB cache and binding lifetime; LOW skips. Clear/close rejects late results. Native `apps` thumbnail checks. |
| File writes | `files-core`: `FilesEdits`, `FileOps`, `Sheets` | Existing serial jobs/progress/cancellation. `FileOpsTest`; never infer write safety from screenshots. |
| Preview/open/share | `files-core`: `FilesMenus`, `QuickLook`, `FilesProvider`; launcher `tools/ShareActivity`, `FileServer` | Preview owns decoder; visible Share screen owns server. `FileServerTest`, native Files/Share captures; preserve URI grants/path validation. |
| Host tooling | `scripts/deploy.sh`, `tv.sh`, `perf.sh`, `bench.py`, `startup.py` | Computer-side tools; Python tests. Measurement method: `scripts/perf-ab.md`. |

## Add or change a feature

These are working rules. The research note explains their testing rationale;
the roadmap and tickets describe work, not exceptions to these rules.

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

## Testing rules

### Select the test by the failure it must catch

| Behavior under test | Required approach |
|---|---|
| Pure rules, parsing, ordering and boundary inputs | Local JUnit4 through the feature's callable behavior. |
| Filesystem/protocol behavior or collaborating pure components | Focused JVM integration test using temporary files or loopback sockets where those real boundaries matter. |
| Android lifecycle, main-thread delivery, views, D-pad focus, Back and permissions | Focused native device check; local logic tests alone do not prove framework behavior. |
| Routes across screens/features | A small representative journey checking actual destination, result and return. |
| Appearance, rendering speed or hardware capability | Separate visual/performance/device evidence matching the claim; screenshot presence alone is insufficient. |

Use the smallest scope that detects the failure. Reuse the nearest suite rather
than repeating the same contract in several layers. Keep broader checks when
they catch a distinct integration/platform failure. No fixed test-count,
coverage-percentage or layer-ratio target replaces behavior coverage.

### Write tests around contracts

- Name the condition and expected result. Keep setup, action and assertions
  readable; group assertions for one outcome and split unrelated scenarios.
- For non-trivial logic, cover the ordinary result and relevant boundaries,
  failures/recovery, cancellation, lifetime and side effects. Record hardware
  cases that cannot be reproduced. Trivial forwarding or framework behavior
  alone does not justify a new unit test.
- Assert exact meaningful results and preserved state, not merely non-null/no
  crash. For writes, check contents and source/destination safety; for Cancel,
  check that saved settings stayed unchanged.
- Exercise the supported behavior boundary. Inspect internal details only when
  they are themselves a contract, such as bounded work/cache size. Keep debug
  reflection fixtures isolated; optimized routes must survive R8 renaming.
- Use small explicit fixtures and existing controllable dependencies. Named
  JUnit4 parameter cases suit repeated input/output rules; do not add a generic
  fixture framework or dependency for a few cases.
- For a bug fix, reproduce the defect in the nearest test before fixing it
  where feasible. Record why reproduction was unavailable. A regression check
  must distinguish the broken behavior from the correction.

### Make asynchronous tests deterministic and safe

- Hold/release worker and delivery tasks to force replacement, late completion,
  release and close. Assert obsolete results are rejected at publication, not
  only when computation starts. Retain a real-worker check where locking or
  termination is the behavior being tested.
- Wait for completion signals or named observable states. Read Android UI state
  on main; queue idle alone does not prove a background worker finished. Use
  bounded, moderate polling only where a suitable signal is unavailable.
- Preserve delays that are intentional input, such as a double-press interval.
  Replace arbitrary readiness sleeps with completion checks. Timeouts protect
  against hangs; speed claims need separate optimized-build measurements.
- Propagate worker/main-thread failures to the test reporter. Release held work,
  close sockets/workers and restore touched state in teardown/finally, including
  failing runs. Use disposable files, never owner files or real credentials.
- A targeted transient screenshot-acquisition retry may remain bounded and
  visible. Do not rerun a failing assertion until it passes, suppress failures
  or weaken expectations to make the suite faster.
- Report failure, unsupported/blocked and intentional skip distinctly. Native
  runs require expected PASS results and no FAIL/crash/unknown-suite result;
  an adb command's successful exit alone is not test success.

## Verification and evidence

For sources and examples behind the testing rules, read
[efficient Java Android testing](research/JAVA-ANDROID-TESTING-2026-12-01.md).

Run the narrow relevant test while editing. Before claiming completion, select
the required checks by changed behavior:

| Change | Completion checks |
|---|---|
| Android production code or shared refactor | Both JVM suites and both release builds; relevant native behavior checks for affected platform paths. |
| JVM tests only | Changed suite/module; both JVM suites when shared test support or cross-module behavior is affected. |
| Native harness/fixtures | Build the helper and compatible target; execute affected groups on the stated device/build. Compilation alone leaves device verification open. |
| Host scripts | Python script suite; Android checks too if Android source changed. |
| Documentation only | Current local links/anchors, factual consistency and diff whitespace; no app build solely for prose. |
| Full release baseline | Both JVM suites, both release builds, Python script suite and agreed native/device release checks; list missing hardware evidence explicitly. |

Required check unavailable or failing: report the exact limitation and remaining
work; do not label the affected behavior verified. Once appropriate checks pass,
repeat/broaden only for a new change, failure or unresolved concern. Test-efficiency
work must retain the same contracts and compare execution time separately from
Gradle startup/build time before claiming a speedup.

Build/test in WSL with JDK 17; commands live in
[AGENTS.md](../AGENTS.md#build-and-test).

Compile `:app:assembleDebugAndroidTest` for native changes. To execute, follow
the target/test APK installation instructions in [README.md](../README.md#build).
The `apps` suite includes screen identity, wallpaper-cache race and thumbnail
lifetime checks. A compatible installed APK pair and a dedicated TV window are
required. Compilation alone is not a passing device test. Preserve user data
and return to Sonora Home.

### Finish and commit

1. Review the final diff and affected callers for correctness, user-data safety
   and unnecessary changes. Keep failures and unsupported cases visible.
2. Report exact commands, counts, failures/skips, device/build and unrun checks.
   Separate measured behavior from compilation, source review and hardware gaps.
3. Follow docs-sync: update current ownership/requirements, append the session
   log and record any actual measurements. Retire finished/superseded tickets
   after recording their outcome; repair current links.
4. Commit one coherent change with its tests/docs. State dependencies and data
   compatibility/removal limits; keep refactors and unrelated features separate.
   Follow [rollback rules](plans/V1.1.md#commits-and-rollback); reverting source
   does not restore user data or undo device actions.
5. Check final Git status. Leave work committed or explicitly account for each
   remaining change. Push, publish, merge or deploy only within the owner's
   requested scope.
