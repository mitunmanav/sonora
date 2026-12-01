# Remaining audit backlog

Current product proposals, indexed by [open work](../README.md) and the
[v1.1 work map](../../docs/plans/V1.1.md). Original ticket IDs are retained.
Six tickets need product triage; signing needs an owner action. Each ticket
records the remaining scope, entry points and checks; none starts automatically.

Only open product work remains here after the 2026-12-01 local workspace cleanup.
The original audit, completed tickets and obsolete branch/history instructions
are in git history and the external recovery archive recorded in
`docs/DEVELOPMENT.md#local-versions`. They are not current instructions.

| Original spec | Open ticket | Scope |
|---|---|---|
| E2.1 | `issues/25-signed-release.md` | Maintainer signing key and a published release. Local version numbering alone does not complete this. |
| E2.2 | `issues/26-tv-inputs.md` | Native TV-input support where hardware exposes it. Sony LAN Inputs already exists; other native TV input support is separate. |
| E2.3 | `issues/27-folders.md` | Folders on the home grid. |
| E2.4 | `issues/28-layout-backup.md` | Back up and restore the layout. |
| E2.5 | `issues/29-translations.md` | Translations. |
| E2.7 | `issues/31-app-lock.md` | App lock with a PIN. |
| E2.8 | `issues/32-share-qr.md` | QR code for the share address. |

Basic spoken control names and the phone-remote typing limitation are implemented.
Their old tickets are retired; this does not claim a complete accessibility audit
or phone-keyboard support. Current owner requirements and verification limits
live in `docs/plans/REQUIREMENTS-2026-11-30.md`.
