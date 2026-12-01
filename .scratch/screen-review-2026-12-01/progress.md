# Screen review ledger — plan: .scratch/screen-review-2026-12-01/plan.md

## Decisions and preflight

| Tasks | Shared contract / check | Ruling |
|---|---|---|
| 1 | Inventory only; no source/device mutation | HY4 may create the two requested reports only. |
| 1 -> 2 | Inventory and proposed capture fix feed implementation | Root reviews exact scope before authorizing task 2. |
| 2 -> 3 | Capture harness must verify visible state and save each image | No silent skip or success from labels alone. |
| 3 -> 4 | Image ledger and observed findings feed acceptance/docs | Root checks paths, coverage and each finding's image. |
| All | Dirty checkout, one TV controller, existing settings/files | Continue current checkout; no commit/reset/new worktree. |
| All | Exact requested model and effort | OpenCode CLI lists opencode/hy4-flash-free; #high invocation accepted. |
| 3 | Every screen vs missing hardware/destructive actions | Capture safe representative states; explicitly mark blocked variants. |

## Progress

- Prior split review/install complete with limited verification, logged as
  PLAN session 60. Optimized app installed, Home restored. Full Tools screenshots
  remain incomplete. No app source edited by root in that review session.
- Task 1 completed in installed WSL OpenCode CLI, model
  opencode/hy4-flash-free#high, session ses_dd086c8f8ffe8m6kLYZoN40bnK.
- Root terminal session 82951 completed task 1. Filter JSON events before printing;
  image/read tool events contain huge payloads and do not belong in chat.
- Root accepted task 1 with image-based corrections: captured menu is system/Hide;
  captured switcher is empty. Reject direct HomeActivity/member assertions because
  R8 renames members in the optimized app. See task-2-brief.md.
- Task 2 running, terminal session 58926, same HY4 session/model/effort. Events
  written to app/build/screen-review-2026-12-01/hy4-task2-events.jsonl.
- TV controller is HY4; root must not send concurrent device commands.
- Next: review exact ScreenCaptures diff, tools/home raw result codes and real
  saver-clock images. Only then authorize missing-state extension/full capture.

## Task 2 review steering

- Initial bounded run passed the old screenshot failure points and captured ten
  tool states, then failed WINDOW_NOT_READY at dark-input-address. The Activity
  focus requirement is a root-plan defect for native dialogs; amend it to accept
  an active window owned by the target package. See root-task-2-review-notes.md.
- Root sent this correction through installed OpenCode's session.prompt API,
  delivery=steer, to the same HY4 session. No new helper/model was started.
- The API schema was read from local OpenCode /openapi.json; it documents steering
  before the next model call. This is the path for future immediate root feedback.
- Root also stopped raw input taps seen during diagnosis: they bypass the physical
  key focus guard. Future physical input must use guarded keys and lit before OK;
  native labelled-control invocation stays allowed. No root TV commands while HY4
  holds device control.
- OpenCode session.get confirms provider=opencode, model=hy4-flash-free,
  variant=high (not an inferred setting).
- After the owned-dialog correction, tools-after.log completes 106 captures with
  result -1 and no retries/failures. Home/saver-clock check is running next.
- Home run failed before app options. Root traced the hypothesis to earlier raw
  input taps and AppTileView.setFocusableInTouchMode(false), then steered HY4 to
  measure before fixing. home-touchmode-diagnostic.log confirms touchMode=true,
  focus=none. Fix belongs in capture setup (D-pad mode), not launcher production.
- Root also rejected a temporary hardcoded Miracast lookup; use a bounded search
  for a representative non-Settings long-clickable tile. Do not rerun 106 passing
  Tools captures for this Home-only fix.
- Final home-after.log passes 18 captures with result -1, no clipping/bad focus,
  touchMode=false. Root opened both full-size saver-clock images: actual time,
  location and attribution appear while saver remains up. No Home tiles.
- Task 2 accepted from diff/logs/images in task-2-root-acceptance.md; administrative
  report/pull/cleanup finishing. Task 3 queued to the same HY4 session using API
  delivery=queue. See task-3-brief.md (authoritative), task-3-draft.md (background).
- Task 3 may extend only native test helpers and capture remaining optimized
  states. It must produce fixture-plan.md for root acceptance before debug-only
  fixture source/manifests. It must review EVERY valid image, produce captures.csv,
  local index.html gallery, screen-review.md and task-3-report.md.
- HY4 remains sole TV controller. Root next watches task-2 report and fixture-plan,
  reviews exact fixture seams, then sends steering approval/corrections. No final
  completion claim until coverage/image review/final checks/docs are done.
- Task-2 report read; all 124 passing labels have a PNG. Artifact directory also
  contains duplicate/raw export copies (271 PNGs recursively at that check), so
  final counts MUST use distinct valid ledger rows, never raw file count.
- Fixture gate accepted with narrowing in fixture-root-acceptance.md. Root checked
  actual constructors and UI entry methods: Inputs show/discover/beginPair perform
  real work and are forbidden for fixtures. Fresh panel rows/enterPin/prompt with
  cancel only are approved. Added safe real-renderer seams for unavailable audio
  (ContextWrapper null AUDIO_SERVICE) and Share build(-1) after stopServer.
- No new fixture component/manifest/production test hook authorized. Debug guard,
  synthetic data and distinct debug-fixture labels required. API steering sent.
- Root found another inventory classification error: SonoraDreamService belongs
  to Sonora. HY4 must inspect selected dream/runtime shell help; capture actual
  service if safely activatable without changing selection, otherwise propose
  exact temporary save/restore before any selection change. Do not call it an
  external OS screen or equate shared-view images with service activation.
- HY4 completed all baseline groups: Tools106 +Home18 +Files30 +wallpaper10
  +transition12 =176 successful captures (each raw result -1, clipped/focus 0).
- Task-3 new harness groups now settings-ext/home-ext/files-ext/unbundled/fixtures.
  Root reviewed new debugFixtures only and sent precise blockers: explicit Context
  reflection signature, UI work on main, isolated AlertDialog tree instead of
  Activity decor, real Grid metrics instead of invented 150x186/gap-20 geometry,
  correct overlay removal/listener name and cleanup in finally. No broad reread.
- Root found a load-bearing plan error before new-group run: Reset app order is
  immediate (SettingsPanel:432-435), with NO confirmation. Sent steering to never
  click it: focus/capture row only. Also corrected short-page no-scroll handling,
  Move Here clipboard label, and unbundled Appearance being a direct recreate
  toggle (capture seeded themes/control or track recreated Activity, not a picker).

## HY4 quota failure / current state

- HY4 session failed with provider.free-limit HTTP429: "Free usage limit reached";
  retryAfterMs 74928000. Exact session model still hy4-flash-free/high. No substitute
  was silently dispatched and no subscription/provider purchase was attempted.
- Terminal 58926 exited 1. OpenCode session.get outcome=failed; inbox empty.
  Task-3 code is PARTIAL and not built/verified. Only the 176 baseline captures are
  complete; not every image has been reviewed. Task-2 report is complete.
- Root told owner, asked optional async preference (continue current agent vs wait)
  and proceeds under AGENTS exact-model-unavailable fallback while awaiting steering.
  If owner explicitly chooses wait/pause, stop work. Otherwise root now owns TV.
- Need finish all outstanding scoped review corrections before compiling/running
  new groups: Reset app order must never execute; short-page scroll; Move Here
  clipboard label; unbundled theme/recreate; explicit reflection Context signature;
  dialog trees/main-thread UI calls; real Grid geometry; cleanup; real UI copy.
- No further HY4 request until quota/access changes. Preserve failed provider event
  in app/build/screen-review-2026-12-01/hy4-task2-events.jsonl.
- Owner explicitly answered "Continue in this agent". Root executes remaining work.
- Root repaired unbundledFiles signature/theme capture (red compile error captured
  in /tmp/sonora-capture-before.log), moved debug-only app references into new
  androidTest DebugScreenCaptures.java, fixed real metrics/dialog/main-thread and
  cleanup issues, and broadened focus lookup to content descriptions for toolbar
  icons. Production source remains untouched in this screen-review phase.
- Root driver: app/build/screen-review-2026-12-01/review.sh (build/run/pull/debug/
  restore). Logs suffix -root.log. Same TV target, root is sole controller.
- Next: run new settings-ext/home-ext/files-ext/unbundled against optimized app;
  debug fixtures then restore perf; build captures.csv/gallery, review every valid
  image, final checks and docs. Do not repeat the 176 passing baseline captures.
