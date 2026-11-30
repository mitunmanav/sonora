import json
import re
import statistics
from pathlib import Path

root = Path(__file__).parent

def number(path, label):
    match = re.search(r'^\s*' + re.escape(label) + r':\s*(\d+)', path.read_text(), re.M)
    if not match:
        raise ValueError(f'Incomplete/missing {label}: {path}')
    return int(match[1])

result = {}
for name, slots in {'Sonora before alignment': ['A1', 'A2'], 'Clean Your TV': ['B1', 'B2']}.items():
    report = {}
    for workload in ('mixed', 'horizontal', 'vertical'):
        paths = [root / slot / f'{trial}-{workload}.frames.txt' for slot in slots for trial in (1, 2)]
        frames = [number(path, 'Total frames rendered') for path in paths]
        misses = [number(path, 'Number Frame deadline missed') for path in paths]
        p99 = [number(path, '99th percentile') for path in paths]
        report[workload] = {'frames': sum(frames), 'misses': sum(misses),
                            'miss_pct': round(sum(misses) * 100 / sum(frames), 3),
                            'p99_ms_median': statistics.median(p99), 'p99_ms_range': [min(p99), max(p99)],
                            'trials': len(paths)}
    for state in ('idle', 'after'):
        paths = [root / slot / f'{trial}-mixed.{state}.txt' for slot in slots for trial in (1, 2)]
        report[state] = {}
        for label in ('TOTAL PSS', 'Graphics', 'Java Heap', 'Native Heap'):
            values = [number(path, label) / 1024 for path in paths]
            report[state][label] = {'median_mib': round(statistics.median(values), 2),
                                    'range_mib': [round(min(values), 2), round(max(values), 2)]}
    result[name] = report
for name, slots in {'Alignment pilot baseline': ['A2', 'A3'],
                    'Alignment pilot candidate': ['C1', 'C2']}.items():
    paths = [root / slot / f'{trial}-vertical.frames.txt' for slot in slots for trial in (1, 2)]
    frames = [number(path, 'Total frames rendered') for path in paths]
    misses = [number(path, 'Number Frame deadline missed') for path in paths]
    p99 = [number(path, '99th percentile') for path in paths]
    result[name] = {'frames': sum(frames), 'misses': sum(misses),
                    'miss_pct': round(sum(misses) * 100 / sum(frames), 3),
                    'p99_trials_ms': p99, 'p99_median_ms': statistics.median(p99),
                    'p99_slot_medians_ms': [statistics.median(p99[:2]), statistics.median(p99[2:])],
                    'trials': len(paths)}
result['Post-vertical PSS MiB'] = {slot: round(number(root / f'{slot}-post-vertical-memory.txt', 'TOTAL PSS') / 1024, 2)
                                  for slot in ('C1', 'C2', 'A3')}
print(json.dumps(result, indent=2))
