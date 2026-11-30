# Make feature changes local and failures traceable

Owner: plan precisely, execute, and test before adding more features.

## Outcome

Each feature has a documented entry point, implementation owner, cleanup path
and verification command. Home delegates wallpaper decoding, cache decisions
and request lifetime. Files delegates folder reads and thumbnail decoding/cache
lifetime. Screen identity work already in the checkout remains intact.

Preserve Java 17, minSdk 23, platform-only production code, both Files hosts,
LOW quality choices, appearance, navigation, wallpaper assets and data safety.
Keep serial Files mutations and existing transfer cancellation. No installs,
TV commands, new dependencies, network access or performance-win claims.

## Approach

Use focused concrete loaders with narrow interfaces, not a plugin framework.
Inject worker/publication executors and the expensive operation only where
deterministic tests need to hold and release work. Keep UI construction in its
existing Activity/view. Existing pure domain rules stay where they are.

Alternatives rejected: moving packages alone changes paths without reducing
coupling; replacing navigation or all Activities is a wider rewrite with no
evidence it is needed. This pass removes the identified loading responsibilities
and documents the remaining UI coordination honestly.

## Acceptance

- Wallpaper worker replaces pending requests, rejects late results after change,
  release or destruction, and clears failed requests so retry works.
- Existing bundled blur-cache behavior, LOW image config and full-photo quality
  remain. Cache persistence follows publication, as before.
- Folder loader returns sorted/filtered results and distinguishes empty,
  unreadable and removed folders. Old results cannot replace a newer folder.
- Files Activity no longer owns thumbnail decoding/cache/worker implementation.
  Recycled rows and memory release cannot receive stale thumbnails.
- Failure diagnostics name the operation and safe error category, without
  paths, URIs, filenames, cookies, PINs or server responses. Expected cache misses
  and cancellation stay quiet.
- Tests exercise races through controlled execution, not guessed sleeps.
  Android-only pixel/focus behavior stays in native tests and is not claimed
  verified unless actually run on hardware.
- Feature map and development rules explain adding/removing/debugging features.
- JVM suites, script suites, both release builds and native-test APK build pass.
