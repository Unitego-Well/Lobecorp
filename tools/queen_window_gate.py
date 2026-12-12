import argparse
import json
from pathlib import Path


SCENARIO = 'lobecorp.queen-windows'
JITTER_NS = 5_000_000
LIMIT_NS = 50_000_000


def metrics(values, start, end):
    if not 0 <= start < end <= len(values) or end - start < 2:
        raise ValueError('incomplete frame range')
    frames = values[start:end]
    changes = sorted(abs(values[index] - values[index - 1]) for index in range(max(1, start), end))
    jitter = changes[(95 * len(changes) + 99) // 100 - 1]
    spikes = [index for index in range(start, end) if values[index] > LIMIT_NS]
    return {
        'frames': len(frames), 'fps': round(len(frames) * 1e9 / sum(frames), 2),
        'adjacent_p95_ms': jitter / 1e6, 'max_ms': max(frames) / 1e6,
        'over_50ms': len(spikes), 'spike_indices': spikes,
        'passed': jitter <= JITTER_NS and not spikes,
    }


def evaluate(root):
    def load(name):
        return json.loads((root / name).read_text(encoding='utf-8'))

    summary = load('summary.json')
    selected = [row for row in summary['scenarios'] if row['status'] != 'SKIPPED']
    if (len(selected) != 1 or selected[0]['id'] != SCENARIO or selected[0]['status'] != 'PASSED'
            or selected[0]['workloadCorrect'] is not True):
        raise ValueError('expected one successful dual-queen workload')
    phases = [phase for phase in selected[0]['phases'] if phase['phase'] == 'MEASURE']
    if len(phases) != 1 or phases[0]['durationTicks'] != 181 or phases[0]['outcome'] != 'completed':
        raise ValueError('incomplete measurement')
    report = load('artifacts/custom/queen-windows.json')
    if [sample['tick'] for sample in report['samples']] != [16, 36, 50, 60, 72, 90, 120, 135, 165, 180]:
        raise ValueError('missing, reordered or duplicated checkpoints')
    checks = {sample['tick']: sample for sample in report['samples']}
    if any(sample['nativeWindows'] not in (0, 1) for sample in checks.values()):
        raise ValueError('multiple native windows')
    owners = {layer['queenId'] for layer in checks[16]['layers']}
    if len(owners) != 2 or checks[120]['outsideInk'] <= 0:
        raise ValueError('missing dual-queen overflow')
    for tick, route in [(16, 'NATIVE'), (36, 'NATIVE'), (50, 'MAXIMIZED'), (60, 'COMPOSITE'),
                        (72, 'SUSPENDED'), (90, 'NATIVE'), (120, 'NATIVE')]:
        sample = checks[tick]
        lines = {16: 2, 36: 5}.get(tick, 7)
        if (sample['requestedRoute'] != route or [layer['lines'] for layer in sample['layers']] != [lines, lines]
                or {layer['queenId'] for layer in sample['layers']} != owners):
            raise ValueError(f'wrong workload at tick {tick}')
        if sample['nativeWindows'] != int(route == 'NATIVE') or sample['presented'] != (route == 'NATIVE'):
            raise ValueError(f'wrong presentation at tick {tick}')
    if (len(checks[135]['layers']) != 1 or checks[135]['layers'][0]['queenId'] not in owners
            or checks[135]['layers'][0]['lines'] <= 0 or checks[165]['presented']
            or [layer['lines'] for layer in checks[165]['layers']] != [0]
            or checks[180]['layers'] or checks[180]['nativeWindows'] or checks[180]['presented']):
        raise ValueError('missing dismissal or cleanup')
    path = root / 'artifacts/samples' / (SCENARIO + '.jsonl')
    samples = [json.loads(line) for line in path.read_text(encoding='utf-8').splitlines() if line.strip()]
    rows = [row for row in samples if row['metric'] == 'client.frame.interval' and row['phase'] == 'MEASURE']
    if len(rows) != 1 or rows[0]['unit'] != 'ns' or rows[0]['dropped'] != 0:
        raise ValueError('missing, duplicated or dropped frame samples')
    values = rows[0]['values']
    if not values or any(type(value) is not int or value <= 0 for value in values):
        raise ValueError('invalid frame interval')
    metrics_rows = [row for row in selected[0]['metrics'] if row['name'] == 'client.frame.interval' and row['phase'] == 'MEASURE']
    if (len(metrics_rows) != 1 or metrics_rows[0]['count'] != len(values) or metrics_rows[0]['dropped'] != 0
            or metrics_rows[0]['max'] != max(values) or metrics_rows[0]['min'] != min(values)):
        raise ValueError('frame samples disagree with summary')
    dual = report['dualFrames']
    start, end = report['steadyStartFrame'], report['steadyEndFrame']
    if not 0 < dual <= start < end < len(values):
        raise ValueError('invalid phase boundaries')
    result = {
        'all': metrics(values, 0, len(values)), 'first_and_switch': metrics(values, 0, dual),
        'sustained': metrics(values, start, end), 'dismissal': metrics(values, end, len(values)),
    }
    result['meets_thresholds'] = all(part['passed'] for part in result.values())
    result['ready_world_diagnostic'] = report.get('readyWorldDiagnostic', False)
    result['passed'] = result['meets_thresholds'] and result['ready_world_diagnostic'] is False
    return result


def main():
    parser = argparse.ArgumentParser(description='Dual-queen frame gate A (5 ms adjacent P95 / 50 ms maximum)')
    parser.add_argument('reports', type=Path, nargs='+')
    reports = parser.parse_args().reports
    passed = True
    for root in reports:
        try:
            result = evaluate(root)
        except (OSError, ValueError, KeyError, TypeError, IndexError) as error:
            result = {'passed': False, 'invalid': str(error)}
        print(json.dumps({'batch': root.parent.name, **result}, ensure_ascii=False))
        passed &= result['passed']
    return 0 if passed else 1


if __name__ == '__main__':
    raise SystemExit(main())
