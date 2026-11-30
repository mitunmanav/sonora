# Sonora handoff — screen polish, startup and wallpapers

## Session 50 update — newer than the historical handoff below

Normal optimized release is now installed and speed-compiled, preserving data,
with no DEBUGGABLE/PROFILEABLE flags. Separate test helper removed. Do not
replace this with perf merely to call it fresh. Push-install (`--no-streaming`)
worked reliably after streamed installs failed. Standalone Files untouched.

New source: WallpaperPreview in existing ChoiceOverlay, ToolActivity.choose
returns that overlay, previews do not change preferences. All five scenes in
both appearances pass native UI capture/cancel checks (10 images). Files Info
is explicitly closed with OK; Files/Share group passes 30 states including
Rename/image error/clipboard. Forty new PNGs pulled into after/SonoraScreens;
40 MediaStore exports cleaned. No current generated image exports remain.
No complete Home overlay or final light tools pass yet. Avoid app-tile actions;
owner reported unwanted Miracast launches. Only explicit Sonora starts used.

Startup recorder scripts/startup.py has cold/resume/observe modes, optional
video, focus guard, time bounds, boot/process evidence and 15 passing script
tests. Production trace sections added; shell profiling enabled only in perf.
Normal-release video and system traces are local ignored artifacts. True boot
is not recorded. See docs/research/startup-capture.md and latest perf doc.

Rejected runtime tiny-JPEG decode after extra CPU was measured. Final
WallpaperCache stores only one private 96×54 bundled-scene blur. Worker reads
before full decode; writes atomically after full image is posted. Missing/
corrupt cache falls back; native corrupt/rebuild check red on old build, green
on final. Cached blur decode 1.2 ms in one trace. Initial-display variability
and GPU shader stalls prevent an overall startup-speedup claim. No fake delay,
new wallpaper bundle/network feature, or full-quality asset change.

Final build-cache-verified.txt: 172 JVM tests, both release builds, perf/test
builds pass. Script tests:15. Source and installed normal release are current.
Current final artifact APK/DEX: 3,336,136/278,332 unsigned launcher; Files
43,740/79,460. Docs PLAN session50 and requirement statuses updated. Current
Hero has photo/top scrim, not the inherited claimed app-colour wash; only tiles
carry that colour treatment. Keep open original-atmosphere design work.

Owner explicitly requested a new chat, NOT a fork. GPT 6.1 Sol with Medium
reasoning ONLY. No other models or delegation. Do the work, not only a plan.
Use the existing local checkout `D:/Workspaces/projects/sonora`; no worktree,
commit, stage or push requested. Desktop sometimes changes cwd to a
visualizations directory: set repository workdir explicitly on every command.

## Owner's current objectives

Continue the whole-app/test audit and screen polish. Screenshot every screen
and meaningful safe state; improve screens that look bad. Use Ponytail and
codebase-design to make features easy to add/remove/debug/understand. Maths
means measured spacing/proportions, invariants, bounded costs and understandable
coupling, not decorative abstraction. Keep Sonora's identity and real device
capabilities. Do not rewrite globally installed skills.

Latest added request: launcher startup after TV boot looks bland and jerky.
Find a way to record/observe it independently, even though ordinary ADB becomes
available later. Separate true device boot, process-cold launcher startup and
warm resume. Measure actual bottlenecks on slow storage; make it actually
faster. Load assets appropriately for old/new hardware automatically. A small
pleasant loading transition is welcome when assets need time, but no fake
delay or animation hiding avoidable work. Investigate before inventing a
design. No persistent boot recorder/service/receiver is authorized by this
request; existing no-background rules apply. Consider bounded capture started
before a process-cold launch, system tracing available on this TV, or an
independent HDMI/camera path if true power-on recording requires hardware.
Explain real limits; do not promise ADB captures before adbd exists.

Wallpapers: owner likes app-derived colour atmosphere from another launcher
but wants an original treatment and to KEEP Sonora's location photographs.
Add visual previews before choosing; consider more wallpaper choices. Resolve
APK size vs compression/quality on big TVs, memory/decode cost, and optional
network privacy honestly. Do not silently enable downloads/cloud traffic or
remove existing wallpapers. Home already has an app-colour wash: inspect it.
User wants both existing scenic identity and a fresh polished feeling.

## Read first

Actual `AGENTS.md`, `GLOSSARY.md`, `.agents/skills/docs-sync/SKILL.md`,
`docs/ARCHITECTURE.md` (including shared geometry and feature/test seams),
`docs/plans/PLAN.md` sessions 47–49,
`docs/plans/REQUIREMENTS-2026-11-30.md`, `docs/perf/2026-11-30.md`.
Efforts: `.scratch/app-audit-2026-11-30/{spec,plan,audit}.md`, this effort's
`spec.md`, `plan.md`, `inventory.md`, `index.html`. Some inventory/plan prose
describes the temporary offline point; this handoff and appended PLAN updates
are newer. Fix these statuses when continuing.

Respond briefly in caveman style with proper English. Zero production
dependencies, Java/platform APIs, minSdk23. Build/test in WSL ONLY. Check all
callers before shared changes. No Service except DreamService, receivers,
alarms or polling. Network only explicit Share or on-demand Sony Inputs.
Target is 1 GB; actual tested stick has 2 GB (MemTotal 2,038,028 kB). No real
1 GB or runtime A/B measurement established. Colours from Theme/FilesTheme;
focus white/dark ink; Home wallpaper itself stays. Finish docs-sync: append
PLAN, update requirement table, record measured numbers, preserve history.

## Dirty checkout to preserve

Contains several earlier sessions' audio, Sony Inputs, screensaver timing,
sharing, deployment and audit changes. Do not revert or stage unrelated work.

Earlier audit is implemented and verified; do not repeat it:
- AppRepository no longer holds a load/decode lock during main-thread
  invalidation. Short publication lock + generation prevents stale republish;
  immutable cache snapshot holds entries and width together.
- AppManager batches enabled/disabled launchers, preserving restore controls;
  removed unused TTL getter. AppPanel focused filter ink fixed.
- Explicit DeviceChecks suites; typo names fail, onMain reports assertions
  rather than crashing Looper. ScreensaverChecks is its own suite.
- Strict Android JVM stubs (no returnDefaultValues). Removed production-unused
  FileServer copy helpers and ScreensaverView.wrap, five obsolete tests,
  moved surviving AppEntry test. FileServerTest uses TemporaryFolder.
- Removed blanket app/library R8 keeps after checking AAPT manifest roots.
  Both APKs build. Prior audit passed 172 JVM, 9 Python script tests and four
  native suites. APK/DEX reductions and limits in perf doc.

## This chat's actual source changes

- ScreenStack: all NOTE rows stay beside related controls in the same scrolling
  list; removed the unbounded concatenated left caption at 76% of height.
  Shared list start/end/bottom/gap constants reused by SettingsHomeView.
  Existing D-pad scrolling retained. No new layout framework.
- SettingRow: secondary ink for notes; all values capped at 22% screen width;
  VALUE rows can wrap to two lines so long package/build/path cannot erase label.
- ToolActivity: glyph size 24%→20% screen width, same horizontal centre;
  Sound/Inputs/Device/Debloat/setup get appropriate existing glyphs.
- ShareActivity follows Theme in light/dark instead of hardcoded black/white.
- FilesTheme owns white focus, dark focus ink, dark red danger ink; sidebar,
  toolbar, item grid/list, menus and Sheet buttons use it. Blue remains accent
  at rest. Shared library changes apply to both apps.
- Inputs switch confirmation initially focuses Cancel (baseline focused Switch).
- Added test-only ScreenCaptures, registered as `-e check screens`. It uses
  Android intents/views/UiAutomation, so it runs against the shrunken perf APK
  without production internals/reflection or keep rules. Restores light/mode
  and Files grid choice; uses only app-cache fixtures; cancels confirmations.

## Screenshots and current verification limits

Baseline optimized build: 88 tool/setup captures (both appearances), then
22 Files/Share captures. Four clipped-help failures reproduced: Quick settings
and setup welcome, both appearances. Visual review found Debloat overflow
and blue Files focus. 108 distinct baseline images are local under
`before/SonoraScreens/`; original final light-empty/share images were lost/not
pulled before connection failure. Duplicates are excluded by gallery.

New native pixel check caught all four sampled OLD blue focus surfaces.
That run was interrupted by an external system Restart menu and failed with
INJECT_EVENTS SecurityException; not a production assertion bug. Owner said
TV was free, then explicitly said Ready/continue after the menu appeared.

Final polished perf APK IS INSTALLED and speed-compiled, package non-debuggable.
The final expanded capture run saved 60 DARK states under `after/SonoraScreens/`,
including all main tools, app detail, all seven Technical setup steps, Default
clock/picker and six Default setup steps, then six Files states. No clipped-help
or focus-colour failures were reported up to that point. It then FAILED:
`AssertionError: Missing Rename`, after Files Get Info and reopening item menu.
Investigate capture-helper focus/menu timing/root selection before calling
this a production defect. The previous 22-state Files run succeeded on old
build. Do not claim full capture suite passed. Home capture code is added but
NOT yet exercised. Full final light appearance is NOT captured.

ScreenCaptures default `audit` runs tools, files and home for each appearance.
Groups: `-e capture tools|files|home|export|cleanup`. Unknown names fail.
MediaStore export is needed: ADB cannot read Android/data on this API30 TV.
PNG exports: `/sdcard/Pictures/SonoraScreens/`. Pull them, then run cleanup
(API29+), which deletes ONLY this app's media in that exact folder, so test
screens do not become screensaver photos. Initial 125 baseline exports were
successfully cleaned. The 60 FINAL exports were pulled, but cleanup attempt
and final Home return could NOT be confirmed: ADB became offline again.
These 60 images may still be on the TV. Reconnect, verify focus, clean and
return Home before new work. Current screenshot process has FINISHED; no
capture/instrumentation process intentionally left running. Its finally
restores preferences and finishes activity/server.

Potential capture-helper issues to check: BACK with IME first hides keyboard,
so Files new-folder/rename explicitly click Cancel. Dialog windows are outside
Activity decor. `launch` now uses CLEAR_TASK|NEW_TASK to ensure startActivitySync
gets a fresh singleTask Activity. Home switcher uses two explicit HOME-category
intents, not intercepted KEYCODE_HOME. Home options use focused tile long-click,
never blind grid OK. New Samples/Broken image and clipboard/paste menu fixtures
are coded but final run stopped before exercising them. No fixture paste/delete
confirmation is accepted. Do not touch owner files.

Final WSL verification after production edits: 127 app +45 files-core =172
unit tests; both release builds; app perf and instrumentation builds PASS.
Latest test-only additions also compile. `git diff --check` passes. No final
native feature-suite recheck after polish yet. Python tests were unchanged
and not rerun (9 passed in previous audit).
Final release bytes: launcher APK 3,333,904 / DEX 274,452; Files APK 43,740 /
DEX 79,460. No runtime startup/frame/CPU/memory benchmark. Those are SIZE only.
Do not upgrade AGP/R8 or add dependencies without evidence.

## Hardware, commands and safety

Windows authorized adb:
`C:/Users/mitun/AppData/Local/Microsoft/WinGet/Packages/Google.PlatformTools_Microsoft.Winget.Source_8wekyb3d8bbwe/platform-tools/adb.exe`
Mi TV Stick `192.168.68.104:5555`, MiTV-AYFR0 / soul, Android11/API30,
1920×1080 pixels / 960×540 dp. Last adb state OFFLINE after previously
reconnecting successfully. The adb daemon was also restarted unexpectedly.
Use `adb connect` and observe current focus before control. Linux adb lacks
authorized key. Windows adb can be invoked from WSL using /mnt/c/.../adb.exe.

WSL workdir repository:
`wsl.exe -e bash -lc 'export ANDROID_HOME=$HOME/Android/Sdk; ./gradlew :app:testDebugUnitTest :files-core:testDebugUnitTest :app:assembleRelease :files:assembleRelease :app:assemblePerf :app:assembleDebugAndroidTest'`

Device suite:
`adb -s 192.168.68.104:5555 shell am instrument -w -e check screens com.mitun.sonora.test/com.mitun.sonora.DeviceChecks`
Other explicit suites: screensaver, sound, inputs, apps. Inputs live tests
require `-e tv 192.168.68.101`. They cancel confirmations, never switch HDMI.
Shell exit 0 can still contain FAIL/process crash. Inspect stream.

Standalone Files is ALREADY installed with a DIFFERENT SIGNING KEY. Never
uninstall it to bypass INSTALL_FAILED_UPDATE_INCOMPATIBLE. Old APK backed up
at ignored `.scratch/app-audit-2026-11-30/before-files.apk`. Bundled optimized
Files was actually exercised. Do not claim NEW standalone build was installed.

Owner may touch remote. Do not fight input. `scripts/tv.sh` guarded keys and
`lit` before OK. Wrapper `.scratch/media-volume/keys.sh` invokes Windows adb.
Reach tools through Control Center, not blind tile OK. Finish on Sonora Home.

## Earlier Sony/audio work — preserve

Physical Sony BRAVIA KDL-42W670A at `192.168.68.101`, HTTP /sony, SSDP
port52323. Inputs: bounded on-demand discovery/address/PIN pairing/real HDMI,
encrypted Android Keystore no-backup cookie, finite checked switching,
stop/cancel on leave. No WOL/Remote Start/polling/cloud/proxy/redirects.
Cleartext exception is only private numeric RFC1918 Sony control.
Installation is ALREADY PAIRED. Do not ask for old PIN or import computer cookie.
Actual HDMI2 switch and physical stick Home→HDMI1 were confirmed in session47.
Cached current input must not short-circuit a future selection.
Before any future input switching, establish independent computer restore and
restore HDMI1 in finally. DPAPI cookie outside repo:
`C:/Users/mitun/.codex/sony-bravia-auth.dpapi`; decrypt only in memory, never
print/log. Reconstruct auth CookieContainer at http://192.168.68.101/sony/.
avContent setPlayContent HDMI1 body:
`{"method":"setPlayContent","id":1,"params":[{"uri":"extInput:hdmi?port=1"}],"version":"1.0"}`.
Read getPlayingContentInfo to verify. No further switching needed for polish.

SoundPanel controls actual Android HDMI media volume, Left/Right routed through
ScreenStack/Activity, accessibility, mute/fixed/unavailable and system settings.
Native suite restores starting volume. Earlier 1/15 raised to4/15 with owner
trial; listening assessment still unknown. Preserve horizontal dispatch fix.
