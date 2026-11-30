# Efficiency and TV edge cases, 2026-11-28

Preserve the existing features, artwork, scene navigation, clock and crossfades.
Improve resource use only where a reproduction or measurement supports it.
The physical target available today is a MiTV-AYFR0 running Android 11 (API 30).

## Acceptance

- Scene rendering covers its view at every decoded resolution and aspect ratio.
- Reduced-motion stills wait for the next scene, retry or visible clock minute;
  crossfades keep their existing cadence. Decode completion wakes the scheduler.
- Stop leaves no screensaver timer scheduled.
- Every confirmed defect has its own numbered ticket and regression evidence.
- Run both modules' unit tests and release builds in WSL. Verify on the TV and
  leave it on Sonora's home screen. Record measurement limits explicitly.

## TV coverage

Walk Control Center, scene arrows, clock reveal, wake, repeated entry/exit,
search with no results and Back, settings pickers and focus restoration.
Physical 1 GB, USB removal, API 23 and prolonged playback remain separate
coverage targets; an override on the 2 GB TV cannot substitute for them.
