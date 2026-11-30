# Startup capture

`scripts/startup.py` runs on the computer, for a bounded 5–30 seconds. It never
sends remote keys, opens an app tile, reboots, or installs an Android recorder.
Run against an optimized build with Sonora already focused:

```bash
SONORA_TV=192.168.68.104:5555 python3 scripts/startup.py cold --output .scratch/startup-cold
SONORA_TV=192.168.68.104:5555 python3 scripts/startup.py resume --output .scratch/startup-resume
SONORA_TV=192.168.68.104:5555 python3 scripts/startup.py cold --video --output .scratch/startup-video
```

Use `--adb /path/to/adb` for the authorized Windows adb executable under WSL.
Each output directory must be new. A connection failure writes incomplete
evidence instead of reporting success. Video stays out of MediaStore and is
removed from the device only after a successful pull. An interrupted pull may
leave the exact `sonora-startup-<number>.mp4` file in `/sdcard`; no broad cleanup.

- `cold`: Activity Manager force-stops Sonora and explicitly starts Home.
  This is process-cold, with the operating system's storage caches untouched.
- `resume`: explicitly brings Home forward without force-stop. Check the saved
  process lists and Activity Manager launch state; a killed process is cold.
  A visible Home may report HOT or no new launch time.
- `observe`: records what is already happening, without changing focus or
  launching anything. Frame counters in this mode cover the process lifetime.
- Boot identity and uptime are saved separately. A new process in the same
  boot is not power-on. Standby can preserve both boot and process.

`launch.txt` is initial display timing, not proof that wallpaper, apps and
glass are all ready. Video adds encoder load: keep video trials separate from
timing trials. Controlled runs reset gfxinfo before launch; no claim that its
aggregate jank percentage alone identifies the slow code.

## Trace the work

The perf variant alone is shell-profileable. Production has trace sections
for Home layout, app load/grid and wallpaper load, with balanced finally exits.
The normal release is not shell-profileable. Use the official
[Perfetto recorder](https://perfetto.dev/docs/quickstart/android-tracing), start
it before an explicit launch, and use the device-supported categories:

```bash
python3 record_android_trace --serial "$SONORA_TV" -n -t 15s -b 16mb \
  -a com.mitun.sonora sched freq idle am wm gfx view -o startup.perfetto-trace
```

Run a cold launch from a second shell after the recorder starts. Inspect
`Sonora.home.layout`, `Sonora.apps.load`, `Sonora.apps.grid`,
`Sonora.wallpaper.load`, thread scheduling and I/O. System-only traces can
still inspect the normal release, but may omit the app's custom sections.
Do not install a permanent service/receiver, flush caches, or reboot merely
to call a process-cold run a boot measurement.

## Actual power-on

ADB screen recording cannot observe anything before adbd and the video
encoder are available. Start an independent camera recording the TV before
power-on for the complete panel/boot/Home sequence. An existing HDMI capture
path is another option where hardware and HDCP permit it. No such hardware
has been established here. Do not promise a complete boot video from ADB.

The [Android startup guide](https://developer.android.com/topic/performance/issues/launch-time)
distinguishes initial display and fully drawn time. Sonora currently records
initial display and explicit loading sections; it does not yet report a
fully-drawn milestone.

## Wallpaper choices and cost

All five current location photographs are 1920×1080; together their JPEGs
occupy 3,168,363 bytes. They dominate the roughly 3.3 MB release APK. More
bundled photographs add most of their compressed file size to the download;
they need author/license credit and visual inspection on a large TV. Lower
JPEG quality could save bytes but is not a free quality improvement. None
were recompressed or removed in this work.

The existing explicit photo picker offers more owner-supplied choices without
adding APK photos. System providers decide what that picker can show; Sonora
does not start an online gallery or silently fetch wallpaper packs. A future
online source needs explicit product/privacy decisions before implementation.
The current previews cover bundled scenes, not an in-app custom-photo gallery.

Current source has app-derived colour in AppIconView tiles. HeroBackgroundView
draws the location photo and a top scrim; it does not paint the focused app's
colour across the Hero. The inherited claim that this wash already exists is
incorrect. A new original atmosphere remains a design task, with a LOW answer
and measured cost required; it was not silently added during startup fixes.
