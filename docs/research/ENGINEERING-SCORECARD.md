# Sonora v1.1 engineering scorecard

## Current evidence

The clean GitHub baseline is `8d109ee` on `codex/v1.1`. APK sizes are
unsigned Gradle release outputs with JDK 17 / Android SDK 35, not installed
sizes or Play Store downloads. Hardware timing below is historical; it is
not from this GitHub commit or the candidate.

| Metric | Evidence | Still needed |
|---|---|---|
| APK size | Launcher 3,346,860 → 3,347,104 bytes (+244, compressed DEX); Files 46,200 unchanged. Companion previously built independently at 9,811,443 bytes; unchanged this pass. | Installed footprint remains separate. |
| First frame | Historical matched cold first frame: Sonora 273 ms vs Clean Your TV 511 ms | Current cold/warm/hot; first useful grid and launch-to-input separately. |
| Memory | Later historical paired PSS after mixed: Sonora 37.44 MiB vs Clean Your TV 52.31 MiB | Current idle/peak PSS, foreground/hidden recovery, soak and 1 GB TV. |
| Frames | Later historical p99: Sonora 25.5 ms vertical / 32 ms mixed vs 9 / 10 ms; misses 16 / 19 vs 0 / 0 | Same-screen matched release runs, correct destinations, uncertainty and outliers. |
| CPU/GPU | Historical trace attributes work to RenderThread/GPU waits, not to one proven layer | Idle/loaded CPU, GPU activity, wakeups and power at matched temperature. |
| Input latency | Not measured | Button-to-photon plus input dispatch-to-present on supported devices. |
| Stability | 213 → 221 root JVM tests; 22 → 27 script tests across the pending batches. No current-device ANR/crash rate. | Long-run TV, reports by device/version, restart and pressure conditions. |
| Accessibility | Source has D-pad routing and reduced-motion behavior | Traverse every screen, TalkBack, overscan and reduced-motion on device. |
| Security/privacy | No cloud or analytics path in launcher design; companion bridge has explicit visible opt-in | Permission boundaries on device and third-party transport trust audit. |
| Compatibility | Launcher API 23 minimum from source | API 23/30 and current hardware, different OEMs, languages, resolutions. |
| Maintainability | Existing feature map and small owners; independent phone build | Track touched owners and tests per ticket, not a vanity score. |

Sources: [first comparison](../perf/2026-11-28.md),
[later paired comparison and trace](../perf/2026-11-30.md),
[Android TV app quality](https://developer.android.com/develop/adaptive-apps/quality-guidelines/tv-app-quality),
[Android rendering](https://developer.android.com/topic/performance/issues/render).

The baseline and candidate ran the same full host entry point. Both
completed; host task times are not an Android performance metric. Comparing
ZIP entries attributes the full +244-byte APK delta to compressed DEX, not
new assets or dependencies. That aggregate includes the row-spacing,
Unicode and trim fixes. Installed memory and GPU time are still unknown.

## Journey audit: first pass

| Path | Boundary reviewed | Open evidence |
|---|---|---|
| Boot / HOME to first usable grid | `HomeActivity` to `AppRepository`, artwork sizing, wallpaper worker, first focus | Trace deferral and draw together; separate first frame from actual usable grid. |
| Remote Search to results and launch | `HomeInput` / `SearchOverlay` to `SearchKeys`, `AppSearch.Index`, result binding and retained focus | Unicode host regression fixed; verify native keyboard, phone submission, focus, app removed while focused. |
| D-pad to pixels and Back | `HomeFocus`, `HomeScroll`, Motion, backdrop/focus glass | Preserve effects; check repeated/interrupting keys and first-row versus open-grid cost. |
| Leave Home and return | Lifecycle, pressure tiers, invalidation, release/reload | Reject incorrect foreground quality changes; fast re-entry and soak still need hardware. |
| Files browsing / transfers | Folder owner, serial reads/mutations and result publication | Temporary-file tests; permission revocation, full storage and device removal on test media. |
| Phone preview / TV apply | Independent phone build, Android permissions, visible bridge, revision check | Disconnect and replacement, malformed inputs, transport review, no silent retry. |
| Settings and TV tools | Existing owners, capabilities, permission prompts and persistent defaults | Corrupt state, blocked settings, fixed audio, device-specific inputs; no blind fallback. |
| Packaging and verification | Gradle projects, JUnit, host runner, archived benchmark replay | Report installed size, device coverage, licensing and signing separately. |
| Widgets / cross-app feeds | No general launcher widget runtime in this audit | Do not assume compatibility or add an idle-cost feature before a measured slice. |

## Competitive focus

This is a first comparison, not a claim that each app was profiled or that
store-listed features run on every OEM. Complaint frequency and technical
details not available from authoritative public evidence remain unknown.

| Product | Supported comparison | Sonora choice |
|---|---|---|
| [Clean Your TV](https://github.com/Gathin23/cleanyourtv/releases) | 3.6 locally measured. Faster vertical and mixed frame tails on the same stick. | Trace the graphics pipeline and compare without cutting features or effects. |
| [Projectivy](https://play.google.com/store/apps/details?id=com.spocky.projengmenu) | Settings backup, categories and input shortcuts; no comparable local performance test. | Local layout backup and restore preview before Home folders. |
| [FLauncher](https://gitlab.com/flauncher/flauncher) | Rows/grids per category and manual reorder; upstream describes limited hardware testing. | Retain D-pad focus rules and validate organized layouts on multiple devices. |
| [ATV Launcher Pro](https://play.google.com/store/apps/details?id=ca.dstudio.atvlauncher.pro) | Live edit previews, styling, widgets; no comparable local performance test. | Reversible live previews first; idle feature cost measured before widgets. |
| [Dispatch](https://play.google.com/store/apps/details?id=com.spauldhaliwal.dispatch) | Plex-oriented discovery feed; a different workload. | Keep discovery local by default; do not compare a small app grid to an active feed as equal work. |
| [Google TV Apps only](https://support.google.com/googletv/answer/10070784) | Apps-focused mode still includes sponsored content and omits Search/Assistant. | Keep local search and a clean Home together. |
| HALauncher | Current official listing and version not verified in this pass. | Research pending; no feature, compatibility or performance ranking yet. |

## Remote Back follow-up

Full host verification: 224 root JVM tests and 27 script tests, both release
APKs and the instrumentation APK. Three new cases distinguish the old Back
tracker from the current one. The launcher release APK is 3,347,112 bytes;
Files stays at 46,200 bytes. The TV test for a release arriving after window
focus loss is compiled, not executed. No new TV benchmark was run.

The same-toolchain rebuild of the previous candidate in a detached worktree
produced 3,347,028 bytes for launcher and 46,124 for Files. The raw differences
include Git build metadata from the detached checkout: ZIP entry comparison
shows the launcher code adds nine compressed DEX bytes, and Files has no
changed application entries. No added assets or libraries.
