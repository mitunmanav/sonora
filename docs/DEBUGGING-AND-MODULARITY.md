# Debugging, Feature Lifecycle & Structured Testing Playbook

A practical guide for debugging Sonora quickly, adding/improving/deleting features cleanly, and writing structured JUnit4 tests grounded in official Android Developers and Java SE 17 practices.

## 1. Fast Runtime Debugging (Zero Release Overhead)

### Live Activity State Snapshot (`dumpsys`)
Both `HomeActivity` and `ToolActivity` override `Activity.dump(prefix, fd, writer, args)` and print live UI/lifecycle state plus the bounded `DebugTools` event ring buffer:

```sh
adb shell dumpsys activity com.mitun.sonora/.HomeActivity
adb shell dumpsys activity com.mitun.sonora/.tools.ToolActivity
```

Output includes:
- Current `DeviceTier`, theme (`light`), `resumed` state, `artworkDropped`, app/tile/favourite counts, `loadGen`, active overlay/screensaver flags, `ScreenStack` depth/top title, and `CompanionAccess` ownership.
- The last 64 sanitized runtime events (`[+uptimeMs] category/event: detail`). Never log paths, filenames, URIs, cookies, or PINs.

### Debug-Only StrictMode
`DebugTools.installStrictMode(context)` checks `ApplicationInfo.FLAG_DEBUGGABLE` once per process and enables:
- **ThreadPolicy**: `detectNetwork()`, `detectCustomSlowCalls()`, `penaltyLog()`.
- **VmPolicy**: `detectLeakedClosableObjects()`, `detectActivityLeaks()`, `penaltyLog()`.

Release and `perf` builds skip `StrictMode` completely with zero runtime cost.

### System Tracing (`Perfetto` / `android.os.Trace`)
Wrap expensive setup or layout sections using `AutoCloseable` try-with-resources:

```java
try (DebugTools.TraceScope ignored = DebugTools.trace("Sonora.feature.load")) {
    loadFeatureData();
}
```

### Bounded Logcat Filter
```sh
adb logcat -d -v time -t 200 Sonora:W SonoraFiles:W StrictMode:W '*:S'
```

## 2. Adding a New Function or Pure Rule

Follow the Android testable-architecture separation (pure Java domain logic outside `Activity`/`View`):

1. **Place pure logic at the package root** (`com.mitun.sonora.*` or `com.mitun.files.*`) with no Android `Context` or `View` dependencies.
2. **Validate inputs explicitly** with `Objects.requireNonNull(...)` or bounded checks and return immutable/defensive copies.
3. **Write a matching JUnit4 contract test** in `app/src/test/java/com/mitun/sonora/` (or `files-core/src/test/`) using **Arrange–Act–Assert**:
   - Ordinary happy path.
   - Boundary inputs (empty, null, max size, non-ASCII/Unicode).
   - Failure and recovery paths.
4. **Run the narrow test immediately**:
   ```sh
   ./gradlew :app:testDebugUnitTest --tests 'com.mitun.sonora.MyRuleTest'
   ```

## 3. Adding a New Tool Feature

1. **Extract pure rules first** (parser, validator, state model) at the package root with JUnit4 unit tests.
2. **Create one focused panel class** in `app/src/main/java/com/mitun/sonora/tools/` (e.g., `MyPanel.java`). Pass a stable `owner` token to `host.stack().pushSettings(owner, title, rows)` and check `host.stack().isTop(owner)` before delivering async results.
3. **Register one entry in `ToolRoutes`** (`app/src/main/java/com/mitun/sonora/tools/ToolRoutes.java`):
   - Add a `public static final String` route ID constant.
   - Register it once in `ROUTES` (`companionAllowed` controls whether `CompanionProvider` may open it).
   - Add its title-to-glyph mapping in `PAGE_GLYPHS` if it needs a custom sidebar icon.
4. **Wire the entry row** in `SettingsPanel`, `QuickPanel`, or `ControlCenter` calling `ToolActivity.open(context, ToolRoutes.MY_ROUTE)`.
5. **Update `ToolRoutesTest`** to assert the new route ID, companion policy, and sidebar glyph.

## 4. Improving an Existing Feature

1. **Reproduce or baseline first**:
   - For bugs: write a failing JUnit4 regression test before touching production code.
   - For performance: record baseline APK/DEX sizes, JVM microbenchmarks, or `scripts/perf.sh` on-device `perf` variant metrics.
2. **Eliminate unnecessary work before optimizing** (avoid per-frame allocations in `onDraw`, skip redundant `Choreographer` ticks when `Spring.isSettled`, keep `Bitmap` decode/tint single-pass).
3. **Verify zero regressions**:
   ```sh
   ./gradlew test :app:assembleRelease :files:assembleRelease
   (cd companion && ./gradlew test assembleRelease)
   ```

## 5. Deleting a Feature Cleanly

1. **Search all references** across `app/`, `files-core/`, `companion/`, `docs/`, and `scripts/` for the class name, route ID, preference key, string label, and manifest permission.
2. **Remove the entry in `ToolRoutes`** (this automatically removes both `ToolActivity` dispatch and `CompanionProvider` allowlist access).
3. **Remove opening rows/buttons** from `SettingsPanel`, `QuickPanel`, or `ControlCenter`.
4. **Delete the panel class, pure helper classes, and owned unit tests**.
5. **Preserve shared resources and user data**: never remove a manifest permission (`INTERNET`, etc.) if another feature still uses it, and never wipe unrelated `SharedPreferences` keys.
6. **Verify full build + tests** (`./gradlew test :app:assembleRelease :files:assembleRelease`).

## 6. Structured Test Writing Checklist

- **Test pyramid first**: put every rule, parser, bounds check, route lookup, and ring-buffer/cache contract in fast host JVM JUnit4 tests (`src/test/`). Reserve `androidTest/` for lifecycle, D-pad focus, and real pixel/framework checks.
- **Deterministic async tests**: inject package-private test constructors or explicit completion latches rather than `Thread.sleep(...)`.
- **Assert exact outcomes**: verify returned values, side-effect boundaries, and unchanged state on cancel/rejection—not merely "no exception thrown".
- **References**:
  - Android Developers — Fundamentals of Testing: https://developer.android.com/training/testing/fundamentals
  - Android Developers — Local Unit Tests: https://developer.android.com/training/testing/local-tests
  - Android Developers — What to Test: https://developer.android.com/training/testing/fundamentals/what-to-test
  - Android Developers — `dumpsys`: https://developer.android.com/tools/dumpsys
  - Android Developers — `StrictMode.ThreadPolicy.Builder`: https://developer.android.com/reference/android/os/StrictMode.ThreadPolicy.Builder
  - Oracle Java SE 17 — `AutoCloseable`: https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/lang/AutoCloseable.html
  - Oracle Java SE 17 — `Objects`: https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/Objects.html
