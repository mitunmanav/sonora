# 28. Back up and restore the layout
Status: needs-triage
Type: task
Spec: [remaining product backlog](../spec.md), E2.4

## Remaining result

Local export/restore of favourites, app order, hidden apps and agreed settings.
No network. Entry points: `Prefs`, settings/tools routes and local file access.

## Decisions before implementation

Choose exact included settings, a versioned format, file selection/export route,
replace/merge behavior, missing-app handling and compatibility with folders
(ticket 27). Exclude pairing credentials and unrelated user data. Validate the
entire input before modifying live preferences; define recovery for failed apply.

## Acceptance to specify

Round trip, malformed/oversized/unknown-version input, missing apps, cancelled
restore and unchanged settings after failure. Test pure parsing/validation and
the real picker/file permission route. Removing the UI must leave saved backups
and unrelated preferences intact; old-version behavior needs an explicit rule.
