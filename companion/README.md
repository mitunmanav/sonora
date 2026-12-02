# Sonora Companion for Android

Unfinished phone app, kept in the Sonora repository as an independent Android
project. It produces `com.mitun.sonora.companion`, version 0.1, API 23 or later.
It is not a module of the launcher build. No separate repository is needed.

The root build owns `app/`, `files/` and `files-core/`. The TV-side companion
bridge belongs to the launcher in `app/`. Neither Gradle build includes the
other. Root CI, deployment scripts and launcher release tasks do not build or
install the phone APK.

## Connection and setup

All companion features use an explicitly authorised Android debugging (ADB)
connection on the same LAN. No account, cloud, automatic discovery, polling or
screen streaming. A compatible TV must expose wireless/network debugging;
support varies by Android version and manufacturer.

On a compatible device, pair using its Android wireless-debugging pairing code
and pairing port, then connect using its separate connection port. Older network
debugging requires explicit legacy consent because that connection is unencrypted.
The phone accepts numeric private IPv4 addresses. Keep debugging access limited
to a trusted LAN and disable it when finished.

Sonora-specific controls additionally require an updated launcher and visible
opt-in at Quick settings → Phone companion → Allow phone control. Stop phone
access or leaving the visible
launcher session releases access. There is no Sonora socket listener or second
pairing code. Android administration has its own phone-foreground lifetime.
Leaving the phone app disconnects, including opening a document picker; reconnect
explicitly to send the selected file. No automatic replay of actions.

These instructions describe source behavior. Real TV pairing and operations
have not been verified in the independent build. Device testing remains
paused; leave the existing phone installation untouched. See the
[current effort and evidence](../.scratch/phone-companion/spec.md).

## Build

Use WSL/Linux, JDK 17 and Android SDK platform 35. Run from `companion/`, using
its own settings, wrapper and properties. Set the WSL SDK environment or create
an ignored `companion/local.properties` with the SDK path. Root local properties
are not inherited. Do not copy a Windows SDK path into a WSL build.

```bash
cd companion
bash ./gradlew assembleDebug
bash ./gradlew assembleRelease
```

Outputs belong under `companion/build/outputs/apk/`. Release signing needs owner
setup; this project supplies no release signing configuration. Use fresh
outputs from the independent build, not artifacts from the former root module.
See [Testing](../docs/TESTING.md#independent-phone-project) for host commands
and device limits.

## Ownership

For visual exploration only, see the [HTML interface prototype](prototype/README.md).
Selected Option A includes remote-layout and light/dark choices using simulated
data and effects; it does not change Android UI.

Java sources are under `src/main/java/com/mitun/sonora/companion/`.

| Owner | Responsibility |
|---|---|
| `MainActivity`, `PhoneUi`, feature pages | Native UI/routes, one bounded worker, page/generation result guards, document pickers and foreground cleanup. |
| `AdbClient`, `ConnectionTunnel`, `Identity`, `Endpoint` | Pair/connect, deadlines/cancellation, bounded forwarding and receive cap, encrypted no-backup identity, numeric LAN endpoint validation. |
| `Commands`, `TvApps` | Fixed validated commands, protected packages, APK administration, state readback and local outcomes. |
| `AdbSync`, `TvFiles` | Accessible shared-storage browsing, streamed temporary uploads, bounded downloads and regular-file actions. Folder mutations remain incomplete. |
| `SonoraClient`, `LayoutDraft` | Shell content-provider calls, explicit server errors, configuration revision/conflict handling and draft layout rules. The editor shows only available apps and preserves unavailable apps’ saved preferences. |
| `History` | At most 100 phone-local outcomes; no PINs, paths or cookies. |

Keep worker state, cancellation and publication guards with the feature.
Activities bind results and route input. Same lightweight/platform UI rules as
the launcher: no services, receivers, alarms, cloud or analytics. No shell
console, factory reset or automatic bulk debloating.

## Dependencies and release limits

The owner approved one phone-only ADB library with necessary crypto support:
`libadb-android` 3.1.1, transitive Bouncy Castle 1.81 and SPAKE2 Android 2.2.1,
plus explicit Conscrypt Android 2.5.3. SPAKE2 is also declared for the native
test helper. AndroidX annotations are excluded. No AndroidX or Compose UI.
JitPack resolution is limited to the library's groups in this project's settings;
the launcher has no JitPack repository or ADB/crypto runtime dependencies.

Licences and version/source notices are under `src/main/assets/`.
Native third-party notice completeness and LGPL distribution/relink obligations
still need review before publication. The dependency's TLS trust behavior,
provider timeouts, lifecycle/picker edges, API 23 capability, file failure and
cancellation guarantees also remain open. This is not release-ready.

Removing the phone APK does not undo installations, disabled packages or file
operations. Configuration restore does not restore another app's data. Removing
the launcher bridge leaves phone Android administration independent. Source
rollback does not undo device mutations. Existing launcher preferences remain
compatible; the bridge exports only whitelisted configuration, not secrets or
setup flags. No zero connected/idle RAM claim is made.
