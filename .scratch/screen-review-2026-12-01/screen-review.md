# Offline screen review — 2026-12-02

Status: saved-image review complete; full screen/device review incomplete.

Owner has no physical TV available. This pass inspected saved evidence only.
No Android source, harness, preferences, device or installation changed.

## Evidence and limits

Inspected every distinct nonempty PNG in the two existing capture folders:
`app/build/screen-review-2026-12-01/` (original top-level, exports and root-batch1)
and `app/build/split-verification-2026-12-01/`. Found 479 PNG files: 478 nonempty,
266 distinct SHA-256 contents, 212 additional identical copies and one zero-byte
`after-capture-failure.png`. Distinct bytes do not mean distinct UI states:
clock changes, transient animations and repeated routes remain separate images.
Existing JPG contact sheets were not counted as individual capture evidence.

All 266 distinct images were opened individually, not only in contact sheets.
First 18 were displayed at original size; remaining images used separate
960 × 540 review copies. Original files were preserved. Fine pixel geometry,
contrast ratios and physical viewing-distance readability were not measured.

[captures.csv](captures.csv) records each distinct image, its original path,
hash, identical copies, capture-label aliases, supporting logs, appearance,
focus observation and review note. Label/log association supports historical
intent; it does not establish a unique APK for each export. Historical reports
describe optimized baseline and extended-route captures on the 2 GB stick.
Exact per-image APK hashes and current reproduction are unavailable. Mode is
explicit only where the evidence establishes it; other rows keep it unknown.

Local gallery: [index.html](../../app/build/screen-review-2026-12-01/index.html).
The gallery and original images are ignored build artifacts, not stored in Git.
The committed ledger/report cannot replace missing originals. Open gallery
images for full resolution. No screenshot here proves input handling, writes,
request cancellation, preference restoration, server lifetime or performance.

## Ranked product findings

### F1 — P2: light appearance loses text contrast over Home wallpaper

Images I073/I229 show dark `No recent apps` text and its hint over the dimmed
landscape. I080/I230 show the same problem in the Control Center clock. The
dark-appearance equivalents I005/I193 and I014/I194 use readable light text.
Users can miss the empty-state explanation or time when using light appearance.

Evidence: [empty recents](../../app/build/screen-review-2026-12-01/exports/SonoraScreens/light-app-switcher.png),
[Control Center](../../app/build/screen-review-2026-12-01/exports/SonoraScreens/light-control-center.png).

Owner: `ui/AppSwitcherView` and `ui/ControlCenter`, attached by `HomeOverlays`.
Current source supports the observation: empty title/hint use `Theme.ink()` /
`Theme.inkSecondary()`; Control Center time uses `Theme.inkSecondary()`.
`Theme.dim()` stays black at 30% in both appearances and Home keeps its wallpaper.
This is a surface/text mismatch, not evidence of an incorrect wallpaper asset.

Smallest next change: give text directly over wallpaper a suitable existing
Theme-owned colour or a small readable backing. Inspect all callers before
changing a shared colour; leave text on light glass tiles separate. No blur,
new layer, dependency or screen-sized bitmap needed for LOW/API 23. Verify both
appearances over light/dark wallpaper regions with an Android runtime; local
builds alone cannot establish corrected rendering. No fix made in this pass.

### F2 — P2: Files keyboard covers the input sheet buttons

I138/I169/I202/I238 show New Folder with its button row behind the keyboard;
I205/I241 show Rename with the same obstruction. Input text remains visible,
but Cancel and the confirmation label cannot be read while the keyboard is up.
This is visible occlusion; screenshots do not establish that the action is
unreachable. The keyboard Done action and Back may offer another route.

Evidence: [dark New Folder](../../app/build/split-verification-2026-12-01/exports/dark-files-new-folder.png),
[light Rename](../../app/build/split-verification-2026-12-01/exports/light-files-rename.png).

Owner: `files-core` `Sheets.input`, shared by the launcher and standalone Files.
Source centres the sheet and explicitly shows the IME. It already implements
Done, keyboard hiding and cancellation. Smallest next change: make the sheet
fit the visible area above the IME, preserving those routes. Check window/inset
handling in both hosts before choosing the adjustment. No new dependency or
costly effect needed; API 23 must work. Reproduce on an Android runtime with a
TV-style IME, then check buttons, Back/Done, unchanged data after Cancel and both
hosts. Existing images verify only the bundled capture route.

### F3 — P3: light full-grid labels stay white on the pale surface

I245/I246/I248 show white focused-app names below YouTube or Play Store on a
pale light-appearance grid background. The dark-grid counterparts remain
clear. Users lose the name that identifies the focused app.

Evidence: [light grid](../../app/build/split-verification-2026-12-01/exports/light-home-grid.png),
[light transition open](../../app/build/split-verification-2026-12-01/exports/light-motion-transition-open.png).

Owner: `ui/AppTileView` with `HomeGrid`/`HomeLayout`. Source sets the tile label
to `Color.WHITE`; the correct colour depends on whether it sits over wallpaper
or the full-grid surface. Smallest next change: use surface-appropriate label
ink without changing the wallpaper Home labels. Check all AppTileView callers,
both label modes, both appearances and dock/grid transitions. LOW/API 23 needs
only a colour choice, not a new rendering effect. No fix or fresh runtime check.

## Evidence defects and exclusions

- **E1: app-detail captures are unsettled.** I002/I070 show the outgoing app
  list displaced off the left edge and overlapping the incoming detail page.
  They cannot establish settled detail layout or persistent clipping. Retake
  after a named transition-complete condition; do not fix production layout
  from these images alone. `capture()` uses a 700 ms readiness sleep and checks
  window availability, which is not a transition-completion assertion.
- **E2: zero reported focus errors is narrow evidence.** Many saved Tools and
  picker images have no visible white focus. Other images of the same pages do.
  Current `capture()` checks the white pixel only for `*-files` and
  `*-files-delete-confirm`. It does not validate every Tools/picker focus.
  Record these as focus-unproven; touch mode or timing are hypotheses, not
  diagnosed production defects. Future capture checks should assert the
  intended focus and visible presentation for the affected route.
- **E3: scene-change images are transitional.** I157/I158/I187/I188 blend two
  aerial scenes. The Always caption still names the outgoing scene. They show
  a transition, not the final new scene/caption. No persistent wrong-attribution
  defect established. Old `saver-info` exports still show Home and remain
  invalid for clock-overlay coverage; newer `saver-clock` images show the clock,
  location and credit while the saver is visible.
- Lower rows clipped by a scroll viewport do not by themselves establish an
  unreachable control. Long Device, Setup guide and app lists still need lower
  viewport evidence. Ellipsized one-line descriptions were not ranked as bugs.
- Saved log-screen images contain historical instrumentation exceptions. They
  are not new crashes observed in this pass. No live logcat was requested.

## Reconciled coverage and remaining work

Historical `settings-ext-root.log` reports 34 captures and code -1; Home's
`home-ext-root.log` reports 24 and code -1. Their existing images establish
Default settings, category focus, user-app Uninstall menu, arrangement, search
keyboard/results and saver-mode samples beyond the old handoff. This pass did
not rerun them or re-establish their native assertions.

Files extended run reports `WINDOW_NOT_READY: dark-files-share-route after 5
attempts`, code 0. Eleven labels completed before failure; only
`dark-files-bundled-route` has a matching named export in the saved folders.
The other ten completed labels have no named local image. Do not substitute a
different image or count the failed group as complete. Standalone/unbundled
and debug fixtures have no completed group evidence established here.

[coverage-gaps.csv](coverage-gaps.csv) records these missing exports and remaining
group/hardware limits. The original [inventory](inventory.md) remains a dated
snapshot; this report and [progress](progress.md) own the current offline result.
Full screen review stays open: settled details/focus, missing Files states and
Share route, standalone Files, debug/error fixtures, lower scroll states,
populated recents, aerial options, system DreamService and hardware checks.

Next bounded implementation candidate: F1, independently of F2/F3. Its code
change can be prepared and built locally; rendering acceptance still needs an
Android runtime. Physical 1 GB performance, Sony switching, fixed-volume audio
and actual device boot cannot be signed off from these images.

## Closeout

Verified ledger hashes/copy counts, local evidence paths, CSV/gallery linkage,
current local Markdown links and diff whitespace. No app builds or tests were
run for this documentation-only review. No device actions or new captures.
This report/ledger has no runtime or stored-data dependency; removing the
documentation does not undo a device action. Original artifacts remain local.
