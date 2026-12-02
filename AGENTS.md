# Sonora: working rules

`CLAUDE.md` imports this file with `@AGENTS.md`; it is not a symlink.
Keep working rules here and keep that import as CLAUDE's only content.

Respond in caveman style, but use proper English.

## Development

Before planning v1.1 work, read `docs/plans/V1.1.md` and `.scratch/README.md`.
They index current requirements and open efforts; a backlog entry alone does
not authorize implementation. Work on `codex/v1.1`; preserve the local `main`
baseline and remote `master` unless the owner requests integration.

Before adding, removing or debugging a feature, read its ownership row and
workflow in `docs/DEVELOPMENT.md`. Keep worker state and cleanup with the feature;
Activities bind results and route input. Test request replacement/release at
publication time. Log actionable failure categories without user data.

Before writing or changing tests or claiming verification, follow
`docs/TESTING.md`. Before changing docs or closing a session, follow
`docs/DOCUMENTATION.md`.

## Layout

- `app/`: the launcher. Pure logic at the package root, views in `ui/`, screens in `tools/`.
- `files/`: the standalone Files app. A thin shell around `files-core/`.
- `files-core/`: the file manager itself, bundled into both apps.
- `companion/`: independent phone Android project in this repository, with its
  own Gradle settings and wrapper. See `companion/README.md` before changing it.
  The launcher owns its TV-side bridge in `app/`; neither build includes the other.
- `scripts/`: deploy, TV control and performance tools. `startup.py` records bounded
  computer-side startup evidence. `bench.py` runs the
  paired benchmark in `perf-ab.md`. Linux and WSL only.
- `docs/`: `DEVELOPMENT.md` (code workflow), `TESTING.md` (tests and verification),
  `DOCUMENTATION.md` (doc management), `ARCHITECTURE.md` (what exists + the rules), `research/` (design and performance notes), `plans/` (running log
  and dated requirements), `perf/` (measured numbers and evidence), `agents/` (tracker/domain conventions).
- `.scratch/`: open efforts only; start at its `README.md`. Historical measurement
  artifacts belong under `docs/perf/`, not among active tickets.
- `reference/`: vendor APKs for study. Git-ignored.
- `site/`: the GitHub Pages site (`mitunmanav.github.io/sonora`), deployed from `master` by `.github/workflows/pages.yml`.
- `.github/`: CI (tests, release build, `Sole author` check), Dependabot config, issue templates.
- `README.md`: the human-facing overview. `GLOSSARY.md`: the domain vocabulary — use its terms.

## Before changing shared code

Check every caller of a shared symbol such as `Prefs`, `Motion`, `ScreenStack` or `Theme`
before changing it (CodeGraph where available, otherwise grep). Grep for string literals and resources.

Screen lifecycle and asynchronous result guards use `ScreenStack.isTop(owner)`.
Give guarded pages an owner when pushing them; visible titles are display text.

## Build and test

Follow `docs/TESTING.md` for WSL commands, required checks and evidence.

## Rules the code keeps

- **Zero launcher dependencies.** Launcher and Files use platform APIs only,
  which is why `ui/Spring.java` solves the spring by hand. The phone project has
  one owner-approved ADB library and necessary crypto support; keep them there.
- **No background work.** No Service except the DreamService, no receivers, no alarms. Timers
  stop when their window is hidden. The LAN server dies with its screen.
- **No network** unless the transfer client is switched on or the owner opens
  Inputs for Sony TV control. Inputs uses bounded LAN requests, cancelled on
  leave/stop; no polling, wake-up or cloud traffic. No analytics, ever.
  The companion may use an explicit foreground ADB connection on the same LAN.
  Sonora-specific calls also require the launcher's visible opt-in session;
  the launcher adds no listener for this bridge.
- **`minSdk 23`.** Check the API level of anything new.
- **Pure logic lives outside the Activity** and is unit-tested.
- **Say what a device cannot do** in the UI. Never ship a fake feature.
- **No Apple assets.** Measure and imitate behaviour; draw every mark ourselves.

## Performance: 1 GB first

The design target is a 1 GB TV. `DeviceTier` picks LOW, MID or HIGH from the RAM, and each
costly effect asks it. A new effect has a LOW answer before it ships.

- Animate RenderNode properties (scale, alpha, translation): they skip the redraw.
- A focus change redraws at most the two cards involved.
- `clipPath`, a `saveLayer` from alpha on overlapping content, and elevation at rest are the
  costs that have hurt here. Round with a `BitmapShader` on `drawRoundRect`.
- Decode and bake on a background thread. Nothing screen-sized on the main thread.
- Hidden means released: see `HomeActivity.onTrimMemory`.

Measure the `perf` build with `scripts/perf.sh`. A debug build runs uncompiled and misleads.
Record results in `docs/perf/`.

## Working with the TV

The owner is often using the TV, and OK on the wrong tile opens their app. `scripts/tv.sh` provides
`tv`, `keys` and `lit`. `keys` sends only while the app named by `APP` has the focus. Reach screens
through Control Center, where a miscount cannot open an app, and check `lit` before any OK: the grid
order changes whenever an app is installed. Leave the TV on Sonora's home screen when you finish.

## Theme

Colours come from `ui/Theme`, in both dark and light. A focused surface is white with dark ink
in both. The home screen wallpaper stays as it is in both.

## Agent skills

- **Enabled skills**: Matt Pocock and Ponytail only. Project-scoped skill overrides
  live in `.codex/config.toml`; global settings and other projects stay unchanged.
  Local skills are parked in `.agents/disabled-skills/`, outside skill discovery.
- **Subagents**: main agent orchestrates; never run subagents in fast mode. Building: `model` = `opencode/hy4-flash-free`, `reasoning_effort` = `high`. Reviewing: `model` = `opencode/gpt-6-luna`, `reasoning_effort` = `high` — not `gpt-6-luna-fast` or any `*-fast`/flex variant. If the exact model + `high` effort is unavailable, work in the current agent.
- **Issues and specs**: markdown under `.scratch/<feature>/`. See `docs/agents/issue-tracker.md`.
- **Cleanup and commits**: keep ticket states factual, remove completed/superseded
  instructions after recording their outcome, and repair current links. Keep
  measured evidence and append-only session history. Commit one coherent change
  with its tests/docs; record dependencies and rollback limits in the effort.
- **Triage labels**: the default strings, as `Status:` lines. See `docs/agents/triage-labels.md`.
- **Domain docs**: `GLOSSARY.md` at the root, ADRs in `docs/adr/`. See `docs/agents/domain.md`.
- **Documentation upkeep**: follow `docs/DOCUMENTATION.md`; keep its rules there
  rather than duplicating them.
