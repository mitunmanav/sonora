# Cloud transition and current launcher comparison

Status: claimed

Owner asks for old/current RAM and dropped-frame comparisons against Clean Your
TV after the recent features, and investigation of clouds flickering on Down/Up
between the home row and full grid. Owner confirmed this exact transition.
No claim that the preceding startup cache fixed that navigation bug.

Use the existing dirty checkout. No new worktree, delegation, commit or push.
Keep the normal release as the final installed Sonora, preserving preferences,
files, original scenes and separately signed standalone Files.

First collect current Sonora vs installed Clean Your TV with the November 28
navigation runner, two trials per workload in each slot of an ABBA pilot.
Only D-pad arrows; no tile OK. Keep default Home on Sonora. Temporarily enable
Clean Your TV for the comparison and restore its disabled state in finally.
Record build hashes, RAM PSS/categories, frame counters and thermal state.
Compare historical results as historical, not causal feature attribution.

Capture the row transition separately from unrecorded frame measurements.
Build a failing visual/geometry signal, test ranked causes, and keep only a
small verified fix. Frame deadline misses, visible spatial discontinuity and
input-to-panel latency are different metrics. Preserve failed/aborted evidence.

Finish with relevant WSL tests/builds, measured results/limits, docs-sync,
normal Sonora release and verified Home focus.
