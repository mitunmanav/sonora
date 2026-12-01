# Requirements from the owner, 2026-12-01

Organize version 1.1: existing features, planned additions and earlier work
intended for the main app. Make code easy to understand/debug and features easy
to add, improve or remove. Use clear documentation and reversible commits
without unnecessary fragmentation.

Scope clarification: "first organise everything"; improve the workspace for
future work. No feature implementation in this pass.

## Status

| Requirement | Status |
|---|---|
| One organized view of existing features and planned work | Documented in [the v1.1 work map](V1.1.md), linked to ownership, requirements and existing tickets. |
| Clear structure for adding, debugging, improving and removing features | Documented using current module/controller boundaries and Development workflows; source movement and implementation deferred. |
| Neat commits and easy rollback | Organization kept as one documentation-only change; work map defines future commit boundaries, dependencies and data rollback limits. |
| Add and improve features | Deferred by owner scope clarification; existing backlog retained with its actual triage state. |
| Promote work to the main version | Not performed; local baseline and remote branch policy preserved. |
| Clean all tickets, stale folders/docs, AGENTS.md and CLAUDE.md | Cleaned current ticket scope/status and screen-review handoff; retired one completed ticket and three superseded drafts; moved measured artifacts into docs/perf; added the open-work index. AGENTS points to current work and upkeep rules; CLAUDE retains its single-source import. No feature implementation. |
| Research efficient, thorough testing for the Java Android app | Researched official Android/JUnit/Google guidance and compared representative existing tests; findings and proposed next pass saved in docs/research/JAVA-ANDROID-TESTING-2026-12-01.md. Test implementation and measured efficiency gains remain future work. |
| Create clear development rules from the testing research | Adopted in DEVELOPMENT: behavior contracts, smallest sufficient test scope, deterministic asynchronous tests, safe cleanup, change-specific verification and completion/rollback rules. AGENTS requires the testing sections; CLAUDE imports AGENTS. Existing test migration remains separate. |
