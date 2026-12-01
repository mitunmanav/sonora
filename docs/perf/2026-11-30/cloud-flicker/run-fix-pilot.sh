#!/usr/bin/env bash
set -euo pipefail
cd /mnt/d/Workspaces/projects/sonora
export PATH="$PWD/.scratch/startup-tools:$PATH" SONORA_TV=192.168.68.104:5555 TRIALS=2 WORKLOADS=vertical
source scripts/tv.sh
out=.scratch/cloud-flicker-2026-11-30
restore() {
  tv install --no-streaming -r "$out/sonora-before.apk"
  tv shell cmd package compile -m speed -f com.mitun.sonora
  tv shell am start -n com.mitun.sonora/.HomeActivity
}
trap restore EXIT
verify() {
  local slot=$1 expected=$2 remote
  remote=$(tv shell pm path com.mitun.sonora | tr -d '\r\n')
  tv pull "${remote#package:}" "$out/$slot-installed.apk"
  sha256sum "$out/$slot-installed.apk" > "$out/$slot-apk.sha256"
  cmp "$expected" "$out/$slot-installed.apk"
}
for slot in C1 C2; do
  verify "$slot" "$out/sonora-candidate.apk"
  tv shell dumpsys thermalservice > "$out/$slot-thermal-before.txt"
  bash docs/perf/2026-11-28/run.sh com.mitun.sonora/.HomeActivity "$out/$slot" > "$out/$slot.log" 2>&1
  tv shell dumpsys meminfo com.mitun.sonora > "$out/$slot-post-vertical-memory.txt"
  tv shell dumpsys thermalservice > "$out/$slot-thermal-after.txt"
done
restore
verify A3 "$out/sonora-before.apk"
tv shell dumpsys thermalservice > "$out/A3-thermal-before.txt"
bash docs/perf/2026-11-28/run.sh com.mitun.sonora/.HomeActivity "$out/A3" > "$out/A3.log" 2>&1
tv shell dumpsys meminfo com.mitun.sonora > "$out/A3-post-vertical-memory.txt"
tv shell dumpsys thermalservice > "$out/A3-thermal-after.txt"
