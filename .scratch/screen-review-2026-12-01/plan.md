# Remaining screen-review work

Spec: [screen review](spec.md). Resume state: [progress](progress.md).
No step runs as part of the workspace-cleanup pass.

2026-12-02 offline pass completed the saved-image portion of steps 1 and 5:
see [report](screen-review.md), [ledger](captures.csv) and
[coverage gaps](coverage-gaps.csv). Owner has no TV; remaining capture/runtime
steps are unrun. Use reconciled evidence before scheduling any rerun.

1. Establish current device/build/controller state. Inspect existing logs/images
   and reconcile their actual paths with the inventory. Reuse only evidence that
   still exists and matches the claimed build/state; do not rerun passing groups
   merely to inflate counts. Check the partially added native harness first.
2. Build the current native helper in WSL. Run only missing groups and any
   regressions required by a new harness change. Settings-ext, home-ext,
   files-ext, unbundled and debug fixtures remain unverified in this ledger.
3. Cover missing safe states: Default/Technical settings and lower rows/pickers;
   Home search/menus/arrangement with no saved reordering; Files navigation,
   menus and validation using disposable fixtures; real Share routing; unbundled
   appearance controls. Unbundled UI in the launcher does not verify the installed
   standalone APK. Reset app order is focus-only: never activate it.
4. Use the narrowed fixture acceptance for synthetic states. All UI work runs
   on main; dialogs use their own tree; reflection uses exact signatures; search
   uses real Grid geometry; every overlay/panel has finally cleanup. Recheck
   these against current source, not old draft snippets.
5. Inspect every valid image. Record distinct valid states separately from raw
   file counts and duplicate exports. Complete captures.csv, local index.html
   and screen-review.md; keep blocked hardware/error states explicit. Check real
   DreamService activation safely or record why it could not be verified.
6. Pull evidence, clean app-owned exports/fixtures, restore touched preferences
   and optimized installation, and verify Home/focus/package flags and new crash
   evidence. If code changes, run both JVM suites, both release builds and the
   native helper build; run device checks appropriate to the changed harness.
7. Review exact diff and image-backed findings; append session history, update
   requirement status and commit the coherent review/harness result. Product UI
   improvements become separately scoped work.

Store large artifacts under ignored app/build/screen-review-2026-12-01/.
Keep current report/ledger references in this effort; do not claim ignored
artifacts are safely stored in Git.
