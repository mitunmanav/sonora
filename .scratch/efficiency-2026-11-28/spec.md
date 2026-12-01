# Remaining HDMI sleep investigation

Status: needs-info

The earlier scene-fit, reduced-motion scheduling and lifecycle fixes are
implemented. Their outcomes are in the append-only session log and
[measurements](../../docs/perf/2026-11-28.md). Do not rerun that implementation
plan as new work. The measurement helper and ignored artifacts remain in this
effort for reproducibility; they are not open tasks.

Only [ticket 05](issues/05-hdmi-sleep.md) remains: identify the triggering HDMI
source/event if the disappearance repeats. Existing evidence supports HDMI
standby followed by power-button wake, not a proven launcher/network defect.
The original stay-awake setting was 0; the earlier test temporarily enabled it.
Check the current value rather than assuming the old test window is still active.

On a fresh reproduction, capture bounded preceding power/HDMI events and exact
expected/actual behavior. Preserve vendor settings and owner use; no automatic
wake, polling or speculative app fix. API 23, physical 1 GB, USB removal and
long playback remain broader coverage targets indexed by the v1.1 work map.
