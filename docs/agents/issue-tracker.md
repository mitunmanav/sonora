# Issue tracker: Local Markdown

Issues and specs for this repo live as markdown files in `.scratch/`.
Start at [the open-effort index](../../.scratch/README.md); the
[v1.1 work map](../plans/V1.1.md) links product scope and owner requirements.

## Conventions

- One feature per directory: `.scratch/<feature-slug>/`
- The spec is `.scratch/<feature-slug>/spec.md`
- Implementation issues are one file per ticket at `.scratch/<feature-slug>/issues/<NN>-<slug>.md`, numbered from `01`, never a single combined tickets file
- Triage state is recorded as a `Status:` line near the top of each issue file (see `triage-labels.md` for the role strings)
- Comments and conversation history append to the bottom of the file under a `## Comments` heading

## Ticket upkeep

Each open ticket names its parent spec, current state, remaining result,
implementation owner or entry points, acceptance checks and unresolved decisions.
Use `needs-triage` while product decisions remain; `ready-for-agent` requires a
bounded task. `ready-for-human` means a concrete human action is needed, not
that an implemented task is awaiting generic attention.

Record completion in the session log and owning spec, then remove the completed
ticket. Keep original ticket numbers so old references remain understandable.
Remove superseded drafts instead of leaving conflicting instructions beside the
current plan. Update the index and current links when retiring an effort.
Git history retains old instructions; measured evidence stays in `docs/perf/`.
Historical PLAN entries remain unchanged. A saved handoff does not mean an agent
is still running or has device control; establish those again before resuming.

## When a skill says "publish to the issue tracker"

Create a new file under `.scratch/<feature-slug>/` (creating the directory if needed).

## When a skill says "fetch the relevant ticket"

Read the file at the referenced path. The user will normally pass the path or the issue number directly.
