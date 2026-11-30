"""One-device ABBA pilot; run in WSL with SONORA_TV set and reduced motion on."""
import hashlib
import json
import os
from pathlib import Path
import subprocess
import time

ROOT = Path(__file__).resolve().parents[2]
OUT = Path(__file__).with_name("evidence") / "reduced"
OUT.mkdir(parents=True, exist_ok=True)
ADB = ["adb", "-s", os.environ["SONORA_TV"]]
PKG = "com.mitun.sonora"


def adb(*args):
    return subprocess.check_output(ADB + list(args), timeout=30).decode().strip()


def ticks(pid):
    fields = adb("shell", "cat", f"/proc/{pid}/stat").rsplit(")", 1)[1].split()
    return int(fields[11]) + int(fields[12])


for slot, side in enumerate("ABBA", 1):
    apk = Path(f"/tmp/sonora-efficiency-{'baseline' if side == 'A' else 'candidate'}.apk")
    digest = hashlib.sha256(apk.read_bytes()).hexdigest()
    print(f"slot {slot}: {side} {digest[:12]}", flush=True)
    adb("install", "-r", "-t", str(apk))
    installed = adb("shell", "pm", "path", PKG).split(":", 1)[1]
    assert adb("shell", "sha256sum", installed).split()[0] == digest
    adb("shell", "cmd", "package", "compile", "-m", "speed", "-f", PKG)
    adb("shell", "am", "force-stop", PKG)
    adb("shell", "am", "start", "-W", "-n", PKG + "/.HomeActivity")
    time.sleep(3)
    subprocess.run(["bash", "-c", "source scripts/tv.sh; keys 19 19; "
                    "lit 1510 170 && keys 23"], cwd=ROOT, check=True)
    time.sleep(3)
    (OUT / f"saver-{slot}-{side}.png").write_bytes(
        subprocess.check_output(ADB + ["exec-out", "screencap", "-p"], timeout=15))
    adb("shell", "dumpsys", "gfxinfo", PKG, "reset")
    pid = adb("shell", "pidof", PKG)
    hz = int(adb("shell", "getconf", "CLK_TCK"))
    start = time.monotonic()
    before = ticks(pid)
    time.sleep(15)
    after = ticks(pid)
    elapsed = time.monotonic() - start
    assert adb("shell", "pidof", PKG) == pid
    assert f"{PKG}/{PKG}.HomeActivity" in adb("shell", "dumpsys", "window").split("mCurrentFocus=", 1)[1].splitlines()[0]
    memory = adb("shell", "dumpsys", "meminfo", PKG)
    gfx = adb("shell", "dumpsys", "gfxinfo", PKG)
    (OUT / f"memory-{slot}-{side}.txt").write_text(memory)
    (OUT / f"gfx-{slot}-{side}.txt").write_text(gfx)
    result = dict(slot=slot, side=side, apk=digest, seconds=elapsed,
                  cpu_ticks=after-before, ticks_per_second=hz,
                  cpu_percent_one_core=100*(after-before)/hz/elapsed)
    with (OUT / "saver-abba.jsonl").open("a") as output:
        output.write(json.dumps(result) + "\n")
    print(json.dumps(result), flush=True)
    subprocess.run(["bash", "-c", "source scripts/tv.sh; keys 4"], cwd=ROOT, check=True)
