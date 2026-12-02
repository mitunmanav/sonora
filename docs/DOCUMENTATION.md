# Documentation management

Sonora's docs are a system, not a pile. Each file has one job; update the
one that owns the fact you changed. Never rewrite history — append.
This guide owns documentation management. Code-change rules live in
[Development](DEVELOPMENT.md); test design and verification live in
[Testing](TESTING.md). The docs-sync skill loads this guide.

## Which file owns what

| File | Owns | Rule |
|---|---|---|
| `README.md` | Human overview: modules, build/test commands, doc map | Update when modules, build files or top-level layout change |
| `companion/README.md` | Independent phone project setup, build boundary, ownership and limits | Link current work to the companion effort; keep test policy in `docs/TESTING.md` |
| `AGENTS.md` | Agent working rules | Update when a rule, layout path or convention changes |
| `docs/DEVELOPMENT.md` | Code ownership, add/remove/debug workflow and commits | Update when implementation boundaries or development rules change |
| `docs/TESTING.md` | Test design, commands, required checks and evidence | Update when test policy or verification commands change |
| `docs/DOCUMENTATION.md` | Documentation ownership, upkeep and style | Keep management rules here; docs-sync points here |
| `GLOSSARY.md` | Domain vocabulary | Add a term when a new domain concept appears; never invent synonyms |
| `docs/plans/PLAN.md` | Running session log | **Append** a numbered `## N. Session:` section; never edit old sections |
| `docs/plans/REQUIREMENTS-*.md` | Dated owner requirements | Update the `## Status` table when a requirement's state changes |
| `docs/perf/YYYY-MM-DD.md` | Measured numbers | One file per measurement date; always record device, method and what was NOT measured |
| `docs/research/` | Design and performance research | Append findings; keep "measured, not copied" notes |
| `docs/agents/` | Tracker/domain conventions | Rarely changes |

Open efforts are indexed by `.scratch/README.md`; maintain tickets using
[issue-tracker conventions](agents/issue-tracker.md). The v1.1 work map links to
owning requirements/tickets rather than duplicating their full specifications.

## Checklist before finishing

1. `git status` — anything uncommitted that should be committed or explained?
2. New/changed/removed modules or scripts → `README.md` + `AGENTS.md` layout.
3. New domain noun → `GLOSSARY.md`.
4. Work done → append a `PLAN.md` session section: what changed, what was
   verified (TV? tests? build?), what is deliberately different, what is
   still open.
5. Owner requirement touched → status table in the requirements file.
6. Numbers measured → `docs/perf/` with method and device.
7. Dead code found → remove it and say so in the session entry.

## Style

- Match the existing voice: short declarative sentences, say what a device
  cannot do, no marketing.
- Dates are `YYYY-MM-DD`. Commits are referenced by short hash.
- If a doc and the code disagree, the code wins — fix the doc.
