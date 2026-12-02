# Sonora screen-capture inventory — 2026-12-01

Current offline reconciliation: [2026-12-02 report](screen-review.md),
[image ledger](captures.csv) and [coverage gaps](coverage-gaps.csv). The tables
below are historical and must not override those reviewed results.

Historical task-1 snapshot. Later corrections and remaining groups are in
[progress.md](progress.md); follow [plan.md](plan.md) for resumption. This table
does not imply its original gaps are all still current or newly verified.

Task 1 only. No source edit, build, device command, TV control or Git mutation.
This file maps routes to distinct reachable visual states and to the capture
labels that already have evidence. A label counts as captured only when both
the instrumentation log and an exported image exist. Visual review of images is
out of scope here; only `manual-clock.png` was opened to prove image access.

## Evidence used

- `AGENTS.md`, `docs/DEVELOPMENT.md` — ownership and verification rules.
- Route owners read: `tools/ToolActivity`, `tools/SettingsPanel`,
  `tools/SettingsHomeView`, `tools/ToolsPanel`, `tools/QuickPanel`,
  `tools/SetupWizard`, `tools/DebugPanel`, `tools/AppPanel`,
  `tools/DebloatPanel`, `tools/InputsPanel`, `tools/ShareActivity`,
  `HomeOverlays`, `HomeAppActions`, `HomeScreensaver`, `SaverKeys`, `Prefs`,
  `files-core` `FilesMenus` and `FilesWindow`, and `androidTest/.../ScreenCaptures`.
- Logs/images: `app/build/split-verification-2026-12-01/screens-*.log`,
  `screensaver.log`, `apps.log`, `inputs.log`, `sound.log`, `exports/`, and the
  manual route images.

### Image-access proof and corrections from real images

Opened as images, not inferred from names:

- `manual-clock.png`: page title `Clock`; three settings rows on the right.
  Focused row is the white pill `24-hour clock` with value `Off`; below it
  `Show the date` and `Show seconds` are dark rows, each `Off`. Technical-mode
  Clock settings page, not the screensaver clock overlay.
- `exports/dark-app-options.png`: overlay titled `Miracast`; rows `Open
  Miracast`, `Move`, `Remove from Favourites`, `App info`, `Hide`. This is the
  **system-app** variant. The user-app `Uninstall` menu is missing.
- `exports/dark-app-switcher.png`: centred text `No recent apps` / `Apps you
  open show up here`. Empty/no-access state is captured; populated recents is
  missing. Do not clear or remove user recents to manufacture that state.
- `manual-home-settings.png`: `Home Screen` settings page, dark, with
  `Appearance` focused and value `Dark`.
- `manual-files-route.png`: Files window, `Sonora` folder in the sidebar,
  `screen-captures` item in the content area. Manual Tools → Files route
  evidence.
- `manual-settings-focus.png`: Control Center with the settings gear focused.

## Existing capture evidence

| Group | Log | Result | Exported images |
|---|---|---|---|
| Home | `screens-home.log` | 18 captured, clipped 0, bad focus 0, code `-1` | 18 |
| Files/Share | `screens-files.log` | 30 captured, clipped 0, bad focus 0, code `-1` | 30 |
| Wallpaper | `screens-wallpaper.log` | 10 captured, clipped 0, bad focus 0, code `-1` | 10 |
| Transition | `screens-transition.log` | 12 captured, landmark error 1.22e-4 px, code `-1` | 12 |
| Cache | `screens-cache.log` | PASS: corrupt cache regenerated, code `-1` | 0 |
| Cleanup | `screens-cleanup.log` | Removed 73 generated exports, code `-1` | 0 |
| Tools baseline | `screens-tools.log` | FAIL: `No screenshot for dark-home-screen` after `dark-settings` | 2 partial |
| Audit baseline | `screens-audit.log` | FAIL: `No screenshot for dark-clock` after `dark-home-screen` | 1 duplicate partial |
| Manual routes | no instrumentation log | Home Screen, Clock and Tools → Files reached by hand | `manual-home-settings.png`, `manual-clock.png`, `manual-files-route.png` |
| Task 2 Tools | `app/build/screen-review-2026-12-01/tools-after.log` | 106 captured, clipped 0, bad focus 0, 0 retries, code `-1` | 106 |
| Task 2 Home | `app/build/screen-review-2026-12-01/home-after.log` | 18 captured, clipped 0, bad focus 0, 0 retries, code `-1` | 18 |
| Task 2 cleanup | `app/build/screen-review-2026-12-01/cleanup-after.log` | Removed 137 generated exports, code `-1` | 0 |

Task 1 total: 70 completed captures plus 3 partial exports
(`dark-settings.png`, `dark-home-screen.png`, `dark-settings (1).png`) = 73
files in the split-verification `exports/`. Task 2 adds 124 valid captures
(106 Tools + 18 Home) under `app/build/screen-review-2026-12-01/exports/`;
every label in both passing logs has a local image. The two baseline failures
remain unchanged. `after-capture-failure.png` is zero bytes and is not
evidence.

Native checks, not screenshots: `screensaver.log`, `apps.log`, `inputs.log`
and `sound.log` all report zero failures. They do not prove visual coverage.

## Route → states → labels

Status legend: **captured** = log + image; **partial** = image exists but the
group did not finish; **missing** = no valid image; **blocked** = cannot be
captured safely or without unavailable hardware/OS state; **invalid** = image
exists but the harness path does not show the requested state.

### Home, overlays and wallpaper

| Route / owner | Distinct states | Current labels | Status | Note |
|---|---|---|---|---|
| Home grid/hero — `HomeActivity`, `HomeLayout` | grid closed, grid open, focus on tile | `dark-home`, `light-home`, `dark-home-grid`, `light-home-grid` | captured | Both themes. Dynamic rows shown by representative tiles only. |
| Row transition — `HomeLayout`, `ScreenCaptures.transition` | dark/light × motion/reduced, closed/open/returned | 12 `*-transition-*` labels | captured | Both themes and both motion settings. |
| App tile menu — `HomeAppActions.showAppMenu` | system app menu; user app menu; Move/arrange mode | `dark-app-options`, `light-app-options` | partial coverage | Real images show Miracast with `Hide`: system-app variant captured. User-app `Uninstall` menu and arrange mode missing. |
| Control Center — `HomeOverlays.openControlCenter` | panel open, focus, clock row | `dark-control-center`, `light-control-center` | captured | Both themes. |
| Search — `HomeOverlays.openSearch`, `SearchOverlay` | open, empty results, populated results, keyboard alphabet/digits, keyboard focus | `dark-search`, `light-search`, `dark-search-empty`, `light-search-empty` | partial coverage | Populated results, keyboard alphabet/digits layout and focus states missing. |
| App switcher — `HomeOverlays.openAppSwitcher` | empty/no-access, list with recents | `dark-app-switcher`, `light-app-switcher` | partial coverage | Real images show `No recent apps`; empty/no-access captured. Populated recents missing; do not clear or remove user recents. |
| Screensaver — `HomeScreensaver` | running scene; clock overlay on tap; clock always; clock never | `*-screensaver`, `*-saver-clock`; old `*-saver-info` | captured for on-tap overlay | Task 2 sends `DPAD_CENTER` with `ss_clock=0`, asserts the focused full-screen `Screen Saver` view, then captures. Both images visibly show time, location and credit while the saver stays up. Old `*-saver-info` remains invalid. |
| System dream — `dream/SonoraDreamService` | selected-but-disabled dream UI using shared `ScreensaverView` | none | blocked | Sonora-owned, not an external OS screen. Correct read-only state: `screensaver_components=com.mitun.sonora/com.mitun.sonora.dream.SonoraDreamService`, `screensaver_enabled=0`, `screensaver_default_component=com.google.android.backdrop/.Backdrop`. `cmd -l` and `dumpsys -l` list `dreams`; `cmd dreams help` says no shell command implementation and `dumpsys dreams` shows `mCurrentDream: null`. No selection or enabled state changed. Shared-view images do not prove service activation. |
| Wallpaper picker — `Pickers`, `ui/WallpaperPreview` | five bundled scenes with preview, dark/light | `*-wallpaper-*` (10) | captured | User photo / custom URI state not captured. |
| Wallpaper cache — `ScreenCaptures.wallpaperCache` | corrupt cache regenerated | `screens-cache.log` | captured (log) | No image; this is a functional check. |

### Settings and tool screens

| Route / owner | Distinct states | Current labels | Status | Note |
|---|---|---|---|---|
| Settings index — `SettingsPanel.show`, `SettingsHomeView` | eight category focuses; technical/default detail sets; dark/light | `dark-settings.png`, `dark-settings (1).png` | partial | Only one category selection. Index differs by mode and selected category. |
| Settings pages — `SettingsPanel.openPage` | Home Screen, Clock, Screen Saver, Apps, Tools, System; dark/light; technical/default rows | all `*-home-screen`, `*-clock`, `*-screen-saver`, `*-apps`, `*-tools`, `*-system` labels in `tools-after.log`; manual images | captured | Task 2 Tools group completed both themes. Scrollable lower portions of long pages are still not covered by these captures. |
| Home Screen pickers — `Pickers` | Appearance, Wallpaper, App names, Apps per row (technical), Performance (technical) | none | missing | Harness lists them but never reached them. |
| Clock page — `SettingsPanel.clockRows` | technical toggles; default picker | `manual-clock.png` (manual image), no harness image | missing | Manual image proves technical Clock; `dark-clock`/`light-clock` absent. |
| Screen Saver pickers — `Pickers`, `AerialsView` | Photo source, Start after, Each scene (technical), Clock (technical), Aerials selection/options | none | missing | Aerials selection and per-scene options are distinct states. Dream-state notes (`STALE`, `NOT_SELECTED`) are conditional TV-system text. |
| Apps page — `SettingsPanel.appsRows` | Favourites, Manage apps, Debloat, Hidden apps picker, technical Reset app order | none | missing | Favourites/Debloat/App manager rows exist in harness but were not reached. |
| App manager — `AppPanel` | All/User/System/Disabled filters, app detail | none | missing | `FILTER_NAMES` has four filters; harness lists only three. Destructive Uninstall confirmation is blocked. |
| Favourites — `SettingsPanel.openFavourites` | reading state, loaded check rows, empty-app note | none | missing | Safe to open and cancel. |
| Debloat — `DebloatPanel` | reading state, loaded toggles, no-match note | none | missing | Toggling changes system state; capture list only. |
| Tools page — `SettingsPanel.toolsRows`, `ToolsPanel` | Device, Setup guide, Files, Files-off gate picker | none | missing | Files-off picker (`The file manager is off`) is safe to open and cancel. |
| Device diagnostics — `DebugPanel` | Device, Running processes, Battery, Network, Sonora's log, Self check | none | missing | Safe read-only screens. Log tail depends on device permissions. |
| Reset confirmation — `SettingsPanel.confirmReset` | Cancel focused, dark/light | none | missing | Safe only if cancelled; harness must never choose Reset. |
| About — `SettingsPanel.showAbout` | credits scroll view | none | missing | Safe. |
| Quick settings — `QuickPanel.show` | rows, notes, sound/inputs/saver/apps routes | none | missing | OS-linked rows below are external screens. |
| Sound — `SoundPanel` | media volume readback, Left/Right | none | missing | Fixed-volume hardware state blocked by `sound.log` note. |
| Inputs — `InputsPanel` | unpaired/paired status, TV address, switch confirm, pairing/PIN dialog | none | missing | TV address and switch confirmation are safe; live HDMI switch and pairing need a dedicated TV window and PIN. |
| Setup guide — `SetupGuide` | guide rows | none | missing | Safe. |
| Setup wizard — `SetupWizard` | seven technical steps, six default steps, Mode picker | none | missing | Completing the wizard writes `welcome`=true; harness must restore it. |

### Files and Share

| Route / owner | Distinct states | Current labels | Status | Note |
|---|---|---|---|---|
| Files window — `FilesActivity`, `FilesWindow` | fixture folder, grid/list, sort, new folder, sidebar/places, path bar | 14 `*-files*` labels ×2 themes; `manual-files-route.png` | captured | Both themes, synthetic fixtures only. Manual Tools → Files route also captured. |
| Item menus — `FilesMenus` | item menu, info, rename, delete confirm, clipboard, paste menu | captured labels above | captured | Delete is cancelled, not executed. |
| Preview — `FilesMenus.showQuickLook` | text preview, image preview, broken-image error | captured labels above | captured | Uses only synthetic fixture files. |
| Empty folder — `FilesWindow` | empty listing | `dark-files-empty`, `light-files-empty` | captured | Synthetic folder. |
| Share — `ShareActivity`, `FileServer` | server running with address | `dark-share`, `light-share` | captured | No network address / start-failure state blocked by network-state restriction. |

## Missing and blocked states

### Missing safe states — reachable, not blocked

Absence of a helper is not a block. These need a bounded harness or a manual
route, not a change to user state:

- Settings index category focuses and readable scrolled lower portions of long
  pages. Tools pages, pickers, App manager filters, Favourites, Debloat,
  diagnostics, Quick settings, Sound, Inputs read-only states, Setup guide,
  wizard and the `*-aerials` row are now captured by the Task 2 Tools group.
- App manager `All` filter is still missing; User, System and Disabled are
  captured.
- Aerials selection and per-scene options beyond the captured `*-aerials` row.
- Search keyboard alphabet/digits layout and keyboard focus states; populated
  search results (type a known app prefix).
- User-app tile menu with `Uninstall` text and the arrange/Move state.
- Files dialogs and error states found by route tracing: `Move` confirmation,
  `Show Hidden Files`, `Nothing is selected`, sort-mode variants, external
  viewer failure, and the file-manager-off gate picker. Safe synthetic
  fixture states count as available even without a current helper.

### Blocked or outside Sonora — concrete reasons

External OS screens, outside Sonora: Wi-Fi, Bluetooth, Display, Keyboard,
Date & time, Language, System update, Background apps, default-launcher and
usage-access settings, dream settings, app info and external viewers. Spec
forbids unattended external apps.

Unavailable hardware or device state:

- Live Sony Inputs control, pairing and HDMI switching — needs a dedicated TV
  window and a PIN shown on the TV; spec forbids actual HDMI switches.
- Fixed-volume/no-volume audio behaviour — `sound.log` says suitable hardware
  is required.
- `SonoraDreamService` system-dream activation — Sonora is already selected in
  `screensaver_components`, but the dream is disabled and `cmd dreams` has no
  shell implementation to start it. Root-gated proposal if needed later: save
  `settings get secure screensaver_enabled` (0),
  `screensaver_components` (already Sonora),
  `screensaver_default_component` (Google Backdrop),
  `screensaver_activate_on_dock` and `screensaver_activate_on_sleep`; enable
  only `screensaver_enabled`, activate through a supported platform path,
  capture, then restore all five keys. No selection, permission or enabled
  state was changed in this task.
- Share failure / `No network address` — needs a network state change.
- Device-photo wallpaper/photo source and user-file Browse — needs storage
  permission and real user files; spec forbids changing either.

Destructive or user-state changing: Uninstall, Hide, Debloat toggles,
executed Delete and executed Reset. Only cancel-side confirmations are
allowed. Populated recents needs real recent apps; do not clear or remove user
recents to manufacture it. Empty installed-app list would require removing
apps.

## Null-screenshot diagnosis

Evidence, verbatim:

- `screens-tools.log`: `Capturing dark-settings`, `Capturing dark-home-screen`,
  then `FAIL: java.lang.AssertionError: No screenshot for dark-home-screen`.
- `screens-audit.log`: `Capturing dark-settings`, `Capturing dark-home-screen`,
  `Capturing dark-clock`, then
  `FAIL: java.lang.AssertionError: No screenshot for dark-clock`.

`ScreenCaptures.capture()` (`ScreenCaptures.java:428-457`) calls
`test.getUiAutomation().takeScreenshot()` once and throws immediately on null.
There is no retry, no window-state check and no failure category in the report.
`settle()` (`waitForIdleSync` + 700 ms) runs before the call but does not assert
a visible, drawn window.

The failure sits immediately after a page switch. `tools()`
(`ScreenCaptures.java:99-101`) opens each page with `open("settings", page)`;
`launch()` (`:379-383`) finishes the current `ToolActivity` and starts a new
one with `FLAG_ACTIVITY_CLEAR_TASK`. That swaps the window on every page.
The most consistent diagnosis is a window-availability race during that swap:
`takeScreenshot()` returns null before the new window is usable. The logs do
not contain the platform's internal reason, so this is a diagnosis, not a
proven platform cause. The nondeterminism fits: the audit got one page switch
through, the tools run failed on the first.

## Resolution and verification

Task 2 implemented the bounded fix in
`app/src/androidTest/.../ScreenCaptures.java`. The window-race theory is now
supported for page switches: Tools completed 106 captures with zero retries
after the bounded acquisition change. The first implementation's strict decor
focus gate failed on the Inputs `AlertDialog`; platform window evidence is in
`app/build/screen-review-2026-12-01/input-address-focus-evidence.txt`. The
final gate accepts an active accessibility window owned by the target package
while keeping alive/attached/shown checks. No app source changed. Exact diff,
logs and limits are in `task-2-report.md`.
