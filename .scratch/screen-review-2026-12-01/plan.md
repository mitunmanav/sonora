# Complete Sonora screen review plan

**Goal:** A route-complete screenshot inventory with image-based HY4 findings
and a precise root review of changes, logs and coverage.
**Spec:** spec.md. Existing checkout retained at owner's request; no commits.
**Execution:** opencode/hy4-flash-free#high through local OpenCode. Root owns
plan and acceptance. One TV controller, no parallel device activity.

## 1. Inventory and capture diagnosis (HY4; no mutations or TV control yet)

- Read AGENTS.md, docs/DEVELOPMENT.md and only route/capture owners needed.
- Map route -> distinct states -> current capture labels -> missing states.
  Use ToolActivity, SettingsPanel/SettingsHomeView, ToolsPanel/QuickPanel,
  HomeOverlays/HomeAppActions/HomeScreensaver, FilesMenus/FilesWindow,
  ScreenCaptures and feature panels as starting points. Follow named routes;
  do not read the whole repository.
- Inspect existing screenshot evidence with an image-capable tool. Confirm
  vision support by describing the focused control in manual-clock.png.
- Diagnose the null-screenshot path in ScreenCaptures using the two saved
  failure logs. Propose the smallest bounded capture fix and exact verification.
- Write inventory.md and task-1-report.md here. No source edit, build, device
  command or Git mutation in task 1. Report blocked states explicitly.
- Root reviews the route table and precise proposed diff before task 2.

## 2. Capture reliability and coverage (HY4 after root task-1 acceptance)

- Modify only the existing native capture harness and necessary test-only
  helpers. Root will provide the accepted scope after task 1. Never weaken
  assertions or silently skip an uncaptured state.
- Assert requested state is actually visible (including saver clock overlay).
  Bound retries and log retry/failure category without user data.
- Build native APK in WSL, install compatible helper, run a narrow failing
  group before the fix and after it. Preserve pre-fix evidence.
- Root reviews changed methods and their callers; no repeated whole-repo read.

## 3. Every-screen capture and visual review (HY4, sole TV controller)

- Execute inventory in bounded groups on the optimized app; internal-only
  checks may use debug then restore optimized. Save raw logs and screenshots
  under app/build/screen-review-2026-12-01/ (git ignored).
- Record each row as captured/blocked/failed with exact image, theme/mode,
  expected focus/state and evidence. Missing image means incomplete row.
- Pull and inspect every image. Report per-screen issues and ranked common
  improvements with screenshot evidence, LOW-tier implications and smallest
  practical change. Do not implement design suggestions.
- Preserve settings, clean own generated gallery exports and fixtures, return
  Home, record build/signature/focus and new crash evidence.
- Root checks coverage against routes, every reported issue against its image,
  representative images for every screen family, and the exact harness diff.

## 4. Close out (root)

- Run changed-harness checks plus required final JVM/release verification.
- Append PLAN session and update requirements statuses, preserving history.
- Report split verdict, capture counts, real findings, evidence links and all
  remaining blocked states. No claim that unsupported hardware was tested.
