# 26. TV inputs in Control Center
Status: needs-triage
Type: task
Spec: [remaining product backlog](../spec.md), E2.2

## Remaining result

Native `TvInputManager` input listing and passthrough launch where the device
exposes usable inputs. Existing Sony LAN Inputs is implemented and stays separate.

## Scope and checks

Entry points: `tools/InputsPanel`, `ToolActivity`, `QuickPanel`,
`HomeOverlays` and Control Center. Decide how native and Sony choices coexist,
and which hardware can verify the route before implementation. Check API 23,
unavailable/empty/denied inputs and return/Back behavior on a suitable TV.
Sticks must say when native inputs are unavailable. Preserve Sony pairing and
its cancellation rules; remove only native routes if this addition is reverted.
