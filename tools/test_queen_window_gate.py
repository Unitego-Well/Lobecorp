import json
import tempfile
import unittest
from pathlib import Path

from queen_window_gate import SCENARIO, evaluate, metrics


class QueenWindowGateTest(unittest.TestCase):
    def test_boundaries_use_nanoseconds(self):
        self.assertTrue(metrics([45_000_000, 50_000_000], 0, 2)['passed'])
        self.assertFalse(metrics([45_000_000, 39_999_999], 0, 2)['passed'])
        self.assertFalse(metrics([50_000_001, 50_000_000], 0, 2)['passed'])

    def test_nearest_rank_and_transition(self):
        values = [10_000_000] * 20 + [20_000_000, 20_000_000]
        self.assertTrue(metrics(values, 0, 21)['passed'])
        self.assertFalse(metrics(values, 20, 22)['passed'])
        self.assertFalse(metrics(values, 0, 20)['over_50ms'])
        with self.assertRaises(ValueError):
            metrics(values, 0, 1)

    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.root = Path(temp.name)
        self.frames = dict(metric='client.frame.interval', unit='ns', phase='MEASURE', dropped=0, values=[10_000_000] * 100)
        self.samples = []
        for tick in [16, 36, 50, 60, 72, 90, 120, 135, 165, 180]:
            route = {50: 'MAXIMIZED', 60: 'COMPOSITE', 72: 'SUSPENDED'}.get(tick, 'NATIVE')
            presented = route == 'NATIVE' and tick < 165
            count = {135: 1, 165: 1, 180: 0}.get(tick, 2)
            lines = {16: 2, 36: 5, 135: 3, 165: 0}.get(tick, 7)
            self.samples.append(dict(tick=tick, requestedRoute=route, presented=presented, nativeWindows=int(presented),
                                     outsideInk=20, layers=[dict(queenId=owner, lines=lines) for owner in range(count)]))

    def evaluate(self, count=100, diagnostic=False):
        def write(name, value):
            path = self.root / name
            path.parent.mkdir(exist_ok=True, parents=True)
            path.write_text(json.dumps(value), encoding='utf-8')

        values = self.frames['values']
        scenario = dict(id=SCENARIO, status='PASSED', workloadCorrect=True,
                        phases=[dict(phase='MEASURE', durationTicks=181, outcome='completed')],
                        metrics=[dict(name=self.frames['metric'], phase='MEASURE', count=count, dropped=0,
                                      min=min(values), max=max(values))])
        write('summary.json', dict(scenarios=[scenario]))
        write('artifacts/custom/queen-windows.json', dict(dualFrames=50, steadyStartFrame=55, steadyEndFrame=70,
                                                        samples=self.samples, readyWorldDiagnostic=diagnostic))
        write(f'artifacts/samples/{SCENARIO}.jsonl', self.frames)
        return evaluate(self.root)

    def test_full_measurement_includes_gaps_and_last_frame(self):
        self.assertTrue(self.evaluate()['passed'])
        for index in (0, 52, 99):
            self.frames['values'][index] = 50_000_001
            result = self.evaluate()
            self.assertFalse(result['passed'])
            self.assertEqual([index], result['all']['spike_indices'])
            self.frames['values'][index] = 10_000_000

    def test_incomplete_and_dropped_frames_fail(self):
        with self.assertRaises(ValueError):
            self.evaluate(101)
        self.frames['dropped'] = 1
        with self.assertRaises(ValueError):
            self.evaluate()

    def test_diagnostic_cannot_pass_as_primary(self):
        result = self.evaluate(diagnostic=True)
        self.assertTrue(result['meets_thresholds'])
        self.assertFalse(result['passed'])

    def test_invalid_workload_fails(self):
        self.samples[5]['layers'][0]['lines'] = 6
        with self.assertRaises(ValueError):
            self.evaluate()
        self.samples[5]['layers'][0]['lines'] = 7
        self.samples[5]['nativeWindows'] = 2
        with self.assertRaises(ValueError):
            self.evaluate()
        self.samples.pop(5)
        with self.assertRaises(ValueError):
            self.evaluate()


if __name__ == '__main__':
    unittest.main()
