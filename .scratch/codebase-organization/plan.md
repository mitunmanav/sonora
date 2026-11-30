# Codebase organization implementation plan

Execution: implement task by task in the current checkout. Use installed OpenCode
HY4 Flash at high effort for the Files task if available; root owns integration
and verification. No exact-model substitute without reporting it.

**Goal:** Make feature work local and failures diagnosable without changing UI.
**Architecture:** Concrete feature-owned loaders, existing Activities as hosts,
pure logic tested on the JVM, platform rendering checked by native suites.
**Spec:** [spec.md](spec.md).
**Stack:** Java 17, Android API 23+, JUnit4, existing Python/shell scripts.

## Constraints and review focus

- Preserve all existing dirty screen-identity changes; no reset, package shuffle,
  dependency addition, broad keep rule or UI redesign.
- Requests may finish after replacement, release, destruction or permission loss.
  Check delivery at publication time, not just before decoding.
- Rapid focus/navigation must not accumulate expensive work. Keep at most one
  pending wallpaper decode; cancel obsolete folder and thumbnail work.
- Missing/denied/removable storage must give a visible result and allow retry.
- Bitmap references may still be drawn. Do not recycle published/shared images.
- Cancellation/interruption must not be reported as a new user-visible failure.
- Build in WSL; edit and use Git from Windows. Do not touch the TV.

## 1. Screen identity baseline

- [x] Review the existing ScreenStack owner changes and every former topTitle caller.
- [x] Retain regression coverage for renamed/duplicate titles, refresh, Back and
  replacement. Record that native checks need a device; compilation is not a run.

## 2. Files loading and thumbnails (OpenCode-owned scope)

Files: add `files-core/src/main/java/com/mitun/files/FolderLoader.java` and
`Thumbnails.java`; modify only `FilesActivity.java`; add focused tests under
`files-core/src/test/java/com/mitun/files/`.

- [x] Write FolderLoader tests first: real temporary-folder sorting/filtering;
  empty vs missing vs unreadable; denied metadata; old completion after a newer
  request; cancellation after worker completion but before UI delivery; retry
  after failure; close prevents delivery and new work. Use executors/latches.
- [x] Implement `FolderLoader` as pure Java. Inject its worker and publication
  executors. Keep the existing Files serial executor shared with mutations.
  Own requested/listed/generation state inside the loader; expose load, cancel,
  close and the two queries needed by onResume. Keep worker ownership explicit.
- [x] Make FilesActivity bind loader results and display existing messages.
  Permission loss invalidates results; destruction closes loading before shutdown.
- [x] Move thumbnail sampling, cache, worker and row-binding into `Thumbnails`.
  Preserve 6 MiB cache, 62 dp request, RGB_565 and LOW skip. Own clear/close;
  clearing must prevent an in-flight callback refilling the cache. Check recycled
  ItemCell identity before publication; do not touch views from the worker.
- [x] Add native checks if Android bitmap behavior cannot be checked on the JVM;
  do not add fake Android defaults or a mocking dependency.
- [x] Run files-core JVM tests in WSL. Report changed files, exact results and limits.

## 3. Home wallpaper owner (root-owned scope)

Files: add `app/src/main/java/com/mitun/sonora/ui/WallpaperLoader.java` and
`app/src/test/java/com/mitun/sonora/ui/WallpaperLoaderTest.java`; modify
`HomeActivity.java`. Keep existing WallpaperCache and BackdropView owners.

- [x] Write deterministic request-lifetime tests with an injected decoder and
  controlled publication executor: replacement, release before delivery, decode
  failure then retry, shutdown and bounded pending work.
- [x] Implement `WallpaperLoader` with load/release/close and a listener for blur
  and full-image results. Its Request fixes index, URI, dimensions and tier;
  Result carries full bitmap, glass source and blur. Keep decoding, GPU conversion,
  worker priority, cache read/write and trace section inside this owner.
- [x] Preserve same-key full-image reuse, duplicate-in-flight suppression, bundled
  cache only, cached blur before full decode and cache write after publication.
- [x] Replace HomeActivity decode block with result binding and existing glass
  rebake. Release invalidates requests and clears large references; destruction
  closes the worker. Layout, focus and glass geometry stay unchanged.
- [x] Run targeted JVM tests and review every former wallpaper-state caller.

## 4. Diagnostics and feature map

Files: modify feature loaders, AppRepository/Home app-load boundary as needed,
AGENTS.md, docs/ARCHITECTURE.md, README.md; add docs/DEVELOPMENT.md.

- [x] Log actionable failed operations with constant operation names and exception
  class/category only. No untrusted messages, stack traces containing paths,
  per-frame/per-tile logs, telemetry or persistent recorder.
- [x] Document feature entry points, implementation/state owners, cleanup, tests
  and the concrete removal checklist including routes, preferences, permissions,
  resources and manifest declarations shared by other features.
- [x] Document debug workflow: reproduce, run narrow test, capture bounded log or
  trace, fix owner once, verify full suites; distinguish JVM and device evidence.
- [x] Add concise working rules: feature-owned work, stable screen identity,
  small interfaces, observable failure, tests at behavior boundaries.

## 5. Integration and final verification

- [x] Review complete diff against spec, especially cancellation and shared bitmap
  lifetime. Remove obsolete imports/fields/methods and avoid duplicate owners.
- [x] WSL: `./gradlew :app:testDebugUnitTest :files-core:testDebugUnitTest`.
- [x] WSL: `./gradlew :app:assembleRelease :files:assembleRelease :app:assemblePerf :app:assembleDebugAndroidTest`.
- [x] WSL: `python3 -m unittest discover -s scripts -p 'test_*.py'`.
- [x] Check diff whitespace and record test counts. Do not describe device suites
  or performance as passing merely because APKs compile.
- [x] Update requirement status and append PLAN.md session entry through docs-sync.
  Record remaining UI coordination and hardware verification honestly.
- [x] Report completed work, plan link, checks and material limits. No push/install.

## Execution ledger

2026-11-30: Initial plan written before implementation. Existing screen-identity
work is the baseline. User explicitly requested plan-and-proceed and OpenCode HY4
assistance. Reuse this checkout to preserve the reviewed dirty baseline.

2026-11-30: All five tasks implemented and reviewed. HY4 Flash high wrote Files
loaders/tests; root reviewed and corrected its count assertion and added the
failed-reload retry regression. Root implemented wallpaper ownership and eight
JVM request tests. The exact OpenCode review model returned insufficient-credit
402 before reviewing; repository fallback is root review, not another model.
Final result: 190 JVM tests, 15 script tests, both release builds, perf and native
APK build pass. Native suites were compiled only; no hardware/performance claim.
Ruling: keep existing UI coordination in Activities — extracting loading owners
solves the identified coupling without a navigation/framework rewrite. Complex
layout/focus changes still require device checks.
Ruling: preserve a small package-private bitmap-cache inspection seam for native
tests — tests must observe trim/no-late-refill behavior with real Android images;
no mocking dependency or broad production interface was added.