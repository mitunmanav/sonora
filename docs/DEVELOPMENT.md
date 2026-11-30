# Development and debugging

Start with the feature below. Follow its entry point to its owner and test;
search every caller before changing a shared class. This map does not imply
every platform behavior is covered on every TV.

## Feature map

Class paths start at `app/src/main/java/com/mitun/sonora/`, unless marked
`files-core` (`com/mitun/files/`).

| Feature | Entry points and implementation | Lifetime and verification |
|---|---|---|
| Home grid and focus | `HomeActivity`, `Grid`, `ui/AppTileView`, `ui/FocusGlassView` | Activity owns layout/input. `GridTest`; native `screens`/transition checks. |
| Installed apps/artwork | `HomeActivity.loadApps`, `AppRepository`, `AppChanges`, `AppOrdering` | Repository owns artwork cache/invalidation; Home binds results. Ordering/change JVM tests; native `apps`. |
| Wallpaper | `HomeActivity.applyWallpaper`, `ui/WallpaperLoader`, `ui/WallpaperCache` | Loader owns decode requests, full-image reuse and worker; release invalidates delivery, close stops worker. `WallpaperLoaderTest`; native `apps` cache race, `screens`/cache. |
| Wallpaper picker | `tools/Pickers`, `ui/ChoiceOverlay`, `ui/WallpaperPreview` | Preview owns one decode worker; picker alone saves the choice. Native `screens`/wallpaper checks cancel and both appearances. |
| Glass/backdrops | `HomeActivity.bakeGlass`, `ui/GlassLens`, `ui/BackdropView`, `ui/GlassDrawable` | Home owns baking lifetime/geometry; blur shared by key. Lens/blur JVM tests; native transition checks. |
| Search | `HomeActivity.openSearch`, `ui/SearchOverlay`, `ui/SearchKeyboard`, `AppSearch`, `SearchKeys` | Home attaches overlay; overlay owns input. Search/key JVM tests; native Home captures. |
| App switcher | `HomeActivity.openAppSwitcher`, `ui/AppSwitcherView`, `RecentApps` | Home rejects stale loads. Recent-app JVM tests; native Home checks. |
| Screensaver | `HomeActivity`, `dream/SonoraDreamService`, `ui/ScreensaverView`, `PhotoLoader`, `SaverTiming`, `SaverKeys`, `SceneChoice` | View owns visible timers/decoding. Timing/key/choice JVM tests and native `screensaver`. |
| Settings/navigation | `tools/ToolActivity`, `tools/SettingsPanel`, `ui/ScreenStack`, `ui/SettingRow`, `ui/Theme`, `Prefs` | Host owns stack; pages own work. Native `apps` identity check; native `screens`, both appearances. |
| Sound | `ui/ControlCenter`, `tools/QuickPanel`, `tools/SoundPanel` | Host refreshes actual media level. Native `sound`; fixed-volume behavior needs suitable hardware. |
| Sony Inputs | `HomeActivity.runControl`, `tools/QuickPanel`, `tools/ToolActivity.openInputs`, `tools/InputsPanel`, `tools/SonyTv`, `tools/SonyPairing`, `SonyInputs` | Panel owns requests/dialogs; leaving/stopping cancels. `SonyInputsTest`, native `inputs`; live checks require a dedicated TV window. |
| App management/debloat | `tools/AppPanel`, `tools/DebloatPanel`, `AppManager`, `PackageActions` | Panels own displayed state; system mutations keep confirmations. Native `apps`; screenshots do not verify destructive operations. |
| Setup/diagnostics | `tools/SetupGuide`, `tools/SetupWizard`, `tools/DebugPanel`, `SystemInfo` | Visible screens own bounded reads. Process results have request-specific identities. Native `screens`; read logs on demand. |
| Folder browsing | `files-core`: `FilesActivity`, `Places`, `FolderLoader`, `FileLogic` | Activity binds UI; loader owns requested/listed state and stale-result checks on the existing serial file worker. `FolderLoaderTest`, `FileLogicTest`; native Files captures. |
| File thumbnails | `files-core`: `Thumbnails`, `ItemCell` | Own decoder, 6 MiB cache and binding lifetime; LOW skips. Clear/close rejects late results. Native `apps` thumbnail checks. |
| File writes | `files-core`: `FilesActivity` jobs, `FileOps`, `Sheets` | Existing serial jobs/progress/cancellation. `FileOpsTest`; never infer write safety from screenshots. |
| Preview/open/share | `files-core`: `QuickLook`, `FilesProvider`; launcher `tools/ShareActivity`, `FileServer` | Preview owns decoder; visible Share screen owns server. `FileServerTest`, native Files/Share captures; preserve URI grants/path validation. |
| Host tooling | `scripts/deploy.sh`, `tv.sh`, `perf.sh`, `bench.py`, `startup.py` | Computer-side tools; Python tests. Measurement method: `scripts/perf-ab.md`. |

## Add or change a feature

1. Name the behavior and its existing owner. Reuse rows, pickers, navigation,
   themes and domain rules where they fit.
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

## Verification and evidence

Build/test in WSL with JDK 17; commands live in
[AGENTS.md](../AGENTS.md#build-and-test). Run narrow tests while working, then
both JVM suites and both release builds for shared refactors. Run script tests
for host-tool changes and the final baseline.

Compile `:app:assembleDebugAndroidTest` for native changes. To execute, follow
the target/test APK installation instructions in [README.md](../README.md#build).
The `apps` suite includes screen identity, wallpaper-cache race and thumbnail
lifetime checks. A compatible installed APK pair and a dedicated TV window are
required. Compilation alone is not a passing device test. Preserve user data
and return to Sonora Home.

Report exact checks/counts and failures. Separate measured behavior from compile
checks, review and untested hardware. Update this map when ownership changes;
follow docs-sync for session history, requirement status and perf evidence.
