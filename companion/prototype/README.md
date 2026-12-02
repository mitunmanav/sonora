# Companion UI prototype

Throwaway HTML. Owner selected Option A (Quiet remote) on 2026-12-02.
Its visual design stays fixed; remote layout and appearance are independent choices.
No existing HTML app route exists, so this prototype sits next to its Android
project, outside `src/`. It is not packaged in either APK or published on the site.

Run from the repository root with Node, no packages to install:

```powershell
node companion/prototype/serve.cjs
```

Open [the preview](http://127.0.0.1:4178/?layout=ring&theme=light). The self-contained
`index.html` also opens directly in a browser. Stop the server with Ctrl+C.

- `layout=ring` — A's sculpted directional ring (default).
- `layout=touch` — B's swipe/tap surface, styled within A.
- `layout=buttons` — C's separate directional keys, styled within A.
- `theme=light` or `theme=dark` — appearance across companion pages and sheets.
- `shade=0` to `shade=100` — dark-surface slider, from true black (default)
  to neutral charcoal. No green tint; light mode keeps A's original palette.

Use Customise, the Remote layout chip or the header controls button to change
preferences. They work while disconnected and affect only the companion, not
the TV. The URL preserves layout/theme across reloads without local storage.
Other state stays in memory. Escape closes sheets. Reset demo clears sample state
and returns to the light ring default. Arrow keys keep their normal meaning.
The desktop notes and mobile Sample state disclosure expose the current state.

Try Remote, Apps, Files and Sonora. Press controls, slide volume, filter apps,
disable/restore a sample app, enter an invalid connection address, start a sample
transfer, select wallpaper or edit a setting. All state is memory-only. No real
files, ADB, TV, phone, account, analytics or external assets are used. Power,
uninstall, file actions and configuration flows are explicitly simulated.

CSS provides press feedback, ripples, screen entry, bottom-sheet motion,
transfer progress and selective blur. Reduced-motion preference shortens effects.
Landscape and line icons are drawn here; no Apple assets or downloaded fonts.
These are proposed controls, not evidence of Android gesture or hardware support.

Verdict: use A throughout the app, with B/C remote controls available as user
preferences, plus light/dark mode. The original three directions are captured
at `47de49d` on local branch `codex/prototype-companion-directions`; the working
checkout stays on `codex/v1.1`. See the
[owning effort](../../.scratch/phone-companion/spec.md) for the accepted decision.
Production Android translation remains open. This mockup does not modify native
settings or establish native rendering, gesture support or performance.
