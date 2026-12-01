# Fixture plan — task 3 part B (root gate pending)

Status: proposed only. No fixture source, manifest, debug-only renderer seam or
production test API added. Root acceptance required before implementation.
Part A uses only optimized live routes and existing public entry points.

## Rule

Each fixture is test-only, synthetic, bounded and cancelled or closed before
the group ends. No user file, installed app, recent-app history, pairing
credential, network state or Android permission is changed. Debug fixtures run
only on a compatible debug target; images are labelled `debug-fixture` and
never presented as optimized live-route evidence. Optimized app is restored
afterward.

## 1. Populated app switcher

- Renderer: `com.mitun.sonora.ui.AppSwitcherView` public constructor
  `(Context, List<AppEntry>, Bitmap frost, Listener)` and `open()`.
- Fixture entry: androidTest code on debug target builds a short
  `List<AppEntry>` with synthetic labels and placeholder package names. No
  `RecentApps.recent()` call and no real recents read or write. Add the view to
  a temporary full-screen host or use `HomeOverlays.showOverlay`; dismiss on
  exit.
- Labels: `dark-home-switcher-populated-fixture`,
  `light-home-switcher-populated-fixture`.
- Why safe: synthetic objects only; no app is launched, dismissed or changed.
  Real `No recent apps` images remain the optimized live-route evidence.

## 2. Empty-app search / known-query result

- Renderer: `com.mitun.sonora.ui.SearchOverlay` public constructor
  `(Context, List<AppEntry>, cardWidth, cardHeight, gap, columns, marginPx,
  Bitmap blurred, Listener)` and `start()`.
- Fixture entry: debug target only. Empty list covers the "no apps to search"
  note; a short synthetic list covers populated results. Type a synthetic
  prefix through the existing native key path. Do not read or mutate installed
  apps.
- Labels: `dark-search-no-apps-fixture`, `light-search-no-apps-fixture`,
  `dark-search-results-fixture`, `light-search-results-fixture`.
- Why safe: synthetic `AppEntry` values only; selection is never invoked.
  Optimized empty-query and impossible-query captures stay valid.

## 3. Inputs unpaired, discovery/error and PIN dialogs

- Renderers/methods: `com.mitun.sonora.tools.InputsPanel` private
  `enterAddress()`, `discover()`, `beginPair()` and `prompt(...)`; the real
  `AlertDialog.Builder` already used by those methods.
- Fixture entry: reflection on the debug target only, guarded by
  `BuildConfig.DEBUG`/debuggable check. Invoke `prompt` with synthetic text and
  a no-op/cancelling result; never call `SonyTv.pair`, `start` with a real
  address, or any input switch. Cancel every dialog with BACK.
- Labels: `dark-input-unpaired-fixture`, `dark-input-address-error-fixture`,
  `dark-input-pin-fixture`, and light equivalents.
- Why safe: no PIN is requested or stored, no saved `address`/`cookie` is
  read or replaced, no LAN request is sent and no HDMI input changes. Existing
  paired address and cancel-side switch confirmation remain untouched.

## 4. Fixed-volume / unavailable audio hardware

- Renderer: `com.mitun.sonora.tools.SoundPanel.rows(host)` reads the real
  `AudioManager`. No synthetic-state seam exists without production change.
- Fixture entry: none proposed. Record as unavailable hardware state with the
  concrete reason from `sound.log` rather than inventing a screenshot.
- Labels: none; status `blocked` in `captures.csv`.

## 5. Deliberately not proposed

- User-photo wallpaper/photo-source access: needs permission and real user
  files; blocked.
- Share no-network/start failure: needs network change; blocked unless a
  test-only renderer seam is separately authorized.
- TV dream overlay, real HDMI switching, default-launcher/usage-access and
  other OS screens: outside Sonora or forbidden by spec.

## Gate request

Approve or narrow items 1–3 only. Item 4 stays blocked. No fixture code is
added until root steering arrives.
