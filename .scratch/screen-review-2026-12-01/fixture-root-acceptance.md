# Root fixture acceptance — narrowed, with two additional safe seams

This narrowed decision is the current fixture reference. The superseded proposal
was removed during ticket cleanup; references to its rejected methods below
explain the decision, not permitted entry points. Follow the current spec/plan
and recheck source signatures before resuming.

Approved: populated AppSwitcherView and empty/synthetic SearchOverlay on debug
target only, using real renderers and no-op listeners. No real app launch or
RecentApps mutation. Guard DEBUGGABLE at runtime; labels must say debug-fixture.

Inputs approved with stricter entry points:

- A fresh InputsPanel(ToolActivity) only creates a SonyPairing/AtomicFile handle;
  constructor does not load or save credentials. Do NOT call show(), because it
  loads real pairing and refreshes the real TV.
- Do NOT invoke discover(), beginPair(), useAddress(), start(), finishPair(),
  SonyTv.pair() or any switch method. The proposed plan listed some of these;
  they perform network work and are not fixture entry points.
- For unpaired/error states, set only fresh in-memory panel state and invoke
  rows()/render() through the existing real host ScreenStack with that panel
  as owner. For PIN, invoke enterPin() or prompt(...) on this isolated panel;
  never confirm Pair. enterPin creates the actual production dialog; BACK closes.
- For invalid address use guaranteed invalid literal "not-an-ip", so validation
  fails before useAddress/network. Cancel all other address dialogs. Never borrow
  the live panel instance or modify actual credential files/preferences.
- Close the isolated panel and its dialog on every exit. No manifest is needed.

Do not block the unavailable-volume UI merely because hardware is adjustable:
SoundPanel.volumeRow(Context) already has a real no-audio-service branch. A
test-only ContextWrapper returning null for AUDIO_SERVICE can render that exact
row safely, via reflection on debug. No volume write or production seam needed.
Fixed-volume can remain hardware-blocked unless a legal small platform test
AudioManager override is proven; do not invent the row with different widgets.

Share start failure also has an existing debug-only seam: on an actual
ShareActivity with only a disposable fixture folder, stopServer(), then invoke
build(-1) and set that actual view as content. This renders the real failure
branch (blank address and "The share could not start on this TV") without
changing network state or forcing a real port failure. Keep the server stopped;
finish the activity afterward. Label as debug-fixture, not an actual failure.
The connected-but-no-address branch uses static SetupGuide.ipAddress() and may
remain blocked if no safe existing seam exists.

User-photo permission/real files, actual HDMI switches and external OS screens
remain excluded/blocked as specified. Do not add production hooks or keep rules.
Use existing target Activities in debug; no new debug manifest/component is
authorized or needed for these seams. Root reviewed only the named constructors,
rows/prompt/enterPin, SoundPanel.volumeRow and ShareActivity.build/stopServer.

Proceed with fixtures after optimized groups. Update fixture-plan.md with these
constraints and cite actual labels/build variant in captures.csv. No need to
pause for a second approval for the exact seams above.
