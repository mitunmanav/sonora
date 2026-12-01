import os
from pathlib import Path
import subprocess
import sys
import time

os.chdir('/mnt/d/Workspaces/projects/sonora')
os.environ['PATH'] = str(Path('.scratch/startup-tools').resolve()) + ':' + os.environ['PATH']
label = sys.argv[1]
base = Path('.scratch/cloud-flicker-2026-11-30')
adb = ['.scratch/startup-tools/adb', '-s', '192.168.68.104:5555']
subprocess.run(adb + ['shell', 'am', 'start', '-W', '-n', 'com.mitun.sonora/.HomeActivity'], check=True)
time.sleep(6)
log = base / f'{label}-trace-record.txt'
with log.open('w') as stream:
    recorder = subprocess.Popen([sys.executable, '-u', '.scratch/startup-tools/record_android_trace',
                                  '--serial', '192.168.68.104:5555', '-n', '-t', '20s', '-b', '16mb',
                                  '-a', 'com.mitun.sonora', 'sched', 'freq', 'idle', 'am', 'wm', 'gfx', 'view',
                                  '-o', str(base / f'{label}.perfetto-trace')], stdout=stream, stderr=subprocess.STDOUT)
    for _ in range(100):
        if 'Trace started.' in log.read_text():
            break
        if recorder.poll() is not None:
            raise RuntimeError('Trace recorder stopped before start')
        time.sleep(.1)
    else:
        raise RuntimeError('Trace did not start')
    script = '''for key in 20 19 20 19 20 19 20 19; do
focus=$(dumpsys window | grep mCurrentFocus=)
case "$focus" in *com.mitun.sonora/com.mitun.sonora.HomeActivity*) ;; *) echo "ABORT $focus"; exit 3;; esac
echo "$key $(cat /proc/uptime)"
input keyevent "$key"
sleep .45
done'''
    keys = subprocess.run(adb + ['shell', script], capture_output=True, timeout=30)
    (base / f'{label}-key-times.txt').write_bytes(keys.stdout + keys.stderr)
    code = recorder.wait(timeout=35)
    if code or keys.returncode or not (base / f'{label}.perfetto-trace').is_file():
        raise RuntimeError('Trace or guarded input failed')
print('Captured', label)
