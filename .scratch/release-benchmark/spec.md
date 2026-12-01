# Remaining release benchmark

Status: ready-for-agent

The guarded runner is implemented in scripts/bench.py. Exact foreground/cold
process checks, isolated output directories, parsing tests, paired summaries
and playback progress support are existing work. Completed ticket 01 was
removed after its outcome was retained here and in session history.

## Remaining result

Complete [ticket 02](issues/02-release-workloads.md): equivalent default/loaded
journeys, full paired release blocks and the missing device evidence. Use the
[maintained protocol](../../scripts/perf-ab.md),
[Mi TV evidence](../../docs/perf/2026-11-28.md) and
[latest comparison](../../docs/perf/2026-11-30.md) as references.

A release-grade run needs ten trials per side/workload on each target device,
explicit gates and separate default/loaded profiles. Include offline playback,
deterministic Files browsing and five-minute soak with verified endpoints.
Keep APK hashes, ART/display/thermal context, per-trial focus/process invariants
and partial failure evidence. Use advancing SurfaceView timestamps when hardware
video is black in screenshots; reject unchanged/pending/zero timestamps.

## Limits and dependencies

The recorded ABBA pilot and playback smoke test are not the full release matrix.
Files fixture access/shared-storage permission, physical 1 GB hardware, Android
12+ FrameTimeline and optical button-to-photon measurement remain separate
prerequisites/evidence. Missing hardware is an explicit gap, never a passing run.
Current cleanup does not start workloads or authorize device/settings changes.
Keep historical evidence; commit any new runner change separately from Android
feature work, with parser/guard regression checks and exact rollback scope.
