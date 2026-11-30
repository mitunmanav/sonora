# TV issues: session handoff

## Owner's request

Improve Sonora in measured, small steps. The owner reported a cloud glitch
when moving between rows, choppy navigation, unclear device optimization,
slow Display settings, poor search, voice assistant concerns, a search icon
that feels unoptimized, Miracast text presentation, and unwanted Xiaomi and
PatchWall software. Plan first; implement only after the owner says to build.
Respond in short, proper English.

## Preserve existing work

The working tree already has uncommitted changes from earlier work. Inspect
`git status` and relevant diffs before editing. Do not revert or overwrite
them. This session did not change app code, disable TV packages, or install
an APK.

`AGENTS.md` was updated to ask for caveman style in proper English. Ponytail
was configured globally for OpenCode and its skills appeared. A temporary
FFmpeg download was checksum-verified, used, and removed, including its
download parts. No permanent FFmpeg installation was made.

## TV and recording

- Mi TV, Android 11 (API 30), approximately 2 GB reported RAM.
- The owner demonstrated moving from Miracast down to Settings and back.
  They also compared LocalSend, Files and JioHotstar. They saw the clouds
  change inconsistently, especially on some returns to the home row.
- A one-minute screen recording was saved on the TV and copied to
  `C:\Users\mitun\AppData\Local\Temp\opencode\sonora-row\cloud.mp4`.
  Frame sheets and a logcat snapshot are in the same temporary folder.
  Temporary files may disappear; do not assume they are durable.
- FFmpeg decoded 393 frames. Contact sheets of all recorded frames were
  inspected. The average recording rate was about 6.78 fps, so this video
  cannot establish display frame rate or identify GPU frame drops.
- The frames show the wallpaper changing as the grid opens and closes,
  across several selected apps. This does not establish Miracast as a cause.
- Recent graphics statistics were cumulative, not isolated to a controlled
  reproduction. They do not prove a GPU fault. One unrelated-process
  OpenGLRenderer slow-frame log was observed; do not attribute it to Sonora.

## 1. Cloud transition and navigation: do first

**Evidence:** `HomeActivity.applyGridScroll` fades `gridBackdrop` over the
home wallpaper, hides `hero` when fully open, and restores it on return.
`ui/HeroBackgroundView.java` draws the sharp image with a 1.015 zoom;
`ui/BackdropView.java` draws a 96x54 blurred version with a dark scrim.
Different crop, scale, blur, or fade behavior is a plausible cause of the
apparent cloud jump, not a confirmed root cause. `Grid.scrollFor` opens the
grid when moving away from the home row.

**Steps:**
1. Reproduce with the owner and identify the exact frames and direction of
   the unwanted change. Compare wallpaper crop and alignment at each layer.
2. Capture a controlled release/perf-build system trace of the vertical move.
   Compare with an idle baseline. Separate UI thread, RenderThread and GPU
   evidence; do not infer a GPU problem from a low-rate screen recording.
3. Test the smallest fix that removes the visible jump without introducing
   large buffers or changing the desired appearance. Check intermediate
   frames, rapid reversals, reduced motion, themes, and screensaver behavior.
4. Run paired before/after tests on the TV with the same build conditions.
   Check deadline misses, frame times, memory and visual behavior. Keep a
   change only if the owner likes it and measurements do not regress.

**Prior experiment:** `.scratch/grid-backdrop/issues/01-one-backdrop-draw.md`
records a fused backdrop draw that did not improve deadline misses and used
more memory. Do not repeat it as if it were a new proven optimization.

## 2. Performance setting and device adaptation

**Current behavior:** `DeviceTier` uses RAM, Android's low-RAM flag, and the
owner's override; it does not measure GPU speed. Low-memory mode also applies
after critical memory pressure. `tools/SettingsPanel.java` offers Automatic,
Lightest, Balanced and Full in Technical mode, but Automatic does not display
the resolved level. Approximately 2 GB normally resolves to Balanced unless
the low-RAM flag, an override, or temporary degradation changes it. The
active selection on this TV has not been confirmed.

**Steps:** Verify the active setting and runtime level on the TV. Plan a
simple display of the selected and effective levels and explain the real
effects. Verify changing the setting takes effect. Compare levels using the
same workload. Do not claim GPU detection or add automatic GPU classification
without evidence and a separate decision. Test memory-pressure behavior and
unit-test tier selection.

## 3. Slow Display option

`tools/QuickPanel.openDisplay` launches Android's Display settings, with a
TV-specific fallback. Measure the first and later press-to-screen times, and
identify whether Sonora, activity resolution, or the vendor settings screen
causes the delay. Fix only Sonora's part; report device limitations honestly.
Check unavailable screens and safe return to Sonora.

## 4. Native keyboard and search

`ui/SearchOverlay.java` uses a custom `SearchKeyboard` and local app search.
The owner wants the TV's native Android keyboard instead.

Replace the custom input with a real text field using the installed input
method. Preserve local app results, voice entry, physical keyboard support,
D-pad focus and accessibility. Test input, deletion, accented names, empty
results, moving between keyboard and results, Back and missing/unsuitable
keyboards on actual TV hardware. Do not send local search queries to a server.
Review all callers and tests before removing any now-unused code.

## 5. Voice assistant

Search currently launches the system assistant through `Intent.ACTION_ASSIST`;
it is not a built-in speech service. Test the remote voice button and Sonora's
voice entry separately, with and without a usable assistant. Verify opening,
speech, return to Sonora and a clear unavailable message. Preserve voice
entry when changing search. Sonora cannot guarantee a vendor's assistant,
microphone or network service works perfectly.

## 6. Search icon and Miracast text

Ask the owner which search icon they mean: the home-screen icon or one inside
Settings. Observe its focus, animation, response and any performance cost;
fix the demonstrated issue rather than guessing.

Review the Miracast title/subtitle on the home screen for size, position,
readability and transitions. Ask what presentation the owner prefers before
making a subjective design change. Do not change casting behavior.

## 7. Xiaomi / PatchWall cleanup

The owner wants unwanted TV software disabled, but the exact packages and
tradeoffs need agreement. The TV has enabled Xiaomi/PatchWall-related
packages including `com.mitv.tvhome.atv` and `com.mitv.tvhome.mitvplus`, as
well as casting and update services. `com.xiaomi.statistic`, `com.mitv.dream`
and `com.mitv.tvhome.michannel` were reported disabled. Installed or enabled
does not mean running or consuming significant resources.

Inventory actual state and resource use, investigate each package's role,
and present a reversible per-package plan. Get explicit approval for each
scope before changing TV packages. Preserve a working launcher, casting,
updates and recovery; verify after each approved change. Do not run Sonora's
bulk tidy-up blindly. `tools/Cleanup.java` has a hard-coded package list and
should not be assumed safe for every device.

## 8. Files: clarification needed

The owner mentioned making the file manager optional, but their wording was
ambiguous. Ask whether they want a setting to show/hide Files or whether it
must remain available. Hiding an entry is not the same as removing the app,
its data, or its feature. Do not implement until clarified.

## Verification and order

1. Confirm the two open questions: search icon and Files behavior.
2. Diagnose and test the cloud transition; implement only on explicit go-ahead.
3. Make performance-level behavior visible and verifiable.
4. Measure Display launch; fix only a confirmed Sonora cause.
5. Implement native keyboard while retaining and testing voice access.
6. Address the search icon and Miracast text after owner clarification.
7. Inventory TV packages and get approval before any package changes.

Check every caller of shared code. Follow project rules: minSdk 23, zero new
dependencies, 1 GB devices first, no unwanted background work, and TV safety
rules in `AGENTS.md`. Build and unit-test in WSL as the project requires;
use a release/perf build for measurements. Record actual device evidence and
limitations. Update docs and the session log when files change.

## Primary references

- https://developer.android.com/topic/performance/vitals/render
- https://developer.android.com/topic/performance/tracing
- https://perfetto.dev/docs/getting-started/system-tracing
- https://developer.android.com/develop/ui/views/touch-and-input/keyboard-input/visibility
- https://developer.android.com/training/tv/get-started/navigation
- https://developer.android.com/reference/android/content/Intent#ACTION_ASSIST
- https://developer.android.com/reference/android/app/ActivityManager#isLowRamDevice()

Web search returned an error in this session; the official pages above were
opened directly. Do not treat the low-frame-rate recording or aggregate
graphics numbers as proof that a GPU optimization is needed.
