# Screen review resume state

## Presentation design interview — 2026-12-02

Design interview complete for this pass. Owner accepted D1–D14: visual character, task-specific dialog patterns,
typography roles, direct wording, a limited OpenMono candidate role, alignment
and task-dependent focus/Back. The [decision record](screen-review.md#presentation-decisions--2026-12-02)
owns these agreements and deferred work. Inspected OpenMono's upstream
description/OFL text; final adoption awaits visual comparison.
No font assets downloaded. Design only; no implementation or device work.
Sony correction/progress, destructive-action meaning, missing-opener focus
recovery, draft spacing/overflow, submitted-request cancellation limits and
exact settings-reset copy are also agreed. Full review and all fixes remain
open. A future design comparison can apply these rules to representative forms,
pickers and confirmations; no such mockups or runtime checks were made here.

## Offline review — 2026-12-02

Presentation follow-up: owner requested subtle interaction/visual details and
Apple tvOS references. The [presentation sweep](screen-review.md#presentation-sweep--2026-12-02)
adds F4–F8 alongside the initial three findings; [research](../../docs/research/TVOS-26-PRESENTATION-2026-12-02.md)
records official guidance, font/kit licence restrictions and an independent
Sonora design direction. PIN source already requests numeric masked input;
saved Sony images show the address form, not PIN keyboard coverage. No fixes.

Owner has no physical TV available. [Offline report](screen-review.md),
[image ledger](captures.csv) and [coverage gaps](coverage-gaps.csv) are the
current resume point. Reviewed all 266 distinct nonempty PNG contents from 479
saved files (212 additional identical copies; one zero-byte file excluded).
Three ranked visual findings: light wallpaper-overlay contrast, Files keyboard
occlusion of input buttons, and light full-grid app-label contrast. No fixes.

Later saved logs extend the older handoff: settings-ext reports 34 captures,
home-ext 24, both code -1. Files-ext fails at dark-files-share-route, code 0;
ten earlier completed labels have no matching named saved export. Full review
remains incomplete. App-detail transitions and absent visible focus cannot be
accepted as settled layout/focus proof. No fresh tests, builds, captures, device
actions or restoration claims. Gallery and original images remain ignored local
build artifacts. Missing states need future Android-runtime/device evidence.

## Previous handoff — historical

Snapshot cleaned on 2026-12-01; no new captures or device checks in this cleanup.
This file records the last handoff, not a running agent or current TV controller.
Follow [spec](spec.md), [plan](plan.md), [inventory](inventory.md) and
[narrowed fixture acceptance](fixture-root-acceptance.md).

## Established historical evidence

- Task 1 inventory and task 2 harness reports remain here. Task 2 acceptance was
  recorded in the previous progress ledger; the separately named
  task-2-root-acceptance.md was not retained. Use the actual report, logs and
  images rather than treating that missing filename as an approval artifact.
- Last recorded baseline: Tools 106 + Home 18 + Files 30 + wallpaper 10 +
  transition 12 = 176 successful capture labels, raw result -1 and zero reported
  clipping/focus errors. Distinct valid image review is still unfinished.
- Corrected task-2 Home images show the actual saver clock/location/attribution
  while saver remains visible. Older saver-info captures that woke with Up
  do not establish that state. The system/Hide menu and empty switcher were
  previously misclassified; user/Uninstall and populated switcher are separate.
- Screenshot acquisition accepts a target-owned dialog window. Raw input taps
  previously put the app in touch mode; capture setup restores D-pad mode.
  Do not change production tile focus behavior to compensate for the harness.

## Last source/handoff state

- HY4 high session hit its provider quota and stopped. Owner chose to continue
  in the current agent under AGENTS fallback. No helper is presumed running.
- Root repaired partial harness issues: unbundled Files signature/theme handling,
  debug-only references in DebugScreenCaptures, reflection signatures, main-thread
  UI/dialog handling, real geometry, cleanup and toolbar content descriptions.
- Consolidation session 61 subsequently built the native helper and passed
  193 JVM and 15 script tests plus release builds. Those are historical compile/
  test results, not execution of the remaining capture groups.
- Settings-ext/home-ext/files-ext/unbundled/debug fixtures still require actual
  runs and image review. The local driver was
  app/build/screen-review-2026-12-01/review.sh; inspect before reuse. Artifact
  availability, installed APK and device state must be checked afresh.

## Rules that override old drafts

- Reset app order is immediate: focus/capture only. Do not invoke it.
- Handle short pages without inventing scroll failures; use the actual Move Here
  clipboard label. Unbundled Appearance recreates/toggles rather than a picker.
- No hardcoded installed-app lookup or invented Grid metrics. Debug fixtures
  use real renderers, fresh isolated panels, exact signatures and finally cleanup.
- SonoraDreamService is part of Sonora, not an external settings screen. Do not
  change dream selection without an explicit restoration plan and authorization.
- Missing/duplicate images and failed labels do not increase coverage. Every
  accepted image needs inspection before the full review can be called complete.
