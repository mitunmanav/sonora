# End-to-end release evidence

The [later Clean Your TV repeat](../perf/2026-11-30.md#matched-resourcenavigation-repeat)
is the tougher target: vertical p99 9 ms, mixed p99 10 ms, and zero deadline
misses in the recorded windows. These are measured on one device, not
vendor specifications. The [first comparison](../perf/2026-11-28.md) remains
historical evidence, not the release target.

## Evidence work

The paired comparator previously accepted a final “ok” marker without
checking that every declared trial existed. A partial run, duplicate fast
sample, or changed animation scale could distort a comparison. Fix these
before changing rendering or reporting a win.

- Validate exactly the navigation, app and loaded-fixture samples declared
  in each run. Stop on duplicate names, aborted rows, and non-finite numbers.
- Check matching available system evidence. A strict run additionally needs
  captured display size, density, refresh period, Android build and animation
  settings. Missing evidence is not a match.
- On strict runs, cross-check raw Android navigation frame counters against
  the summary and require both screenshots. Publish no partial CSV after a
  validation failure. Keep a legacy archive mode so older captures can be
  replayed without calling Android.
- Replay the repository's archived complete ABBA run and deliberately remove
  a sample to show that an incomplete run fails.

Only device testing can close the remaining chain: same starting tile,
the full remote sequence, correct final focus, equivalent visual effects,
actual display timing and end-of-run memory/temperature. Gfxinfo can
measure Android rendering. It is not button-to-photon, and a PNG at each
endpoint does not verify every intermediate frame. For those, use the
[full-quality protocol](FULL-QUALITY-PERFORMANCE.md) on an authorized TV.

[Android benchmark metric definitions](https://developer.android.com/topic/performance/benchmarking/macrobenchmark-metrics)
· [Perfetto FrameTimeline](https://perfetto.dev/docs/data-sources/frametimeline)
