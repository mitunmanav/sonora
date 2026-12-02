# Android phone companion

Status: needs-triage

Owner authorised implementation on 2026-12-02 after the design interview,
then authorised a supplied USB phone for bounded checks. Latest instruction
stops all app testing, phone/TV use and emulator work. Current pass is project
separation and clean documentation only. Local file/diff/link checks are allowed.
Owner authorised committing and pushing `codex/v1.1` on 2026-12-03.
No deployment, release publication or integration into main/master.

Source exists but is unfinished. The phone now has its own Gradle project under
`companion/` in this same repository, not a new repository or root module.
The standalone configuration has not been built or tested. Use
[the phone guide](../../companion/README.md) for setup/build boundaries and owners.
Remaining product/release work needs owner triage after the testing stop.

Owner additionally authorised animated HTML UI mockups on 2026-12-02. The
[throwaway prototype](../../companion/prototype/README.md) now follows the
accepted direction below. All actions are simulated, without Android builds/tests
or device access. Native UI translation remains open.

## Accepted companion UI — 2026-12-02

Native UI implementation is in progress. Phone-local appearance, dark shade
and layout settings, a rounded directional surface, swipe input, page fade,
accessible command labels and Apps/Files rows are in source. The native Ring,
Touchpad and Buttons still need visual refinement against the selected mockup;
other pages, dialogs and TalkBack usability also need review and refinement.
No Android build or device check was run after these changes.

Owner selected Option A (Quiet remote) as the app-wide visual design. Keep its
calm surfaces, type, spacing and navigation. Offer remote layout independently:
A's directional ring, B's swipe/tap touchpad, or C's separate button cross.
Provide light and dark appearance independently of layout, across all companion
pages and dialogs. These are phone-local choices; changing them needs no TV
connection and must not change launcher appearance or TV preferences.

Owner refined dark appearance: neutral black, never a green-tinted dark palette.
Keep A's design language. Offer an adjustable dark-surface slider from black to
neutral charcoal, independently of the remote layout. The HTML uses `shade=0`
(true black, default) through `shade=100` (charcoal); surfaces and borders keep
equal RGB channels. This is a proposed companion preference, not TV brightness.

The HTML implements these choices with URL parameters `layout=ring|touch|buttons`
and `theme=light|dark`, in-memory sample state and reduced-motion effects. The
original A/B/C prototype is captured at `47de49d` on local branch
`codex/prototype-companion-directions`. Working checkout remains `codex/v1.1`;
no main/master integration or production Android UI change. This records the
owner's design choice, not native usability, gesture or performance evidence.

## Agreed scope

The [feature brainstorm](ideas.md) lists optional additions for owner review.

Android phone app: remote navigation, apps (install/update/uninstall,
disable/restore, clear-data confirmation), Sonora preferences/search/layout,
wallpaper/screensaver/Sound/Inputs, accessible file operations/transfers,
configuration export/restore and local administration history. No cloud/account,
analytics, screen streaming, shell console, factory reset or bulk debloating.
Use saved addresses, explicit connect and no automatic discovery/polling.

Owner approved one phone-only ADB library and its necessary crypto support.
Later clarification applies launcher standards to the companion: platform UI,
bounded work, no Service/receiver/alarm, API 23, small feature owners and focused
tests. This existing ADB exception does not authorise other dependencies.

Owner then approved using the authorised ADB connection for ALL features,
superseding the proposed second Sonora network listener/pairing flow. Sonora
gets a shell-UID-only content-provider bridge and an explicit visible session.
No network server or persistent worker. Sonora controls reject requests after
leave/stop; phone administration has a separate lifetime and works only while
its phone screen is foreground. ADB itself has a separate TV resource cost.

## Implementation owners

- `companion/`: independent Android project and phone APK in this repository;
  own settings/wrapper/dependencies. No dependency from the launcher build.
- `AdbClient`: identity, connection, bounded streams, cancellation and cleanup.
- `Commands`, `TvApps`: validated fixed commands, state readback, protected apps.
- `AdbSync`, `TvFiles`: bounded streaming and file-operation failure handling.
- `SonoraClient`: bridge calls, versioned configuration and conflict handling.
- `MainActivity`: native views, routes, SAF pickers and lifecycle binding only.
- launcher `CompanionAccess`, `CompanionSession`, `CompanionProvider`, `CompanionConfiguration`:
  explicit foreground permission, trusted calling UID, validated publication.

## Acceptance and gates

Pair/connect/disconnect and timeout; malformed endpoint; unknown/disallowed
commands and callers; stop/replacement rejects late results; no replay of taps.
No secrets in history/logs/backups. Destructive operations require confirmation,
verify result, and distinguish failure/unknown from success. Block the active
launcher and essential system packages. Validate all restore data before one
preference write; compare expected revision before settings/layout edits.
File transfers stream, do not overwrite without confirmation and remove partial
files on failure. No screen capture or package/artwork polling.

Future verification policy belongs to [Testing](../../docs/TESTING.md).
Do not run app tests/builds, adb, captures, installs/uninstalls, emulator setup
or TV requests during this cleanup. No physical checks are inferred from
compilation. Physical TV interoperability, Sony, IME/focus and 1 GB/connected
RAM measurement remain release gates. No zero-memory claim; off means no
listener/session work, not literally zero process/provider cost.

## Historical evidence — before separation

The earlier development session reported these results; no check was repeated
for this cleanup and none verifies the new standalone Gradle configuration:

- Launcher/Files and companion JVM suites passed. Launcher/Files release builds
  passed. Companion release/debug and launcher perf builds later passed after
  narrow R8 rules for optional old Conscrypt classes. A later debug/native-helper
  and JVM plus app/Files perf build also passed.
- Last combined debug/native-helper/lint run built APKs/helpers but failed lint
  on `Typeface.create(..., 0)`. Source now uses `Typeface.NORMAL`; lint has not
  been rerun. Warnings remain for old target SDK, dependency version, upstream
  trust-all TLS manager, extraction rules, missing icon and hardcoded strings/paths.
- Supplied A059 phone, API 37, arm64: final native result PASS 3 for encrypted
  identity persistence, native SPAKE2 plus mutual TLS exporter on PHONE LOOPBACK
  ONLY, and native routes/malformed endpoint correction. Earlier run was PASS 2.
  No real TV pairing, APK administration, package disabling or TV file operation
  was exercised. Optional disposable-target administration flow was not run.
- Six captures remain in ignored `companion/build/phone-checks/`; not visually
  reviewed. Companion and helper remain installed. Leave phone untouched.
- Disposable emulators/AVDs and their image/package were removed at owner request
  before emulator assertions ran. Existing SDK/build tools retained. No TV was
  contacted. Do not reinstall/restart emulators.

## Remaining limits

No new security redesign or feature work is authorised by this cleanup.
Before release, review dependency TLS trust behavior, lifecycle/picker/recreation
edges, provider main-thread timeout behavior, API 23/TV command capabilities,
file failure/overwrite/cancellation guarantees and full folder mutations.
Review native third-party notices and LGPL distribution/relink obligations.
No physical 1 GB, startup/idle overhead, connected RAM or TV interoperability
measurement exists. Saved screenshots and successful builds cannot close these.

## Dependencies and removal

Phone ADB/crypto never appear in launcher runtime dependencies. Removing the
phone APK does not undo disabled packages, installs or file operations. Config
restore cannot restore other apps' data. Removing bridge/session entrypoints
leaves phone Android administration independent. Existing preferences remain
compatible. Dependency licences/notices ship with the phone APK.

The phone project and launcher bridge are separate source boundaries but one
feature: removing Sonora-specific access reaches the manifest provider,
Quick/Companion panel route, Home/Tool lifecycle hooks, Search setter, bridge
classes/tests and these docs. Check remaining callers before removal. Revert
consumers before their bridge prerequisites; never erase unrelated preferences.
