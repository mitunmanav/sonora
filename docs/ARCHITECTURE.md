# Sonora — system architecture

What exists, how it fits together, and the rules it is built under.
`GLOSSARY.md` has the vocabulary; `docs/plans/PLAN.md` is the running log of
what was done session by session.

## Modules

The root Gradle build owns launcher and Files. The phone project stays in this
repository under `companion/`, with independent settings, wrapper and dependency
resolution. Neither project includes the other or shares runtime libraries.

| Path | What it is |
|---|---|
| `app/` | The launcher (`com.mitun.sonora`). Pure logic at the package root, views in `ui/`, screens in `tools/`, screensaver in `dream/`. The home screen's `Home*` controllers sit at the package root too, package-private, so moved code can still reach the activity's state without a public API. |
| `files-core/` | Android library: the whole Files file manager, shared by both apps. The screen's `Files*` controllers sit beside `FilesActivity`, package-private, so moved code can still reach the activity's state without a public API. |
| `files/` | Standalone Files app (`com.mitun.files`) — a thin shell around `files-core`. |
| `companion/` | Independent phone Android project; owns its Gradle build and ADB/crypto dependencies. [Guide](../companion/README.md). |
| `scripts/` | `deploy.sh`, `perf.sh`, `tv.sh`, `bench.py`, `perf-ab.md`. Linux and WSL only. |
| `docs/` | `plans/` (log + requirements), `perf/` (measured numbers), `research/` (design/perf notes), `agents/` (tracker/domain conventions), this file. |
| `.scratch/` | Open efforts indexed by `README.md`: feature specs and individual issues. Historical measurement artifacts live in `docs/perf/`. |
| `reference/` | Vendor APKs kept for study. Git-ignored. |

## The launcher, screen by screen

- **Home screen** (`HomeActivity` + `HomeLayout`, `HomeBackdrop`, `HomeGrid`,
  `HomeScroll`, `HomeOverlays`, `HomeScreensaver`, `HomeAppActions`,
  `HomeArrange`, `HomeInput`): hero wallpaper, glass dock, app tiles,
  top shelf (title, search pill, clock pill), chevron. The grid opens from a
  bottom dock into a full-screen scroll, one scroll value driving dock,
  rows, wallpaper and glass together. The activity keeps the lifecycle and
  small hooks used by more than one controller; each controller owns its part.
  `HomeInput` bridges Android key events and focus; `HomeFocus` owns the
  grid/shelf navigation decisions and delegates tile math to `Grid`.
- **Control Center** (`ui/ControlCenter`): tvOS 26 panel — large Screen
  Saver tile, Wi-Fi/Bluetooth/Sound/Display/Inputs pills, round Search/Apps/Quick
  settings/Settings buttons. Every tile does something the TV can really do.
- **App switcher** (`ui/AppSwitcherView`): glass cards of recent apps,
  double-press Home; OK switches, long OK takes the card off the list
  until the app is used again (a launcher cannot close another app).
- **Search** (`ui/SearchOverlay` + `SearchKeyboard`): local app-name search,
  own one-line keyboard, no network. Voice key only exists when an
  assistant answers `ACTION_ASSIST`.
- **Settings** (`tools/SettingsPanel` + `ui/ScreenStack` +
  `tools/SettingsHomeView`): index of pages in the tvOS split layout — centred
  title, list on the right, per-page glyph on the left. Pages: Quick
  settings, Home Screen, Clock, Screen Saver, Apps, Tools, System, Mode.
- **Tools** (`tools/`): Device info (`DebugPanel`), Setup guide, Files,
  Debloat, Setup wizard (first run), App manager (`AppPanel`).
  All navigate through one `ScreenStack`; BACK is always one step.
- **Choice picker** (`ui/ChoiceOverlay`): the one picker for every
  either/or value; restores focus to the row that opened it.
- **Sound** (`tools/SoundPanel`): Control Center and Quick settings expose
  Android's actual media volume. Left/Right adjusts one step and reads the
  result back; the TV's own sound settings remain reachable. Fixed volume
  and unavailable controls are stated. No automatic volume changes.
- **Screensaver** (`ui/ScreensaverView` + `dream/SonoraDreamService`):
  bundled aerial scenes with credit, optional clock overlay, also
  selectable as the TV's system dream. Reduced-motion stills sleep until
  the next scene, retry or visible clock minute; decode completion and
  overlay changes wake the ticker. Drift and crossfades keep their frame cadence.
- **Inputs** (`tools/InputsPanel`, `SonyTv`, `SonyPairing`; pure validation in
  `SonyInputs`): on-demand Sony LAN discovery or private IPv4 entry, TV PIN pairing,
  real HDMI rows and switching with finite read-back. No duplicate CEC-player rows.
  The installation's cookie is AES-GCM encrypted using Android Keystore and stored
  in no-backup storage. Nothing imports the computer pairing. Sony's older API
  requires local HTTP; cleartext is enabled, and the client restricts destinations
  to numeric RFC1918 addresses and refuses redirects. Network work stops on leaving
  Inputs or stopping the activity. Switching hides Sonora: stick Home may return
  through BRAVIA Sync; TV remote Input is the fallback. No WOL or Remote Start.

## Phone companion boundary

`companion/` owns phone UI, ADB identity/pairing, bounded foreground operations,
Android administration, file transfers and local history. All features use the
explicit ADB connection. No second Sonora network listener or pairing code exists.
Leaving the phone Activity disconnects; a document picker requires reconnect.

The launcher owns `CompanionAccess`, `CompanionSession`, `CompanionProvider`,
`CompanionConfiguration` and `tools/CompanionPanel`. Quick settings opens the
visible opt-in. The provider requires DUMP permission and shell UID 2000, a
current visible session and guarded publication. Home/Tool lifecycle hooks
release access on stop. Search uses the existing local overlay. Configuration
uses a whitelist and revision check and excludes secrets/setup flags.

This source is unfinished. A provider declaration and small Activity hooks
do not establish zero startup/idle memory cost. Physical TV interoperability,
1 GB/connected memory and release safety remain open in the
[owning effort](../.scratch/phone-companion/spec.md).

## Launcher and Files rules

The independent phone APK has the owner's narrow ADB/crypto exception,
described in [its guide](../companion/README.md). Other engineering rules apply
to both, with the phone's explicit foreground ADB connection described above.

- **Zero dependencies.** Platform APIs only — `ui/Spring` solves springs by
  hand, no AndroidX, no Compose.
- **No background work.** No Service except the DreamService, no receivers,
  no alarms. Timers stop when the window is hidden; the LAN server dies
  with its screen.
- **No network** unless the transfer client is switched on or Inputs is opened
  for Sony TV control. Inputs requests are bounded and cancelled on leave/stop;
  no background polling or cloud traffic.
  No analytics, ever.
- **`minSdk 23`.** Check the API level of anything new.
- **Pure logic lives outside the Activity** and is unit-tested
  (`app/src/test/`).
- **Say what a device cannot do** in the UI. Never ship a fake feature.
- **No Apple assets.** Measure and imitate behaviour; draw every mark
  ourselves (`ui/Glyph`, `files-core/Marks`).
- **1 GB first.** `DeviceTier` picks LOW/MID/HIGH from RAM; every costly
  effect has a LOW answer. Animate RenderNode properties; round with
  `BitmapShader`; decode and bake off the main thread; hidden means released
  (`HomeActivity.onTrimMemory`). Measure with `scripts/perf.sh`, record in
  `docs/perf/`.

## Feature and test seams

| Change | Where it belongs | Verification |
|---|---|---|
| Pure rule or parser | Package root (`app`) or `FileLogic`/`FileOps` (`files-core`) | JUnit4 through the caller-facing methods |
| Tool screen | Own panel in `tools/`, opened by `ToolActivity`; add its row/Control Center route | Device suite through Activity input |
| Expensive load | Feature-owned worker; publish results on main and reject stale generations | Cancellation/race regression, not sleeps guessed from device speed |
| Platform behavior | Feature suite under `app/src/androidTest`; register it in `DeviceChecks` | Explicit `-e check` suite; UI failures report without crashing the Looper |

Guarded list pages pass an owner to `ScreenStack.pushSettings(owner, title, rows)`
and check `isTop(owner)` before refreshing or delivering asynchronous results.
Identity survives list/custom refreshes and Back; a new page gets its own owner.
Inputs uses its panel instance, static panels use their class or a private token,
and each Processes request gets a new token. Visible titles do not control
lifecycle or result delivery. The apps device suite checks renamed and duplicate
titles, refreshes, Back and replacement.

`AppRepository` serializes loading on a worker lock. Cache invalidation and
publication share a separate short lock and generation, so lifecycle/key
callbacks do not wait for package scans or image decoding. One cache object
publishes artwork width and entries together. `AppManager` batches enabled and
disabled launcher discovery; hidden entries remain restorable. Its unused TTL
getter is removed. Files copy/move belongs only to `files-core/FileOps`;
the LAN server has no second copy implementation. Generated AAPT manifest
roots keep Android entry points; blanket package/member keep rules are removed.

## Shared screen geometry

`ScreenStack` owns the split-page geometry, reused by `SettingsHomeView`:
content begins at 55.2% of the width and ends 4.3% before the edge (40.5%
usable width). Lists start at 17.5% of screen height and leave 20 dp below.
Rows have a 7 dp gap; their 1.02 focus scale grows a 33 dp row by 0.66 dp.
The page glyph is 20% of screen width, centred at 27.5% from the start edge.
No new layout framework or per-feature geometry class is needed.

Help remains in row order inside the list, beside the control it explains.
It no longer gets concatenated into an unbounded caption at 76% of screen
height. Lists scroll through the existing D-pad path. Read-only values may
wrap to two lines and every value is bounded to 22% of screen width, so a
long package/build/path cannot consume its label. Share uses `ui/Theme`;
Files keeps its independent `FilesTheme` in the reusable library, with the
same white surface/dark ink focus rule. Adding a screen reuses these owners.

`ScreenCaptures` is an opt-in instrumentation group using platform intents,
view traversal and UiAutomation, so capture does not depend on R8 retaining
internal panel methods. It restores touched preferences and cancels dialogs;
Files fixtures stay in app cache. The real device remains necessary for
render/focus checks. Screenshots are evidence of named states, not exhaustive
proof of every error, external settings page or hardware capability.

Wallpaper choices reuse ChoiceOverlay rows and cancellation. WallpaperPreview
owns one worker and one small image; pending decodes are replaced on focus
changes, stale results are rejected, and hidden/detached views release the
image and cancel work. LOW uses RGB_565, other tiers ARGB_8888. Previewing never
writes Prefs; only choosing a row does. Existing full-screen scenes are unchanged.
Home also keeps one private 96×54 bundled-scene blur in its disposable cache.
`ui/WallpaperLoader` owns full-image reuse, request lifetime and its single
decode worker; Home binds its blur/image results and rebakes glass. Replaced
requests, release and destruction reject old deliveries. Rapid requests retain
only the latest pending decode. The worker reads the private blur before full
decode on later process starts.
The key and decoded dimensions are checked; a missing/corrupt cache falls back
to full loading. Atomic replacement happens after publishing the full image,
so its fsync does not delay that image. No custom-photo disk cache or extra
JPEG decode is introduced. A first launch/cache eviction still needs full decode.

The perf variant alone is shell-profileable. Trace sections identify Home
layout, app loading/grid creation and wallpaper loading. `scripts/startup.py`
runs on the computer for a bounded interval, records boot identity separately
from process state, and can record video before an explicit Home launch.
It adds no Android background recorder. See `docs/research/startup-capture.md`.

Home scales its grid backdrop to the same 1.015 centre crop as the Hero and
glass. Changing rows therefore does not move image landmarks between the
sharp and blurred layers. This is a static RenderNode transform; tools keep
their existing backdrop crop. The full-screen fade remains and still has a
measured graphics cost. Alignment correctness is not a frame-rate improvement.

Files keeps filesystem reads in pure `FolderLoader`: requested/listed state,
sorting/filtering and stale-result publication. It uses the existing serial
worker shared with mutations; `FilesBrowser` binds results and owns navigation.
`FilesActivity` keeps the lifecycle and the hooks used by more than one
controller; `FilesWindow` owns the view tree, `FilesSidebar` the places list,
`FilesMenus` the sheets, `FilesEdits` the mutations and jobs, `FilesKeys` the
key routing and `FilesItemAdapter` the cells. `Thumbnails` owns image sampling,
the 6 MiB cache, binding lifetime and its worker. LOW still skips thumbnails.
Clear/close invalidate in-flight delivery.
Shared file mutation safety remains in `FileOps`.

## Docs map

- `README.md` — human overview, build/test commands.
- `AGENTS.md` — working rules; `CLAUDE.md` loads it.
- `docs/DEVELOPMENT.md` — feature ownership, add/remove/debug workflow and commits.
- `docs/TESTING.md` — test design, commands, verification gates and evidence.
- `docs/DOCUMENTATION.md` — documentation ownership, upkeep checklist and style.
- `GLOSSARY.md` — domain vocabulary.
- `docs/plans/PLAN.md` — running session log, append-only.
- `docs/plans/V1.1.md` — current work index: features, open requirements,
  planned additions, work order and rollback boundaries; links to owning tickets.
- `docs/plans/REQUIREMENTS-*.md` — dated owner requirements with status.
- `docs/perf/` — measured numbers with method and device.
- `docs/research/` — tvOS design research, platform performance research.
- `docs/agents/` — issue-tracker and domain-doc conventions.
- `.codex/config.toml` — project skill selection: Matt Pocock and Ponytail.
- `.agents/disabled-skills/` — parked local skills, outside skill discovery.
- `.scratch/` — one directory per open or recent effort (spec, plan, one ticket
  per issue). Finished efforts are deleted; git history keeps them.
