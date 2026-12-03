# Peak engineering ledger

Work on `codex/v1.1` only. The [scorecard](../../docs/research/ENGINEERING-SCORECARD.md)
defines evidence, not promises. Keep visuals and functionality. Do not take
device access, deployment, or a branch merge as implied by this ledger.

| Ticket | State | Next check |
|---|---|---|
| [01 Search Unicode](01-search-unicode.md) | Host regression reproduced and fixed | Native search with a physical keyboard and opted-in phone. |
| [02 Home trim lifetime](02-home-trim-lifetime.md) | Host regression reproduced and fixed | Physical HOME/Back and memory-pressure sequence. |
| [03 Back press lifetime](issues/03-back-press-lifetime.md) | Three host regressions reproduced and fixed | Run the Home Search window interruption check on Android. |
| [Full-quality rendering](../../docs/research/FULL-QUALITY-PERFORMANCE.md) | Host candidate and archived evidence checked | Time the same journey on the same stick before calling it faster. |
| Layout backup and Home folders | Existing backlog | Versioned local backup and preview before changing layout schema. |
| Independent phone lifecycle | Open | Check disconnect, picker return and stale revision without widening bridge access. |
| Companion transport security | Open | Audit upstream trust configuration, trust boundaries and reconnect failures before new integrations. |

## Resume order

1. Read [architecture](../../docs/ARCHITECTURE.md), the [feature map](../../docs/DEVELOPMENT.md#feature-map)
   and [verification phases](../../docs/TESTING.md#verification-phases).
2. Verify the branch and reproduce the highest-impact failure before editing.
   Give one owner the behavior and its tests; record remaining work explicitly.
3. Use the [feature template](../../docs/templates/FEATURE.md) and
   [test template](../../docs/templates/TEST.md) for the next vertical slice.
4. Before making a speed claim, match device, artwork, animation, workload,
   refresh, ART setup and acquisition method. Keep adverse or missing runs.
