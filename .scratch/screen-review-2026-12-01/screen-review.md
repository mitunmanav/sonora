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

## Presentation sweep — 2026-12-02

Owner expanded the review beyond F1–F3: dialogs, Sony input, typography,
spacing, action meaning and an independently designed tvOS-informed experience.
Reopened I029/I092, I130, I139, I033, I046, I159/I253 and I018/I020/I049/I055
individually and checked their source owners. This is a targeted second pass on
the existing 266-image corpus, not new captures or a fresh device test.
[Apple guidance and licence research](../../docs/research/TVOS-26-PRESENTATION-2026-12-02.md)
owns external evidence and the asset-use assessment. F1–F3 remain open.

### F4 — P2: Sony forms need consistent presentation and correction

I029/I092 show a rectangular native address dialog with small all-caps
Cancel/Connect actions, a field aligned closer to the edge than its heading,
and no white focus highlight. Compared with Sonora's larger rounded controls,
it reads as a different form system. Focus behavior remains unproven, not
diagnosed broken. See [dark address dialog](../../app/build/screen-review-2026-12-01/exports/SonoraScreens/dark-input-address.png).

Source: `InputsPanel.prompt` uses a native `AlertDialog`/`EditText`; its recursive
theming changes colours but does not apply the `Type` scale or shared spacing.
Both the address and PIN forms use this method. **The PIN already requests
numeric masked input.** The address requests URI text; its valid data is private
IPv4, so a digits-and-dots input treatment is the appropriate candidate.
No saved image establishes PIN/number-pad appearance. Do not describe the
address screenshot as a photographed pairing PIN failure.

There is a separate source-backed correction issue: the native positive button
dismisses before the PIN/address callback rejects malformed values. Invalid PIN
length sends the user back to “Pair again to retry”. Keep invalid values in the
form with inline feedback and no network request. Prefer a labelled single PIN
field (masked, 4–8 digits, leading zero preserved), explicit Pair and Cancel,
consistent padding and a visible focus target. Do not hardcode six boxes or
auto-submit at four digits. A dedicated numeric pad is conditional on actual
IME evidence; do not add a second keyboard merely because the saved image is
missing. Address entry must retain dots and the current private-address check.

Owner: `InputsPanel`, `SonyInputs`, host dialog/worker lifecycle. Smallest
implementation boundary is this form and its validation behavior, not a new
global modal framework or Sony transport rewrite. LOW/API 23: platform text,
simple surfaces and property motion only. Acceptance needs local validation
checks plus an Android runtime showing PIN/address input, actions, keyboard,
Back/Cancel, invalid correction, duplicate submission and cleanup. No real
TV connection, live PIN or stored credential replacement for synthetic checks.

### F5 — P3: action dialogs display preference-selection checkmarks

I139/I170 show a tick beside `Turn it on` while the file manager is still off;
I046/I107 show a tick beside `Cancel` in Reset all settings. These are actions,
not saved choices. The same check is meaningful in I033's App names picker.
Evidence: [enable Files](../../app/build/screen-review-2026-12-01/root-batch1/SonoraScreens/dark-files-off-gate.png),
[reset](../../app/build/screen-review-2026-12-01/exports/SonoraScreens/dark-reset-confirm.png).

Source: `ToolsPanel.openFiles` and `SettingsPanel.confirmReset` pass a selected
index into `host.choose`; `ChoiceOverlay` uses it for both the tick and initial
focus. Separate initial focus from selected value for action prompts. Keep
ticks for stored selections and use clear action labels/danger treatment.
Check every `choose` caller before changing the shared contract. LOW/API 23:
no new effect. Verify safe focus, no activation on open, Back, selection ticks
and both appearances; never exercise real Reset just to capture a screenshot.

### F6 — P2: Reset app order looks like an ordinary immediate action

I130/I162 show an ordinary white focused `Reset app order` row, without a
warning or explanation. Current `SettingsPanel.appsRows` clears saved order
immediately and shows a toast; it has no confirmation or undo. This is a
source-backed risk of accidental loss of arrangement, not a mutation performed
by this review. Evidence: [reset-order row](../../app/build/screen-review-2026-12-01/root-batch1/SonoraScreens/dark-apps-reset-order-row.png).

Use a destructive action presentation with a concise confirmation and Cancel
focused. Proposed wording: `Reset app order?` / `Your custom arrangement will
be removed.` / `Cancel` and `Reset order`. Owner: `SettingsPanel` plus existing
`Prefs` order contract. Check current persisted fields before promising which
other settings survive. LOW/API 23: existing simple confirmation components.
Test only with isolated preference fixtures, including Cancel unchanged; the
standing rule against activating this control on owner data remains in force.

### F7 — P3: Search help shares space with the results

I159/I189/I220/I253 put the bottom phone-keyboard hint through the beginning
of the third result row. The images show a visual collision; they do not prove
results are unreachable. Evidence: [Search](../../app/build/split-verification-2026-12-01/exports/light-search.png).

`SearchOverlay` adds the note as a bottom sibling over a full-height content
column; the scroller has focus padding but no separate measured footer region.
Reserve the hint's measured height or put it in the vertical layout, rather
than relying on fixed bottom padding. Keep the truthful phone-remote limitation.
Verify zero, few and many matches, last-row focus and larger font settings.
LOW/API 23: ordinary layout only. Do not redesign the keyboard to fix a footer.

### F8 — P3 polish: semantic page marks differ between setup and settings

I018/I055 Wallpaper and I020 setup Screen saver use a generic gear; I049
Screen Saver settings uses the appropriate scene mark. `ToolActivity` chooses
marks by display-title strings and falls back to GEAR; capitalization also
differs across those visible headings. This is a consistency opportunity,
not evidence of broken navigation. Use the same independently drawn semantic
mark and title style across the same task. Owner: `SetupWizard`, `ToolActivity`
and existing glyph routing. Inspect all title callers; retain explicit screen
owners for lifecycle guards. LOW/API 23: reuse existing vector drawing.

### Typography and material direction

Retain Android sans-serif; importing SF Pro is not covered by Apple's published
font licence for Android. Sonora already has semantic `Type` styles. Apply those
roles consistently to entry forms and confirmations before changing every size.
Keep important help and validation readable; shorten/wrap secondary descriptions
where required, while preserving technical identifiers in diagnostic views.
No claim about couch-distance readability can be closed without appropriate
display/runtime evidence. See research for Apple pt versus Android sp limits.

Unify content alignment, action spacing, focus indication and error placement.
Use glass only where it clarifies hierarchy, with a simple LOW answer. Keep
Sonora's own glyph geometry, utility grouping, colour choices and wording.
Replacing all rows with expensive glass or copying Apple's Control Center
layout is neither necessary for clarity nor established as legally safe.

### Revised work order

1. Fix F1–F3 and the functional presentation defects F4/F6/F7 in bounded changes,
   preserving their separate rollback and native verification limits.
2. Correct F5's action-versus-selection semantics; inspect shared callers first.
3. Apply consistent type, spacing and semantic marks (F8) using our own assets.
4. Reconcile new runtime evidence with E1–E3; never count missing PIN captures
   or synthetic Sony results as live pairing success.

This section records review outcomes and a proposed order. It does not claim
the UI changes are implemented. No production source, tests, captures or TV
state changed in this presentation/research pass.
