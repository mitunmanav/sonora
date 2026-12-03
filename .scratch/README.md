# Open work

Current index after the 2026-12-01 organization. Planning/cleanup only in this
pass; none of these entries starts implementation or TV work automatically.
Use the [v1.1 work map](../docs/plans/V1.1.md) for the whole feature inventory.

| Effort | Remaining work | State / resume point |
|---|---|---|
| [Peak engineering](peak-engineering/README.md) | Reproduce and fix user-facing flaws, then match full-quality performance on TV | Host cycles in progress; hardware access remains unapproved. |
| [Android phone companion](phone-companion/spec.md) | Independent project now under `companion/`; release safety and TV interoperability remain open | `needs-triage`; owner stopped app tests/device use. Build separation has local file checks only. [Phone guide](../companion/README.md). |
| [Product backlog](audit-2026-11-27/spec.md) | Seven proposed additions: signing, native inputs, folders, layout backup, translations, app lock, Share QR | Six `needs-triage`; signing `ready-for-human`. Original numbers retained. |
| [Screen review](screen-review-2026-12-01/spec.md) | Saved-image and presentation review recorded; F1–F8 plus missing capture/runtime checks remain | [Offline report](screen-review-2026-12-01/screen-review.md), current progress and [tvOS research](../docs/research/TVOS-26-PRESENTATION-2026-12-02.md) own the resume point. No physical TV available. |
| [Release benchmark](release-benchmark/spec.md) | Full loaded/default release blocks and missing hardware evidence | One open ticket, `02-release-workloads.md`; runner implementation is already done. |
| [HDMI sleep investigation](efficiency-2026-11-28/spec.md) | Identify the HDMI event if the sleep problem repeats | `needs-info`; no confirmed launcher defect. |

Owner requests for startup, wallpapers, audio and performance stay in their
[dated requirements](../docs/plans/REQUIREMENTS-2026-11-30.md), indexed by the
work map. Do not create duplicate tickets merely to repeat those requirements.

Completed screen-polish and transition experiment directories moved to
[2026-11-30 measurement evidence](../docs/perf/2026-11-30/README.md).
The retired startup helper directory is local-only under
`app/build/retired-startup-tools-20261201/`; use maintained `scripts/` for new work.
Old tickets/drafts are recoverable from Git history.
