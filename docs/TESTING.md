# Testing rules

Owns test design, execution commands, verification gates and evidence.
Code ownership/workflows live in [Development](DEVELOPMENT.md); documentation
upkeep lives in [Documentation management](DOCUMENTATION.md).

## Select the test by the failure it must catch

| Behavior under test | Required approach |
|---|---|
| Pure rules, parsing, ordering and boundary inputs | Local JUnit4 through the feature's callable behavior. |
| Filesystem/protocol behavior or collaborating pure components | Focused JVM integration test using temporary files or loopback sockets where those real boundaries matter. |
| Android lifecycle, main-thread delivery, views, D-pad focus, Back and permissions | Focused native device check; local logic tests alone do not prove framework behavior. |
| Routes across screens/features | A small representative journey checking actual destination, result and return. |
| Appearance, rendering speed or hardware capability | Separate visual/performance/device evidence matching the claim; screenshot presence alone is insufficient. |

Use the smallest scope that detects the failure. Reuse the nearest suite rather
than repeating the same contract in several layers. Keep broader checks when
they catch a distinct integration/platform failure. No fixed test-count,
coverage-percentage or layer-ratio target replaces behavior coverage.

## Write tests around contracts

- Name the condition and expected result. Keep setup, action and assertions
  readable; group assertions for one outcome and split unrelated scenarios.
- For non-trivial logic, cover the ordinary result and relevant boundaries,
  failures/recovery, cancellation, lifetime and side effects. Record hardware
  cases that cannot be reproduced. Trivial forwarding or framework behavior
  alone does not justify a new unit test.
- Assert exact meaningful results and preserved state, not merely non-null/no
  crash. For writes, check contents and source/destination safety; for Cancel,
  check that saved settings stayed unchanged.
- Exercise the supported behavior boundary. Inspect internal details only when
  they are themselves a contract, such as bounded work/cache size. Keep debug
  reflection fixtures isolated; optimized routes must survive R8 renaming.
- Use small explicit fixtures and existing controllable dependencies. Named
  JUnit4 parameter cases suit repeated input/output rules; do not add a generic
  fixture framework or dependency for a few cases.
- For a bug fix, reproduce the defect in the nearest test before fixing it
  where feasible. Record why reproduction was unavailable. A regression check
  must distinguish the broken behavior from the correction.

## Make asynchronous tests deterministic and safe

- Hold/release worker and delivery tasks to force replacement, late completion,
  release and close. Assert obsolete results are rejected at publication, not
  only when computation starts. Retain a real-worker check where locking or
  termination is the behavior being tested.
- Wait for completion signals or named observable states. Read Android UI state
  on main; queue idle alone does not prove a background worker finished. Use
  bounded, moderate polling only where a suitable signal is unavailable.
- Preserve delays that are intentional input, such as a double-press interval.
  Replace arbitrary readiness sleeps with completion checks. Timeouts protect
  against hangs; speed claims need separate optimized-build measurements.
- Propagate worker/main-thread failures to the test reporter. Release held work,
  close sockets/workers and restore touched state in teardown/finally, including
  failing runs. Use disposable files, never owner files or real credentials.
- A targeted transient screenshot-acquisition retry may remain bounded and
  visible. Do not rerun a failing assertion until it passes, suppress failures
  or weaken expectations to make the suite faster.
- Report failure, unsupported/blocked and intentional skip distinctly. Native
  runs require expected PASS results and no FAIL/crash/unknown-suite result;
  an adb command's successful exit alone is not test success.

## Verification phases

Use the [test template](templates/TEST.md) when adding or revising a contract.
Run from a configured JDK 17 and Android SDK environment for Java and APK checks.
The host runner never contacts a device.

| Phase | When | What runs |
|---|---|---|
| Quick | While editing one contract | One named JVM class or one Python test file. |
| Medium | Before handing back edits spanning features or shared tests | All root launcher/Files JVM tests plus host script tests. |
| Full | Release candidates and shared production refactors | Medium plus both release APK builds and launcher instrumentation APK compilation. Release sign-off also needs relevant native runs on authorized hardware and any performance measurements the change claims. |

```sh
python3 scripts/verify.py quick app com.mitun.sonora.HomeFocusTest
python3 scripts/verify.py quick files-core com.mitun.files.FolderLoaderTest
python3 scripts/verify.py quick scripts test_startup.py
python3 scripts/verify.py medium
python3 scripts/verify.py full
```

Match the phase to changed behavior using the completion table below. A green
full **host** run isn't a green native run. Keep unknown or unavailable
hardware checks open. The independent phone app has its own gates below;
the runner does not build or test it.

## Verification and evidence

For sources and examples behind the testing rules, read
[efficient Java Android testing](research/JAVA-ANDROID-TESTING-2026-12-01.md).

Run the narrow relevant test while editing. Before claiming completion, select
the required checks by changed behavior:

| Change | Completion checks |
|---|---|
| Launcher/Files production code or shared refactor | Both root JVM suites and both release builds; relevant native behavior checks for affected platform paths. |
| Phone companion production code/build | Its independent JVM suite and release build; relevant native checks for affected platform paths. Bridge changes also require the launcher gates. Current owner stop overrides execution; record unrun checks. |
| JVM tests only | Changed suite/module; both JVM suites when shared test support or cross-module behavior is affected. |
| Native harness/fixtures | Build the helper and compatible target; execute affected groups on the stated device/build. Compilation alone leaves device verification open. |
| Host scripts | Python script suite; Android checks too if Android source changed. |
| Documentation only | Current local links/anchors, factual consistency and diff whitespace; no app build solely for prose. |
| Full release baseline | Both JVM suites, both release builds, Python script suite and agreed native/device release checks; list missing hardware evidence explicitly. |

Required check unavailable or failing: report the exact limitation and remaining
work; do not label the affected behavior verified. Once appropriate checks pass,
repeat/broaden only for a new change, failure or unresolved concern. Test-efficiency
work must retain the same contracts and compare execution time separately from
Gradle startup/build time before claiming a speedup.

Build/test in WSL with JDK 17; use the [commands below](#commands).

Compile `:app:assembleDebugAndroidTest` for native changes. To execute, follow
the target/test APK installation instructions in [README.md](../README.md#build).
The `apps` suite includes screen identity, wallpaper-cache race and thumbnail
lifetime checks. A compatible installed APK pair and a dedicated TV window are
required. Compilation alone is not a passing device test. Preserve user data
and return to Sonora Home.

## Commands

Build and test in WSL only (Windows has no Java). Gradle commands mirror `.github/workflows/ci.yml`; script tests are separate and not run in CI:

- Unit tests: `./gradlew :app:testDebugUnitTest :files-core:testDebugUnitTest`
- One test: `./gradlew :app:testDebugUnitTest --tests 'com.mitun.sonora.FooTest'`
- Release build: `./gradlew :app:assembleRelease :files:assembleRelease`
- Script tests (not CI): `python3 -m unittest discover -s scripts -p 'test_*.py'`

No lint/format/typecheck task in CI: verification is unit tests + release build
(+ `Sole author` commit check). Unit tests are JUnit4. The `perf` build
(`./gradlew :app:assemblePerf`) is release signed with the debug key — for
on-device measuring, not what CI runs.

## Independent phone project

The root build and CI cover launcher/Files only. `companion/` has its own
settings, wrapper and dependency repositories; root `:companion:*` tasks no
longer exist. Run these host checks from the independent project with JDK 17:

```bash
cd companion
bash ./gradlew testDebugUnitTest
bash ./gradlew assembleRelease assembleDebugAndroidTest
bash ./gradlew lintDebug
```

SDK configuration is local to this project (`companion/local.properties`,
ignored, or the SDK environment). The native test APK is a compile check,
not proof of pairing, administration, file safety or TV interoperability.
The phone, TV and emulator stay off until the owner authorizes device runs.
See the [companion effort](../.scratch/phone-companion/spec.md) for historical
evidence and release gates.
