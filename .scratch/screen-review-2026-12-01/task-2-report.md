# Task 2 report — harness fix and focused verification

Status: task 2 complete. Root acceptance was recorded in the prior progress
ledger; the separately named acceptance file was not retained. This is a
historical report, not a current controller/install-state assertion. Current
resume state is in [progress.md](progress.md).
All images were pulled before cleanup; generated exports were removed. Sole TV controller for this task. No production
source, build file, Git state or standalone Files change. Optimized Sonora
remains installed; only the test helper APK was rebuilt and installed.

## Inventory corrections made first

Read the real images before changing code:

- `app/build/split-verification-2026-12-01/exports/dark-app-options.png`
  shows `Miracast` with `Hide`: the system-app variant. User-app `Uninstall`
  menu is missing, not the system-app menu.
- `.../exports/dark-app-switcher.png` shows `No recent apps`. Empty/no-access
  is captured; populated recents is missing. No user recents were cleared.
- `.../manual-home-settings.png`, `.../manual-clock.png` and
  `.../manual-files-route.png` are counted as manual Home Screen, Clock and
  Tools → Files captures, distinct from incomplete automated Tools coverage.
- `inventory.md` now separates missing safe states, external OS screens,
  unavailable hardware and missing fixtures, and adds search
  alphabet/digits/focus, readable scrolled lower page portions, Aerials
  selection/options and Files dialog/error states.

## Exact code scope

Only `app/src/androidTest/java/com/mitun/sonora/ScreenCaptures.java`.
Diff: 198 insertions, 34 deletions. Methods changed or added:

- `run(...)`: replaced three named preference saves with a full snapshot of
  `getAll()`. `finally` restores changed keys with original type and removes
  keys added during the run. Covers `light`, `mode`, `reduce_motion`,
  `ss_clock`, `welcome` and any other touched key or absent-key state.
- `home(...)`: calls `test.setInTouchMode(false)` before launching Home, waits
  for a representative non-Settings tile, sets `ss_clock=0` (On tap), sends
  `DPAD_CENTER`, asserts the saver, captures `<theme>-saver-clock`, then sends
  `DPAD_UP` to wake. No app-private field or getter is used.
- `capture(...)`: bounded five-attempt acquisition. Each attempt checks host
  alive/not finishing/not destroyed, window present, decor attached and shown,
  then focus. A null bitmap or not-ready window is logged with category and
  attempt; the final attempt now still reports `SCREENSHOT_NULL` when the
  bitmap is null. Failure after the bound. All acquired bitmaps are recycled
  in `finally`, including when `checkHelp`, focus or export assertions throw.
- `windowReady()` new: accepts decor focus, or an active platform
  accessibility window whose package is the target package. The latter is
  needed for Inputs `AlertDialog` windows.
- `assertSaverClock()` new: platform-view proof that the focused, visible,
  near-full-screen view has content description `Screen Saver`.
- `appTile(...)`, `firstAppTile(...)`, `awaitHomeTileFocus()` new: traverses
  platform views, excludes `Settings`/`Search`, calls `requestFocus()` and
  waits at most 30 × 100 ms. No installed-app name is hard-coded.
- `putPreference(...)` new: typed restore helper.

Call sites accounted: `capture()` is called from `tools()`, `home()`,
`wallpaper()`, `transition()` and `files()`; all share the new acquisition
path. `run()` has one entry point, `DeviceChecks`, and owns all temporary
preference changes.

## Diagnosis and failed evidence kept

First Tools run after the initial fix reached the Inputs address dialog and
failed with four `WINDOW_NOT_READY` retries:
`app/build/screen-review-2026-12-01/tools-attempt1-failed.log`.
Platform evidence in `input-address-focus-evidence.txt` shows two Sonora
windows; `mCurrentFocus` moved to the dialog window `850df2f`, while the
activity decor window `267ebae` was obscured. Strict decor focus was therefore
wrong for owned dialogs, not a screenshot race.

First Home runs failed before a focused tile existed:
`home-attempt1-failed.log` (`No app options on focused tile`),
`home-attempt2-failed.log` (`No app options on app tile`) and the dark-home
image `dark-home-attempt2.png`. The diagnostic
`home-touchmode-diagnostic.log` recorded `HOMEFOCUS touchMode=true focus=none`.
`AppTileView` sets `setFocusableInTouchMode(false)`, so leftover touch mode
from earlier raw taps explains the missing focus. Raw taps stopped; all later
physical input used `scripts/tv.sh` `keys` with `APP=com.mitun.sonora`.

## Build and runs

Build in WSL with `ANDROID_HOME=/home/mitun/Android/Sdk`:

```
./gradlew :app:assembleDebugAndroidTest
```

Result: `BUILD SUCCESSFUL` after the final patch; logs
`app/build/screen-review-2026-12-01/androidtest-build2.log` through
`androidtest-build5.log`. Compiler note: deprecated API warning from
`AccessibilityNodeInfo.recycle`; no error. Installed test helper with
`adb install -r -t`. Optimized app signature stayed `36fd6bf9` and code path
stayed `/data/app/~~x_XUf7Iwbki4ukezpOg7qg==/com.mitun.sonora-Sq7j5IGuLuO7ni5amECH-g==`.

All runs used `-w -r`:

| Run | Command suffix | Result | Retries |
|---|---|---|---|
| Tools final | `-e check screens -e capture tools` | 106 captured, clipped 0, bad focus 0, `INSTRUMENTATION_CODE: -1` | 0 |
| Home final | `-e check screens -e capture home` | 18 captured, clipped 0, bad focus 0, `INSTRUMENTATION_CODE: -1` | 0 |
| Cleanup | `-e check screens -e capture cleanup` | Removed 137 generated exports, code `-1` | 0 |

Raw logs: `app/build/screen-review-2026-12-01/tools-after.log`,
`home-after.log`, `cleanup-after.log`. No `FAIL` and no missing label in the
two passing groups. All 124 labels in those logs have a local PNG in
`app/build/screen-review-2026-12-01/exports/`. The full audit and other old
groups were not rerun, as instructed.

## Image inspection

Opened as images, not inferred from names:

- `app/build/screen-review-2026-12-01/dark-saver-clock.png`: full-screen
  Ngorongoro scene; overlay bottom-left reads `8:48 AM`,
  `Ngorongoro, Tanzania`, `Tasha~visual · CC BY-SA 4.0`. Home grid is absent;
  saver stayed up.
- `app/build/screen-review-2026-12-01/light-saver-clock.png`: same scene and
  the same three overlay lines; saver stayed up.
- `app/build/screen-review-2026-12-01/final-home.png`: Sonora Home visible;
  Miracast tile focused. `dumpsys window` reported
  `mCurrentFocus=Window{ffdcc21 u0 com.mitun.sonora/com.mitun.sonora.HomeActivity}`
  and `mFocusedApp=...HomeActivity`.

## Artifacts

- `app/build/screen-review-2026-12-01/tools-after.log`, `home-after.log`,
  `cleanup-after.log`, `tools-attempt1-failed.log`,
  `home-attempt1-failed.log`, `home-attempt2-failed.log`,
  `home-touchmode-diagnostic.log`, `input-address-focus-evidence.txt`.
- `app/build/screen-review-2026-12-01/androidtest-build2.log` … `build5.log`.
- `app/build/screen-review-2026-12-01/exports/` — 124 passing-group images.
- `app/build/screen-review-2026-12-01/dark-saver-clock.png`,
  `light-saver-clock.png`, `final-home.png`, `manual-control-center.png`,
  `manual-input-address-dialog.png`, `dark-home-attempt2.png`.

## Limits

- No full audit, Files, Wallpaper or Transition rerun; Task 1 evidence for
  those groups is unchanged.
- Only the saver-clock and a few representative images were visually reviewed
  in this task; a passing log plus an exported image is not a visual finding.
- Preference restoration is implemented and applied, but the optimized app is
  not debuggable, so direct on-device readback of private `shared_prefs` was
  not possible.
- Blocked states from `inventory.md` remain blocked. Missing safe fixtures
  and additional visual states await root authorization.
- No Git commit, reset, push, branch or production UI change.
