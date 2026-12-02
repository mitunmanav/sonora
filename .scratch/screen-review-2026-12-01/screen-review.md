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

## Presentation decisions — 2026-12-02

Status: design interview complete for this pass. Owner accepted D1–D14 below. These are
design decisions, not implementation authorization or runtime verification.
Use existing source and saved screenshots; no TV access, deployment or asset
downloads. Record further agreed decisions here. No new domain term or
hard-to-reverse architectural trade-off currently warrants a glossary/ADR edit.

### Accepted foundation

- **D1 — Visual character.** Quiet rounded surfaces, clear text and selective
  glass. Keep wallpaper prominent on Home. Forms/settings need stable readable
  backing. Focus stays white with dark ink in both appearances. LOW uses simple
  surfaces. This is a target presentation, not a measured performance result.
- **D2 — Task patterns.** A picker chooses a saved value and marks the current
  value. A confirmation explains the consequence and offers an explicit action
  and Cancel, without selection checkmarks. An entry form has a labelled field,
  nearby instruction/error, explicit submission and Cancel. Sony address and PIN
  use compact forms; malformed input stays editable. Geometry must reserve room
  for the keyboard. Actual IME presentation remains unverified.
- **D3 — Typography.** Standardise heading/body/secondary roles before changing
  overall sizes. Android sans-serif and the current size scale are the starting
  point. Essential instructions/errors use body text and allow wrapping. No
  viewing-distance readability claim. D5 records the later OpenMono proposal.
- **D4 — Wording.** Short, direct, sentence-case text. Name actions specifically,
  for example Pair, Connect and Reset order. Explain recovery in errors. Remove
  unnecessary all-caps text and vague action labels such as Reset everything.
- **D5 — Font candidate.** Consider normal-width Regular OpenMono for TV
  addresses and diagnostic values. Keep headings, buttons and explanatory text
  in Android sans-serif. Decide adoption after visual comparison; no asset
  download or bundling authorized. PIN remains masked. Future bundling must
  respect the licence and reconcile the repo's platform-only rule.
- **D6 — Spacing/alignment.** Align a form's title, instruction, field and error
  to one left edge. Keep related items close and leave a larger gap before
  actions. Allow wrapping/content growth. Exact dimensions follow layout
  examples; no pixel scale or keyboard fit has been validated.
- **D7 — Focus and Back.** Pickers start on the saved value. Forms start in the
  field. Destructive confirmations start on Cancel. Dismissal restores focus to
  the opening control when it still exists. Back dismisses the open keyboard
  first, then cancels the form. These are target behaviours, not native results.
- **D8 — Sony entry and correction.** Address instruction: Enter the TV's private
  IPv4 address from its network settings. PIN instruction: Enter the PIN shown
  on your TV. Keep the PIN masked, accept 4–8 ASCII digits and preserve leading
  zeroes. Submit only through Pair, never automatically at a digit count. Keep
  invalid input editable, show the error nearby and send no request. Preserve
  the current private IPv4 validator and dots in address entry.
- **D9 — Working/failure states.** Submission shows Connecting… or Pairing…
  as appropriate and prevents duplicate requests. Keep Cancel available.
  Distinguish malformed input from connection failure; claim Incorrect PIN only
  when evidence establishes that cause. Retry requires an explicit action.
- **D10 — Destructive actions.** Reset app order confirmation: Reset app order?
  / Your custom app order will be removed. / Cancel and Reset order. Cancel
  starts focused. Use a warning label/mark alongside colour; focused actions
  remain white with dark ink. Settings reset wording names Sonora explicitly
  and respects the source's preservation of mode and setup completion.
- **D11 — Focus recovery and cancelled edits.** If the opener disappears, focus
  goes to the nearest meaningful surviving control, never behind the dialog or
  onto a removed control. Cancelling discards only this form's unsubmitted input,
  without undoing settings already saved elsewhere. D13 states the limits after
  submission.
- **D12 — Layout defaults and overflow.** Start with an 8 dp spacing rhythm:
  24 dp form padding, 8 dp between related text and 24 dp before actions. These
  are draft layout dimensions, not validated Android geometry. Keep essential
  instructions, errors and action labels fully readable. Allow wrapping and
  scrolling within available space; stack actions when needed. Reserve measured
  space for the keyboard and Search footer rather than overlaying content.
- **D13 — Cancel after submission.** Cancel stops local waiting/work and rejects
  late results. It cannot promise to undo a request already received by the TV.
  Before submission, discard the entry. After submission, when the outcome is
  unknown, use: Request stopped. Refresh to check the TV.
- **D14 — Settings reset copy.** Title: Reset Sonora settings? Body: Restores
  Sonora preferences to defaults, including app order and favourites. Your mode
  stays the same, and setup will not run again. Actions: Cancel and Reset settings.
  Cancel starts focused. Source check: Prefs.reset clears its preference file
  while restoring mode and welcome; Sony pairing is stored separately. This
  confirmation describes preference reset, not device reset or credential
  revocation. No reset was performed.

### OpenMono source evidence

Owner likes [OpenMono](https://openmono.com/) and asked whether it is useful.
The [upstream project](https://github.com/anomalyco/openmono) describes a
monospace family for code/terminals, with upright/italic and multiple widths and
weights. Its [OFL 1.1 licence](https://github.com/anomalyco/openmono/blob/cef5e350b758c1118013e67a68dde0717c37c79d/OFL.txt)
permits embedding/bundling with software subject to its conditions, including
retaining copyright and licence notices. This differs from the Apple font grant
examined in the research note. Font assets have not been downloaded or added.

Owner accepted the limited candidate role in D5; final font adoption stays open.
Equal character widths suit aligned technical data; their visual character alone
does not establish better TV readability. No visible-code proposal is implied.

### Closeout and deferred work

Owner confirmed all fourteen proposed decisions in the interview. This closes
the agreed presentation-rule pass, not the broader screen review or any F1–F8
implementation. Next useful design work is a comparison of representative form,
picker and confirmation layouts against the saved evidence. It is a separate
deliverable, not started by this record.

Final OpenMono adoption and rendered dimensions/readability remain deferred.
No font download or whole-app font replacement is authorized. Android IME,
remote focus, cancellation and physical 1 GB performance remain unverified.
No production changes, tests, builds or device actions in this interview.
This documentation has no runtime/data migration dependency; removing it
does not restore settings or undo remote actions. Prior historical reports and
the unrelated local skill/configuration changes are preserved.
