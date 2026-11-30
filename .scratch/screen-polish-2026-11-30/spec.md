# Screen audit and polish

Status: claimed

Keep the existing visual identity. Capture real screens and safe dialog states
in both appearances. Fix measured clipping, unreadable focus and inconsistent
geometry at their shared owner. No new feature framework or dependencies.

Layout invariants: title and content do not overlap; help stays inside the
viewport; focused rows keep room for their scale; long lists remain reachable
with the remote. Use the existing right-hand list and left-hand illustration.
One layout owner should hold shared proportions, instead of repeated literals.

Capture checks must restore appearance/mode, cancel confirmations, never switch
HDMI or alter installed apps, and use only their own temporary Files fixtures.
Build in WSL. Verify unit/release builds, native layout checks and optimized
screens. Preserve the differently signed standalone Files installation.

Plan: inventory routes → capture baseline → repair shared layout → capture and
check both appearances → release/unit checks → docs and final home screen.

## Startup and wallpaper continuation

Owner requested real startup observation and optimization, including slow
storage, plus wallpaper previews while preserving the photographs and privacy.
Use bounded computer-side capture; distinguish boot identity, process-cold
launch and resume. Measure before adding a loading policy or transition.
No artificial delay, boot service, receivers or automatic wallpaper downloads.

Preview through the existing picker, with one small image decoded on a worker.
Focus previews; only OK changes the setting. Cancel keeps the saved wallpaper.
Keep all five full-resolution scenes and their credits. Investigate additional
choices against APK size, quality, memory and privacy before expanding the bundle.

Owner later requested a fresh normal Sonora installation. Install the normal
optimized release over the existing package without clearing data; leave no
perf profiling flag or separate test helper installed when finished.
