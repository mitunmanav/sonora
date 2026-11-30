# Let reduced-motion stills sleep
Status: resolved

The screensaver posts its tick every 33 ms (50 ms on LOW) even when reduced
motion makes every drift property constant. Schedule the next actual deadline
between fades. Preserve clock updates, failed-decode retries, manual navigation,
scene duration, and stop. Use the actual Runnable with a recording Handler to
check scheduling on Android. Do not claim whole-device CPU/GPU savings from
callback counts alone.

## Outcome

The actual Android tick scheduled 33 ms during a still before the fix. After
the fix, it waits for the next deadline; a failed decode schedules 2500 ms,
while drift and crossfades retain 33 ms on this MID device. Real Handler checks
also verify overlay wake and stop cancellation. Pure tests cover minute
boundaries and overdue scenes while decoding. The visible scene also honors
retryAt when loading its successor fails. TV measurements are recorded in
`docs/perf/2026-11-28.md`; broader hardware coverage remains open.
