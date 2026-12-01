# Efficient Java Android testing for Sonora

Researched 2026-12-01 using official Android, JUnit4 and Google testing sources.
Recommendations below are adapted to Sonora; they are not an implemented test
rewrite or a measured speed improvement. Java 17, JUnit 4.13.2, platform-only
Android code, API 23 and WSL builds remain the current constraints.

The owner subsequently requested concrete development rules. The adopted rules
live in [Development](../DEVELOPMENT.md#testing-rules); this note retains the
research rationale. Publishing rules does not mean existing tests were rewritten.

## Main finding

Choose the smallest test scope that can reliably detect the behavior's failure.
Android recommends numerous small tests, fewer broad tests and a strategy
adapted to actual platform/hardware needs. It does not make unit tests a
substitute for device behavior. This fits a TV launcher with real Canvas,
focus, lifecycle and vendor APIs. [Android testing strategy](https://developer.android.com/training/testing/fundamentals/strategies)

Google's testing guidance also favors focused integration checks when a failure
is in the connection between components; a whole-app journey is not always
necessary. [Focused integration versus end-to-end tests](https://testing.googleblog.com/2015/04/just-say-no-to-more-end-to-end-tests.html)

## What the current code already does well

These are source observations, not fresh passing results or a whole-suite audit:

- `files-core/.../FolderLoaderTest.java` holds worker/delivery tasks and selects
  completion order. It checks real temporary directories, filtering/errors and
  request publication without guessed sleeps.
- `app/.../ui/WallpaperLoaderTest.java` controls decode/release/publication and
  checks queued stale results, rapid replacement, retry and close. It waits for
  executor completion and verifies worker termination in teardown.
- `files-core/.../FileOpsTest.java` verifies file contents and original-file
  preservation, collisions, cancellation and symlink behavior using real temp
  files. Those are safety contracts worth keeping.
- `app/.../tools/FileServerTest.java` combines parser checks with local socket
  behavior, socket timeouts and server cleanup. A local socket test is a JVM
  integration test, not a pure unit test; that is useful coverage.
- `DeviceChecks` selects feature suites and reports unknown names as failures.
  UI exceptions are returned from the main thread to the suite reporter.
- CI currently runs both JVM suites and both release builds. Device suites and
  Python script tests are separate. Preserve those distinctions.

## Where each check belongs

Android distinguishes workstation JVM tests from instrumented device tests;
local tests are faster for logic but cannot directly exercise real framework
behavior. [Local tests and their limits](https://developer.android.com/training/testing/local-tests)

The following split is a Sonora recommendation, not a mandated tool migration:

| Layer | Sonora examples | Why keep it here |
|---|---|---|
| Pure JVM behavior | Grid/search/order, scene selection, input/address validation, timing decisions | Many boundary/error inputs with little setup. |
| JVM component/integration | Folder loading plus real temp files; file mutation; loopback Share requests; controlled worker/delivery boundaries | Verify collaborating code and real I/O without booting Android. |
| Focused device feature | ScreenStack identity/Back, preview cancel, real thumbnail binding, Sound read-back, lifecycle cleanup | Android dispatch, views/services and resources are the behavior under test. |
| Few complete journeys | Home to Settings and Back; Files to Share then leave; approved Inputs cancel path | Catch route and lifecycle wiring defects that smaller tests miss. |
| Separate visual/performance/device evidence | Dark/light captures, LOW effects, optimized frame/startup measurements, physical 1 GB and supported TV models | Pixels, speed and hardware capability need matching evidence. |

Do not impose a percentage of tests in each layer. Pick the layer by failure
risk and fidelity needed. A device fixture does not prove real hardware support;
a screenshot does not prove write safety or smooth rendering.

## How to write one useful feature test

Android recommends normal and edge cases, including corrupt input, storage
failure and recreation. It cautions against spending tests on framework
internals and against using coverage alone as a quality claim.
[What to test](https://developer.android.com/training/testing/fundamentals/what-to-test)

For Sonora, use a short contract list before coding a test. Include only relevant
rows; do not multiply every feature by every device/theme/input combination.

| Contract | Example of a meaningful assertion |
|---|---|
| Ordinary result | Search returns the expected apps/order, not merely a non-null list. |
| Boundary/input class | Empty query, no apps, Unicode/case handling; exact parser size limit and one past it. |
| Failure and recovery | Failed load reports the right category; retry succeeds without stale state. |
| Replacement/lifetime | Old completion cannot publish after a new request, release or close. |
| Side effects and safety | Cancel leaves saved settings unchanged; failed copy preserves source/old destination. |
| Android integration | Back restores the actual opener/focus; hidden screen releases its own worker/server. |

Use a behavior name such as `releaseRejectsQueuedDeliveryAndAllowsSameRequestAgain`.
Keep arrange/action/assert visible. Several assertions are appropriate when they
describe one result; split unrelated scenarios so one failure does not hide all
remaining cases. Named JUnit4 parameter rows help repeated input/output cases
without a new library. [JUnit4 parameterized tests](https://junit.org/junit4/javadoc/latest/org/junit/runners/Parameterized.html)

Assert observable outcomes through the feature's supported boundary. Avoid
locking tests to private field names or exact internal call sequences unless
that detail is a real contract, such as preventing duplicate decoding. This
makes behavior-preserving refactors cheaper. [Test behavior rather than implementation](https://testing.googleblog.com/2013/08/testing-on-toilet-test-behavior-not.html)

## Asynchronous work: control order, not luck

Android's test-double guidance supports controllable dependencies and keeping
external services out of repeatable tests. For Sonora, small handwritten fakes,
existing executor seams and package-private constructors can provide that
control without a mocking/DI framework. Real I/O remains valuable where filesystem
or protocol behavior is the contract. [Android test doubles](https://developer.android.com/training/testing/fundamentals/test-doubles)

Recommended race sequence for a loader:

1. Request A; let its worker finish but hold the main-thread delivery.
2. Replace with B; deliver A and assert no obsolete publication.
3. Complete/deliver B and assert exactly its result.
4. In separate cases, release/close before delivery and assert no publication;
   verify retry after release if supported, and rejection after close.

Keep controlled scheduling tests for reproducible interleavings, plus a bounded
real-worker check where locking/termination is itself the risk. Capture errors
from worker tasks through futures/listeners; do not let an uncaught background
assertion become an apparently passing test. Release held work in finally and
shut workers down even when an assertion fails.

## Device harness: the clearest improvement target

Source examples: `ScreenCaptures.settle()` always sleeps 700 ms;
`AppChecks.filterInk()` sleeps 600 ms before inspecting focus/ink. Other waits
already poll explicit states. Some delays, such as a double-Home interval, are
intentional test inputs and must not be blindly removed. Reflection exists in
debug fixtures and renderer checks; prefer visible behavior for optimized routes
without weakening meaningful internal checks.

Android explains why arbitrary sleeps make UI tests slower and still unreliable
on slower devices, and recommends synchronizing with asynchronous work through
Espresso idling resources. That is guidance about Espresso, not a claim that
Sonora already uses it. [Asynchronous UI synchronization](https://developer.android.com/training/testing/espresso/idling-resource)

Sonora adaptation: use existing completion signals where available. Otherwise
use a bounded wait for a named observable state, with main-thread-safe reads,
moderate polling and last-observed-state diagnostics. Main queue idle alone
does not establish worker completion. Keep a generous hang deadline separate
from actual performance measurement. Retry screenshot acquisition only for its
documented transient failure; never retry the whole failing assertion until it
passes. Emit explicit failure/skip/unsupported results and verify the host treats
them correctly, rather than trusting only adb's process exit status.

JUnit4 warns that method timeouts are scheduling-sensitive and run the test
method on a different thread from Before/After. Use timeouts as hang protection,
not assertions of device speed; consider its Timeout rule when fixture thread
consistency matters. [JUnit4 timeout behavior](https://junit.org/junit4/javadoc/latest/org/junit/Test.html)

TemporaryFolder cleanup is silent on deletion failure by default; JUnit4's
assured-deletion option can expose leaked handles. Adopt it selectively where
cleanup is part of the test's safety contract, after checking existing teardown.
[JUnit4 temporary resource cleanup](https://junit.org/junit4/javadoc/latest/org/junit/rules/TemporaryFolder.html)

## Proposed next pass and success measures

1. Establish runtime/reliability baseline: report Gradle wall time separately
   from test execution, native suite duration, wait time and any observed flakes.
   Inspect critical feature contracts, not just test counts/coverage percent.
2. Improve one focused native check first, such as filter ink readiness. Prove
   it still catches the wrong focus/ink and reports timeout without a long fixed
   sleep. Then address repeated readiness delays in the capture harness, keeping
   deliberate gesture/timing inputs intact. No generic test framework rewrite.
3. Use loader tests as exemplars for new asynchronous features. Add a missing
   contract only after reviewing existing cases; do not duplicate them under a
   second suite. For regressions, show the targeted test fails with the specific
   bug restored in an isolated/disposable check, then passes with the fix.
4. During edits run the narrow test first. Before finishing shared code work,
   retain both JVM suites/release builds and relevant native/script checks from
   DEVELOPMENT. Keep a small smoke journey set separate from the full screenshot
   inventory. Use a compatible optimized build for R8-sensitive paths and perf
   measurements; keep debug fixtures labelled separately.
5. Accept a test improvement only if the original behavior remains covered,
   failure messages identify the broken contract, cleanup holds on failure, and
   recorded runtime/reliability improves or the added safety justifies its cost.
   No speedup or flake-rate claim is established by this research alone.

Keep existing JUnit4/platform tools for the first pass. Official samples also
use Espresso, Robolectric and DI libraries; those are options, not prerequisites
to the principles above. Adding dependencies would require a separate choice
under this repository's zero-dependency rule. Do not delete critical data-safety
tests, relax assertions or hide failures to shorten the suite.
