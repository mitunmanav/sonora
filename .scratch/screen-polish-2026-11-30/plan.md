# Screen polish implementation plan

**Goal:** Capture the real screen inventory and fix shared visual faults.
**Architecture:** Keep ScreenStack as the tool layout owner and FilesTheme as
the shared Files colour owner. Native capture checks use Android interfaces,
not production internals, so they can exercise the shrunken perf APK too.
**Tech stack:** Platform Java, existing instrumentation, JUnit4 and WSL Gradle.
**Spec:** [spec.md](spec.md)

- [x] Capture baseline tool screens, pickers and all seven Technical setup steps,
  both appearances. Observe help clipping before changing shared layout.
- [x] Capture bundled Files menus, confirmation, text preview and Share, both
  appearances. Observe blue focus against the repository's white-focus rule.
- [x] Put split-page help beside its related control in one scrollable list.
  Share list geometry with the index; bound long values and correct page glyphs.
- [x] Make Share follow Theme and Files focus follow its own shared palette.
- [ ] Capture Home, Search, Control Center, switcher, saver and remaining states.
- [ ] Install final perf build, recapture/check all screens and inspect changes.
- [ ] Complete native checks, review, WSL unit/release checks and documentation.

Ruling: no delegate — the owner's model restrictions and unavailable model
combinations require the current agent. No commit, push or new worktree.

Baseline tools: 88 captures; four clipped-help failures (Quick settings and
setup welcome, each appearance). Files: 22 captures; no layout assertion failure,
but visual review found blue focus. Native pixel regression added afterward;
its baseline run was blocked by the TV going offline. Local baseline contains
108 distinct tool/Files captures plus duplicate attempts; the final two light
Files images remain on the device. No post-change TV claim yet.

## Continuation, session 50

The historical offline statement above is superseded here. The prior chat
installed perf and pulled 60 dark captures before its Files helper failed.
This session installed the normal optimized release at the owner's request.
No standalone Files uninstall/update, data reset, commit, push or worktree.

- [x] Add bounded host startup capture with boot/process evidence and optional
  video; test focus guard and disconnected-run failure reporting in WSL.
- [x] Add balanced load trace sections and a perf-only profiling manifest.
- [x] Add wallpaper previews inside ChoiceOverlay, one worker, bounded image,
  stale-result checks and lifecycle cancellation. Preserve original assets.
- [x] Verify all five previews in both appearances and unchanged saved selection.
- [x] Close Files Info with its explicit OK; capture 30 Files/Share states in
  both appearances, including Rename, image error and clipboard menus.
- [x] Verify 172 JVM tests, both release builds, perf/test builds, 15 script tests.
- [ ] Finish remaining Home overlays/final light tools and optimized native suites.
- [ ] Measure a controlled before/after startup improvement and real 1 GB behavior.

The normal release is signed with the existing installation-compatible debug
certificate, but is optimized and not debuggable or shell-profileable. No claim
that a debug certificate makes this a debug build. The screenshot harness must
use UI/Android interfaces rather than references to R8-renamed classes.

The final bundled blur cache replaces the rejected extra JPEG decode. Its
corrupt/rebuild regression failed on the old normal release, then passed on
the cache release. Final cold video and final-home.png saved locally. All
instrumentation removed; final flags and Home focus verified. No claim that
the whole capture inventory or entire native suite is complete.
