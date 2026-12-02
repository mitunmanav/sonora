# Complete Sonora screen capture and review

Status: ready-for-agent

Remaining review work only. This spec describes a future resumption; the current
owner request is workspace cleanup, not permission to start device work.
Read [the current plan](plan.md), [resume state](progress.md) and
[route inventory](inventory.md) before resuming. Old drafts and the superseded
fixture proposal were removed; Git history retains them.

## Result

Owner extended the review on 2026-12-02 to presentation details: Sony PIN versus
address entry, dialogs, type, spacing, focus, action meaning and official tvOS
design/licence research. See [presentation findings](screen-review.md#presentation-sweep--2026-12-02)
and [research](../../docs/research/TVOS-26-PRESENTATION-2026-12-02.md). This pass
reviews and scopes improvements; no production changes or TV actions.

Capture safe representative states across Home, overlays, settings, tools,
setup, wallpaper, screensaver, bundled Files and Share, including pickers,
confirmation cancellation and reproducible empty/error/denied states. Cover
both appearances and Default/Technical differences where content changes.
Dynamic app/file rows need representative examples, not every user item.

Produce a complete captures.csv ledger with image path, build variant, route,
expected/observed state/focus, theme/mode, status and visual-review note. Create
a local gallery and screen-review.md with ranked findings tied to actual images,
user impact, owner, smallest change and LOW/API 23 implications. Inspect every
valid image; contact sheets alone are not a full review. Keep blocked/failed
states and reasons visible. Do not implement production UI suggestions.

## Safety and boundaries

Use the existing native harness. Fixtures follow only the narrowed
[fixture acceptance](fixture-root-acceptance.md), not the deleted proposal.
Synthetic debug images never count as optimized live-route evidence. A real
DreamService is Sonora-owned; a shared-view screenshot is not service coverage.

Preserve preferences, files, credentials, installed standalone Files and package
state. Cancel destructive dialogs; do not execute Reset app order, which is
immediate and has no confirmation. No actual HDMI switch, real pairing request
or credential replacement. Disposable files belong only to test/cache fixtures.
Capture unavailable hardware as blocked rather than constructing fake success.

Establish one TV controller and verify current installed build/signature and
focus before device work. Use guarded keys/lit for physical input. Pull evidence
before app-scoped cleanup; restore preferences, fixture state and optimized app
after debug checks; finish on Sonora Home. Existing AGENTS model/fallback and
WSL verification rules apply. This spec imposes no obsolete dirty-checkout or
no-commit restriction; commit a bounded completed harness change with its docs.

## Completion

Every intended ledger row has a reviewed image or explicit blocked/failure
reason. Root checks findings against images and records exact fresh checks,
restoration and remaining gaps in the session log and owner requirements.
Compilation alone is not device verification. Historical counts are not fresh
results and a filename is not proof of its visible state.
