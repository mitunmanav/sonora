# Current comparison and cloud diagnosis

**Goal:** Compare current resources fairly and identify/fix the row-transition cloud glitch.
**Architecture:** Existing guarded runner and Home's existing background layers.
**Tech stack:** Platform Java, Python, WSL Gradle, adb, Perfetto.

- [x] Preserve/hash installed normal APK and original package/default state.
- [x] ABBA navigation/PSS pilot against Clean Your TV; retain raw dumps.
- [x] Isolate the crop error with a red-capable device geometry check and screenshots.
- [x] Align crops; red/green check and paired measurements. Rendering stutter remains.
- [x] Verify source, final normal install, restore competitor state and Home.
- [x] Finish durable report/archive and docs-sync.

Historical comparison is in docs/perf/2026-11-28.md. Startup-only observations
from session 50 are not used as navigation benchmark results.

For a geometry candidate, reuse A2's two independently reset vertical walks
as the first A slot, then run C1/C2 on the candidate and A3 on the preserved
baseline APK (two vertical walks each). This forms a separate A-C-C-A pilot.
Restore the candidate normal release only if the alignment check passes and
the measurements do not establish a regression. Record hashes after swaps.
This does not turn the small single-TV pilot into a general release claim.

Outcome: native geometry error 11.519974 px before; 0.000122 px after, in
dark/light and normal/reduced motion with rapid reversals. The test checks
transform mapping, not optical cloud motion or panel frame presentation.
Kept the two static scale assignments as a correctness repair, not a speed
optimization. The paired frame pilot is inconclusive and numerically worse:
21/1817 misses vs 17/1818; all trial p99 values are preserved. No claim that
overall row lag or the owner's entire flicker perception has been eliminated.
