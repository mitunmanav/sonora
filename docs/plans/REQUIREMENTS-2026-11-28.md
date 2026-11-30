# Requirements from the owner, 2026-11-28

Reduce Sonora's CPU, GPU and RAM use while retaining its features and functions.
Use the TV to find edge cases, then specify, ticket and implement confirmed fixes.
Keep the TV awake during testing and investigate the observed connection glitch.

## Status

| Requirement | Status |
|---|---|
| Preserve features while reducing resource use | In progress — reduced-motion screensaver scheduling implemented; broader CPU/GPU/RAM improvements require paired measurements. |
| Find, specify, ticket and fix edge cases on the TV | In progress — four confirmed defects specified and implemented; device and regression verification recorded in the session log. Coverage is finite, not a claim that every possible edge case is fixed. |
| Investigate the TV glitch | Android reports HDMI sleep; logs show standby followed by a power-button wake. Initiating HDMI device/event remains unknown. |
| Keep the TV awake while testing | Plugged-in stay-awake enabled for the test window; original setting saved for restoration afterward. |
