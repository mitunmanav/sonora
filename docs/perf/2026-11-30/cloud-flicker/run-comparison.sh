#!/usr/bin/env bash
set -euo pipefail
cd /mnt/d/Workspaces/projects/sonora
export PATH="$PWD/.scratch/startup-tools:$PATH" SONORA_TV=192.168.68.104:5555 TRIALS=2
source scripts/tv.sh
out=.scratch/cloud-flicker-2026-11-30
restore() {
  tv shell am force-stop com.gathin.tvhome
  tv shell pm disable-user --user 0 com.gathin.tvhome
  tv shell am start -n com.mitun.sonora/.HomeActivity
}
trap restore EXIT
tv shell am force-stop com.mitun.sonora
tv shell pm enable --user 0 com.gathin.tvhome
tv shell cmd package compile -m speed -f com.gathin.tvhome
tv shell pm path com.gathin.tvhome > "$out/cleanyourtv-apk-path.txt"
remote=$(tr -d '\r\n' < "$out/cleanyourtv-apk-path.txt")
tv pull "${remote#package:}" "$out/cleanyourtv.apk"
for slot in B1 B2; do
  tv shell dumpsys thermalservice > "$out/$slot-thermal-before.txt"
  bash docs/perf/2026-11-28/run.sh com.gathin.tvhome/.MainActivity "$out/$slot" > "$out/$slot.log" 2>&1
  tv shell dumpsys thermalservice > "$out/$slot-thermal-after.txt"
done
restore
tv shell dumpsys thermalservice > "$out/A2-thermal-before.txt"
bash docs/perf/2026-11-28/run.sh com.mitun.sonora/.HomeActivity "$out/A2" > "$out/A2.log" 2>&1
tv shell dumpsys thermalservice > "$out/A2-thermal-after.txt"
