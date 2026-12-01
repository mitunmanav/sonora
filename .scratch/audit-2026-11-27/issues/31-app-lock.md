# 31. App lock with a PIN
Status: needs-triage
Type: task
Spec: [remaining product backlog](../spec.md), E2.7

## Remaining result

Optional PIN guard for launches initiated by Sonora. The UI must say other
launchers, system routes and external apps can bypass it.

## Decisions and checks

Define PIN setup/change/recovery, retry limits, relock timing and credential
storage before implementation. Inspect launch paths in `HomeAppActions`,
`HomeOverlays` and `AppSwitcherView`, plus every caller of the actual launch
operation; do not assume a tile-only check covers search and recents.
Check bypasses within Sonora, Back/cancel, recreation, failed launches and removal
of the locked app. Logs/backups must exclude PIN data. Define removal behavior
so an old installation cannot strand the owner's launcher configuration.
