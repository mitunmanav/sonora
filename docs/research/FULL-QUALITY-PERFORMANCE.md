# Full-quality performance versus Clean Your TV

## Verified baseline, not a universal ranking

The [recorded comparison](../perf/2026-11-28.md) used Clean Your TV 3.6
and Sonora on the same 2 GB Mi TV Stick, Android 11, at 59.94 Hz.

| Metric | Sonora | Clean Your TV |
|---|---:|---:|
| Launcher PSS after mixed navigation | 39.4 MiB | 53.5 MiB |
| Median cold first frame | 273 ms | 511 ms |
| Vertical frame p99 | 27 ms | 11 ms |
| Mixed frame p99 | 28 ms | 11 ms |
| Mixed deadlines missed | 17 / 1,076 | 0 / 1,040 |

These are Sonora's recorded measurements, not a claim published by the
competitor. The [later paired repeat](../perf/2026-11-30.md#matched-resourcenavigation-repeat)
sets a tougher target: 9 ms vertical p99 and 10 ms mixed p99, with zero
reported deadline misses. Neither first usable grid nor remote-to-screen
latency was measured. The [follow-up trace](../perf/2026-11-30.md#settled-row-traces)
found RenderThread work and GPU waits on the transition, without isolating
which layer accounts for the difference.

## Non-negotiable comparison

Keep the normal wallpaper, glass, shadow, artwork, animations, layout,
focus path and feature set. Do not change existing automatic quality tiers or
add a stripped-down mode for the purpose of winning. Compare full-quality
before and after on the same device, and record differences in the
competitor's visuals instead of claiming they are identical.

## First code change

Home's parent grid keeps translating after it is fully open, but the
individual row gaps stop changing. Skip writing those same offsets to all
rows while the open fraction is unchanged. Continue updating the parent,
dock, label, focus glass and visibility; no change to timeline, easing or
coordinates. Invalidate the committed row-spacing value whenever rows are
recreated, even if the count stays the same. Instrument native geometry
before claiming identical visual behavior across devices.

## Measure before tuning the renderer

1. Use same-device release APKs, same display settings and ART compiler,
   fixed remote sequences, interleaved order and logged thermal state. Keep
   separate cold-start and sustained navigation runs. Record PSS, first
   frame, usable-grid time, input-to-display time, trial p99 and misses;
   report number of trials and frames. Test a physical 1 GB-class TV as well
   as the original 2 GB stick when authorized.
2. Trace the Home-to-open-grid transition separately from scrolling already
   open. Correlate layout, draw, compositor and GPU waits. On Android 11 use
   the available FrameMetrics/gfxinfo and system trace evidence; don't assume
   Android 12's SurfaceFlinger FrameTimeline is present.
3. If GPU work stays dominant, isolate shadow, lens and backdrop layers
   **only in diagnostic builds**. Then target the expensive path without
   removing its output. For example, cache immutable drawing inputs or
   prevent duplicate invalidation. Re-run pixel/geometry checks at matching
   animation progress, plus navigation, interruption, hiding and memory tests.
4. A win needs parity plus a smaller distribution of frame times, not one
   fast run. Aim to beat the updated 9 ms vertical and 10 ms mixed p99 and match zero misses
   in the matched workload, without losing the PSS or startup lead. Repeat on
   more hardware before expanding the claim.

## References

- [Clean Your TV releases](https://github.com/Gathin23/cleanyourtv/releases)
- [Android slow rendering and advanced tracing](https://developer.android.com/topic/performance/issues/render)
- [Android time to initial and full display](https://developer.android.com/topic/performance/vitals/launch-time)
- [Android TV D-pad navigation](https://developer.android.com/training/tv/get-started/navigation)
