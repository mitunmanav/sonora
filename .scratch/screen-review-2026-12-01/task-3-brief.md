# Task 3: capture every remaining Sonora screen and review all images

Root accepted task 2 from exact diff, logs and both full-size saver-clock images;
see task-2-root-acceptance.md. First finish task-2-report.md, pull all images and
cleanup/restore as planned. Then execute this task. Same HY4 high session, sole
TV controller. No new agent, no production UI changes, no commit/push/reset.

Read task-3-draft.md once for required states. Do not reread the whole repository.
Use the existing route map and read only methods needed for a missing state.

## A. Reuse valid evidence, capture missing optimized states

The 106 Tools and 18 corrected Home images are valid fresh optimized captures.
Reuse them; do not repeat them. Image exports may be under the nested path
app/build/screen-review-2026-12-01/exports/SonoraScreens/ (check actual path).
Run Files, wallpaper and transition groups once through HY4 with the corrected
harness so those families are captured by this helper too. Preserve raw -w -r
logs; pull before app-scoped gallery cleanup. Failed/duplicate images do not
inflate distinct-state coverage.

Extend only native test harness code, reusing capture/await/click/platform helpers.
New small androidTest helper files are allowed if they own a clear screen family;
do not create a generic framework or duplicate screenshot acquisition/restoration.
No release source, build config, dependency or keep-rule change.

Add bounded groups for missing safe stable states:

1. Default-mode Settings pages, all category selections, and technical/default
   differences. Capture lower scrolled portions so every static row is visible.
   Include missing pickers, Hidden apps, cancel-side reset-order confirmation,
   Files-off gate (restore its preference), Aerials options and About credits.
2. Home shelf/search focus; a user-app menu as well as the existing system menu;
   enter arrange mode and Back without moving an app; populated query results;
   alphabet/digits keyboard; saver Always/Never, scene change and return. Restore
   every touched preference exactly. Do not click a Home tile to launch an app.
3. Files actual bundled route and cache fixtures: nested folder/up/path/sidebar,
   sort/hidden-file variants, file/folder menus, actual Share menu/route (supply
   the real host Share extras), info, invalid-name/duplicate validation using only
   disposable fixtures, copy/move clipboard and cancelled/forgotten paste. Include
   safe unreadable/gone/permission states when possible without altering actual
   permissions/user files. Cancel Delete/Reset/Uninstall; no real package mutation.
4. Capture unbundled Files appearance controls by launching the same shared
   FilesActivity inside the target without bundled extras, restoring its prefs.
   Label this as unbundled UI in the launcher host; do not install/touch the
   standalone com.mitun.files APK or claim its runtime was tested.

Each group must assert/visually confirm the requested state, not just append a
label. Missing image, wrong page or interrupted run stays incomplete. If a real
layout defect is captured, keep the failing assertion and image, mark it as a
defect and continue other groups safely; do not fix production UI in this task.

## B. Explicit fixtures for otherwise missing safe states

Write fixture-plan.md FIRST for populated recents, empty-app search, unpaired/
PIN/error Inputs dialogs, fixed-volume or other unreachable stable UI. Name exact
renderer/method, fixture entry, screenshot labels and why no user state/network
mutation occurs. Root will review this while part A proceeds and send a steering
acceptance. Do not add debug fixture source/manifests before that acceptance.

Preferred seam: test-only native code on a debug target can use actual app
renderers/private UI entry methods with synthetic data, guarded by DEBUGGABLE.
Do not add a production test API. Distinguish these images from optimized live
routes. Never replace real pairing credentials, request a real PIN or switch HDMI.
No mock success screen made from different widgets. If truly unsafe/unavailable,
record a concrete blocked reason instead of inventing a screenshot.

## C. Review EVERY image and deliver the report

Produce captures.csv (one row per intended screen/state/theme/mode) with exact
local PNG path, build variant, entry route, expected/observed state/focus, status
(captured /captured-with-defect /blocked /failed), and visual-review note. Use
relative paths within this artifact folder plus an absolute root in the report.
No filename-only claims. Resolve MediaStore duplicate suffixes to the correct
latest image. State the number of distinct valid images separately from files.

HY4 must inspect every valid image via image tools. Contact sheets can aid coverage;
open full-size images for text/clipping/contrast findings. Create a local index.html
gallery from captures.csv (no hosting/network) so the owner can inspect everything.
Put artifacts under app/build/screen-review-2026-12-01/; reports and ledger under
.scratch/screen-review-2026-12-01/.

Write screen-review.md: per-screen observations plus ranked improvements. Each
finding needs exact screenshot evidence, observed problem, TV-user impact,
smallest change, screen owner and LOW/API-23 implications. Separate observed
defects from design preferences. No generic redesign wish list. Do not implement
the suggestions. Root will verify each finding against its image and review only
the relevant changed methods/callers.

Update inventory.md so no safely reachable stable Sonora screen remains silently
missing. Dynamic apps/files need representative states, not one capture per item;
external Android/TV settings are outside Sonora. Brief transient loading frames
may be listed separately; do not hold live user operations just to manufacture one.

Finally pull evidence, app-scoped gallery cleanup, explicit fixture cleanup and
preference restoration; restore optimized app after debug-only fixtures, speed
compile if reinstalled, leave Home/first tile, verify flags/focus/new crash times.
Write task-3-report.md with commands, counts, status/limits and report paths.
Root owns final CI checks and docs-sync. Do not stop at a partial report if a
safe inventory row can still be completed.
