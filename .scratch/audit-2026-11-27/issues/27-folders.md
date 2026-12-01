# 27. Folders on the home grid
Status: needs-triage
Type: task
Spec: [remaining product backlog](../spec.md), E2.3

## Remaining result

Folders on the Home grid. This is a proposal, not an implemented layout mode.

## Decisions before implementation

Define folder creation/removal, D-pad navigation, ordering, app uninstall/hide
behavior and stored-data format. Entry points: `HomeGrid`, `HomeArrange`,
`HomeAppActions`, `Grid`, `Prefs` and `AppOrdering`; inspect every caller first.
Coordinate the schema with layout backup ticket 28. Define how older versions
read the layout and what survives removing folder support.

## Acceptance to specify

Pure layout/order tests, empty/single/multiple folders, removed apps, Back/focus,
LOW memory use and both appearances. No bulk grid refactor before this behavior
and its persistence/rollback rules are agreed.
