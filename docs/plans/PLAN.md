# Sonora — exhaustive plan

Formerly "Aerial", now **Sonora**. A tvOS-style Android TV launcher that also
carries a small TV utility suite. Everything is bundled in **one APK**; the
launcher is the product, the tools are optional extras you switch on.

---

## 0. Non-negotiables

| Rule | Why |
|---|---|
| Zero dependencies. No AndroidX, no Compose, no networking libs, no QR libs. | 1.5 MB of AndroidX buys nothing here and costs memory. |
| No background services, no WorkManager, no JobScheduler, no alarms, no boot receiver. | "Little to no system resource usage" is the headline feature. A launcher that idles at 0% CPU is the product. |
| The only Service is the DreamService, and it exists solely while the system shows the dream. | Screensaver is a user-visible feature, not background work. |
| The LAN file server runs on a thread inside the visible Share activity and dies with it. | No foreground service, no notification, no listening socket when the app is closed. |
| `INTERNET` permission is declared but **no code touches the network** unless the browser or the transfer client is explicitly enabled. | A launcher should not have network access by default. |
| Pure logic lives outside the Activity and is unit-tested. | Keeps `AppOrdering`/`Grid` meaningful. |
| Every screen survives: zero apps, no wallpaper permission, `ActivityNotFound`, rotation, RTL, huge font scale, low memory. | Edge cases are the deliverable, not an afterthought. |
| `minSdk 23`, `compileSdk 35`, `targetSdk 35`. | Play requires TV apps to keep minSdk <= 31. |
| Runtime-sized layout. Never hardcode 960dp. | 720p@240dpi boxes report 1280dp wide; 1080p@320dpi reports 960dp. |

## 1. Sizing the app grid (done)

`Grid` is pure maths, unit-tested, and derives everything from the runtime
screen width:

- Icon = 14.7% of screen width (measured off Apple's tvOS 26 press renders).
- Margin = 2.8% per side, gutter = 1.2%.
- Aspect 5:3 landscape.
- Because the proportions are scale-invariant, every 16:9 screen lands on the
  same column count - which is exactly what tvOS does.
- Below 640dp wide, columns are dropped rather than the icons shrunk.

## 2. Package layout

```
com.mitun.sonora
├── HomeActivity          home screen: grid, focus, app menu, idle saver
├── Grid                  pure: icon geometry          [tested]
├── AppOrdering           pure: order + hidden set     [tested]
├── AppEntry              model: label, pkg, icon, banner, accent
├── AppRepository         launchable apps, off the main thread
├── Prefs                 every user choice, one file
├── Scenes                bundled aerial stills + credits
├── SystemInfo            device facts, read once and cached
├── PackageActions        enable/disable/uninstall/clear-data, guarded
├── dream/
│   └── SonoraDreamService system screen saver
├── tools/
│   ├── ToolActivity      host for every tool panel
│   ├── AppManager        all installed packages, cached
│   ├── DebugPanel        memory/CPU/storage/battery/logcat
│   ├── FileManager       browse, copy, move, rename, delete
│   ├── FileServer        LAN HTTP server, dies with its activity
│   ├── SetupGuide        guided, live, step-by-step debugging guide
│   └── DeepScan          storage breakdown + reclaim
├── browser/
│   ├── BrowserActivity   WebView, off by default
│   └── AdBlock           hosts-style blocker, local list
└── ui/                   platform views only
    ├── Ui, Grid-free helpers, glass drawable
    ├── HeroBackgroundView, AppIconView, AppTileView
    ├── GlassPillView, GlassDrawable
    ├── SettingRow        one list row, four kinds
    ├── ScreenStack       push/pop list screens
    ├── ChoiceOverlay, SettingsOverlay
    └── ScreensaverView
```

## 3. Feature plan

### 3.1 Launcher (the product)
- [x] tvOS grid, 5:3 cards, glass bar, focus scale + sheen + parallax
- [x] Runtime-sized grid
- [ ] BACK is breadcrumb-only: never exits from the top-level grid
- [ ] Cache the app list; never re-query PackageManager in `onResume`
- [ ] `isLowRamDevice()` decides icon/banner cache sizes
- [ ] `onTrimMemory` releases bitmaps
- [ ] Edge cases: no apps, launcher disabled, focus lost on resume

### 3.2 First run
- [ ] Setup wizard: wallpaper -> grid -> clock -> screen saver -> launcher role
- [ ] Runs once, skippable, never blocks the launcher

### 3.3 Guided debugging (live, step-by-step)
- [ ] Reads live state: developer options on? adb authorised? wireless debugging on?
- [ ] Each step can open the exact Settings screen it needs
- [ ] Copy-to-clipboard adb commands, TV IP, current build
- [ ] Never pretends a step is done when it is not

### 3.4 App manager
- [ ] All installed packages, cached, loaded off the main thread
- [ ] Disable/enable a component -> hides bloatware (normal permission)
- [ ] Uninstall via `PackageInstaller.uninstall()` (user-confirmed)
- [ ] Clear data, force stop, app info, per-app detail screen
- [ ] Sort, filter (user/system/disabled), search
- [ ] Uninstall of a preinstalled app = per-user removal; say so plainly

### 3.5 File manager + transfer
- [ ] Browse internal + external storage, breadcrumbs, sort, search
- [ ] Copy / move / rename / delete, properties, open-with
- [ ] LAN HTTP server: share a file or folder, short URL, big on-screen code
- [ ] Share sheet send-out; download into Downloads
- [ ] No socket listening unless the share screen is open

### 3.6 Browser (optional, off by default)
- [ ] WebView, ad blocker with a local hosts-style list
- [ ] URL bar, back/forward/reload/home, bookmarks
- [ ] Nothing starts until the user switches it on

### 3.7 Debug panel
- [ ] Memory, CPU, processes, storage, battery, network, thermal
- [ ] logcat tail, `dumpsys` summary, self-diagnostics

### 3.8 Deep scan
- [ ] Storage breakdown, largest files and folders, cache reclaim

## 4. Edge-case checklist (the real deliverable)

Walked through the code on 2026-10-31; what was broken is fixed and written
up in section 10.

- Zero launchable apps -> empty state, not a crash or a blank screen
- `PackageManager` throws -> caught, partial list still renders
- Wallpaper permission denied -> bundled scene instead
- `ActivityNotFoundException` on launch -> toast, grid survives
- Uninstall/clear-data fails -> reason shown, no crash
- Rotate / resize -> `configChanges` already handles it; no reload
- RTL -> margins mirror, text stays LTR for labels
- Font scale 2.0+ -> rows grow, nothing clips
- Low memory -> caches shrink, bitmaps freed
- Screen off/on -> dream takes over, home redraws on resume
- Back on the grid -> scroll to top, never exit
- WebView missing on the device -> browser screen explains, does not crash
- No external storage -> file manager shows only what exists
- Two screens open at once -> stack stays consistent
- Package deleted while listed -> row disappears on refresh
- `dumpsys` / `logcat` unavailable -> panel degrades, does not crash

## 5. Ship
- [ ] Release build: `minifyEnabled`, `shrinkResources`, `optimizedResourceShrinking`
- [ ] ProGuard keeps the activity, the dream service and any receiver
- [ ] Size budget: < 6 MB APK
- [ ] No `INTERNET` traffic unless the browser or transfer client is on

## Status
- [x] Research (TV grid metrics, device classes, back-button rules, R8 config)
- [x] Rename to Sonora
- [x] Grid: pure, tested, runtime-sized
- [x] Columns preference: Auto by default
- [x] Launcher polish + edge cases (verified on the TV)
- [x] Key dispatch, focus and BACK semantics (verified on the TV)
- [x] Tools host: one `ToolActivity` + one `ScreenStack` for every panel
- [x] Settings rebuilt on `SettingRow` + `ScreenStack`
- [x] App manager, debug panel, guided setup guide
- [x] File manager, LAN share, optional browser with a local ad blocker
- [x] Design foundations: `Motion` (hand-written spring), `Type` (type scale)
- [x] Design pass: springs in the launcher, materials, reduced motion
- [x] First-run setup wizard, in two modes
- [x] Settings rebuilt as an index of short screens
- [x] Tooling: the lists, the picker, the LAN server, the app manager
- [ ] Verify the tools end to end on the TV

## 5. What this session did

### A. Launcher (P1) - the product
- A1. **Key dispatch.** `dispatchKeyEvent` returned `true` for every key while
  an overlay was up, so the focused row never saw the event: no focus movement,
  no OK, no click. Settings, the app menu and every picker were dead. Only
  BACK may be consumed.
- A2. **BACK is breadcrumb-only.** Overlay -> screensaver -> scroll the grid
  to the top and focus the first tile. Never a dialog, never a toggle. It
  leaves the app only when Sonora is *not* the default launcher, so the user
  can always reach the TV home screen. The rule is `BackPolicy`, unit-tested.
- A3. **Cache the app list and its artwork.** `AppRepository` caches the list;
  the grid rebuilds from the cache instead of re-querying `PackageManager`.
- A4. **Artwork sized to the real tile.** The banner is stored at the size the
  tile draws at, the icon bitmap is dropped when the app has a banner the card
  never uses, and everything is halved on a low-RAM stick.
- A5. **Wallpaper decoded once and cached**, not re-decoded on every resume.
- A6. **`onTrimMemory` releases the wallpaper.**
- A7. **Edge cases.** No apps -> a real empty state; `PackageManager` throws ->
  the partial list still renders; a config change rebuilds the grid; a refused
  wallpaper permission falls back to a bundled scene.

### B. Controls, found on the physical TV
- B1. `bringToFront()` on the focused tile **reordered the row**, so the D-pad
  links pointed at the wrong neighbours. The tile now raises itself with `setZ()`.
- B2. The framework's spatial focus search overrode the grid's links. The D-pad
  is now driven by the activity: along the row, then between the rows, with
  the clock above the first row.
- B3. The first tile did not get the focus at startup (the grid is not laid
  out when it is built).
- B4. `Ui.moveListFocus` asked `findFocus()` whether the list had focus, which
  it never does, so DOWN always jumped back to the first row. It uses
  `getFocusedChild()` now.
- B5. `ScreenStack.focusTop()` focused a heading, which cannot take focus.
- B6. A label in "focused only" mode stayed visible until the tile had been
  focused once.
- B7. Screens in the stack were transparent, so the screen being replaced
  showed through the one sliding in.
- B8. The app menu was drawn over the app title, with the grid showing through.

### C. Tools (P2)
- C1. One `ToolActivity` hosting a `ScreenStack`; every panel is a screen.
- C2. Settings rebuilt on `SettingRow` + `ScreenStack` (`SettingsOverlay` deleted).
- C3. App manager: all packages, filters, lazy icons, per-app actions.
- C4. Debug panel over `SystemInfo`, plus processes, battery, network, the
  logcat tail and a self check.
- C5. Guided setup guide: reads live state, opens the exact Settings screen,
  copies adb commands, shows the TV's IP.

### D. Optional extras (P3) - off by default, one APK
- D1. File manager: browse, sort, search, copy, move, rename, delete, properties.
- D2. LAN share: an HTTP server on a thread inside the visible Share activity.
- D3. Browser: WebView + a local hosts-style ad blocker, hidden until enabled.
- D4. `SonoraProvider`, so a file can be handed to another app as a content URI.

### E. Design foundations (apple-design skill)
- E1. `ui/Spring.java` solves the spring itself, because AndroidX's
  `SpringAnimation` is not in the platform SDK. It keeps the value and the
  velocity when re-targeted, so an animation can be interrupted.
- E2. `ui/Motion.java` is the spring API, and it reads the system's
  `ANIMATOR_DURATION_SCALE` so reduced motion is honoured.
- E3. `ui/Type.java` is the type scale: tracking and leading follow the size.
- E4. The screen stack slides in from the right and leaves to the right.

## 6. Next session

**P1 - Finish the design pass.** *(done - see section 7)*
- Springs for the launcher's focus scale and parallax sway.
- The type scale across the remaining screens.
- Materials: a bright top edge, weight encoding hierarchy.
- A settings row for "reduce motion"; check every animation degrades gently.
- Confirm the transitions are mirrored and interruptible.

**P2 - Verify on the TV.** The app manager's detail screen, the debug panel,
the file manager, the LAN share and the browser have not been checked on the
device yet.

**P3 - Ship.** ProGuard keep rules in sync, release size under 6 MB (now
3.27 MB), unit tests for new pure logic.

**P4 - The first-run wizard.** "Once a person opens this APK on any Android
TV, it's going to set it up": wallpaper -> grid -> clock -> screen saver ->
offer to become the default launcher. Runs once, skippable, never blocks.
`Prefs.welcomeSeen()` is already there for it.

*(done - see section 8)*

## 7. Session: launcher only (no TV connected)

Scope: the launcher and the shared `ui` package. The tools, the wizard and
the APK/REA study are deliberately untouched this session.

### F1. The spring foundation was broken
`Spring` started every animation at `value = 0` and wrote that value to the
view on the first frame. Every spring therefore snapped to its target
instantly instead of animating: the panel slide-in never slid, and the
focus scale never sprang. The spring also never read the view's current
value, so a re-targeted animation could not continue from what was on
screen.

Fix: `Spring` becomes pure physics (no Android types) and `Motion` drives it
from a `Choreographer`, reading the presentation value off the view before
it starts and keeping value + velocity when it is re-targeted. Unit-tested.

### F2. The lean and the parallax never ran
`HomeActivity` asked the *previous* tile to sway, but `AppTileView.sway()`
returns early when the tile is not focused - and the previous tile has
already lost focus. So the 3D lean and the artwork parallax were dead code.
The artwork offset was also never returned to rest.

Fix: the newly focused tile leans, the lean springs back to zero, and the
artwork inside the card shifts with the lean and springs back to rest with
it.

### F3. Tween -> spring in the launcher
Focus scale, label fade and the lean were fixed-duration tweens with an
overshoot interpolator. All three are springs now, so an interrupted focus
change continues instead of restarting.

### F4. The type scale on the launcher screens
The shelf, the clock pill, the tile labels, the app menu and the screen
saver overlay still used ad-hoc text sizes. They use `Type` now, including
a paint variant for the canvas-drawn screen saver text.

### F5. Materials
`GlassDrawable` gets a bright top edge (light catching the material) and the
weight hierarchy is corrected: the big app bar is the heavier material, the
small clock pill the lighter one. It was the other way round.

### F6. Reduced motion
`Prefs.reduceMotion()` had no settings row and nothing consumed it beyond
the first read. There is a row now, and it is honoured by the focus scale,
the lean, the sheen, the screen saver drift and the panel transitions -
each degrading to a gentler equivalent, never to nothing.

### F7. Launcher edge cases
- The wallpaper was decoded on the main thread on every resume: now off it.
- The idle watcher woke the CPU every second for nothing: now it sleeps
  until the screen saver is actually due. It also stopped for good after the
  first screen saver - it starts again when the saver is dismissed and it
  stops entirely while the launcher is in the background.
- Changing "apps per row", "app names", the order or the hidden apps in
  Settings did nothing until the app was restarted: the grid now rebuilds
  on resume.
- A rebuilt grid lost the focus: the focused app is now kept.
- "Reload apps" promised a reload that never happened: it does now.
- BACK left to whatever app was open before, not to the TV home screen.
- A configuration change reused artwork rendered for the old screen size.
- The app artwork was cached at the width of the tile it was first drawn at,
  so changing the column count left every banner the wrong size. The cache
  is now keyed by the tile width.
- `Motion` keeps its runners in a `WeakHashMap` keyed by the view, so a
  runner that held its own view would have pinned its own key and never been
  collected. The view properties hold the view weakly.
- Dead code removed: the unused banner blur, the per-frame scrim
  allocation, the unused fields, the dead helpers in `Ui`.

### F8. The D-pad never reached the overlays
The activity intercepts the D-pad to drive the grid, but it did so before
`super.dispatchKeyEvent`, so the app menu and the screen saver never saw the
arrow keys: the menu could not be walked and the saver could not change
scene. The grid now only takes the D-pad when the grid has the focus;
anything else gets the key.

### F9. The spring physics is unit-tested
`Spring` is pure maths, so it is tested without a device: a critical spring
never overshoots, a springy one does, a re-aimed spring keeps its speed and
still arrives, and a long stall cannot make it explode.


## 8. Session: the wizard, the settings, the tooling

### G1. The first-run setup
`tools/SetupWizard.java` walks the user through the setup once: the mode,
the wallpaper, the clock, the screen saver, the home screen role. It runs
once, BACK walks back through it, and it never blocks the launcher. Each
screen says where it is ("Step 2 of 5"), because a setup that does not say
where you are is a setup the user has to guess their way through.

### G2. Two modes
`Prefs.mode()` is `Default` or `Technical`. Default shows the settings that
matter to anybody, in plain words. Technical shows all of them: apps per row,
seconds, reduce motion, the app order, the setup guide. The mode is picked in
the setup and can be changed in Settings.

### G3. The settings are an index now
One long list of twenty rows was too much to read, so Settings is an index:
Home Screen, Clock, Screen Saver, Apps, Tools, System. Every screen holds a
handful of rows. The technical rows only exist in technical mode.

### G4. The focus works
A screen that was built while the activity was starting could not take the
focus, so the D-pad went nowhere and OK did nothing. The stack asks again
when the window gets the focus, and a rebuilt screen keeps the row the user
was on and where it was scrolled to.

### G5. The lists work
The rows of the app manager and the file manager were focusable, which stops
a `ListView` from ever reporting a click: OK did nothing in both panels. The
list holds the focus now, the selection is drawn for it, and the filters sit
above the list instead of inside it.

### G6. The picker opens on the value it shows
`ChoiceOverlay` never took the selected index, so every picker opened on the
first option: OK silently changed the setting.

### G7. The LAN server
It kept listening after the user left the share screen, which broke the "no
background processes" rule. It stops in `onStop` now. The path check was a
prefix test with no separator, so a folder that merely started with the same
name could be served; the separator is there now. Names are URL-decoded and
the listing is URL-encoded, and a picture is served as a picture.

### G8. The app manager
The row said "Enabled" but showed the hidden state, and never updated. It
says "Hidden from home screen" now and the screen is rebuilt after the tap.
`CHANGE_COMPONENT_ENABLED_STATE` was never declared, so hiding an app was
refused by the system: it is declared now, and so is
`KILL_BACKGROUND_PROCESSES` for force stop.

### G9. The device panel
`getRunningAppProcesses()` can return null and took the panel down with it.
The process list is read off the UI thread now, because it is a binder call
per app. "Refresh" refreshes the screen instead of throwing the stack away,
and the numbers are read again instead of coming from the cache.

---

## 9. The search screen, rebuilt the tvOS way

### 9.1 What the reference actually says

Read from Apple's own material, not from memory:

**WWDC26, "Design intuitive search experiences"**
- The **search field** keeps its core elements intact. The magnifying glass is
  universally recognised as Search; a custom icon must closely resemble the
  symbol it replaces.
- **Placement decides the animation.** Inline, the field stays at the top when
  it is active. In a bottom toolbar it animates up over the keyboard. A
  launcher has no bottom toolbar, so the field is **inline at the top**.
- A **button appearance** "conveys that people will tap will immediately
  engage search, and bring up the keyboard". So the search button is not a
  shortcut to a list — it opens search *with the keyboard already up*.
- Results update **live** while typing, and the number of suggestions is
  limited so "search results feel front, and center".

**WWDC20, "Discover search suggestions for Apple TV"**
- tvOS 14 **increased the size of the text in the search field** "so it's easy
  to see what you've typed", and moved many keyboards to one line "to leave
  more space for the search results".
- For IR remotes the keyboard is a **grid**, so the field and the results are
  reachable with the D-pad alone.
- While typing, the results occupy part of the screen width and "slide in to
  fill the screen when focused".

**The tvOS focus engine**
- A row is calm and evenly spaced; a row that continues off-screen shows
  10–20% of the next item so it is obvious there is more.

**tvOS 26 Liquid Glass**
- Glass belongs to the field and the toolbar. Content in the scroll region
  uses ordinary content styling.

**The apple-design skill, applied**
- Springs, not tweens. Damping 1.0 (no overshoot) unless the gesture carried
  momentum. Response 0.3–0.4 s.
- Enter and exit along the same path. Materialize, do not just fade: animate
  scale and opacity together.
- Reduced motion keeps the feedback and drops the travel.
- Type is size-specific: large text is tracked tighter.

### 9.2 What Google TV does, for the parts tvOS does not cover

From the teardown (`docs/research/GOOGLE-TV-TEARDOWN.md` §9):
- The launcher **never handles the search key**. The system fires
  `ACTION_ASSIST` at the installed assistant.
- The launcher's own entry point is a **search widget in the system bar**, and
  it is **two orbs in one slot**: a microphone ("Click to speak") and a
  keyboard ("Click to type"), morphing into each other on focus.
- Both orbs fire the **same intent**: `ACTION_ASSIST`, flags
  `NEW_TASK | RESET_TASK_IF_NEEDED`, extra **`search_type`** = 1 for voice,
  0 for keyboard.
- No assistant? Google toasts "Application unavailable" and gives up. It
  never falls back to the keyboard. We do.

### 9.3 What this means for Sonora, concretely

| # | Change | Why | Size |
|---|--------|-----|------|
| 1 | A **round glass search button** in the top row, with a magnifier drawn by us | tvOS 26's top-right search button; Google's system-bar widget; the MiTV remote has no `KEYCODE_SEARCH` and its ASSIST key is swallowed, so search is unreachable today | S |
| 2 | The button opens search **with the keyboard already up** | WWDC26: the button "immediately engages search, and brings up the keyboard" | S |
| 3 | The field's text at **30 sp** (was 19 sp), the hint at caption size | WWDC20: tvOS increased the field text size so you can see what you typed | S |
| 4 | Our own **magnifier glyph** instead of `android.R.drawable.ic_menu_search` | One look across every TV; WWDC26: keep the symbol, make it ours | S |
| 5 | A **mic button** beside the field that fires `ACTION_ASSIST` with `search_type=1`, and **falls back to the keyboard** when nothing resolves | Google's orb; our fallback is the part Google got wrong | M |
| 6 | **The result cards are built once and re-bound**, not rebuilt per keystroke | Today every character typed allocates 12 × (card + icon + label). This is the one real resource cost in the search | M |
| 7 | The results are the **same 5:3 cards as the home screen** | Spatial consistency: the thing you find in search is the thing you saw at home | done |
| 8 | An **empty state** with a sentence: "No apps match …" | Google's error catalogue: never an empty box | S |
| 9 | **"This TV has no keyboard"** when no IME is enabled, and the D-pad browses the results instead | AGENTS.md: say what a device cannot do. Never a focusable field that swallows the remote | S |
| 10 | The screen **materializes**: scale and opacity spring in, and leave the same way | apple-design: materialize, don't just fade; enter and exit on the same path | S |
| 11 | The glass **catches the light on focus** (a glow inside the material, not a new shader) | Google's `ArgbEvaluator` tint; tvOS glass brightens under focus | S |
| 12 | The top-row buttons are **circles**, not pills | Google's `Outline.setOval`; tvOS 26's circular glass buttons | S |

### 9.4 Deliberately not built

| Not building | Why |
|---|---|
| Our own on-screen keyboard | An IME is a large feature. The TV has one (its settings app is the AOSP TV one); the runtime check in #9 covers the case where it does not. |
| Speech recognition | A new dependency and a network round trip. Both forbidden. Voice is a **delegation** to the TV's own assistant, exactly as Google does it. |
| Search history, suggestions, network results | Forbidden. The search is the names of the apps on this TV, and nothing else. |
| A categories tab (Apple TV's Search Tab) | There are no content categories on this TV. It would be an empty tab — a fake feature. |
| The "slide in to fill the screen" morph | It buys little on one row of cards, and it fights the fixed grid. |
| A predictive suggestion strip | It needs a corpus we do not have and may not ship. |

### 9.5 The rules this screen keeps

- **Local only.** `AppSearch` reads app names off the device. No network, no
  history, nothing sent anywhere.
- **No background work.** No thread, no timer, no service, no alarm. The
  screen is a view hierarchy that exists while the user is looking at it.
- **Few allocations.** The twelve result cards are made once. The glyphs are
  two small bitmaps. Nothing is decoded, blurred or filtered per frame.
- **Springs only.** `Motion` with damping 1.0 and response 0.3–0.4.
- **Honest about the device.** No keyboard, no assistant: both are said out
  loud, and the screen still works with the D-pad.

## 10. Session: the edge cases

Every item of the §4 checklist was walked through the code, one by one, with
CodeGraph for the map and the source for the truth. What was broken is fixed
here; what was already right was left alone.

### H1. The LAN file server could be killed from the network
- A request line of nothing but spaces splits into **no parts at all**, and
  `parts[0]` took the whole app down. Anything on the network can send one.
- A broken `%` escape made `URLDecoder` throw, and the throw was not caught.
- A request line had no length cap, and the socket timeout only bounds a read
  that *blocks*: a client that kept sending grew the buffer until the memory
  ran out.
- Every link to a folder was dead: the index linked `sub/`, and `sub/` was
  turned into `sub/index.html`, which does not exist. Now a folder with an
  index of its own is served as that page and every other folder is listed.
- The client threads were not daemons, so a client that hung on kept the
  process alive.

The request parsing is now three small pure methods, and `FileServerTest`
covers them: the path, the query, the empty line, the broken escape and the
endless line.

### H2. The screen saver could spin on a broken scene
- A scene that would not decode left the clock at zero, so **every frame**
  decoded a full-screen picture again, 30 times a second, for ever. A
  failed decode now waits for the next turn of the wheel.
- `OutOfMemoryError` was not caught on that path, so a TV with little memory
  lost the app. The wallpaper path already caught it; the saver does now.
- **"Previous" went forwards.** `previousScene()` called the same code as
  `nextScene()`; the pan went the right way but the picture went the wrong
  way. Both the home saver and the dream had it.
- The overlay named a scene that was never loaded.

### H3. A TV with no web engine took the app down
`new WebView(this)` was unguarded, and `android.webkit.WebView` is
framework code, so there is no way to ask for it in advance: the only probe
is to make one. The browser now says *"This TV has no web browser"* and
names what is and is not affected.

### H4. The app manager could crash on a package with no label
`loadLabel()` returns null for a package with no label resource, and
`applicationInfo` can be null as well. Both were dereferenced on the thread
that loads the list, where an exception kills the whole process.

### H5. One package the system would not answer for cost the user every app
`getLeanbackLaunchIntentForPackage()` and `getLaunchIntentForPackage()` were
outside every try, so one bad package emptied the whole grid. The same was
true of `getLaunchIntentForPackage()` in `setHidden()` and of
`getComponentEnabledSetting()` in the app manager.

### H6. Hiding or uninstalling an app left it on the home screen
The home grid kept its cached list and its epoch never moved, so the app was
still there until the process was restarted. The app manager now drops the
cache and moves the epoch, and the grid is rebuilt on the way back.

### H7. An uninstall was never reported
`REQUEST_DELETE_PACKAGES` was not declared, so the system refused the
request while Sonora said "Confirm to uninstall X". The permission is
declared, and the result is read back when the app comes back: the user is
told whether the app was uninstalled or not.

### H8. With no apps at all, there was no way into Settings
The empty state replaced the whole grid, including the Settings tile. The
reason is shown *and* the tile is there.

### H9. The focus was lost on the way back
Popping a screen threw the focused row away with it, so the screen
underneath came back with nothing focused: DOWN worked, UP did not.

### H10. The setup guide threw the user out of the activity
It was the only panel that replaced the whole stack, so BACK from it left
the tools activity instead of going back.

### H11. Smaller ones
- The picker opened with nothing ticked and nothing focused when the value
  was not on the list (a wallpaper that is a photo is stored as -1).
- The wallpaper picker opened on the first scene even when a photo was set,
  and OK replaced the photo with it.
- The process list was rebuilt on the screen *underneath* it when the user
  pressed BACK while it was being read.
- A file was opened as `*/*`, so the receiving app had no idea what it was.
- The app's own folder was `/data/sonora`, which the app cannot write to,
  and the file manager told the user it could.
- The long-press menu opened apps without saying so when the launch failed.
- The ad blocker cut the port before the userinfo, so `user@ads.example`
  was never blocked, and it never cut the query string.
- The address bar's keyboard had no "Go", so it did nothing.
- A page could read the TV's files on Android 6 to 9.
- A spring with a target that is not a number never rests, and would have
  kept the frame clock awake for good.
- A re-target threw away a callback that was waiting, which would have left
  an overlay on the screen for good.
- The margins were physical, so they did not mirror in a right-to-left
  language, and the chevron pointed the wrong way.
- The dream showed the place from the first frame even when the setting says
  "on input".
- The app list was read on the main thread by the favourites screen and by
  the hidden-apps picker, which is long enough to be an ANR on a slow stick.
- The artwork of every app is now dropped when the system asks for memory,
  and the old pixels are gone before the new ones are made.


## 11. Session: the 1:1 tvOS pass

Reference re-checked against Apple's tvOS 26 Home Screen press image (1960x1102)
and the HIG pages for Designing for tvOS, Layout, Focus and selection, Motion,
Materials, Typography, Color, Accessibility, Top Shelf, Remotes, Settings and
Writing. The device was reachable again at `192.0.2.108:5555`.

### I1. The dock was drawing over its own icons
`dockBar` had `elevation = 12dp`, so Android painted the glass *after* the app
cards. Every icon sat under a white sheet when the old focus light turned the
bar on. The bar now has no elevation: it is the surface the cards sit on, not a
layer above them. The white "focus" state of the whole dock was removed with
it; tvOS keeps the dock dark and lights the focused card, not the bar.

### I2. The top-right corner matches the reference at rest
tvOS 26 has one capsule there: time plus profile. Sonora had three controls
(search, quick settings, clock) visible all the time. The two extra controls
now fade in when the clock takes the focus and fade out when the grid does.
They stay one UP press away, and the screen at rest is the reference.

### I3. The default subtitle was an instruction, not content
"Hold OK for options" sat under the app name on every screen. It is gone.
Contextual hints remain for arranging, pinned apps, the Settings tile and the
empty state, and the subtitle is `GONE` when there is nothing to say.

### I4. Rows below the fold measured to zero and could not take focus
The dock strip is deliberately shorter than the list so the next row peeks
out. A `WRAP_CONTENT` grid inside that fixed-height strip was measured against
the strip, so the second row and everything below it got height 0. The D-pad
could never enter row two: DOWN did nothing. The grid now gets its full height
explicitly (`barPad + rows * rowStride`) and the strip clips it. Verified on
the TV: DOWN moves the focus into the second row.

### I5. The middle of a row was a D-pad dead end
LEFT at column 0 and RIGHT at the last column returned no target. `Grid.moveTarget`
is now pure and tested: LEFT wraps to the previous row's last tile, RIGHT wraps
to the next row's first tile. The two real ends (first tile LEFT, last tile
RIGHT) are still ends. `HomeActivity` uses the pure helper instead of its own
copy of the maths.

### I6. The focused surface is white, not a grey gradient
HIG's focused control is an opaque white surface with dark ink. The shared lit
material now resolves to near-white (0.99 -> 0.93) instead of 0.95 -> 0.66, so
settings rows, pickers and the pills read like tvOS controls.

### I7. Smaller HIG fixes
- `HomeActivity` has `stateNotNeeded="true"`, like Google's launcher.
- The clock's content description now reads the time (and date when shown)
  before "Settings", so TalkBack says something useful.
- The row focus scale, sheen, lean and dock slide remain springs, and reduced
  motion still degrades them to a static state.

### What is still deliberately unlike tvOS
- The top-left title is the focused app's name, because a launcher has no
  editorial Top Shelf content to show instead.
- The long-press menu and the settings sub-pages are Sonora's own patterns;
  tvOS does not define a launcher context menu or a pixel spec for its Settings
  app. They use the same type, glass and focus language.
- The grid keeps the measured 2.8% side margin from the tvOS 26 render rather
  than the general 80pt HIG safe area, because the measured home screen is the
  thing being replicated and 80dp would drop the six-column layout on a 960dp
  Android TV canvas.

### I8. The hint footer was noise, and it clipped the settings list
Every stack screen carried a bottom line ("OK to select · BACK to go back").
tvOS shows no such footer, and the HIG writing guidance says not to explain
standard remote behaviour. It also took the height the eight settings rows
needed: the last row sat half under it. The footer is gone and the index now
fits without clipping. Verified on the TV at 960x540dp.

### I9. Cancelling a picker lost the focus
Removing the focused picker makes Android focus-search the screen behind it.
That search found a row on the screen *under* the top one, so the code's
"something already has focus, leave it" check dropped the user on the wrong
screen with no visible focus. The activity now records the stack depth when a
picker opens: a cancel restores the row that opened it, while a pick that
pushes a screen keeps that screen's own focus. Verified on the TV: BACK from
the clock picker returns to the Clock row, picking a value returns to the
rebuilt row, and BACK from the Clock page returns to the Clock category.

## 12. Session: commit the third round, then clean the repo

The third requirements round had been sitting uncommitted since 2026-11-04,
plus a stale `files-rename-thumbs` worktree holding two fixes that were never
merged back (thumbnail centring in `ItemCell`, the rename selection fix in
`Sheets`). The worktree's three differing files were copied into the main
tree, the worktree and its branch were removed (backup tarball was kept in
/tmp at the time), and `.claude/` was added to `.gitignore`.

The work was then committed in three pieces so each builds on its own:

- `decbc87` — docs under `docs/`, `AGENTS.md`/`CLAUDE.md`, `scripts/`.
- `ff48bfc` — `files-core` + `files` modules, root plugin versions, the
  `perf` build type, storage permissions. Verified to build with the old
  launcher code in a scratch worktree.
- `4d903cf` — the whole third round: `Theme` dark/light, `DeviceTier`,
  `SearchKeys`/`SearchKeyboard`, `ControlCenter`, `GlassLens`, `BackdropView`,
  `PressRow`, `RowDrawable`, `Glyph`, `AerialsView`, `SceneChoice`, pickers
  on the Settings row language, and Files reached through `files-core`.

A cleanup pass followed on 2026-11-05:

- `SonoraProvider` deleted: nothing called `uri()` any more — sharing goes
  through `ShareActivity`/`FileServer` and `FilesProvider`. Its manifest
  provider entry and its two `EdgeCasesTest` cases went with it.
- `banner.png` and `ic_launcher.png` deleted: the manifest uses
  `sonora_banner`/`sonora_mark`; they were leftovers.
- `strings.xml` cut to the three strings anything references
  (`app_name`, `dream_name`, `about_text`); the rest were dead resources.
- Root `build/` (a stale Gradle report) removed.
- `README.md` and `GLOSSARY.md` added; `docs/plans/REQUIREMENTS-2026-11-04.md`
  gained a status table; this file remains the session log.

Unit tests and debug/release builds for all three modules pass after the
cleanup.

## 13. Session: launcher benchmark, Sonora vs stock Google TV

A controlled A/B on the owner's Mi TV Stick, recorded in
`docs/perf/2026-11-05.md`. New `performance-optimization` worktree at
`../aerial-performance`; the `app-perf` build from `2c6e17a` was installed over
the older APK for the Sonora run.

Protocol, identical for both launchers: reboot, 60 s settle, system
`/proc/meminfo` + launcher `dumpsys meminfo`, then force-stop, cold start,
`gfxinfo reset`, the same 12-key DPAD walk. Two clean Google TV runs, one clean
Sonora run (raw dumps kept under `docs/perf/2026-11-05/`).

Results: Sonora ~40 MB PSS, ~897 MiB MemAvailable, 2.7% deadline misses; the
stock launcher ~181 MB idle growing to ~275–288 MB after navigation, ~803–823
MiB available, 6–8% misses. Against the Oct 31 pre-debloat record (~688 MiB
available, ~298 MB launcher PSS, ~250 MB swap), the debloat alone is worth
~115–135 MiB and Sonora roughly doubles that headroom again.

Two things worth remembering:

- `pm disable-user com.google.android.tvlauncher` no longer survives a reboot
  once `set-home-activity` had pointed HOME at it — the package comes back
  `enabled=1` during boot and steals focus despite the HOME role and preferred
  activity both naming Sonora. Not yet isolated (suspects: `tvrecommendations`,
  `katniss`, or leftover preferred-activity state). The disable holds until the
  next reboot; the TV is left on Sonora's home screen.
- The stick's LAN IP moved to `192.0.2.104` (mDNS `_adb._tcp`); `.108` still
  pings but refuses adb. `scripts/tv.sh` honours `SONORA_TV`.

## 14. Session: focus glass and the screensaver rewrite

Continued on the `performance-optimization` worktree (`aerial-performance`).
The focus-glass work from `~/aerial` was committed there as `22776c7`
and cherry-picked here as `fc7e555`: `ui/FocusGlassView` carries the rim and
shadow as one hardware-layered slab that springs between cards, `AppIconView`
dropped its per-card shadow/lift drawing, and `HomeActivity` positions the slab
by accumulating translations up to the root.

Then the biggest remaining invalidation came out: `ScreensaverView` is now a
`FrameLayout` of two `SceneView` children plus a static `OverlayView`
(`c4bfde4`). The Ken Burns drift is `setScale`/`setTranslationX` on the scene
views — RenderNode properties, no redraw — the crossfade is view alpha, and
the scrim/captions redraw only on scene or overlay changes. Same 33/50 ms
cadence, same 1.04→1.10 zoom, same 2200 ms fade, same decode-on-background-
thread flow; the public API is unchanged. One deliberate visual fix: the old
canvas paints never set a text colour (default black on a dark scrim); the
overlay now draws white title and 72% white credit.

Verified: `:app:testDebugUnitTest`, `:files-core:testDebugUnitTest`,
`:app:assembleDebug`, `:app:assembleRelease`, `:files:assembleRelease` all
pass. Not verified: anything on the TV — focus-glass alignment, the fade and
drift on-device, and the LOW-tier frame cost are all still owed a look when TV
access is allowed again.

Still open, in order: FrameMetrics self-tuning (`DeviceTier.degrade` on a
rolling jank window), porting cleanyourtv's `bench.py`/`perf-ab.md` into
`scripts/`, then the Files/browser suite pass.

## 15. Session: post-merge benchmark on master

The `performance-optimization` worktree was merged into `master` (`2af7e57`) and the
worktree/branch removed; repo is single-branch again at `aerial`. The pending
docs-sync output (benchmark write-up, raw dumps, GLOSSARY term) was committed as
`f6242b0`.

Re-ran the 2026-11-05 protocol against the merged code (`2af7e57`, `app-perf.apk`
reinstalled, `compile -m speed`): two clean Sonora runs, recorded in
`docs/perf/2026-11-05.md` under "Post-rewrite Sonora runs". Deadline misses
2.7% → 0.9%, p99 48 → 18–28 ms, zero slow UI-thread events; MemAvailable ~944 MiB
at idle, swap ~11 MB. Idle PSS ~43.9 MB, ~2.5 MB above the pre-rewrite run —
plausibly the focus-glass layer.

Verified: `:app:testDebugUnitTest`, `:app:assemblePerf`, two on-device runs.
Not verified: the screensaver itself — the walk never shows the dream, so the
`c4bfde4` rewrite is untested on-device (needs an idle-dream measurement or a look).
TV left on Sonora's home screen.

Still open, in order: cheap wins (text layout first), a dream-time frame check for
the screensaver, `tvlauncher` re-enablement quirk, then the Files/browser pass.

## 16. Session: frame-phase breakdown and dream verification

Two measurements on `master` @ `7ce7058`-era build, same TV:

- `framestats` after the DPAD walk: CPU-side frame phases are ~0.1–3 ms; GPU
  completion trails swap ~15 ms median. Remaining cost is fill/composition, so
  the planned "cheap wins" (text layout etc.) were re-ordered — overdraw audit is
  the only lever left on the frame path.
- The TV dozed to the system dream on its own timer. Found
  `screensaver_components` still naming the removed `com.mitun.aerial` package —
  the dream had been unreachable since the rename. Set it to
  `com.mitun.sonora/.dream.SonoraDreamService`; dream ran, 902 frames/30 s,
  zero jank, p99 5 ms. `ScreensaverView` rewrite verified on-device. TV left on
  Sonora's home screen.

Still open: overdraw audit, `tvlauncher` re-enablement quirk, Files/browser pass,
FrameMetrics self-tuning, port `bench.py`/`perf-ab.md` into `scripts/`.

## 17. Session: debloat tool in settings

Added a Debloat screen under Settings → Apps: a curated list of common Android TV
bloatware packages with On/Off toggles. Turning an app off uses
`PackageActions.setPackageEnabled` (disable-user), then invalidates
`AppRepository`/`AppManager` and bumps the apps epoch so the home grid drops it.
Package state is read on a background thread and the screen fills in via
`refreshSettings`, same pattern as Favourites. Warnings are shown before the two
risky rows (Google TV Launcher, Google Play Services).

The first cut was a custom `DebloatView` pushed full-bleed; it did not compile
(`SettingRow` is a row model, not a `View`) and its `Debloat` page was never
linked into the settings index. Replaced with `DebloatPanel`, a row-provider in
the `AppPanel`/`DebugPanel` style, reached from the Apps page.

Verified: `:app:assembleDebug`, `:app:testDebugUnitTest`. Not verified on-device.
TV untouched.

## 18. Session: Google TV parity batch, part 1

Working from `docs/research/GOOGLE-TV-TEARDOWN.md` §6 (Tier 1 + Tier 2 approved).

Done and building:

- Quick settings gained Keyboard, Date & time and Language rows. The three
  `com.android.tv.settings` activities were verified present on the TV
  (`inputmethod.KeyboardActivity`, `system.DateTimeActivity`,
  `system.LanguageActivity`); each row falls back to generic Settings.
- The screen saver overlay now draws a large clock above the place name,
  respecting the 12/24-hour setting. It invalidates once a minute, only while
  the overlay is showing — the drift clock is untouched.
- A round glass search pill (`GlyphPillView`, new) sits beside the clock on the
  top shelf. This remote has no search key, so the pill is the visible way in.
  UP from the first row now lands on the pill; UP again opens Control Center;
  DOWN returns to the grid. The pill is fed by the same glass bake as the dock
  and clock (frost and bent-lens paths both updated).
- `android.intent.action.ALL_APPS` is handled: the grid is the all-apps screen,
  so the intent scrolls it to the top.

Already done before this session (verified in code): the long-press menu order
(Open · Move · Favourites · Info · Uninstall) and uninstall via
`PackageActions.requestUninstall`.

Skipped: "Previews on/off" — Sonora has no content previews to toggle; the hero
is a still and Reduce motion already covers animation. A fake toggle would
violate the no-fake-features rule.

Still open: ADD_APP_LINK approval dialog (needs the extras contract from the
launcher dex), Apps/Games order split, icon polish pass, setup-guide clarity.

Verified: `:app:assembleDebug`, `:app:testDebugUnitTest`. Not verified on-device.

## 19. Session: icon polish pass

Redrew every hand-drawn mark toward the tvOS 26 look: `ui/Glyph` (17 marks) and
`files-core/Marks` (14 marks), all still authored as `Path` geometry on a 24-unit
grid — no Apple assets, per the rules.

Notable fixes, not just nudges:

- STAR was a ten-point burst; it is now a five-point star.
- HOME was a monitor-with-windows shape; it is now a house outline with a door.
- DELETE was a skewed bin with an X; it is now a proper trash can (lid, handle,
  body, two ribs).
- WIFI arcs were elliptical and off-centre; they are now three concentric circular
  arcs sharing the dot's centre.
- SOUND waves were flat ellipses; they are now concentric `)` arcs.
- GEAR teeth were 12 sharp notches; now 8 rounded teeth from a smooth sampled
  radius profile.
- APPS/GRID squares unified (same geometry in both apps); LIST/MORE/DRIVE dots are
  now solid discs (radius 0.9 with the 1.8 stroke fills them).
- MOVIES is now a clapperboard (striped slab + body) instead of a divided frame.
- DISPLAY gained a proper stand; MIC gained its base line; HIDDEN's pupil and eye
  proportions corrected.

`FileIcon` (the file-type artwork: folder gradient, page) was left alone — it is
not an Apple-style mark.

Verified: `:app` + `:files` compile, `:app:testDebugUnitTest` +
`:files-core:testDebugUnitTest` pass, `codegraph sync` run. Geometry bounds-checked
against the 24-grid in a matplotlib harness. Not seen on the TV — icon look is
unverified on-device; check Control Center, Settings rows, Files sidebar/toolbar.

## 20. Session: stale docs cleanup

Removed the Google TV reverse-engineering trail now that its findings are in
the code: `docs/handoffs/` (both dated handoffs — the live log is `PLAN.md`),
`docs/research/GOOGLE-TV-TEARDOWN.md` and `docs/FEATURE-COMPARISON.md`.
`docs/research/` keeps the tvOS design and performance notes, which are still
referenced. `README.md`, `AGENTS.md` and the `docs-sync` skill no longer point
at handoffs; `PLAN.md`/`REQUIREMENTS` keep their historical mentions.

Verified: no live references remain outside the dated plan/requirements files.

## 21. Session: settings screens unified on the tvOS split layout

Audit of every screen against tvOS 26. The home grid, Control Center, app
switcher, search and the settings index were already measured; the stragglers
were the last old-style screens.

- SetupWizard, the App detail screen, DebugPanel (Device, Processes, Battery,
  Network, Self check) and SetupGuide now use `pushSettings`/`refreshSettings`
  — the split layout with the centred title, the list on the right and the
  mark on the left. Subtitles became NOTE rows, which the split layout draws
  under the mark.
- Dead code removed: the unreachable "tools" screen (`ToolsPanel.show` and its
  `ToolActivity` branch — Settings > Tools is the only tools page now) and the
  old-style `ScreenStack.show`/`push`/`showOrPush`/`refresh` row-list API,
  which nothing calls any more. Custom-content screens (app list, log,
  aerials, About) keep the standard column chrome.
- Edge case: `ToolActivity.onResume` now rebuilds the settings index and any
  settings page, so values that a system screen can change (Wi-Fi state,
  screen-saver selection, home-screen role, developer options) are fresh on
  the way back instead of stale. Custom screens are skipped on purpose.
- AppPanel: the filter tabs got the same RowDrawable focus treatment as
  settings rows (they only changed text colour before), and row/tab text now
  uses the `Type` scale instead of hardcoded sizes.
- AppSwitcherView: closing the focused card with a long OK moves focus to a
  neighbour first, so it is not left nowhere.
- QuickPanel: removed a duplicated javadoc block.

Verified: `:app:assembleDebug`, `:app:testDebugUnitTest`, `codegraph sync`.
Not verified on-device — the wizard, app detail, Device/Battery/Network/Self
check, Setup guide and the app-manager tabs want a look on the TV.

## 22. Session: remaining work split into tracked efforts

The open items are now three separate efforts under `.scratch/`, each with a
`spec.md` (Status: needs-triage):

- `benchmark-scripts/` — port cleanyourtv's `bench.py`/`perf-ab.md` into
  `scripts/`, kept apart from the app passes.
- `files-pass/` — tvOS-26 look, focus and edge-case pass over `files/` +
  `files-core/` (the standalone app and the bundled copy).
- `browser-pass/` — same treatment for `browser/`; stays off until enabled,
  zero-dependency and 1 GB rules apply.

Verified: docs only, no code changed.

## 23. Session: docs consolidated

Added `docs/ARCHITECTURE.md`: the module map, every launcher screen and what
it does, and the standing rules (zero dependencies, no background work, no
network, minSdk 23, pure logic tested, honest UI, no Apple assets, 1 GB
first). Linked from `README.md` and the `AGENTS.md` layout (CLAUDE.md is a
symlink, so it reads the same file).

Verified: docs only, no code changed.

## 24. Session: bench.py landed, the focus rim removed

- `scripts/bench.py` + `scripts/perf-ab.md` ported from cleanyourtv — the
  `.scratch/benchmark-scripts/` effort is delivered and its spec directory
  removed. bench.py runs the 2026-11-05 protocol unattended: system + app
  meminfo, force-stop, `am start -W` cold start, gfxinfo reset, the 12-key
  walk under the tv.sh focus guard, raw dumps to
  `docs/perf/<date>/<label>-*`.
- A port bug fixed the same day: `meminfo-app-post` fell through to
  `/proc/meminfo`, so the first two runs' post-walk "app" dumps are system
  memory. `scripts/__pycache__/` is gitignored now.
- `FocusGlassView` dropped the focus rim — tvOS lifts the focused card with
  a shadow alone, there is no outline. Pad 8→16 dp and the three shadow
  layers retuned so nothing leaks above the card. The per-card rim stays in
  `AppIconView` only for hosts without the glass (search results).
- A/B measured (`docs/perf/2026-11-05.md`, phase0 vs phase1/1b): frame
  parity — ~0.9% deadline misses and p99 ~23 ms on both sides.
- The TV dropped mid-session and came back: phase0b reran the with-rim
  build at the same measurement point and read the same ~37 MB idle as the
  no-rim runs — the +8 MB delta was app age, not the change. The rim-less
  build is deployed, the glass is verified on-device (lift + shadow, no
  outline), and the TV is left on Sonora's home screen.

Verified: `:app:testDebugUnitTest`, `:app:assemblePerf`, three bench pairs
on-device, screencap look check.

## 25. Session: exhaustive edge-case pass

Five parallel audits walked every file in `app/`, `files-core/` and `files/`
against the standing rules (1 GB target, D-pad, honest UI, no background
work, minSdk 23). ~220 findings, consolidated in `.scratch/edge-cases/plan.md`;
every P0/P1 and every cheap P2 was fixed by five parallel fix batches on
disjoint file sets. A few highlights per area:

- **Browser** (`browser/`): `shouldOverrideUrlLoading` now keeps http/https/
  about in place and toasts for schemes that need another app (a crafted
  `intent:` link could crash or hijack). Blocked main frames show an honest
  page instead of a blank. The browser can be turned *off* again from Tools.
  BACK dismisses the IME before history. `singleTask` stops WebView stacking
  on 1 GB. Cookies/storage join "Clear history". `AdBlock` is hardened
  (empty-fragment `|` no longer blocks everything, hosts-style lines parse,
  IPv6/trailing-dot match, `volatile`) and unit-tested. `http://` now only
  reaches LAN hosts — `BrowserActivity.localOrHttps` upgrades anything public
  to https — so `usesCleartextTraffic` left the manifest and cleartext lives
  only in the network-security config comment.
- **Files** (`files-core/`): paste and rename no longer race an overwrite
  (`createNewFile` O_EXCL since `Files.newOutputStream` is API 26+); FIFOs/
  sockets in a copied tree are skipped instead of hanging the job forever;
  a copy stops at the first failure instead of writing the rest onto a full
  disk; `FilesProvider` whitelists canonical paths (a symlink into another
  app's data no longer serves); rename/new-folder I/O moved off the UI
  thread; sheets restore focus on cancel; post-op focus lands on the deleted
  row's neighbour; Get Info runs on its own cancellable thread; `runJob`
  always posts completion even on Error.
- **UI toolkit** (`ui/`): the stale `onSettled`-hides-label bug fixed in both
  `AppTileView` and `ScreenStack` (the top screen could end INVISIBLE while
  still eating keys); `FocusGlassView` springs the real TRANSLATION tracks so
  scroll no longer fights an in-flight spring; `BackdropView` never decodes
  in its constructor (callers decode off-thread, `setSoftened` hands it in);
  `ScreensaverView` retries a failed first decode instead of idling black,
  preloads scenes off the main thread, clamps corrupt durations; `Motion`
  rejects NaN targets and survives settled-callbacks that start new springs;
  `ScreenStack` page-scrolls when a screen has no focusable row instead of
  eating every key; a generation counter stops stale pop callbacks finishing
  repopulated stacks.
- **Launcher core**: `Prefs` getters survive wrong stored types; the app
  switcher builds off the main thread; overlays dismiss each other before a
  new one opens (OK can no longer launch an invisible app); focus restores
  inside close callbacks; editing consumes every D-pad key; RTL D-pad
  directions invert at the call site; system apps get a real "Hide" instead
  of a fake "Uninstall"; `PhotoLoader` can't recurse through symlink loops;
  the wallpaper decode no longer spawns while pausing.
- **Tools**: `Cleanup` reads enabled state correctly (DEFAULT ≠ absent) and
  won't kill the stock launcher unless Sonora is the default home;
  `FileServer.stop()` closes tracked client sockets, joins the accept thread
  and resets the port — the server truly dies with its screen; `copyFolder`
  can't follow symlink loops; `+` in filenames no longer 404s; HEAD/405
  honest; daemon pool workers; panels guard `isDestroyed`, catch
  `RuntimeException`, and name unnamed processes honestly.
- Manifest: duplicate `READ_EXTERNAL_STORAGE` merged; `BrowserActivity`
  `singleTask`; `usesCleartextTraffic` removed (config file supersedes it on
  24+, and on 23 it was blocking the LAN-http use case outright).

Verified: `:app:testDebugUnitTest` + `:files-core:testDebugUnitTest` —
142 tests, 0 failures, incl. new `AdBlockTest` (12), FileOps/FileLogic
extensions, `SpringTest` clamps, RTL/locale/surrogate cases, FileServer
symlink + `+`-decode tests. `:app:assembleDebug` + `:files:assembleDebug`
green. `codegraph sync` clean. Not verified on the TV — every focus and
overlay fix needs a D-pad walk before this session is called done on-device.

Deliberately left: latent contract-only NPEs, per-screen RTL cosmetics, and
the "noted, not fixed" tail of `.scratch/edge-cases/plan.md` — each with a
reason recorded there. `ShareActivity.EXTRA_NAME` stays (intent contract).

## 26. Session: edge cases, third pass

Two parallel audits swept the launcher end to end again — launcher core +
manifest on one side, tools/browser/dream on the other — with `ui/` walked
by hand. Both prior plans were re-checked first: every pass-2 fix was found
in place except one unfinished `ChoiceOverlay` guard that left the tree not
compiling; the fix moved into the overlay itself, where it covers both call
sites (rows go dead the moment `dismiss()` starts).

New findings fixed this pass, worst first:

- **Unhide could never come back.** `PackageActions.setHidden(pkg, false)`
  found no launch intent while the launcher component was disabled, took
  the whole-app branch, and read back an app state that was never off —
  "Restored" was a lie and the tile stayed hidden forever. `setHidden` now
  disables *every* launcher component on hide (a dual LEANBACK+LAUNCHER
  package no longer half-hides) and re-enables every DISABLED component on
  restore, verified with a real intent read-back. Debloat's DISABLED_USER
  is left alone.
- **Two hidden stores now agree.** The tile menu wrote `prefs.hidden()`;
  the app panel switched the component, so toasts lied both ways and a
  component-hidden app could never appear in the Unhide picker. The panel
  toggle reads and writes both, and the picker lists the pref against
  installed packages — then switches the component back on too.
- **Photo source asked for nothing.** "Device photos"/"Both" set the pref
  with no storage access while the saver quietly played bundled scenes.
  Choosing them without access now says so and opens Sonora's app-info
  page instead of silently claiming photos.
- Arrange mode no longer starts during the picker's dismiss fade (the
  arrows would have moved a tile nobody could see); `dismissChoice` takes
  an after-runnable.
- Wall-clock timing went monotonic (`elapsedRealtime`) for double-HOME,
  the idle watcher and the uninstall report — a clock change can no
  longer fake a double-press or stall the saver.
- Raw thread starts guard `RuntimeException|OutOfMemoryError`: the app
  loader leaves an honest empty grid, the recents loader re-arms the
  saver instead of stranding `suppressIdle`, the wallpaper request clears
  instead of blocking every retry.
- `forceStop` answers "Not running" when nothing was there.
- `ToolActivity` and `ShareActivity` are `singleTask` with `onNewIntent`
  recreates — no more stacked settings copies.
- The Share screen's hint is a field recomputed on restart, and
  `FileServer.stop()` runs on a daemon thread instead of joining on the
  UI thread.
- `FileServer` drains request headers (an unread >8 KB of them could RST
  the answer away on `Connection: close`) and checks the *decoded* path
  for its trailing slash — `GET /dir%2F` is served, not redirected into a
  double slash. A socket test pins it.
- IPv6 scope ids (`%wlan0`) are stripped from the share URL.
- The browser matches schemes case-insensitively and denies geolocation
  and hardware-permission prompts out loud instead of leaving them
  pending forever.
- `ScreensaverView` catches the `RejectedExecutionException` between its
  shutdown check and `execute`.
- Favourites rebuilds off the main thread on toggle and on resume
  (`resumedFavourites`) — a cold package scan can no longer ANR a
  check-row tap, and stale ticks refresh after package changes.
- `PhotoLoader.photoPaths` precomputes mtimes once per file instead of
  statting twice per sort comparison; `AppManager.Item.icon` is volatile;
  the dead `Scenes.hiddenFlags(Prefs, Context)` overload is removed.

Verified: `:app:testDebugUnitTest` — 118 tests, 0 failures, incl. the new
`aFolderWithAnEncodedSlashIsServed`. `:app:assembleDebug` green,
`codegraph sync` clean. Not verified on the TV — overlay, arrange-mode
and focus fixes still need a D-pad walk on hardware.

Deliberately left: two suspected misspellings in `Cleanup.PACKAGES`
(correcting blind could disable a real package — needs a device check),
`screenRect` translation gaps and the `glassKey` identityHashCode edge —
each with a reason in `.scratch/edge-cases-3/plan.md`.

## 27. Session: edge cases, fourth pass — the file manager

Two parallel audits went at `files-core/` — one on the copy/move/delete and
name logic, one on the Activity, sheets and thumbnails — with the same code
walked by hand and the manifests checked. Pass-4 fixes that would have eaten
files or stranded keys:

- **A move could delete what it never copied.** `deleteTree` re-listed the
  source after the copy, so a file created inside it mid-move was removed
  without a destination copy. `deleteCopied` deletes only children whose
  counterparts provably landed.
- **`renameTo` could take a dead link's name.** `exists()` is false for a
  dangling link, so the fast move and `freeName` both treated the name as
  free and POSIX rename silently replaced the link. `FileLogic.isLink` now
  asks `Os.lstat` first — the canonical-path trick cannot see a dead link —
  and `taken` gates every name pick. Fail-safe: an uninspectable path is
  treated as a link, so delete/copy never walks through it.
- **A folder could copy into itself.** A bind-mount alias slipped past the
  lexical `isInside` guard; each copied child is now inode-compared to the
  destination and skipped.
- **Space checks charged every source the batch total** — two 8 GB files
  refused onto 10 GB free. Per-source `sizeOf` now.
- **A wedged job's completion stole focus from QuickLook** — the first
  fullscreen pane stayed attached, keys dead, decoder thread leaked.
  QuickLook opens on top of a closed one; job completion only refocuses
  when nothing modal is up. Second jobs are refused out loud, and the
  deferred New Folder sheet can no longer cancel a running job's progress.
- **`Sheets.input` answered a queued IME action after Cancel** — closed
  sheets no longer run their text callback.
- **`onResume` skipped the whole refresh under a sheet**, leaving stale
  sidebar/list until the next pause; refresh runs under sheets now, only
  the focus restore stays gated.
- Dead sidebar rows are gated (unmounted storage, gone favourites), a real
  drive mounted under the internal tree is no longer hidden, FAT device
  names (CON, COM1–9, LPT1–9) are refused, `FilesProvider.query` honors
  its projection, and lister/thumbnail threads are daemon so a dead mount
  cannot hold the process.

Verified: `:files-core:testDebugUnitTest` — 41 tests, 0 failures, incl.
`aMoveLeavesWhatArrivedAfterTheCopy`, `aMoveCannotTakeADanglingLinksName`
and the reserved-name/dangling-link `FileLogic` cases. `:files` and `:app`
assemble green, `codegraph sync` clean. Not verified on the TV — the
cancel-window focus races need a slow USB stick on hardware.

Full table, incl. the checked-and-not-bugs list, is in
`.scratch/edge-cases-4/plan.md`.

## 28. Session: edge cases, fifth pass — the file manager again

The same two-agent sweep ran over `files-core/` with the pass-4 fixes as the
prime suspects — fresh code is where fresh bugs live. It held up well; the
new findings are mostly at the boundaries of what pass 4 added:

- **The self-copy guard only looked one level deep.** Children were compared
  to the level's `into`, so a destination nested deeper inside the source
  through a bind-mount spelling still recursed. The copy's root is now the
  guard, at any depth; `sameInode` uses `lstat` so a link never counts as
  the file it points at — links keep their "skipped" abort answer.
- **A moved copy could delete against the wrong tree.** When the dir-name
  retry landed the copy under a different name, `deleteCopied` still got
  the stale destination — comparing source children to a foreign dir and,
  in the worst case, deleting files the copy never wrote. `copyTo` now
  returns the `File` it landed as.
- **`freeName` could spin forever** on a folder that answers "taken" to
  every name — an unstat-able drive, no cancel path. Capped at 999;
  creation sites re-verify, so a taken answer fails honestly.
- **`Files.isSymbolicLink` swallows errors as "not a link"** — the one
  answer `isLink` exists to prevent. `readAttributes(NOFOLLOW_LINKS)`
  throws on error and falls through to the fail-safe tail.
- **UI race leftovers of the same class as pass 4:** a long-press on a
  stale position crashed (`entries.get` unguarded); a refused paste forgot
  the clipboard; `complain` could stack a hidden modal over a fresh sheet;
  a Quick Look open at recreate leaked its decoder thread; a delete job's
  bar sat frozen at zero — `delete` now reports item counts.
- **Small honest-UI fixes:** `con .txt`-style stems refused as device
  names, `/Android/` cut at `lastIndexOf` for mounts literally named
  Android, read-only-mounted storage browsable again, empty sidebar
  sections stop printing bare headings, monotonic progress clock, focus
  lands on "Allow Access".

Verified: `:files-core:testDebugUnitTest` — 44 tests, 0 failures, incl.
`sameInodeKnowsAFileFromALink` and the space/dot-stem reserved names.
`:files` and `:app` assemble green, `codegraph sync` clean. Not verified
on the TV — job/cancel windows and a mount-alias self-copy need a slow
USB stick on hardware.

Full table incl. checked-and-not-bugs is in `.scratch/edge-cases-5/plan.md`.

## 29. Session: edge cases, sixth pass — the file manager once more

The same two-agent sweep, with pass 5's own code as the prime suspect.
One real data-loss path surfaced in the new retry loop; the rest are the
modal/focus edges that keep giving.

- **The dir-copy retry could merge into — then clean up — a foreign
  folder.** The loop's fifth candidate was never `mkdirs`'d, and the
  post-check `isDirectory()` passed on a dir that already belonged to
  someone: children landed in it, and an abort's `deleteTree` would have
  emptied it. Only a folder the call itself created may be filled now;
  exhausting the retries fails honestly. Pinned by
  `aCopyRefusesAFolderItDidNotCreate`.
- **Every boot and recreate listed the folder twice** — `listed` only
  existed after a show, so the first resume always queued a second
  `listFiles` behind the first. A `requested` marker set at submit now
  covers the in-flight window; failure still clears it so a transient
  failure retries on resume.
- **Files screens stacked.** `FilesActivity` and the standalone
  `MainActivity` were `standard` — each relaunch kept another 6 MB thumb
  cache and executor pair alive. Both are `singleTask`; extras are read
  lazily, so `onNewIntent` just keeps the newest intent.
- **Focus under modals, again:** the access screen's new `focusContent`
  could fire from a resume underneath a sheet (keys to a hidden window —
  gated now), and `complain` captured its refocus target before the
  cancel that killed it.
- **RTL inverted the D-pad edges** — the layout mirrors but the handlers
  moved by logical direction. Grid edges, toolbar edge, sidebar rows and
  the access button now follow `getLayoutDirection()`.
- **Smaller honest-UI fixes:** a menu "Open" on a listed-away row toasts
  instead of doing nothing; DPAD_DOWN on an incomplete last row stays
  put; a delete's in-tree progress no longer resets the bar; Sort with
  zero places can't NPE the lister; a zero-column provider query returns
  an empty cursor.

Verified: `:files-core:testDebugUnitTest` — 45 tests, 0 failures.
`:files` and `:app` assemble green, `codegraph sync` clean. Not verified
on the TV: the singleTask relaunch, RTL edges and the resume-under-sheet
gate want a real remote.

Full table incl. checked-and-not-bugs is in `.scratch/edge-cases-6/plan.md`.

## 30. Session: the browser pass — two agents over browser/

The pass `.scratch/browser-pass/spec.md` asked for, run as two agents with
disjoint files: one on `BrowserActivity` and its new test, one on
`AdBlock`, the bookmark prefs and the list parser. Most findings were
D-pad and URL-parsing edges; two were security-adjacent.

- **The WebView was a D-pad trap.** It eats every UP/DOWN it can scroll
  with, so on any page taller than the screen the Back/Forward/Menu bar
  was unreachable and the address bar needed a full scroll to the top.
  At a scroll edge the key now escapes: DOWN at the bottom lands on the
  bar, UP at the top lands on the address field.
- **BACK from the address bar could close the browser.** `go()` leaves
  the EditText focused, and the old `typing()` test (IME isActive) read
  false once the keyboard hid — one BACK pressed `finish()` under a
  focused address bar. BACK there now hides the keyboard and hands the
  page the focus; it never exits.
- **A blocked main frame cost two BACKs.** The blocked page was posted in
  as `loadDataWithBaseURL`, a second entry on top of the intercepted nav.
  It is now served as the `WebResourceResponse` for the blocked request
  itself: one history entry, one BACK, and the address bar keeps the
  real blocked URL.
- **`localOrHttps` trusted lookalikes.** An `@` in the query could fake
  userinfo (`http://evil.com?@127.0.0.1`), `localhost.` was upgraded to
  https, and a bare integer IP literal passed as a "LAN name". The
  authority is now cut at `?`/`#` before `@`, one trailing dot is
  stripped, and a bare all-digit host is not trusted. `normalise` also
  canonicalises `HTTP://` casing and the `localhost.`/`localhost/` forms.
- **`AdBlock` silently corrupt-parsed.** A hosts line ending in a
  comment registered the comment word as a host; `||` rules became the
  never-matching fragment `"|domain"`; `!` comment lines became hosts.
  `;`/`#` inline comments are stripped, `!` lines skipped, `||x` now
  anchors on host `x` the way a hosts entry does.
- **`isBlocked` ran on non-web URLs** — fragment rules could match inside
  `data:`/`file:`/`about:` URLs, including the blocker's own blocked
  page. Only `http://`/`https://` is checked now, and `hostOf` picks the
  earliest `?`/`#` and the last `@` (a query `@` no longer leaks in).
- **Honest-UI fixes:** "Clear history" wiped cookies and DOM storage too,
  so it now reads "Clear history and site data"; bookmarks could never
  be removed — choosing one offers Open/Delete; `setAllowContentAccess`
  is off (matching the file-access rule above it); a `restoreState`
  throw no longer claims the TV has no web engine, and the address bar
  is synced after a restore that fires no `onPageFinished`; `onNewIntent`
  no longer focuses a detached address view in the no-WebView state.
- **Turning the browser off left it running.** The flag was only read at
  launch, so a switched-off browser stayed alive behind the panels.
  "Turn off" now starts it once — its `onNewIntent` reads the off pref
  and finishes.

Verified: `:app:testDebugUnitTest` — all green, incl. 25 `AdBlockTest`
and 11 new `BrowserActivityTest` cases. `codegraph sync` clean. Not
verified on the TV: `canScrollVertically` semantics vary across WebView
builds, so the D-pad escape and the singleTask relaunch want a real
remote.

## 31. Session: browser pass, second sweep — the new code as suspect

Same two-agent split over `browser/`, this time auditing pass 1's own
diff first. Pass 1's hardening had real holes; so did the platform's
assumptions around it.

- **`localOrHttps` still trusted lookalike literals.** `0x8080808`
  (hex for 8.8.8.8) slipped through the all-digits check, `192.168.1.256`
  matched the dotted-quad regex before its octets were read, and
  `http://user@` left an empty "host" that counted as a LAN name. All
  three now fail to remote — octets are parsed, `0x` and the empty host
  are rejected.
- **A killed renderer killed the app.** `onRenderProcessGone` defaulting
  to false means the whole process dies with the web engine — a likely
  event on the 1 GB target. The browser now releases the WebView, says
  so, and closes instead of crashing.
- **The on-screen keyboard opened at launch** — the first-focusable
  EditText grabbed the initial focus and Gboard covered the page. The
  WebView now holds the focus until the user moves to the bar.
- **System bars stayed visible after a dialog or the keyboard** — the
  home screen's `onWindowFocusChanged`/`onResume` immersive re-apply was
  missing here. Added, matching HomeActivity.
- **Dead buttons lied.** Back and Forward silently did nothing at the
  ends of history; they now say "Nothing to go back/forward to". "Clear
  history and site data" now also clears the HTTP disk cache, which the
  renamed label had promised.
- **A restored start page wrote `about:blank` into the address bar** —
  pass 1's manual sync missed the `about:`/`data:` guard `onPageFinished`
  has.
- **`AdBlock` dropped and dead entries.** `||ads.com:8080` stored the
  port in the name and could never match; `||` rules now drop ports,
  brackets, queries and trailing dots the way `hostOf` reads a request.
  A hosts line naming several hosts (`0.0.0.0 a.com b.com`) kept only the
  last; every name after the address is added now. A `|` fragment ending
  in whitespace stored a dead fragment.
- **`onNewIntent`'s data branch was dead code** — the activity is not
  exported and `start()` never attaches a Uri. Removed.

Checked and refuted: the bookmarks list is not stale after a delete
(non-choice dialogs dismiss on click); the inline `WebResourceResponse`
blocked page fires a normal finished load with the real URL and no error
race; no path leaves a switched-off browser alive.

Verified: `:app:testDebugUnitTest` — all green (33 `AdBlockTest`,
13 `BrowserActivityTest`, 10 `EdgeCasesTest`). `codegraph sync` clean.
Still TV-only: the UP/DOWN escape inside page text fields, the blocked
page on the real WebView build, the renderer-kill toast, and BACK counts.

## 32. Session: edge cases, seventh pass — two agents over the launcher itself

Two parallel audits walked `HomeActivity`, the `ui/` toolkit and `tools/`
against the standing rules, with the dream service and the manifest in
scope. ~18 findings, consolidated; every reachable one was fixed, each a
few lines:

- **"On tap" screensaver clock was dead in-app.** `showInfoOverlay()` was
  wired in the dream service but the launcher's own saver mapped OK to
  "hide", so the mode could never show its clock there. OK now shows the
  overlay in "On tap" mode and wakes on the second press; "Always"/"Never"
  are untouched.
- **A ghost tile after a system-side uninstall.** The "App info" handoff
  (tile menu and the app manager's detail page) is the one package event
  the app starts itself; it now bumps the apps epoch, so the grid rebuilds
  on the way back instead of toasting "Could not open" on a dead tile.
- **Unhide no longer re-enables what an app ships off.** `setHidden`
  restore re-enabled every DISABLED activity in the package, including
  entry points the app declares `android:enabled="false"` — an extra icon
  in every launcher. It restores only launcher components now, and
  DEFAULT over a manifest-disabled component changes nothing.
- **HOME did not count as interaction.** `onHomeSignal` never touched
  `lastInteraction`, so the saver could fire a second after a HOME press
  on an idle screen. It defers like any other key.
- **A BACK could not cancel a pending app switcher.** `switcherGeneration`
  was only bumped on open; a double-HOME that was still loading its
  recents now gets dropped when BACK lands first.
- **`suppressIdle` ordering.** `showAppMenu` armed it before
  `showOverlay`'s own dismisses recomputed the flag — the only opener in
  that order — and every opener set it before the overlay constructor
  could throw. It is set after the overlay exists in all four.
- **The app manager's "Hide" toggle was dead on retail.** It needed a
  privileged permission the tile menu does not; a refused hide now falls
  back to Sonora's own hidden list with an honest toast, so the row keeps
  meaning what it says.
- **A pin could OOM the launcher.** `applyOrder()` ran `AppOrdering` and
  `buildGrid` on the UI thread unguarded while `loadApps` wraps the same
  work; same catch now, and a failed pin leaves the grid it had.
- **Monotonic clocks where the work was already converted.** The saver's
  scene/fade/retry timing moved to `elapsedRealtime` (an NTP sync while
  the dream runs fast-forwarded through scenes), the app manager's 30 s
  cache TTL with it; the minute the overlay clock displays still comes
  from the wall clock it shows.
- **Smaller fixes.** `layoutRows` reads the focused row before reparenting
  clears it (a one-frame close→open on every rebuild is gone); `moveFocus`
  ignores D-pad while an overlay or the saver covers the grid; deferred
  "Move" no longer arms arrange mode under an overlay that opened during
  the picker fade; `SceneChoice.next` tolerates a null/out-of-range index;
  `SearchKeys.move` answers -1 for an empty keyboard; `Ui.decodeScene`
  gained the bounds guard both `decodeUri` branches carry; HEIC photos are
  skipped below API 28 where `BitmapFactory` cannot read them; `ToolActivity`
  and `ShareActivity` got the `onConfigurationChanged` → `recreate()` their
  manifest entries always promised.

Checked and left, with reasons: no `PACKAGE_*` receiver (the "no receivers"
rule stands; external staleness stays a "Reload apps" away); a stored
column count below the readability floor stays honored (the user picked
it); `SearchOverlay.onClosed` and `AppManager.get()` are dead code that
predates this pass, left alone per the same rule.

Verified: `:app:testDebugUnitTest` — 13 classes, all green, incl. new
`SceneChoice`/`SearchKeys` bounds cases. `:app:assembleDebug` green.
`codegraph sync` clean. Not verified on the TV: the OK-shows-overlay
saver path, the ghost-tile rebuild and the fade-window guards want a real
remote and a D-pad.
## 33. Session: browser UI pass — the optional browser joins the house look

`browser/BrowserActivity` had its own colours, its own buttons and platform
AlertDialogs; it now draws the same way as every other screen.

- `Theme.load(this)` runs in `onCreate`, and every hardcoded colour is a
  `Theme` value: `Theme.panel()[1]` behind everything (root, WebView,
  no-engine screen), `ink()`/`inkSoft()`/`inkTertiary()` for text. The
  light appearance works.
- The bar buttons are the house pattern from `ChoiceOverlay.addOption`: a
  `PressRow` (1.05 focus scale) with a `RowDrawable`, a HEADING label whose
  ink springs `inkSoft()` → `INK_ON_FOCUS`, 8dp elevation on focus only.
  Buttons sit 12dp apart; Go gets a 12dp start margin.
- The address bar is a `RowDrawable` too: focused it lights instantly (no
  spring) and swaps ink and hint colours for the on-focus pair. BODY text,
  CAPTION status line in `inkTertiary()`.
- Every AlertDialog is a `ChoiceOverlay` now (menu, bookmarks, the
  open/delete follow-up). `choose`/`dismissChoice` host it over the root;
  picking runs the action after the dismiss slide, BACK cancels to the
  Menu button. An empty bookmark list is a toast, not a dialog; "About"
  is a long toast.
- Bars pad 48dp in and 27dp at the screen edges so controls clear the
  overscan-safe area; the WebView stays edge-to-edge.
- `START_PAGE`/`BLOCKED_PAGE` became `page(title, bodyHtml, light)`: themed
  start/blocked HTML with pill links that turn white on `:focus` for the
  D-pad, 8vh 48px padding, 38px/500 titles. Titles are HTML-escaped.

Verified: `BrowserActivityTest` — 15 tests, all green, incl. two new
`page()` cases (dark vs light background, title escaping, `a:focus`).
`:app:assembleDebug` green. `codegraph sync` clean.
Not verified on screen: no usable emulator — TCG boots of both the API-36
and API-33 TV images stall in early framework init (no KVM on this box),
so the layout, focus visuals and overlay behaviour want eyes on a real
TV.
## 34. Session: the browser is cut — the product is the launcher and the file manager

The owner decided the optional browser does not ship. `browser/` is gone
from `app/` entirely; what remains is the launcher plus the bundled Files
app.

- Deleted: `app/.../browser/` (`BrowserActivity`, `AdBlock`), its test
  package (`BrowserActivityTest`, `AdBlockTest`, `adlist.txt`),
  `res/raw/adlist.txt`, `res/xml/network_security_config.xml` (cleartext
  existed for typed http:// LAN pages in the browser; nothing else needs
  it), and the stale `browser/` + `browser-core/` build dirs at the root
  left over from an old module layout.
- Manifest: the `BrowserActivity` entry and the `networkSecurityConfig`
  attribute removed. INTERNET stays — the LAN share cannot open a socket
  without it — and the comment now says that.
- `Prefs` lost `browserEnabled`, `browserAdBlock` and the bookmark
  accessors. Stored `browser*` values on existing installs are ignored,
  not migrated.
- Tools: the Browser row and its Settings-index detail are gone; the
  category reads "Files and info about this TV."
- `about_text`, `proguard-rules.pro`, README, AGENTS, ARCHITECTURE and
  SETUP-GUIDE updated to match. `.scratch/browser-pass/spec.md` marked
  `wontfix`, kept as the record of the passes done. `scripts/tv.sh`'s
  SONORA_TV default moved to 192.0.2.107 — .104 stopped answering.
- Dead code removed by this change: `EdgeCasesTest`'s five browser cases.

Verified: `:app:testDebugUnitTest` and `:app:assemblePerf` green;
`codegraph sync` clean; `scripts/deploy.sh all` installed launcher and
Files on the MiTV (192.0.2.107) and left it on the home screen.
Not verified on the TV: the Tools screen and the Settings index want
eyes — the Browser row should simply be absent.
## 35. Session: the repo goes public — README, license, site, GitHub

The project is published at `github.com/mitunmanav/sonora` (public, GPL-3.0)
with a GitHub Pages site at `mitunmanav.github.io/sonora` (`site/`).

- History rewritten before the first push: all 61 old commits re-authored
  to mitunmanav and every `Co-Authored-By` / "Generated with" trailer
  stripped, so no agent appears as a contributor. The old history is kept
  locally on `backup/pre-publish`; it is not pushed.
- WIP committed first: the browser removal plus edge-case passes 4–6,
  which had been sitting uncommitted since the last session.
- New repo files: `LICENSE` (GPL-3.0), `SECURITY.md`, `CONTRIBUTING.md`
  (issues welcome, PRs not merged — a change arrives as the maintainer's
  own commit), issue templates, `.github/dependabot.yml`, and CI with two
  jobs. `Sole author` fails any commit on master not authored by the
  owner or carrying a co-author trailer; Dependabot PRs therefore can
  never be merged — copy the bump into your own commit. Dependabot
  alerts + automated security fixes + version updates are all on; its PRs
  stay open, unmerged.
- Repo settings: squash-only merges, delete-branch-on-merge, no wiki /
  projects / discussions, topics set, branch protection on `master`
  requires both CI checks (admin exempt). Pages deploys `site/` from
  `master` via Actions.
- `site/`: hand-built single page — Schibsted Grotesk self-hosted, real
  TV screenshots captured over adb (home, grid, Control Center, settings,
  files, screensaver), the same-stick benchmark table, a launcher
  comparison, honest limits and adb install steps. Zero third-party
  requests; the picker reproduces the TV's focus behaviour.
- `README.md` rewritten as the repo front door with the measured numbers.

Verified: `:app:testDebugUnitTest` + `:files-core:testDebugUnitTest`
(149 tests) and both release builds green locally; CI green on the push;
Pages deployed. Contributors API lists only `mitunmanav`. Not verified:
the site on a real TV browser, and Dependabot's weekly cadence.

## 36. Session: whole-repo audit — spec, tickets, fixes, one branch

An audit of `master` (`7bdbbbf`), its 11 remote branches and 9 pull
requests, and a web survey of the launchers people use:
`.scratch/audit-2026-11-27/spec.md`, then one ticket per item in
`issues/`, then the fixes. The owner asked for no AI co-authors and a
history of 30 commits, so the publication record was folded into the
README/CI commit and this session is commit 30.

- Repo: PRs #6, #8 and #9 closed. The three fixes in #9 and the Files fix
  in #7 are redone here. Deleting the other branches and moving this
  history onto `master` (a force push) were refused to this session; the
  owner does both (tickets 01, 02).
- Apps installed, removed or updated outside Sonora now reach the grid:
  `AppChanges` asks `getChangedPackages` on resume (API 26+) or holds a
  `LauncherApps.Callback` (23–25). No receiver.
- Two fake features made honest: Force stop no longer reads a process list
  that only ever showed Sonora, and long OK in the switcher takes the card
  off the list instead of claiming to close the app.
- Arranging respects the pinned block; a new pin goes last; DOWN onto a
  shorter row lands on its last tile; any key but the arrows, OK and volume
  wakes both savers (`SaverKeys`); BACK only acts on a press the window saw
  start (`BackPress`); search folds accents.
- Share: ports 8080–8089 first, byte ranges for phone video players, a cap
  on header lines. Clock formatters are built once (`ui/ClockText`; the
  saver used to build one per frame). A pin reorders tiles instead of
  rebuilding them; the cold app load drops two package calls per app;
  recents icons are halved on LOW.
- Docs: `docs-sync` moved to `.agents/skills/`; the codegraph and
  `.scratch/` paths in the docs exist; `docs/research/COMPETITORS-2026-11-27.md`.

Verified: `:app:testDebugUnitTest` + `:files-core:testDebugUnitTest`
(170 tests, was 149) and `:app:assembleRelease`, `:files:assembleRelease`,
`:app:assemblePerf` green in this container. Not verified: nothing ran on
the TV. Ticket 08 (an adb install while another app is open), the saver
keys, arranging among pins and Share with a phone video player need a TV
walk. Ticket 15 is won't-fix: a disable may not move the change count.

## 37. Session: agent rules load on Windows

- `CLAUDE.md` was a symlink to `AGENTS.md`. Windows checks symlinks out as
  plain text here (`core.symlinks` is off), so Claude Code on Windows read
  only the word `AGENTS.md` and none of the rules. It is now a regular file
  holding `@AGENTS.md`, which Claude Code imports on every system.
- `AGENTS.md`: the CodeGraph section named a dead path and told WSL agents
  to run a tool they do not have; it is now a short "check every caller of
  a shared symbol" rule. Added where build and test run (WSL only, commands
  in `ci.yml`). Removed the "Behavioural guidelines" block: Claude gets it
  from the owner's global rules and the WSL builders from their own
  `AGENTS.md`, so both read it twice.
- Verified: a WSL debug build and the unit tests passed from a clean clone
  the same day (Android SDK now installed in WSL). Not verified: that a
  fresh Windows chat loads the rules (next chat in this folder shows it).

## 38. Session: launcher benchmark on the Mi TV

Recorded the benchmark protocol, runners, raw evidence and results in
[`docs/perf/2026-11-28.md`](../perf/2026-11-28.md). Compared the installed
Sonora perf build at `debaa31` with Clean Your TV 3.6 at `be60870`. On the
mixed D-pad walk, median launcher PSS afterward was 39.4 MiB vs 53.5 MiB.
Sonora missed 17 of 1,076 deadlines vs 0 of 1,040 and both launchers cleared
every deadline on the horizontal walk. The report also covers verified
cold launches, steady idle and real app returns.

Rebuilt Clean Your TV in WSL and ran its release unit tests (328 passed).
The rebuilt APK had the same 69 ZIP entries as the installed APK. Rechecked
all five Sonora transition prototypes against the saved Nov 27 captures.
The multi-device release benchmark, loaded playback and long-run soak, and
the transition prototype’s visual A/B are still open.

## 39. Session: benchmark handoff

Recorded benchmark results and reproduction commands in [the Mi TV report](../perf/2026-11-28.md).

## 40. Session: benchmark runner and blur optimization

Specified each change before implementation. The
[benchmark tickets](../../.scratch/release-benchmark/spec.md) cover guarded
captures, paired comparisons and loaded journeys. The runner saves APK
identity, device state and per-trial evidence, including aborted runs.
Checks against the Mi TV exercised exact focus, verified cold starts,
navigation, hot app entry, HOME returns and the idle sample. Added seven
Python regression tests and reviewed the pinned Clean Your TV source.
The playback smoke run confirmed real VLC frames from the Mi TV's hardware
video surface. Files fixture browsing needs a test device with storage
access already granted.

Built and tested the [grid backdrop candidate](../../.scratch/grid-backdrop/spec.md)
on the Mi TV. Four trials per side in ABBA order showed no improvement.
The candidate lives in a standalone patch and the original Home APK was
restored and checked against its checksum.

The [thumbnail blur change](../../.scratch/wallpaper-blur/spec.md) keeps the
same pixels and reduces the median kernel time from 7.87 ms to 1.46 ms on the
Mi TV. WSL ran 150 Android unit tests and built the release APKs and Sonora
perf APK. The [performance report](../perf/2026-11-28.md#follow-up-on-the-mi-tv)
records both experiments and their scope. Physical 1 GB and newer Android
TV coverage, the full loaded profile and optical latency remain open.

## 41. Session: publication and benchmark comparison

Combined the audit and local benchmark work on the 30-commit publication
branch. The README and website show both the memory and first-frame wins
for Sonora and the navigation win for Clean Your TV. The publication uses
the GitHub no-reply identity. Local handoffs, device addresses and
inventories stay in the backup. The public evidence keeps the measurements
needed to reproduce the comparison.

## 42. Session: response style and Ponytail

Added the owner's response-style rule to `AGENTS.md` and configured the
Ponytail plugin globally for OpenCode. No app code changed; no build or TV
test was needed.

## 43. Session: TV issue handoff

Recorded the owner's navigation, search, assistant and TV cleanup concerns
in `.scratch/tv-issues-2026-11-28/handoff.md`. Inspected a low-frame-rate TV
recording and identified the wallpaper-to-grid transition as the area to
investigate; the cause and GPU impact remain unproven. No app code or TV
packages changed. No build or app tests ran.

## 44. Session: grid transition investigation

Traced vertical navigation and compared the wallpaper layers. The sharp
wallpaper uses 1.015 zoom while the blurred grid backdrop uses 1.0; this
may cause a visible shift but does not prove the reported glitch. A trial
that scaled the grid backdrop built and passed app unit tests. TV screenshots
were taken at different focus positions and did not capture the transition,
so they cannot validate the change. Removed the trial from the source and
restored the original installed APK, verifying its SHA-256. The owner has
not assessed the trial. A controlled visual comparison and paired performance
test remain open. The [performance report](../perf/2026-11-28.md#grid-transition-traces)
records the trace limitations.

## 45. Session: launcher media volume (2026-11-30)

The MiTV-AYFR0 had HDMI media volume at 1/15, with -53 dB stream gain.
An ADB adjustment to 4/15 produced -37 dB. The reason for the low setting
and the owner's listening result are unknown.

Added `SoundPanel`: actual media level, Left/Right adjustment, mute state,
fixed/unavailable feedback and a separate TV sound-settings button. Both
existing Sound entry points route here. The screen refreshes on resume
and after local volume keys. No automatic increases, background work or
dependencies. Added the normal audio-settings permission.

The first device test sent keys directly to a row and missed ScreenStack's
horizontal-key guard. The actual remote trial caught this. Changed the
regression to dispatch through ToolActivity; it failed before the guard fix
and passed afterward. ScreenStack now forwards horizontal input to the
focused row while keeping the key inside the top panel. Other rows retain
their focus boundary. Accessibility adjustment and canceled/released keys
are also checked. Tests restore the starting volume.

WSL passed 130 app and 45 files-core unit tests and both release builds,
and built debug, instrumentation and perf APKs. Native Sound checks passed
on the Mi TV. Installed and compiled the perf build; actual remote input
changed 4/15 to 3/15 and back, and returning from system sound settings
refreshed a changed value while retaining the settings-button focus.
Code reviewed in the current agent; required subagent models unavailable.
No benchmark, physical 1 GB test or other-device volume-policy test ran.
The trial includes the checkout's pre-existing changes. No commit made.

The Quick settings route is wired and reviewed; its full remote walkthrough
was interrupted by TV-remote CEC input and later owner playback. It remains
unverified end to end. The last queried HDMI media volume was 4/15. Do not
interrupt owner playback merely to finish a navigation check.

The owner also requested HDMI-port switching. Read-only inspection identifies
this Android device as a Mi TV Stick (`soul`, playback device type 4). It has
one HDMI_OUT and no hardware entries in TvInputManager. No TV_INPUT activity
resolves. Android's HDMI-CEC service requires system privileges; the normal
launcher cannot directly control another port through it. Asked for the
physical TV brand/model to investigate a supported alternative. No HDMI
feature implemented and no TV input changed.

## 46. Session: direct Sony TV discovery (2026-11-30)

After the owner identified the display as a Sony KDL BRAVIA, SSDP discovery
found a Sony BRAVIA KDL-42W670A on the LAN. Its device description advertises
Sony's ScalarWebAPI, including audio, avContent and accessControl services.
Read-only calls to getVolumeInformation and getCurrentExternalInputsStatus
returned HTTP 200 without pairing. Speaker volume was 30/100, unmuted;
both HDMI 1 and HDMI 2/MHL reported connected, with the Mi TV Stick on port 1.
getSystemInformation returned HTTP 403 with a Sony authentication URL.
No authentication bypass attempted, no volume changed and no input switched.
This establishes a possible on-demand network route for launcher input
control, pending a design and control-method verification. No app code
changed, so no build or tests repeated.

## 47. Session: paired Sony HDMI control (2026-11-30)

The owner approved on-demand Sony LAN control and reversible HDMI trials.
The computer pairing from the previous chat worked; its encrypted credential
stayed outside the repository and was not imported into Android. A bounded
trial switched the KDL-42W670A to HDMI2, checked getPlayingContentInfo, tried
Android Home, and restored HDMI1 in finally. Android Home reclaimed HDMI1.

Added Inputs to Control Center and Quick settings. SonyTv does bounded SSDP,
JSON RPC, PIN registration without the optional WOL capability, HDMI-only
filtering/deduplication, connection status, setPlayContent and finite read-back.
SonyInputs validates numeric RFC1918 addresses and actual HDMI port URIs.
No DNS hosts, redirects, proxies, cloud control or unsolicited polling.
The older TV uses HTTP; enabled cleartext and documented the narrow LAN exception
to the network rule. Threads/sockets are cancelled on screen leave/activity stop.
No new dependencies, services, receivers, alarms or device-tier effects.

SonyPairing stores the installation's own cookie with Android Keystore AES-GCM
in no-backup storage. Sonora discovered the TV, requested a new on-screen PIN
and paired successfully with an empty optional capability list. No PIN or
credential is in source/docs. Pairing survives process restart. Forget removes
the local credential and explains TV-side revocation.

The actual UI trial caught clipped help text and a posted screen-focus request
stealing focus from the discovery picker. Shortened the help; one found TV
connects directly, and multiple-TV picking waits until posted focus settles.
Dialogs use Theme colours and white focused buttons in both appearances.
Selecting an input always sends/checks the command: an external TV-remote
return does not notify the stick, so a cached current-input value must not
short-circuit a later selection. Refresh is explicit; there is no input monitor.

Sonora switched HDMI2 and showed the TV's confirmation; the independent
computer API also reported HDMI2. Restored HDMI1. A separate physical stick
Home trial returned to HDMI1 while the computer observed it, and the owner
confirmed Sonora returned. The screen names HDMI1 in its return guidance and
keeps TV remote Input as the fallback. Sonora does not remain visible on HDMI2.

WSL passed 132 app + 45 files-core unit tests and both release builds; debug,
instrumentation and perf APKs built. Native Inputs checks passed HDMI filtering,
labels/connection state, Keystore round-trip, ciphertext/tamper rejection,
forget and cancelled requests; live SSDP/public input calls and saved-pairing
UI checks also passed. The UI checks dispatch through ToolActivity, check row
focus/navigation and the return note's visible bounds, then cancel the switch
confirmation without changing TV inputs. Earlier missing-symbol checks failed
before the validation/parser implementations existed. No new perf numbers.

Reviewed in the current agent; the requested subagent model combinations are
unavailable and the owner requested no other models. Other TV models, multi-TV
picking, full light-appearance visual coverage and actual 1 GB performance
remain unverified. Existing audio/screensaver/file-share changes retained.
No commit or push requested or made.

Installed and speed-compiled the final perf APK. Its Control Center Inputs
route reopened with saved pairing, refreshed real inputs and focused HDMI1
as current. The installed package has no DEBUGGABLE flag. Left the TV on
Sonora home after the final check.

## 48. Session: app and test audit, handed forward (2026-11-30)

Owner requested a whole-app/test audit and optimization with simpler feature
structure. Work and evidence are in `.scratch/app-audit-2026-11-30/`. Added three
native regressions and observed failures for main-thread cache invalidation
waiting on loading, disabled launcher entries disappearing, and white focus
ink in app filters. Fixed each; all pass. AppRepository publishes one cache
snapshot with a short invalidation/generation lock, separate from worker loading.
AppManager batches launcher discovery and includes disabled entries.

DeviceChecks now dispatches explicit feature suites and rejects unknown names;
the old runner silently ran screensaver tests for `check=typo`. Shared onMain
captures UI assertions for readable failure reports. Removed silent Android JVM
stub defaults. Removed unused server copy helpers, screensaver wrap helper,
AppManager TTL getter and five obsolete tests; retained file-operation safety
tests and moved the remaining AppEntry test into its named suite. FileServer
fixtures now use TemporaryFolder. No broad Activity rewrite or new dependency.

Removed redundant blanket R8 keep rules after checking generated manifest roots.
Both release/perf builds pass. WSL: 127 app +45 files-core unit tests and 9 script
tests pass. Four native suites pass; typo suite fails as intended. Launcher DEX
fell 18.15%; Files DEX 12.58%. Exact APK/DEX values and limits are in
`docs/perf/2026-11-30.md`; no runtime-speed claim or 1 GB measurement. Device
MemTotal is 2,038,028 kB (2 GB).

Optimized launcher installed/speed-compiled; home and screensaver render checked.
Standalone Files update refused because the installed certificate differs.
Backed up its APK, preserved installed app/data, and did not uninstall it.
Optimized bundled Files/Inputs routes and complete visual audit remain open.
Left Sonora home when the owner requested a fresh chat. No commit or push.
Existing audio/HDMI/screensaver/share work retained. Current-agent review only;
owner requested GPT 6.1 Sol Medium and no other models.

Next chat: take screenshots of every screen, polish the screens, organize with
measured mathematical layout/complexity rules, improve feature/test seams using
codebase-design, and apply Ponytail throughout. Continue without a fork, using
the same dirty local checkout and a clear handoff. Documentation upkeep continues
as that work lands; do not mark the whole audit/polish effort complete yet.

## 49. Session: screen inventory and shared polish (2026-11-30)

Continued in the existing dirty checkout, without a fork, worktree, commit or
push. Used Ponytail and codebase-design in the current agent; no delegation.
The screen effort, inventory and local gallery live in
`.scratch/screen-polish-2026-11-30/`. Preserved all earlier audit/audio/HDMI,
screensaver, share and deployment work.

Added the opt-in `DeviceChecks` screens group. It uses Android intents/views
and UiAutomation rather than internal production methods, so it ran against
the existing shrunken perf APK. Tools/setup captured 88 states in both
appearances. Four real clipped-help failures reproduced: Quick settings and
setup welcome in each appearance. Bundled Files/Share captured 22 states,
including menus, cancelled rename/new-folder/delete, info, empty folder and
text preview. Only cache fixtures were used; preferences were restored and
no installed package or HDMI input was changed. 108 distinct PNGs were pulled;
the last light Files empty/Share images remain on-device. Duplicate capture
attempts are excluded from the gallery. Baseline Inputs and bundled Files
routes therefore reopened after the previous R8 cleanup.

ScreenStack now leaves explanatory notes beside their related controls in
the same scrollable list, instead of concatenating them at 76% of screen
height. It owns list proportions/gap/bottom inset, reused by SettingsHomeView.
The existing D-pad scrolling handles long help. Values keep a bounded width;
read-only values can wrap to two lines. Notes use secondary ink. Page glyphs
match Sound/Inputs/Device/Debloat/setup and are smaller. Share uses Theme in
both appearances. Baseline screenshots exposed Files' blue focus; its shared
palette now supplies white focus/dark ink to sidebar, toolbar, item rows,
menus and dialog buttons, with dark red danger ink. Inputs switch confirmation
starts on Cancel after visual review found Switch focused by default.

No new feature framework, dependency or rendering effect. Shared layout and
palette owners concentrate these changes; no blanket Activity rewrite. WSL
unit checks passed 127 app +45 files-core tests and both release/perf builds
passed before the final small polish edits; final verification is recorded
below once complete. Native capture/focus assertions for the new build are
not yet verified. The TV lost its network route before final installation;
ADB repeatedly reports `No route to host`. Asked whether the TV remains free.
No force uninstall was used for the differently signed standalone Files app.

Open: restore TV connection, pull the last two baseline images, install final
perf, recapture/review all named states, exercise Home overlays and remaining
Files/Inputs states, and remove only generated Pictures/SonoraScreens exports
after pulling them so they do not become device-photo screensaver content.
Last screenshot suite finished its activity/server and restored preferences;
Home could not be re-confirmed after the network loss. No runtime A/B, frame,
CPU, memory or actual 1 GB measurement was made. Whole-screen polish remains
in progress; builds alone do not establish the final visual result.

The TV reconnected and the owner confirmed it was free. The native focus
regression caught all four sampled old blue surfaces; that run was interrupted
by the system Restart menu. The owner then said to continue. Installed and
speed-compiled final perf. Final WSL verification passes 127 +45 unit tests,
both release builds, app perf and instrumentation builds; diff whitespace is
clean. Final artifact sizes are appended to docs/perf/2026-11-30.md.

The expanded final capture pass saved 60 dark-appearance tool/setup/Files
states, with no reported clipped-help or focus-colour failure up to that
point. It stopped with `Missing Rename` in the capture helper after Files
Get Info. Do not call the whole capture suite passed. Pulled these 60 images
to `after/SonoraScreens/`. Home and final light appearance remain open.
ADB then became unstable/offline again; the final generated-export cleanup
and Home-return commands were attempted but cannot be confirmed. Recheck
both in the next chat. Initial 125 baseline exports were successfully removed
before final capture; the 60 final exports may remain on the device.

Owner requested a fresh chat, not a fork, using GPT 6.1 Sol Medium only.
Added requirements for independent boot/startup recording, real startup
optimization on slow storage, device-aware asset loading and a tasteful
short transition only where necessary. Also requested wallpaper previews,
more wallpaper choices without sacrificing quality/privacy/size, and keeping
the location scenes plus app-colour atmosphere. These are not implemented.
The fresh chat receives `.scratch/screen-polish-2026-11-30/handoff.md` and
continues the same checkout. No new network/background exception was added.

## 50. Session: normal release, wallpaper previews and startup evidence (2026-11-30)

Continued in the same dirty checkout without a worktree, delegation, commit,
stage or push. Preserved previous audit, audio, Sony Inputs and screen polish.
Used Ponytail, codebase-design, Android profiling/debugging and docs-sync.

Owner asked for a fresh normal Sonora installation after test builds. Installed
the optimized normal release with the existing compatible certificate, keeping
settings/files. Push-install succeeded after streamed installs repeatedly
failed. Package flags confirm no DEBUGGABLE/PROFILEABLE flag. Perf alone gets
a shell-profileable manifest. Removed the separate test helper after checks;
standalone Files and its differently signed installation remain untouched.

Wallpaper choices reuse ChoiceOverlay and its focus/cancel behavior. New
WallpaperPreview owns one small decode worker, replaces queued focus work,
rejects stale results and releases/cancels on hide/detach. LOW uses RGB_565;
other tiers ARGB_8888. All five location photos, credits and full-screen quality
remain. Native checks captured all five in dark/light and verified cancelling
does not change the saved wallpaper. Fixed the test's direct Scenes reference
after R8 renamed that production class; it now checks through visible UI.

Closed Files Info via its actual OK button instead of a potentially IME-consumed
Back. Final Files/Share capture passed 30 states, including Rename, cancelled
delete/new folder, image preview/error and clipboard/paste menu. This resolves
the earlier Missing Rename helper stop. Together with wallpaper previews,
40 new captures were pulled and 40 generated MediaStore exports removed.
Earlier 60 dark tool captures remain local. Home app-tile actions were not
repeated after the owner's Miracast complaint. No intentional Miracast launch
command exists in this session; only explicit Sonora activity starts were used.

Added bounded host `startup.py`, with focus guard, explicit process-cold/resume/
observe modes, boot identity, video and readable incomplete evidence on failures.
Added balanced Home layout/app/grid/wallpaper trace sections. System traces,
process-cold video and resume evidence were captured on the 2 GB stick. True
power-on needs independent camera/HDMI hardware; ADB cannot record before adbd.
Measured 411 ms wallpaper decode in one trial, alongside CPU scheduling/GPU
costs. Rejected a second JPEG thumbnail decode after measuring extra CPU.

WallpaperCache instead keeps one private 96×54 blur for later process starts.
Read/key/bounds checks stay on the wallpaper worker. Missing/corrupt cache
falls back to the full image, and atomic persistence happens after publishing
the full image so fsync cannot delay it. Custom photos are not disk-cached.
Native corruption/rebuild check failed on the old build and passed on the final
cache build. Cached PNG decode was 1.2 ms in a trace; full image quality remains.
First-display times varied with GPU/shader work, so no overall speedup claim.

Final WSL checks pass 127 app +45 files-core JVM tests, both release builds,
perf and instrumentation builds, 15 script tests and diff whitespace. Final
normal release installed and speed-compiled. Metrics and rejected experiment
are in docs/perf/2026-11-30.md; method and limits in docs/research/startup-capture.md.
No production dependency, persistent Android work, wallpaper download, fake
loading delay or photo recompression was added.

Open: full final light tools, Home overlays and further safe error states,
whole native-suite recheck, controlled startup A/B/full-readiness milestone,
physical 1 GB and slow-storage/true-boot trials, more curated photos and an
original Hero-wide app-colour treatment. Current Hero source has no such wash;
the inherited claim did not match code. Existing app-tile colours are retained.

Final computer-side cold video completed and was pulled/removed from the
device. Saved final Home screenshot. Final package flag check confirms normal
release, instrumentation list is empty, and window focus is Sonora Home.

## 51. Session: current RAM/frame comparison and cloud crop correction (2026-11-30)

Owner asked to repeat Clean Your TV comparison after recent features, compare
old/new RAM and frame misses, and investigate lingering cloud flicker. Owner
confirmed Down/Up between the dock row and full grid. Preserved the normal
installed APK before changes; no worktree, delegation, commit, stage or push.

Repeated November 28's guarded runner in A1/B1/B2/A2 order, two trials per
workload per slot. Four samples per launcher/workload; mixed, horizontal and
vertical. No OK or app-tile launch, video or trace during measured walks.
Kept Sonora default, temporarily enabled Clean Your TV and restored its original
disabled-user state. Both packages ART speed compiled; every saved thermal
check was 0. Exact APK hashes, raw counters, scripts and summaries are archived
under docs/perf/2026-11-30/; full report is appended to that day's perf document.

Sonora before/after mixed PSS medians: 34.66/37.44 MiB; Clean Your TV:
47.18/52.31. Historical Sonora: 35.0/39.4. No Home RAM regression is evident;
historical differences cannot isolate the cost of features from system state.
Sonora missed 19/1432 mixed and 16/1821 vertical deadlines; Clean Your TV missed
none in the repeat. Horizontal missed none on either. Sonora's longer frame
tail persists; startup-only improvements had not fixed this transition.

Added an opt-in native transition check through Android views/intents, not R8
internals. Baseline failed: Hero/glass cropped at 1.015 while grid backdrop was
1.0, moving the mapped cloud landmark by 11.52 pixels. Home now gives its grid
backdrop the same static X/Y scale as Hero. Other tools retain their crop.
No bitmap, decode, animation, dependency or per-focus redraw added. Native check
passes dark/light and normal/reduced motion, with rapid reversals; error is
0.000122 px rounding. This is transform geometry, not optical proof of every
part of the owner's perceived flicker. Captured 12 post-change states and 3
baseline states; pulled all 15 and removed only their generated MediaStore exports.

A separate A2/C1/C2/A3 vertical pilot pulled/compared APKs after swaps. Candidate
missed 21/1817 deadlines vs baseline 17/1818; trial p99 medians 31 vs 26 ms, with
wide/overlapping ranges. No speed benefit or absence of regression established.
Retained the correction for the demonstrated image-position fault and reported
the worse counters explicitly. Rendering stutter remains open.

Separate settled row traces show graphics work and GPU/compositor waits, not
wallpaper decoding during the measured move. Baseline RenderThread consumed
1607 ms CPU vs main 297 ms over 20 seconds; waits/frames reached about 33 ms.
The post-reinstall trace also includes shader compilation and longer stalls;
its maximum is not a fair before/after estimate. Full-screen fade, lens/card
draws and compositor scheduling need further isolated attribution.

WSL passes 172 JVM tests, both release builds and perf/test builds. Corrected
normal release installed and speed compiled; no DEBUGGABLE/PROFILEABLE flags.
Test helper removed, Clean Your TV disabled-user, Sonora Home confirmed.
Earlier Sony/audio/screensaver/Files work and data retained. Still open:
owner panel confirmation, remaining GPU stutter, physical 1 GB and multi-device
release-grade/soak tests, plus the earlier broad whole-app screen inventory.

## 52. Session: commit existing work before workspace changes (2026-11-30)

Owner asked to commit all pending work before further optimization or development
rule changes. Preserved the existing implementation, tests, specs, handoffs and
performance evidence. Grouped the interdependent Android changes together, host
scripts separately, and documentation/evidence separately. Existing Git identity
is the sole owner; no co-author trailers, push or TV commands.

WSL verification: 172 JVM tests with no failures/errors; both release builds,
launcher perf and instrumentation APK builds pass; 15 script tests pass.
Checked source/document diff whitespace; raw device logs/CSV retain their
original whitespace. Scanned pending text and the 129-member performance archive
for common credential patterns. This scan is not a complete secret audit.
Ignored the generated APK signature sidecar beside the already ignored APK;
kept all local captures and build artifacts on disk.

No new application optimization or development rules were implemented in this
session. Workspace cleanup and clear development rules remain the next task.
Device suites and physical TV behavior were not rerun for these commits.

## 53. Session: separate screen identity from visible titles (2026-11-30)

Owner asked to fix the first structural weakness before further feature work.
ScreenStack now accepts an owner for guarded list pages and compares identity
through isTop(owner). List/custom refreshes preserve that owner; Back exposes
the previous page's owner and replacements start unowned. Removed topTitle
after migrating every caller. Inputs cancellation/result delivery, Sound,
Debloat, Favourites, Setup guide and process results no longer depend on labels.
Each Processes request has its own token so an old read cannot replace a newly
opened Processes page. Existing generation and activity-liveness guards remain.

Added one apps device-suite regression for renaming, duplicate titles, list and
custom refresh, refresh below, Back, replacement and empty/unowned pages.
Its first compile failed because the identity methods did not exist; this was
an interface check, not an on-device failing/passing reproduction. The final
device-test APK builds, but the new check has not run on hardware.

WSL verification passes 172 JVM tests, both release builds and the debug
instrumentation APK build. Diff whitespace is clean. Updated architecture and
the working rule for future guarded pages. No dependency, background work,
layout change, install, TV input or performance claim. Home/Files responsibility
splits and broader diagnostics remain open; this session fixes screen identity.

## 54. Session: feature ownership, loaders and development workflow (2026-11-30)

Owner asked for a precise exhaustive plan and execution with appropriate tests,
then requested OpenCode HY4 assistance. Wrote the spec and task plan under
.scratch/codebase-organization before implementation. Reused the checkout and
preserved session 53's screen-identity work. Used the installed OpenCode runtime
with opencode/hy4-flash-free#high for Files implementation and a correction pass.
No UI window for OpenCode was present; its installed CLI/runtime handled the work.
The required opencode/gpt-6-luna#high review failed before review with insufficient
OpenCode credits. Per repository fallback, root reviewed the full change here;
no substitute model or credit purchase.

Home delegates decode/cache/request state and worker lifetime to WallpaperLoader.
Its one worker replaces pending requests, ignores stale preview/full delivery,
reuses a valid image, clears failed requests for retry, and closes on destruction.
LOW configs, original photos, GPU/lens handling and bundled blur cache remain;
cache writes still follow queued full-image publication. Fixed a cache race:
returning to loaded A cancels in-flight B so B cannot later overwrite A.
Eight JVM tests control decode/publication order without guessed sleeps; a
native Bitmap test covers the real cache-hit path and is registered in apps.

Files delegates folder reads and requested/listed state to pure FolderLoader,
keeping the existing serial executor shared with mutations. Replaced queued
reads skip disk; publication rejects late results. Ten JVM tests cover actual
temporary-folder sorting/filtering, missing/denied reads, retries, cancellation,
shutdown and stale results. Review found the previous success marker survived
a failed reload and prevented resume retry. The new test failed with "Resume
must retry a failed reload", then passed after request/invalidation clears it.

Thumbnails owns its 6 MiB cache, worker, sampling and row bindings. Weak row
references and cancellation records keep view access on main and skip obsolete
work. Clear/close prevents late cache refill. LOW still skips pictures; file
type checks now stay inside the permission/error boundary. Added six native
scenarios for cache reuse, trim-before-delivery, recycled/rebound rows, close
and LOW. Review corrected the device check's count: LruCache.size is bytes,
so entry-count assertions use snapshot size. Fixtures use unique cache files
and remove only their own file. Native scenarios compile but were not run.

Added fixed-operation/category logs for wallpaper, cache writes/invalid reads,
app-discovery queries and failed folder/thumbnail reads. Normal cache misses
and cancelled/stale results stay quiet. No paths, filenames, URIs, cookies,
PINs or exception messages are added to these diagnostics.

docs/DEVELOPMENT.md maps feature entry points, owners, cleanup and tests, with
add/remove/debug workflows. AGENTS links it and records ownership/diagnostic
rules; README and architecture updated. Activities retain UI/input coordination;
no package reshuffle, plugin framework, dependency, data migration or redesign.

Final WSL verification: 135 app +55 files-core JVM tests, zero failures/errors/
skips; both release builds, launcher perf and debug instrumentation APK build
pass. All 15 host script tests pass. Diff whitespace checked. No TV command,
install, push, new performance measurement or physical 1 GB claim. Platform
render/focus/bitmap suites still need a dedicated device window; full Home/Files
screen inventory and existing rendering stutter are not resolved by this refactor.

## 55. Session: commit sessions 53-54 and stale-doc check (2026-11-30)

Owner asked to commit outstanding work and remove stale docs. Reviewed the
diff and docs, reran both JVM suites, both release builds and the debug
instrumentation APK build in WSL: all pass. Committed code and docs
separately. SETUP-GUIDE install path pointed at an old `aerial/` folder and
claimed Play Store updates and ~44 MB idle; corrected to the real APK path,
APK-over-APK updates and the README's ~41 MB. Other SETUP-GUIDE menu paths
were not rechecked against the app. No TV command or install.

Later the owner asked to merge and install. Pushed master to origin
(fast-forward, owner-authored only). Signed the release APK with the existing
debug key, push-installed it over the installed copy on the Mi TV Stick, keeping
settings, speed-compiled and relaunched. Home has focus; no crash in logcat;
no DEBUGGABLE flag. The native apps suite was not run.

## 56. Session: delete stale scratch docs (2026-11-30)

Owner asked to delete stale docs. Removed finished `.scratch/` efforts:
`browser-pass/` (browser cut), `edge-cases/` through `edge-cases-6/`,
`files-pass/`, `grid-backdrop/` (wontfix), `sony-inputs/` (resolved) and the
`tv-issues-2026-11-28/` handoff. Removed resolved and wontfix tickets from
`audit-2026-11-27/issues/` and `efficiency-2026-11-28/issues/`; open tickets
stay. Raw evidence from the 2026-11-30 efforts and all `docs/` files stay.
Older PLAN sections still link the removed paths; git history has them.
`ARCHITECTURE.md` no longer names the removed folders. No code change.

## 57. Session: launch helper, search typing note, spoken names (2026-11-30)

The leanback-then-phone launch lookup was repeated in `AppEntry`,
`PackageActions` and `RecentApps`; it now lives once in
`AppEntry.launchIntent(pm, packageName)` and all four sites call it. The
search screen now says a phone remote cannot type there and the on-screen
keyboard works, since there is no text field for a phone keyboard to reach.
TalkBack gained two names it was missing: the screen saver speaks "Screen
Saver" (home and dream paths share the view) and the choice picker rows
speak their option, with ", selected" on the ticked one. Every interactive
control the audit named — tiles, Control Center tiles, both pills, the
dock's search button — already had a description, so nothing changed there.
`:app:testDebugUnitTest` 135/135, `:files-core:testDebugUnitTest` 55/55,
`:app:assembleRelease` green. No device run.

## 58. Session: HomeActivity split into Home* controllers (2026-11-30)

Split the 2,121-line `HomeActivity` into nine package-private controllers at
the package root: `HomeBackdrop` (wallpaper + glass bake), `HomeScreensaver`
(idle watch + saver), `HomeOverlays` (Control Center, app switcher, search,
choice/setup overlays), `HomeLayout` (view tree + metrics + `ChevronView`),
`HomeScroll` (dock/grid ride, focus glass, row label), `HomeGrid` (app list,
tiles, shelf, rows), `HomeAppActions` (launch + tile menu), `HomeArrange`
(arrange mode) and `HomeInput` (key dispatch, D-pad walk, BACK, search key).
The activity keeps the lifecycle callbacks and package-private hooks used by
more than one controller (`overlayOpen`, `endEditing`, `openSearch`,
`dispatchToSuper`, `goHome`, `gridMetrics`, `labelSpacePx`, `showChevron`,
`restoreFocus`, `updateSuppressIdle`, `closeAppSwitcher`, `dismissChoice`).

Moved bodies are verbatim except reference renames (`this` to `host`,
`DOCK_RADIUS_DP` to `HomeActivity.DOCK_RADIUS_DP`, `super.dispatchKeyEvent` to
the `dispatchToSuper` hook); a brace-matched diff against HEAD confirms it,
and field/method accounting found one dropped override (`onNewIntent`), since
restored. A few long lines picked up extra wrapping where `host.` prefixes
pushed them past the width. `onDestroy` close order is unchanged
(`backdrop.close()` still runs `wallpapers.close()` then
`glassBaker.shutdownNow()`, then `appChanges.stop()`). No new deps, threads or
bitmaps. `:app:testDebugUnitTest`, `:files-core:testDebugUnitTest`,
`:app:assembleRelease`, `:app:assemblePerf` and
`:app:assembleDebugAndroidTest` all pass offline.

Open: the TV went offline ("no route to host") before the baseline dark+light
home screenshots could be captured, so deploy, the native
screens/apps/screensaver suites, the screenshot diff and the D-pad walk are
unrun and pending the device returning.

## 59. Session: FilesActivity split into Files* controllers (2026-11-30)

Split the 1,469-line `FilesActivity` into seven package-private controllers in
`com.mitun.files`: `FilesItemAdapter` (the list/grid cells), `FilesSidebar`
(places + `SideRow`), `FilesWindow` (the view tree), `FilesBrowser` (which
folder is open, loading, storage access), `FilesMenus` (item/sort menus, view
and appearance, Quick Look, info, share), `FilesEdits` (new folder, rename,
delete, clipboard, jobs) and `FilesKeys` (key routing + focus moves). The
activity keeps the lifecycle, the serial `lister`, the shared prefs/state and
package-private hooks used by more than one controller (`load`, `openEntry`,
`backToItems`, `positionOf`, `showSelectedMenu`, `refocus`, `focusContent`,
`focusToolbar`, `rtl`). The pure helpers `sameFile`, `pastedName` and
`ellipsized` moved into `FileLogic` package-private — no public API added —
with `FileLogicTest` covering them.

Moved bodies are verbatim except reference renames (`this` to `host`,
controller-qualified fields); a brace-matched diff against HEAD confirms it.
Some lines re-wrapped where `host.` prefixes pushed them past the width, and
`FilesSidebar.SideRow` is qualified where the type name crossed the class
boundary. `onDestroy` close order is unchanged. No new deps, threads, bitmaps
or executors. `:app:testDebugUnitTest` 135/135,
`:files-core:testDebugUnitTest` 58/58, `:app:assembleRelease`,
`:files:assembleRelease`, `:app:assemblePerf`, `:app:assembleDebugAndroidTest`
all green offline.

Open: the TV stayed unreachable ("no route to host"), so the bundled-Files
baseline captures, deploy, after-captures and pixel diffs are unrun and
pending the device returning.

## 60. Session: review and verify the Home/Files splits on TV (2026-12-01)

Owner asked whether the splits are clean, to install them and check the TV.
Reviewed the uncommitted controllers, their callers, lifecycle, result guards,
shared helpers and both Files hosts. Compared method bodies against HEAD with
comments/whitespace and controller reference changes normalized: 100/102 Home
bodies match; the two remaining changes construct/close HomeBackdrop, preserving
wallpaper-loader then glass-worker then AppChanges close order. All 74 Files
bodies are accounted for; 71 match directly and three change callback receivers.
HomeActivity is 313 lines, FilesActivity 296. No split regression found. These
remain cooperating controllers sharing Activity state, not independent modules.
No production or test source changed in this session; no commit or push.

Fresh WSL verification: reran all 135 app and 58 files-core JVM tests, with zero
failures/errors/skips. Both release builds, launcher perf/debug and test APK
builds pass; all 15 host script tests pass. Diff whitespace checked. The required
review subagent model was unavailable, so review stayed in the current agent.

The 2 GB Mi TV Stick was reachable. Its installed launcher and helper already
matched the current perf/test APK hashes. Backed up both APKs locally, installed
debug and ran apps (six checks), screensaver (nine), sound and offline Inputs:
all report PASS with instrumentation result -1. Sound restores starting volume.
Reinstalled the optimized perf build with scripts/deploy.sh and refreshed the
already-present helper. Settings and user files retained; standalone Files was
not installed or changed.

Against the optimized APK, Home captures (18), Files/Share (30), wallpaper (10),
transition (12) and corrupt-cache recovery pass. Both appearances are covered;
transition also covers normal/reduced motion. Each completed capture group reports
zero clipped-help/focus errors. Reviewed contact sheets. The saved earlier Files
baseline/after pairs also compare: 20 pixel-identical Settings/Files pairs, five
Home/Control Center pairs differ only inside clock text bounds. Those older pairs
are supporting evidence, not a fresh old-version install in this session.

Full audit and focused Tools capture both stopped when UiAutomation.takeScreenshot
returned null, on Clock and Home Screen respectively. These are failed/incomplete
capture runs, not a passing whole-app audit; root cause remains unproven. Guarded
remote navigation independently opened Settings, Home Screen, Clock and
Tools -> Files successfully and captured them using adb. Grid movement, return,
Control Center and saver entry/Back also work. The existing saver-info capture
sends Up, which wakes the saver; its name does not prove clock-overlay coverage.
Destructive actions, a live HDMI switch, standalone runtime, long soak, physical
1 GB hardware and new performance benchmarks were not checked.

Pulled all 73 gallery exports (70 from completed groups and three partial Tools
captures), then removed those exports with the app-scoped cleanup suite. Local
logs/APK backups/captures/contact sheets are under the git-ignored
app/build/split-verification-2026-12-01/. Appearance, mode, motion, Files view and
volume restored by suites. Final package flags have no DEBUGGABLE/PROFILEABLE
flag; Sonora Home has focus. Crash-buffer timestamps show no new Sonora crash
during this run (older instrumentation failures predate it).

## 61. Session: consolidate the local workspace into versions 1 and 1.1 (2026-12-01)

Owner requested two branches and cleanup before further feature work, then
explicitly limited the change to the local workspace. Renamed `master` to
`main`, preserving the exact version 1 commit/tree at `b67189d`. Created
`codex/v1.1` from that baseline and gathered all formerly uncommitted Java,
tests, ownership docs and unfinished screen-review records there. Both apps
now declare versionName 1.1 and versionCode 2. GitHub branches/default, CI,
Pages and the installed TV remain unchanged.

Inventory found one worktree, no stashes and five older local backup/setup
branches. Every Android source/test blob on those branches already occurs in
main's history. Their only source blobs outside that history are superseded
benchmark/site revisions and a hard-coded TV address. The old EdgeCasesTest
was deliberately retired earlier; its surviving AppEntry assertion already
lives in AppEntryTest. Do not merge old snapshots over the newer loading,
request-lifetime, permissions and file-operation fixes. Retire the five old
local branches and local backup tags after saving their full histories.

Recovery is outside the repository at
`D:/Workspaces/backups/sonora-before-v1.1-20261201/`: verified `history.bundle`
with all original refs, `workspace.tar` with tracked/untracked working files,
original status/ref inventories and retired scratch material. Removed finished
Home/Files split, organization, audio, blur and audit plans; retired obsolete
history-rewrite instructions, the old screen-polish handoff and completed
basic accessibility/phone-typing tickets. Replaced the broad old audit spec
with its remaining product backlog. Preserved measured raw evidence and dated
requirements. Fixed historical experiment links and the README's stale network
claim. Local branch policy/recovery location live in DEVELOPMENT.md.

Fresh WSL verification: 135 app and 58 files-core JVM tests, zero failures,
errors or skips; both release builds and the debug Android test APK build
pass after version changes. All 15 script tests pass. Current README/docs
relative links resolve (append-only historical PLAN links excluded), diff
whitespace passes, and all 134 pre-cleanup Java files match the recovery
snapshot byte-for-byte. Version 1's commit/tree and GitHub configuration remain
unchanged. No device commands, installs, new captures or performance claims.
The expanded screen-review harness compiles but its outstanding capture groups
and image review remain unfinished; its spec/progress records say so.

## 62. Session: organize the version 1.1 workspace for future work (2026-12-01)

Owner requested a complete feature/work organization with clear structure and
reversible commits, then clarified: organize first; no feature implementation.
Added `docs/plans/V1.1.md` as the entry point for the existing feature inventory,
unfinished owner requirements, seven planned product additions, recommended
work order, current module boundaries and commit/removal/rollback rules. Linked
it from README, DEVELOPMENT and ARCHITECTURE. Recorded the clarified request
and its status in REQUIREMENTS-2026-12-01.md.

Kept the existing ownership map and local tickets as sources of truth rather
than duplicating their implementation details or promoting unscoped tickets to
ready. Identified prior Sony Inputs, Sound, previews and Files as existing work,
not new features to re-import. The map distinguishes historical verification,
unfinished screen review, physical hardware gaps and future product decisions.
No speculative feature tickets, new framework, package moves or source edits.

Organization is one documentation-only commit. Future changes should separate
refactors, behavior and optimizations, include tests/docs with their owning
feature and record prerequisite/revert order. The existing consolidation at
3613d77 remains intact; its mixed changes cannot be independently reverted by
feature. Code rollback does not undo data migrations or device actions.

Verification: 60 local Markdown links across the five new/updated current
documents resolve; all seven indexed backlog statuses match their owning
tickets. Final documentation diff and whitespace checked before commit. No
Gradle/script tests, device commands, installs, new captures or performance
measurement: executable source is unchanged. `main`, remote branches, CI and
Pages are unchanged. Implementation, code restructuring and promotion remain
future work, outside this pass.

## 63. Session: clean tickets, stale efforts and agent entry points (2026-12-01)

Owner asked to clean all tickets/stale folders/docs and update AGENTS/CLAUDE.
Kept the organization-only scope. Added .scratch/README.md indexing four open
efforts and their actual remaining work. Expanded seven product tickets with
scope, existing entry points, unresolved decisions and acceptance/rollback
considerations; preserved their triage state. Added parent/type/remaining checks
to the open benchmark and HDMI-sleep tickets. Nine individual tickets remain.

Removed completed benchmark ticket 01 after retaining its outcome in the current
spec; the runner is already implemented. Removed the superseded screen-review
draft, brief and rejected fixture proposal. Replaced contradictory old execution
instructions with one current spec/plan/resume summary, preserving accepted
fixture constraints, historical reports and inventory. Recorded that the named
task-2 acceptance file was not retained; previous progress/history records the
acceptance. No old controller, installation state or successful capture count is
presented as a fresh observation. Remaining captures/image review are unfinished.

Moved the evidence-only cloud-flicker and screen-polish directories out of
.scratch into docs/perf/2026-11-30/. All 552 files, including ignored artifacts,
were SHA256 checked before/after the moves. Preserved all 27 legacy startup
helper files byte-for-byte locally under ignored
app/build/retired-startup-tools-20261201/; removed the obsolete tracked helper
folder's ignore-only entry. Added an evidence index with historical-tool and
ignored-artifact recovery limits. A revert restores tracked paths; local ignored
artifacts/helpers need their separately documented move-back. No evidence deleted.

AGENTS now points to the v1.1/open-work indexes, local branch policy and ticket/
commit upkeep. CLAUDE's existing @AGENTS.md import was verified and retained as
its only content; fixed the current requirements table's incorrect symlink claim.
Removed unused wayfinder state conventions and stale skill-command references.
Fixed CONTRIBUTING's broken build anchor and obsolete no-outbound-network claim.
Updated current requirement status and documentation links; old PLAN entries
remain unchanged.

Verification: 125 local Markdown paths/anchors resolve across 48 current
Markdown files (bundled skills and append-only PLAN history excluded). All nine
ticket states/types/parent pointers, four indexed effort directories, seven
roadmap states, CLAUDE import and main's b67189d baseline checked. Staged diff
has 150 exact tracked evidence renames and no executable/source content changes.
Whitespace checked before commit. No Gradle/script tests or TV actions: this is
documentation/record cleanup, with historical scripts moved unchanged. One local
cleanup commit; no push, feature implementation, device or performance claim.

## 64. Session: research efficient Java Android testing (2026-12-01)

Owner requested web research on thorough feature testing with efficient test
writing/execution. Consulted official Android testing strategy, what-to-test,
test-double, local-test and Espresso synchronization guidance; Google testing
articles on behavior and focused integration; and JUnit4 parameterization,
timeouts and temporary-resource APIs. Saved cited findings and Sonora-specific
recommendations in docs/research/JAVA-ANDROID-TESTING-2026-12-01.md. Linked the
note from DEVELOPMENT and the v1.1 work map; updated today's requirements.

Inspected representative loader, file-operation, Share-server and native harness
tests plus Gradle/CI configuration. Existing controlled delivery/release races,
real temp-file safety and local socket tests are useful exemplars. Identified
fixed native readiness delays as an improvement candidate, while distinguishing
deliberate gesture timing and existing bounded waits. This is a source review,
not an exhaustive coverage audit or evidence that those tests freshly pass.

Recommended smallest sufficient test scope, observable behavior contracts,
deterministic worker/publication order, focused Android checks and separate
visual/performance/hardware evidence. Proposed a measured single-check pilot
before broad changes. Kept JUnit4/platform constraints; no dependency migration,
production/test source edits, weakened checks or new speculative tickets.

Verification: current local documentation links/anchors and whitespace checked;
research sources opened during this session. No tests, Gradle builds or TV work
run, because this pass produces research/docs only. No runtime, flake-rate or
coverage improvement claimed. One local documentation commit; implementation
and a measured testing baseline remain future work.

## 65. Session: adopt clear development and testing rules (2026-12-01)

Owner requested concrete development rules after the testing research. Updated
DEVELOPMENT rather than adding another policy document. Non-trivial changes
record behavior, callers, checks and rollback/data implications in the existing
effort; small corrections do not require a separate plan. Existing ownership,
module, lifecycle and platform constraints remain in force.

Added test-selection rules, readable behavior contracts, relevant edge/safety
cases, regression reproduction, deterministic worker/publication ordering,
bounded readiness waits, failure propagation and cleanup. Preserved intentional
input timing and distinct visual/performance/hardware evidence. Added a
change-specific verification table and explicit finish/commit criteria. Keep
both JVM/release gates for production changes and the script suite for host
changes/full release baselines; docs-only changes need documentation checks.

AGENTS requires the testing/verification sections when tests change. CLAUDE's
single @AGENTS.md import remains the common entry point. Linked the adopted
rules from research and the work map; updated today's requirement status.
These are working instructions, not new CI enforcement or a test-suite rewrite.

Verification: current local documentation links/anchors and diff whitespace
checked; reviewed the rules against AGENTS, current test/build layout and the
preceding research. No executable files changed and no app/script/device tests
run for this documentation pass. One local reversible documentation commit;
existing test migration and measured efficiency gains remain future work.

## 66. Session: separate development, testing and documentation rules (2026-12-01)

Owner requested three separate rule documents. DEVELOPMENT now owns code
ownership, add/remove/debug workflows and commit completion. Moved test design,
asynchronous checks, evidence gates and execution commands into TESTING. Moved
the existing docs-sync ownership map/checklist/style into DOCUMENTATION; the
skill now loads that guide instead of keeping a second copy of its rules.

Updated AGENTS routing, README/architecture indexes, research and work-map links,
and today's requirement status. CLAUDE still imports the same AGENTS file.
Preserved existing test requirements, commands, docs checklist and skill metadata;
this is a responsibility split, not new testing policy or implementation work.

Verification: compared extracted test rules and commands with their pre-split
content, allowing heading/reference changes only; all existing documentation
checklist/style lines retained, skill frontmatter unchanged and target resolved.
Current local links/anchors and whitespace checked before commit. No executable
source changes, builds, app/script tests or device work. One local reversible
documentation commit; append-only earlier session entries left intact.

## 67. Session: repair project skill configuration (2026-12-01)

Owner reported the Codex/skills setup was broken. The previous cleanup wrote
19 plugin table names with embedded newlines into .codex/config.toml. Codex
could not parse the project configuration: line 13, unclosed table, expected
closing bracket. The setup chat also recorded workspace-requirements failures.

Repaired only the malformed table headers. Preserved Matt Pocock and Ponytail,
all existing disable choices, parked local skills and global configuration.
The original config backup is in the troubleshooting chat's work directory.

Verification: codex --no-daemon -C D:/Workspaces/projects/sonora debug prompt-input
failed with exit 1 before repair and passed with exit 0 afterward. The generated
skill catalog contains the 11 Matt Pocock and six Ponytail skills; Superpowers
and the parked Android skills are absent. Checked diff whitespace. No Android
source changed; no app builds or TV checks. Desktop composer retry remains a
user-visible check. Existing cleanup changes remain uncommitted.

## 68. Session: check desktop skill picker (2026-12-01)

Owner still could not see skills through slash commands after the config repair.
Reproduced the desktop composer result: /ponytail shows No commands. Replaced
only the draft query with $ponytail: the picker visibly listed six Ponytail
skills. Queried $code-review and saw Code Review from Mattpocock Skills. Left
that picker open without submitting a message. The desktop skill picker uses
the dollar prefix for these installed skills; no further config repair needed.

Verification: observed actual desktop picker results for both plugins. No
configuration, app source, tests or global settings changed. The picker also
listed Superpowers review suggestions despite the project disable setting;
this check establishes skill visibility, not project filtering enforcement.
No Android builds or TV checks run. Existing cleanup changes remain untouched.

## 69. Session: inspect Matt Pocock skill setup (2026-12-01)

Owner invoked setup-matt-pocock-skills. Inspected repository remotes, root
working rules, existing tracker/triage/domain documents, glossary and open-effort
index. Existing setup already selects local markdown under .scratch, the five
default triage Status strings and a single root glossary with docs/adr consumer
rules. The installed plugin includes triage. Kept those established choices;
no reset, duplicate Agent skills block, GitHub labels or remote changes needed.
CLAUDE remains only the @AGENTS.md import, as required by the owner.

Verification: checked the existing setup documents and referenced paths against
the installed seed templates. No configuration or working-rule edits. Appended
this inspection record only; no Android tests, builds or device work. Existing
uncommitted skill-cleanup changes remain outside this inspection.

## 70. Session: review saved screen captures offline (2026-12-02)

Owner has no physical TV and authorized review of existing captures only.
Inspected 266 distinct nonempty PNG contents across two saved capture folders:
479 PNG files, 478 nonempty, 212 additional identical copies and one zero-byte
invalid file. Opened each distinct image individually; first 18 at original
size, remaining images as separate 960 x 540 review copies. Preserved originals.
Added captures.csv with hashes/aliases/log links, coverage-gaps.csv and ranked
screen-review.md; generated a local ignored gallery. Three product findings:
light wallpaper-overlay contrast, Files input buttons behind the keyboard,
and white app labels on the light full-grid surface. No production fixes.

Reconciled later saved Settings/Home group logs (34/24 captures, code -1).
Files extended group failed at Share, code 0; ten completed labels lack named
local exports. App-detail transition overlap and absent visible focus remain
evidence gaps, not diagnosed persistent production defects. Updated current
resume links, work map and screenshot requirement; historical reports retained.

Verification: original-file hashes/copy counts, ledger/gallery references,
local documentation links and whitespace. No app tests/builds, new captures,
TV access, installation, preferences or file mutations on a device. Full
screen review, missing runtime/hardware checks and all fixes remain open.
Documentation has no runtime/stored-data dependency; reverting it cannot undo
any historical device action. Original evidence remains local and ignored.

## 71. Session: inspect presentation details and tvOS references (2026-12-02)

Owner broadened the saved-image review to Sony pairing entry, dialogs, type,
spacing and subtle presentation details, and requested official Apple tvOS 26
references and asset-licence research. Added one cited research note under
docs/research and F4-F8 to the screen review, retaining F1-F3. Reopened twelve
targeted saved images and inspected their source owners. Annotated seventeen
ledger images and recorded missing PIN/IME coverage; no new captures.

Confirmed source requests numeric masked PIN entry already; saved Sony dialogs
show address entry, not the PIN keyboard. Recorded native form inconsistency,
invalid-entry dismissal, action/selection checkmarks, immediate Reset app order
affordance, Search footer overlap and inconsistent setup page marks. Proposed
bounded changes and native acceptance limits; no production code changed.

Apple's published font/design-kit licences do not cover Android embedding or
Android mockup use under those grants. Recorded original Sonora design direction,
Android platform fonts and independently drawn assets; no legal clearance or
claim that cosmetic differentiation prevents litigation. No Apple assets added.
Updated current effort/work-map/requirement links. Exact review subagent model
is unavailable, so research used the current agent per repository fallback.

Verification: current local document/evidence links, cited primary web sources,
CSV shape/original hashes and diff whitespace. No app tests, builds, TV actions,
network discovery, pairing, preference writes or installed-app changes. Full
hardware/runtime evidence and all implementation remain open. Documentation-only
change; no runtime/data migration or rollback dependency.

## 72. Session: agree presentation rules without TV access (2026-12-02)

Owner invoked grill-with-docs for a design-only discussion. Recorded fourteen
accepted decisions in the existing screen-review effort: visual character,
picker/confirmation/form patterns, semantic typography, wording, a limited
OpenMono candidate role, alignment, focus/Back, Sony validation and progress,
destructive-action meaning, focus recovery, draft spacing/overflow, cancellation
limits and exact settings-reset copy. Updated resume state and the existing
screenshot/polish requirement. No new glossary term or ADR warranted.

Read existing source and reopened saved Sony-address/reset images. Inspected
OpenMono's upstream description and OFL 1.1 text; bundling permits app use with
the required notices, but adoption awaits comparison and reconciliation with
the platform-only rule. No font assets downloaded. Accepted spacing is a draft,
not measured geometry. Source preserves mode/welcome on preference reset and
stores Sony pairing separately. No reset or pairing request performed.

Verification: checked changed local documentation links/anchors, decision IDs,
diff whitespace and final documentation diff. No app tests/builds, new captures,
TV access, deployment or production changes. Physical readability, native IME,
remote focus, request cancellation and 1 GB performance remain unverified.
Full screen review and F1–F8 implementation stay open. Documentation-only work;
no runtime/data migration dependency. Existing unrelated skill/configuration
changes and prior session edits remain preserved.

## 73. Session: separate phone project and record companion state (2026-12-02)

Owner approved Android companion implementation and the phone-only ADB/crypto
exception, then chose ADB for all features instead of a second Sonora listener.
Earlier work added the phone source and launcher visible-session provider;
all remain uncommitted. Historical build/native results and unfinished release
gates are recorded in .scratch/phone-companion/spec.md, not inferred from this
cleanup. Owner subsequently stopped app testing and all phone/device use.

Kept companion/ inside this repository, on codex/v1.1, as an independent Android
project. Removed its root module/repository registration, pinned its own Android
plugin, added independent settings and copied the existing Gradle 8.13 wrapper
and properties. Launcher/Files retain their root build. The launcher owns the
TV bridge; ADB/crypto remain phone-only. No production Java/tests changed in
this separation. Added companion/README.md and updated overview, working rules,
ownership, architecture, testing commands, glossary and work indexes. Corrected
the stale companion class name and superseded testing/permission instructions.

Only local source/configuration, wrapper copies, documentation links/anchors and
diff whitespace are checked in this pass. No Gradle invocation, app test,
adb/phone/TV action, installation, capture or emulator work. Standalone build,
lint correction, actual TV operations, lifecycle/file safety, licence obligations
and physical memory/performance remain unverified. Phone app/helper left as-is.

No new repository/worktree, push, deployment or main/master integration. Current
work remains uncommitted with earlier companion source; unrelated skill/config
changes and previous session/document edits are preserved. No stored-data
migration. Removing source cannot undo phone/TV mutations; bridge consumers
must be removed before prerequisites, as recorded in the effort.

## 74. Session: prototype companion UI directions (2026-12-02)

Owner invoked the Matt Pocock prototype skill and requested HTML companion
mockups with animations/effects. Added companion/prototype outside Android src:
one self-contained HTML route with three structural directions, shareable
variant query parameter, floating switcher and memory-only sample interactions.
Quiet remote uses a directional ring; Scene uses original landscape artwork
and a swipe surface; Utility starts with a numbered app list and compact controls.
System fonts and original SVGs only. No dependencies or production Android edits.

Added press/ripple feedback, entry/sheet transitions, transfer progress,
wallpaper choices, reduced-motion CSS, state display and explicit simulation
wording. Included remote/media/volume, app action confirmations, file actions,
connection form and Sonora setting examples. One Node command serves it on
loopback; the HTML can also open directly. Nothing contacts a TV or reads owner
files. Corrected the initial short-viewport preview to keep navigation visible.

Browser-only checks exercised variants, tabs, app disable confirmation (Cancel
starts focused), sample transfer and clock switch; no browser console errors
were observed. This is prototype evidence, not Android/native verification.
No app tests/builds, phone, adb, emulator or TV work. No design winner selected;
owner comparison and verdict remain open. The prototype skill's capture branch
and production translation follow selection; neither is implied by these mocks.
Changes remain uncommitted on codex/v1.1 with unrelated work preserved. No push,
publication, integration or stored-data change. Removing this prototype only
removes the HTML preview and its loopback server; no Android rollback dependency.

## 75. Session: select companion design and add phone preferences (2026-12-02)

Owner selected Option A and requested configurable remote layouts from B/C plus
dark/light appearance. Recorded the accepted decision in the owning companion
effort. Captured the original three HTML directions in local commit 47de49d on
codex/prototype-companion-directions, using a temporary index; current checkout
and normal staging remain untouched. No other dirty work entered that commit.

Kept A's app-wide visual design in the working HTML. Added independent Ring,
Touchpad and Buttons choices with light/dark appearance, available through
phone controls and the preview bar. Appearance applies to pages, controls and
sheets. Choices work disconnected and use URL parameters across reloads;
no local storage or TV settings writes. Removed original full-app direction
switching and unused direction rendering/styles from the current preview.

Browser checks exercised Ring/Dark, Touchpad/Dark, Buttons/Light, page navigation
and URL reload; no console errors observed. Inline JavaScript syntax and local
diff/link checks are separate from Android verification. Original phone/device
testing stop remains in force. No Android source changes, app builds/tests,
adb, phone, TV or emulator work. Native UI translation and device validation
remain open. Current prototype/docs changes remain uncommitted on codex/v1.1;
unrelated source, skill/config changes and history are preserved. No push,
publication or main/master integration. No stored-data or runtime dependency.

## 76. Session: make companion dark mode neutral black (2026-12-02)

Owner rejected green-tinted dark mode and requested an adjustable slider within
the chosen design language. Changed only the HTML prototype's dark palette to
neutral black/grey, including ring, touchpad, buttons, surfaces and accents.
Added Dark surface control from true black to charcoal. Layout and light/dark
choices remain independent; the shade is reflected in URL/state and survives
page rendering. Light mode keeps A's existing palette.

Browser checks exercised slider endpoints: background rgb(0, 0, 0) at 0% and
rgb(32, 32, 32) at 100%; surface channels also stayed equal. Reviewed black
remote rendering; no console errors observed. Inline JavaScript syntax and diff
whitespace checked. Updated accepted requirement and prototype guide. No Android
changes/builds/tests, phone, TV, adb or emulator work. No native rendering or
performance claim. Current changes remain uncommitted; original prototype
capture branch and unrelated workspace changes retained. No publication or
main/master integration. No real device brightness or stored-data changes.

## 77. Session — prototype companion Settings and brainstorm features (2026-12-02)

Added a Settings tab to the HTML companion, with shortcuts from Remote and the
header. It owns remote layout, appearance, the dark surface slider and access to
the connection sheet. Recorded proposed features in .scratch/phone-companion/ideas.md.
Checked inline JavaScript syntax and diff whitespace. Scope is the HTML preview
and product notes. Native UI and device verification remain open.

## 78. Session: begin native companion UI (2026-12-02)

Owner requested the selected mockup in the Android companion. Added phone-local
appearance and remote layout settings, neutral palettes, grouped remote buttons,
a swipe input, and accessible labels/status. Existing operations remain in place.
The visual Ring and Buttons designs, remaining page styling, motion and TalkBack
coverage are unfinished. No Android build, app tests, phone, TV or emulator use
under the existing stop. Source is unverified and remains uncommitted. No push
or integration. Preferences are stored in the phone-only phone_ui file.
## 79. Session: continue companion interface (2026-12-02)

Refined the native remote surface, direction labels, accessible touchpad select,
page title/navigation and phone settings arrangement. Styled Apps and Files rows,
shortened page introductions and added a brief native page fade. Existing actions
and foreground connection ownership remain. Source comparison and whitespace
check only. Build, visual, interaction and TalkBack checks remain open under the
owner's testing stop. Further mockup fidelity work remains, including layouts,
dialogs and accessible focus. Changes remain uncommitted.

## 80. Session: prepare v1.1 branch for GitHub (2026-12-03)

Owner authorised committing the pending work and pushing codex/v1.1. Kept
project skill setup separate from the companion source, bridge, prototype and
owning documentation. Preserved local main, remote master, CI/Pages triggers
and the separate prototype capture branch. No merge, release or deployment.

Local checks: diff whitespace, owner author/no co-author history, companion
wrapper equality, pending-file inventory and private-key/GitHub/AWS token
patterns. Checked 118 local documentation links/anchors across 14 changed
documents; only two existing retired-effort links in historical PLAN sessions
were missing. Kept those append-only records. No generated APKs, SDK settings
or signing files are included. No new app verification claim: app builds/tests,
phone, TV and emulator work remain stopped by owner instruction. Companion
native UI, standalone build and release safety remain open in the effort.

Skill setup has no runtime/data dependency. The companion bridge and phone
source are one feature; removal must reach the routes, provider and consumers
listed in its effort. Source rollback cannot undo device mutations.

## 81. Session: Home focus and verification phases

Moved the Home grid/shelf focus rules into `HomeFocus`; `HomeInput`
retains Android event routing and applies focus. Strengthened the stored
column test and added shelf, empty-grid, RTL and edge cases. Deliberately
breaking the shelf key and ignoring the saved column count each caused the
relevant tests to fail. No change to preferences, UI design or dependencies.

Added the feature and test templates and a host-only quick/medium/full
runner. `python3 scripts/verify.py full` passed with JDK 17: 147 launcher
JVM tests, 58 Files JVM tests and 22 Python tests; both release APKs and the
launcher instrumentation APK built. No phone project test, device test,
deployment or runtime performance claim. Revert the focus adapter, policy
and related tests together; no data migration is needed.

## 82. Session: bounded Files selection and one spring write per frame

Files keeps selection history in FolderSelections, bounded to 64 folders.
The existing saved-state map key is unchanged; restore validates the entries
before loading the folder. No change to storage access, file reads or writes.

Motion publishes one value per track per frame, including the final frame.
Spring snaps before publication and ignores backwards elapsed time. This
reduces a redundant write; it does not establish smoother rendering on a TV.

Host full verification passed: 149 launcher JVM tests, 62 Files JVM tests,
22 Python tests, both release APKs and the launcher test APK. Removing the
selection cap or the backwards-time guard failed its corresponding test.
No TV, phone or emulator work. The launcher comparison prioritizes local
layout backup, then Home folders; neither was implemented here.

## 83. Session: search snapshots and companion layout edges

The TV search panel owns a lazy label index for its app snapshot. It still
works offline and retains ranking tiers; punctuation marks a word boundary
and null entries cannot become result cards. No change to focus restoration.

The phone layout draft owns its edit rules and saved fields. Only apps in
the current inventory are editable. On save, preferences for unavailable
apps remain available for a future reinstall. The launcher bridge, wire
format, package administration and phone build boundary are unchanged.

Host gates passed: 151 launcher and 62 Files JVM tests, 22 host-script tests,
and both release APKs and the launcher test APK. The companion independently
passed 12 JVM tests and built its release/test APKs. Reversing the punctuation
and unavailable-app changes failed their corresponding regressions. No
device use, pairing, deployment or measured TV speed claim.

## 84. Session: remove repeated row writes at full visual quality

No Lite mode or reduced effects. Home keeps the same animation and applies
each changed row spacing. Once the grid is fully open, parent scroll still
moves but the unchanged offsets are not rewritten. Home invalidates the
spacing state on row rebuild, including replacement at the same row count.

The root full host phase passed: 154 launcher and 62 Files JVM tests,
22 script tests, both release builds and the launcher Android test APK.
Companion is unchanged. No device tests, runtime or pixel-parity
measurement. The benchmark plan defines the paired TV tests required
before claiming any win against Clean Your TV.

## 85. Session: end-to-end benchmark evidence gate

The comparator now requires all declared trials and rejects duplicates,
aborted samples, non-finite values and mismatched available device state.
Strict mode also needs display/animation metadata and matching raw
navigation counters and PNG endpoints. Old archives remain replayable
without labelling their missing metadata a match.

The complete archived grid ABBA run replayed successfully. Removing one
recorded trial made it fail with no CSV. All 27 host script tests passed.
Reparsed the subsequent matched TV archive: Clean Your TV vertical/mixed
p99 9/10 ms and zero deadline misses; Sonora 25.5/32 ms with 16/19 deadline
misses. This session did not run, install or measure anything on a device.

## 86. Session: engineering scorecard and product regression cycle

Confirmed the remote v1.1 base at 8d109ee. Built it separately, then continued
the full-quality grid/evidence batch. Kept the two product corrections
separate: Unicode search/typing, then foreground memory trim classification.
The search cases failed before the fix; the old memory predicate failed on
hidden/background values. No visual setting, feature or dependency removed.

Candidate full host verification: 159 launcher JVM tests, 62 Files JVM tests,
27 script tests, both release builds and launcher test APK. Baseline launcher
3,346,860 bytes; candidate 3,347,104 bytes (+244 compressed DEX); Files unchanged.
The companion was unchanged. Device timing and compatibility remain open.
Resume with the peak engineering ledger and recorded evidence targets.

## 87. Session: Back press lifetime across windows

Confirmed GitHub still points at 8d109ee on codex/v1.1 and restored the
previous local candidate from its verified patch. Back tracking in Home,
Tools and Share now ends at window focus loss. A release from another device
does not navigate or clear the current press. Non-down/up events do not arm
Back. Files still owns its own input.

The old policy failed all three new JVM regression cases; the corrected
policy passed all seven Back checks. Android's down timestamp can change on
a key chord, so the implementation does not require matching timestamps.
The Home Search instrumentation check delivers a focus interruption followed
by a late release, then confirms a fresh Back closes Search. The physical
remote path is still unverified.

Full host verification passed: 162 launcher JVM tests, 62 Files JVM tests,
27 script tests, both release APKs and the launcher instrumentation APK.
The Android checks were compiled, not run. No feature, asset or dependency
was added or removed. No frame-time, input-latency, RAM or compatibility
claim follows from this pass.

## 88. Session: Review and integrate Neon's v1.1 patch

Applied the 17-commit performance and maintenance series to `d9b54da`.
Package observation now starts before the initial app read on API 23–25.
Home lifecycle callbacks own the idle watcher. Kept the 16-step dock fade
and the backdrop layout fix. Glass work expires when a wallpaper or tier is
replaced and during teardown. Banner rendering respects drawable opacity.
Removed the unused screen-stack model and kept ownership checks on the real
stack. Added instrumentation checks for startup observation and tool routing.

Full host verification passed on Linux with JDK 21, Java 17 source compatibility
and Android SDK 35. All 179 launcher JVM tests, 62 Files Core JVM tests, and 27
script tests passed. Both release APKs and the launcher instrumentation APK
built. The launcher release APK contains the compiled ART baseline profile.

Phone companion checks and on-device launcher tests remain open. Performance,
animation parity, and memory use on a physical 1 GB TV are unmeasured. The
patch adds no persisted preference keys or runtime dependencies. Source
rollback does not undo any actions carried out by the phone companion.

## 89. Session: Integrate reviewed launcher and Files upgrades

Kept the focused startup profile, earlier wallpaper request, lazy tile
artwork and app-cache refresh after cleanup. Kept the existing frame clock,
glass pipeline and 16-step fade pending device checks. The replacement JPEGs
decoded to the same pixels but increased source assets by 213,544 bytes.
The phone profile targeted classes absent from the current companion.

Files gains ZIP, recursive search, largest-file finding, pinned folders
and on-demand SHA-256. ZIP jobs reserve their own outputs, reject unsafe or
conflicting paths and discard partial results on failure or cancellation.
Search skips links and ranks the largest results across the selected tree.
Files cancels scans and digests when it stops. Existing preferences remain
readable. Removing this feature does not delete archives or extracted files.

Full host verification passed on Linux with JDK 21 and Android SDK 35.
179 launcher JVM tests, 80 Files Core JVM tests and 27 script tests passed.
Both release APKs and the launcher instrumentation APK built. The launcher
release APK contains the compiled baseline profile. Native Files flows,
companion behavior and any runtime performance gains remain unverified.
