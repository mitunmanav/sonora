# App audit implementation plan

**Goal:** Fix verified lifecycle/app-list bugs and reduce source, test and release-build waste.
**Architecture:** Keep existing feature modules. Cache loading keeps serialization
off the UI thread; invalidation only changes a short-lived generation state.
One native test entry point dispatches independent feature suites explicitly.
**Tech stack:** Platform Java, JUnit4, Python unittest, existing Gradle/R8.
**Spec:** [spec.md](spec.md)

## Constraints

No new dependencies, minSdk23, no services/receivers/polling. WSL builds only.
Current agent only: required subagent model combinations unavailable; owner forbids other models.
All changes remain reviewable in this checkout. No commit/push.

## Tasks

- [ ] Add native regressions for cache invalidation during a blocked load and
  disabled launcher entries. Observe failures before fixes.
- [ ] AppRepository: separate short cache-publication/invalidation lock from worker
  loading, prevent stale publication after invalidation, publish one cache snapshot.
- [ ] AppManager/PackageActions: query launchers in batches including disabled
  entries, retain restore controls, remove the unused TTL getter.
- [ ] AppPanel: fix focused filter ink and selected-tab updates; native check.
- [ ] Remove unused FileServer copy implementation and its four tests; file-manager
  copy/move safety regressions remain in files-core. Use cleaned-up test temp fixtures.
- [ ] Introduce DeviceChecks runner with explicit suite selection and typo failure;
  remove cross-feature dispatch from ScreensaverChecks. Document commands.
- [ ] Remove unnecessary broad keep rules after verifying generated manifest roots;
  compare final APK/DEX sizes and exercise optimized app and standalone Files.
- [ ] Disable silent Android stub default values if the pure unit suites pass.
- [ ] Run unit/script/native checks and both release builds, install final perf,
  record actual metrics and limits, sync docs and leave Sonora home.

## Review focus

Invalidation while loading must return immediately and never republish stale data.
Disabled launchers must remain discoverable without touching installed app state.
Unknown test names must fail, rather than report an unrelated suite passed.
Manifest/reflection entry points must still work after shrinking.
Existing file data, pairing and volume remain intact.
