# Task 3 draft — root planning while task 2 runs

Not authorization yet. Root will issue acceptance after task 2 review.

## Required deliverable

An actual image ledger for every Sonora screen and safely reachable distinct
state, with dark/light and Default/Technical variants where content differs.
Do not substitute a few contact sheets for this ledger. Each row must name its
image, build variant (optimized real route or debug-only synthetic fixture),
entry route, expected/observed focus/state, capture status and visual-review note.
Produce screen-review.md with ranked, image-evidenced improvement suggestions.
Do not implement production UI suggestions.

## Coverage extensions to plan precisely

- Settings index: all selected categories. Each settings page in both modes,
  including lower scrolled sections and every picker. Reset confirmation only
  Cancel. App-order reset confirmation only Cancel. Files-off gate dialog with
  its preference restored. Aerials page and safe options. About credits bottom.
- Tools: every diagnostics subpage and its scroll tail; Quick settings, Sound,
  Setup guide, all wizard steps/default/technical, mode picker. App manager All,
  User, System, Disabled and app detail, without package mutation. Favourites and
  Debloat loading/loaded/empty when a safe fixture can reproduce them.
- Home: system/Hide and user/Uninstall menus; enter arrange mode and Back without
  moving anything; focus shelf/search; populated and empty search results;
  alphabet and digits keyboard, voice-unavailable representation on this device.
  Switcher empty real state and populated fixture if real recents unavailable.
  Saver On tap (before/after OK), Always/Never, scene change and Back; restore
  preference presence/value. Do not show user photos without permission.
- Files: actual bundled route plus fixture grid/list; sidebar/places, nested
  folder/path/up; sort and hidden-file variants; file/folder item menus including
  the actual Share route (current fixture intent omits Share extras); info,
  new-folder/rename validation alerts using only the disposable fixture; delete
  Cancel, copy/move clipboard and cancel/forget paste; empty/error/permission
  states that can be reached without changing permissions or user files;
  image/text/broken image previews and safe navigation; Share running and a
  bounded synthetic no-network/start-failure state if test-only seam exists.
- Inputs: actual paired read-only page, address input, switch confirmation
  Cancel. Unpaired/discovery/error/PIN dialog only using test-only fixtures;
  never replace real pairing credentials or issue a live HDMI switch.

Not every filename/app/slider value is a new screen. Distinguish external OS
activities from Sonora screens. Distinguish missing safe fixtures from truly
unavailable physical hardware. Never manufacture a production success state.

## Implementation boundary

Extend the native test harness only. First propose exact methods and expected
image labels for missing states, with the smallest test-only fixture seam if
optimized route access cannot reach a state safely. Root reviews that proposal
before extra fixture source or manifests are added. No generic capture framework,
new dependency, release keep rule or production test API. Existing captures can
be retained if the label/state is valid and HY4 actually reviews the image.

## Capture and review protocol

One TV controller. Run bounded groups, preserve raw -w -r output, pull actual
images, assert expected visible state and count failures separately. Restore all
touched preferences exactly (presence and value); do not log their private values.
Do not silently count retries, missing images, wake-on-Up or a different page as
the intended screen. Keep exports until pulled; app-scoped cleanup afterward.

HY4 must inspect all images via image-capable tools. Contact sheets may aid
coverage, but open full-resolution images for text/clipping/contrast findings.
Each finding needs what is wrong, why it affects a TV user, exact image evidence,
smallest improvement, affected screen owner, and LOW-tier/API-23 implications.
Separate observed defects from subjective proposals. Root will check the exact
reported evidence and test-only diff, not reread the whole codebase.
