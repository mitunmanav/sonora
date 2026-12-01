# Task 1 report — inventory and capture diagnosis

Status: task 1 complete. No build, device command, TV control, source edit or
Git mutation. Full route table is in `inventory.md`.

## What was checked

Read `AGENTS.md`, `docs/DEVELOPMENT.md` and only the named route/capture
owners. Did not read the whole repository. Inspected the existing logs and the
73-image `exports/` listing. Opened one image with an image-capable tool.

Vision proof: `app/build/split-verification-2026-12-01/manual-clock.png`
shows a technical-mode `Clock` settings page. The focused control is the white
`24-hour clock` pill with value `Off`; `Show the date` and `Show seconds` are
dark rows below it, both `Off`. This proves image access. No other image was
visually reviewed in task 1; all other statuses come from instrumentation logs
and export names only.

## Coverage verdict

70 completed captures exist: 18 Home, 30 Files/Share, 10 Wallpaper and 12
transition. Three Tools exports are partial. No Tools page after
`dark-home-screen` was captured. `dark-saver-info.png` and
`light-saver-info.png` exist, but the harness sends `KEYCODE_DPAD_UP`, which
`SaverKeys.action` maps to `WAKE`; those images cannot prove clock-overlay
coverage. Blocked states are listed in `inventory.md` and must not be counted
as captured.

## Null-screenshot diagnosis

`ScreenCaptures.java:433-434` takes one screenshot and throws on null. There
is no retry, no check that the activity window is attached and visible, and no
retry/failure category in the report. `settle()` at `:385` only waits for idle
plus 700 ms.

Both failures happen right after `open("settings", page)` at `:99-101`.
`launch()` at `:379-383` finishes the old `ToolActivity` and starts a new one
with `FLAG_ACTIVITY_CLEAR_TASK`, so every page switch swaps the window. The
null return appears at that swap: first failure at the first page switch,
second failure at the second. Most likely cause is a window-availability race;
the logs do not contain the platform's internal reason, so do not present this
as proven.

## Proposed smallest bounded fix

One file: `app/src/androidTest/java/com/mitun/sonora/ScreenCaptures.java`.
No application source change.

1. In `capture()` (`:428-457`), replace the single `takeScreenshot()` call
   with a bounded loop of at most five attempts. Before each attempt, assert
   the decor view is attached and the activity is not finishing; if not,
   wait one bounded `settle()` step and retry. After a null bitmap, log
   `RETRY <name> attempt <n>` in `report`, wait one bounded `settle()` step,
   then retry. After the bound, fail with
   `AssertionError("SCREENSHOT_NULL: <name> after 5 attempts")`. Keep the
   existing `clipped`, `badFocus`, PNG write and `inventory.txt` reporting
   unchanged. Do not skip a label.
2. In `home()` (`:173-175`), stop using `KEYCODE_DPAD_UP` for saver info.
   Save `ss_clock` and `welcome` in `run()` (`:36-45`, restored in `finally`
   at `:86-90`); set `ss_clock` to 0 for this group. After
   `click("Screen Saver")` and the `screensaver` capture, send
   `KEYCODE_DPAD_CENTER`, then assert on the main thread that
   `((HomeActivity) activity).saver.screensaver != null` and
   `infoOverlayShown()` is true. Capture as `<theme>-saver-clock`. This is the
   `On tap` overlay path in `SaverKeys.action` and `HomeScreensaver`.
   Restore `ss_clock` and `welcome` even on failure; the wizard writes
   `welcome=true`, which the current harness does not undo.
3. Do not change navigation architecture unless the bounded retry is proven
   insufficient on the narrow run. The relaunch pattern is the trigger, not
   a reason to rewrite `ToolActivity`.

## Exact verification for task 2

Baseline before the fix, in WSL:

```sh
./gradlew :app:assembleDebug :app:assembleDebugAndroidTest
adb install -r -t app/build/outputs/apk/debug/app-debug.apk
adb install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w -e check screens -e capture tools \
  com.mitun.sonora.test/com.mitun.sonora.DeviceChecks \
  | tee app/build/screen-review-2026-12-01/tools-before.log
```

Use `SONORA_TV` and `scripts/tv.sh tv` to confirm the target before any ADB
command. Preserve the existing `split-verification-2026-12-01` logs.

After the fix, rebuild both APKs and rerun the same `tools` command into
`tools-after.log`. Acceptance: no `FAIL`, `INSTRUMENTATION_CODE: -1`, full
Tools label set for dark and light, `clipped help: 0`, `incorrect focus: 0`,
and every `RETRY` line within the five-attempt bound. Then run the `home`
group and accept only if both `<theme>-saver-clock` images exist and the
assertion proves the overlay was visible while the saver stayed up. Then run
`audit`; all permitted states must have images. Closeout stays with root:
JVM suites, release builds and docs-sync.

## Root review asks

- Approve or narrow the one-file harness scope above before task 2.
- Confirm that blocked states in `inventory.md` stay blocked, not captured.
- Confirm that the saver-clock label replaces the invalid `saver-info`
  coverage rather than adding a success claim to it.

## Paths

- `.scratch/screen-review-2026-12-01/inventory.md` — route/state/capture table
  and diagnosis evidence.
- `.scratch/screen-review-2026-12-01/task-1-report.md` — this report.
