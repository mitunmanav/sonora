# Feature: [name]

Copy this into the owning issue or spec. Keep one behavior per ticket.

- **User outcome:** When [person/input], Sonora [observable result]. When it
  cannot do that, it [fallback or message].
- **Scope:** [launcher, Files, shared code or host tooling]. Not changing [list].
- **Entry point → owner:** [route → feature class → existing dependencies].
  The host owns Android lifecycle and routing. The feature owns its rules,
  mutable state and work. Extract a rule when it has a distinct contract, not
  just because a method reached a line count.
- **Ownership:** [who starts work, who cancels on hide/stop, who rejects a late
  result, who releases resources]. If there is no work or state, say so.
- **Add/remove:** [routes, preference keys, resources, manifest, callers].
  Say what uninstalling the feature does to existing preferences or files.
  Don't remove a shared dependency until the remaining callers are checked.
- **Debug:** [build and device/tier if applicable → shortest reproduction →
  observable error → owning class/test]. Use actionable categories; never log
  credentials, addresses, filenames or other user data.
- **Checks and rollback:** [quick suite, medium host gate, required native
  behavior, how to revert]. See the [test template](TEST.md).

## Example: Home D-pad focus

`HomeInput` receives the Android key, leaves overlays in control and applies
the result. `HomeFocus` chooses the destination. `Grid` owns tile math. No
worker, storage or new dependency. Example failure: Up from the first row
should focus the search pill, not exit Home. Reproduce the rule in
`HomeFocusTest`; confirm actual D-pad focus in the native screen checks when
device testing is authorized. Revert the adapter, rule and its tests together.
