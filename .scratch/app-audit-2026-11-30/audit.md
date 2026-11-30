# Audit findings and handoff

What this repo does: a platform-Java Android TV launcher and shared/standalone
file manager, for one user on a low-memory TV. Reviewed lifecycle/cache and
app-list paths, screensaver/image work, navigation, file operations/provider,
share/network/pairing, manifests, shrinking and test/build setup. This is a
targeted risk audit, not a claim every line/state/device is proven correct.

## Fixed, with regressions

1. AppRepository invalidation waited for the lock held during PackageManager
   and artwork loading. Main-thread lifecycle/key callers could stall. Separate
   short generation/publication lock; stale worker results cannot republish.
2. AppManager only queried enabled launch intents, so disabled launcher entries
   lost restore controls. Batch enabled/disabled queries retain them and remove
   per-package launcher queries. A disabled activity in the test APK is the fixture;
   no user app is disabled by tests.
3. AppPanel focused filters used white ink on white, and selection overwrote
   focus ink. Focus now uses Theme.INK_ON_FOCUS. All three regressions failed
   before fixes and passed afterward on the device.
4. Unknown native suite names silently ran screensaver checks. Reproduced with
   `check=typo`; DeviceChecks now rejects it. Feature suites stay separate.
5. UI assertions could crash the main Looper before reporting the failed check.
   DeviceChecks.onMain returns failures to the suite reporter; Apps/Inputs use it.

## Removed waste

6. Broad R8 package/member keeps blocked optimization despite generated AAPT
   manifest roots. Removed app/consumer blanket rules; release builds pass.
7. FileServer.copyFile/copyFolder, ScreensaverView.wrap and AppManager's TTL getter
   had no production callers. Removed these and five obsolete helper tests.
   FileOps safety tests remain. EdgeCasesTest's remaining AppEntry case now lives
   in AppEntryTest.
8. FileServer test temp folders were not removed. JUnit TemporaryFolder now
   owns them. Removed silent Android stub default values; pure JVM suites pass.

## Evidence and remaining work

172 unit tests and 9 script tests pass. Four native suites pass: screensaver,
sound, inputs (including live discovery/saved-pairing UI) and apps. Unknown-suite
negative test fails as intended. Both release/perf builds pass. See
`docs/perf/2026-11-30.md` for actual size changes and measurement limits.
Final optimized launcher installed and speed-compiled; home and screensaver
render checked. Standalone Files perf update failed with a signing-key mismatch;
old installed APK backed up under this effort (ignored), app/data untouched.
Do not uninstall it to bypass that mismatch. Current checkout still includes
pre-existing changes; no commit/push.

Remaining: systematic screenshots of every screen/state and visual polish,
optimized Inputs/bundled Files route recheck, broader layout/device coverage,
1 GB/runtime A/B measurements. Owner explicitly moved this into a fresh chat.
Review the effort plan and finish documentation/status upkeep there.
