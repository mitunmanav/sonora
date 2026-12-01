# Measurement evidence, 2026-11-30

The [measurement report](../2026-11-30.md) owns methods, numbers and limits.
These are historical artifacts, not active plans or supported command entry points.

| Path | Contents |
|---|---|
| `row-comparison-raw.tar.gz` | Previously saved comparison archive. |
| `cloud-flicker/` | Former `.scratch/cloud-flicker-2026-11-30/`: comparison dumps, summaries, screenshots/traces and one-off experiment scripts. |
| `screen-polish/` | Former `.scratch/screen-polish-2026-11-30/`: build/capture/startup logs, traces and local screenshot gallery. |

Moved both directories on 2026-12-01, preserving every file byte-for-byte.
Their `.gitignore` rules still keep local APKs, images, videos and traces out of
Git. Tracked logs/scripts move with the commit; ignored artifacts remain local
and are not recoverable from Git alone. Existing raw relative screenshot paths
inside each directory remain intact.

One-off scripts retain the commands/addresses used for those old measurements.
Do not run them as current tools: their original scratch/helper paths are retired.
Use `scripts/startup.py`, `scripts/bench.py` and `scripts/perf.sh` for new work.
Downloaded legacy helpers were preserved locally at
`app/build/retired-startup-tools-20261201/`; this is an ignored local cache.

To undo the tracked cleanup, revert its commit. To also restore local ignored
artifacts, move these complete directories back to their former scratch paths
after preserving any files recreated there by Git; restore legacy helpers only
if reproducing the historical experiment. Git revert alone cannot move ignored
artifacts or recreate local helper downloads.
