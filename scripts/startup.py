#!/usr/bin/env python3
"""Bounded startup evidence, run on Linux/WSL. Never sends remote keys or reboots."""
import argparse
import datetime
import json
import os
from pathlib import Path
import subprocess
import sys
import time

PACKAGE = "com.mitun.sonora"
COMPONENT = PACKAGE + "/.HomeActivity"


def launch_command(mode):
    if mode == "observe":
        return None
    # No HOME category: two launches cannot accidentally invoke the app switcher.
    return ["am", "start", *(["-S"] if mode == "cold" else []), "-W", "-n", COMPONENT]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("mode", choices=("cold", "resume", "observe"))
    parser.add_argument("--device", default=os.environ.get("SONORA_TV"))
    parser.add_argument("--adb", default="adb")
    parser.add_argument("--output", type=Path, required=True)
    parser.add_argument("--video", action="store_true", help="Adds recording overhead; omit for timing runs")
    parser.add_argument("--seconds", type=int, default=12, choices=range(5, 31), metavar="5..30")
    args = parser.parse_args()
    if sys.platform != "linux":
        parser.error("Run in Linux or WSL")
    if not args.device:
        parser.error("Set SONORA_TV or pass --device")
    args.output.mkdir(parents=True, exist_ok=False)
    adb = [args.adb, "-s", args.device]
    evidence = {"mode": args.mode, "video": args.video,
                "utc": datetime.datetime.now(datetime.timezone.utc).isoformat(),
                "note": "Process-cold does not flush storage caches and is not device boot."}

    def run(name, command, timeout=15):
        result = subprocess.run(adb + command, capture_output=True, text=True, timeout=timeout)
        (args.output / (name + ".txt")).write_text(result.stdout + result.stderr)
        if result.returncode:
            raise RuntimeError(f"{name} failed ({result.returncode}); see its evidence file")
        return result.stdout.strip()

    recorder = None
    remote = "/sdcard/sonora-startup-" + str(time.time_ns()) + ".mp4"
    try:
        evidence["boot_id_before"] = run("boot-id-before", ["shell", "cat", "/proc/sys/kernel/random/boot_id"])
        run("uptime-before", ["shell", "cat", "/proc/uptime"])
        focus = run("window-before", ["shell", "dumpsys", "window"])
        if args.mode != "observe" and not any(PACKAGE + "/" in line for line in focus.splitlines()
                                              if "mCurrentFocus=" in line):
            raise RuntimeError("Sonora must have focus before a controlled launch")
        run("process-before", ["shell", "ps", "-A"])
        if args.mode != "observe":
            run("reset-frames", ["shell", "dumpsys", "gfxinfo", PACKAGE, "reset"])
        if args.video:
            recorder = subprocess.Popen(adb + ["shell", "screenrecord", "--time-limit", str(args.seconds),
                                               "--size", "1280x720", remote],
                                        stdout=subprocess.PIPE, stderr=subprocess.PIPE)
            time.sleep(.5)
            if recorder.poll() is not None:
                raise RuntimeError("screenrecord failed before launch")
        command = launch_command(args.mode)
        if command:
            launch = run("launch", ["shell"] + command, timeout=30)
            if "Status: ok" not in launch:
                raise RuntimeError("Activity manager did not confirm launch; see launch.txt")
        if recorder:
            stdout, stderr = recorder.communicate(timeout=args.seconds + 10)
            (args.output / "screenrecord.txt").write_bytes(stdout + stderr)
            if recorder.returncode:
                raise RuntimeError("screenrecord failed; video may be incomplete")
            # Stream into a local file: Windows adb cannot resolve WSL /mnt paths.
            video = args.output / "startup.mp4"
            with video.open("wb") as stream:
                pulled = subprocess.run(adb + ["exec-out", "cat", remote], stdout=stream,
                                        stderr=subprocess.PIPE, timeout=30)
            (args.output / "pull-video.txt").write_bytes(pulled.stderr)
            if pulled.returncode or not video.stat().st_size:
                raise RuntimeError("Video pull failed; device video was retained")
            run("remove-device-video", ["shell", "rm", remote])
        else:
            time.sleep(args.seconds)
        evidence["boot_id_after"] = run("boot-id-after", ["shell", "cat", "/proc/sys/kernel/random/boot_id"])
        evidence["boot_changed"] = evidence["boot_id_before"] != evidence["boot_id_after"]
        run("uptime-after", ["shell", "cat", "/proc/uptime"])
        run("process-after", ["shell", "ps", "-A"])
        run("frames", ["shell", "dumpsys", "gfxinfo", PACKAGE])
        run("memory", ["shell", "dumpsys", "meminfo", PACKAGE])
        run("window-after", ["shell", "dumpsys", "window"])
        evidence["complete"] = True
    except (OSError, subprocess.TimeoutExpired, RuntimeError) as failure:
        evidence["error"] = str(failure)
        evidence["complete"] = False
        print(failure, file=sys.stderr)
    finally:
        if recorder and recorder.poll() is None:
            # The device recorder has its own time limit even if ADB disconnects.
            recorder.kill()
            recorder.communicate(timeout=5)
        (args.output / "evidence.json").write_text(json.dumps(evidence, indent=2) + "\n")
    return 0 if evidence["complete"] else 1


if __name__ == "__main__":
    sys.exit(main())
