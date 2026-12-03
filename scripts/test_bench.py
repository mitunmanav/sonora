import contextlib
import io
import json
from pathlib import Path
import tempfile
import unittest

import bench


class EvidenceTest(unittest.TestCase):
    def test_focused_component_ignores_background_window(self):
        dump = ("  mCurrentFocus=Window{ab u0 com.other/.Main}\n"
                "  mFocusedApp=ActivityRecord{cd u0 com.mitun.sonora/.HomeActivity t4}")
        self.assertEqual(bench.focused_component(dump), "com.other/com.other.Main")
        self.assertIsNone(bench.focused_component("  mCurrentFocus=null"))

    def test_cold_launch_requires_positive_first_frame(self):
        self.assertEqual(bench.cold_time("Status: ok\nLaunchState: COLD\nTotalTime: 273\n"), 273)
        for dump in ("Status: ok\nTotalTime: 0\n",
                     "Status: ok\nLaunchState: WARM\nTotalTime: 273\n",
                     "Error: Activity not started\nTotalTime: 273\n"):
            with self.subTest(dump=dump), self.assertRaises(ValueError):
                bench.cold_time(dump)

    def test_unavailable_frame_counter_is_not_zero(self):
        self.assertIsNone(bench.frame_metrics("Total frames rendered: 120\n")["deadline_misses"])
        with self.assertRaises(ValueError):
            bench.frame_metrics("Total frames rendered: 1\nNumber Frame deadline missed: 2\n")

    def test_android_percentiles_have_attached_units(self):
        dump = ("Total frames rendered: 120\n99th percentile: 27ms\n"
                "90th gpu percentile: 4950ms\n")
        metrics = bench.frame_metrics(dump)
        self.assertEqual(metrics["p99_ms"], 27)
        self.assertIsNone(metrics["gpu_p90_ms"])

    def test_block_median_uses_slot_medians(self):
        self.assertEqual(bench.block_order(["A", "B", "B", "A"]), "ABBA")
        with self.assertRaises(ValueError):
            bench.block_order(["A", "A", "B", "B"])
        self.assertEqual(bench.metric_spread([30, None, 10, 20]), (3, 20, 10, 30))
        self.assertEqual(bench.metric_spread([None]), (0, None, None, None))

    def test_idle_cpu_excludes_the_initial_top_sample(self):
        report = ("PID USER PR NI VIRT RES SHR S[%CPU] %MEM TIME+ ARGS\n"
                  "123 u0_a99 10 -10 1G 110M 80M S 67.0 5.1 00:05 home\n"
                  "PID USER PR NI VIRT RES SHR S[%CPU] %MEM TIME+ ARGS\n"
                  "123 u0_a99 10 -10 1G 110M 80M S 0.2 5.1 00:05 home\n")
        self.assertEqual(bench.idle_cpu(report, "123"), [0.2])

    def test_video_surface_presentation_ignores_pending_frames(self):
        dump = ("16683350\n0 0 0\n7039741645000 7039732559346 7039741645000\n"
                "7039774978000 9223372036854775807 7039774978000\n")
        self.assertEqual(bench.latest_present_ns(dump), 7039732559346)
        self.assertEqual(bench.latest_present_ns("16683350\n0 0 0\n"), 0)


class ComparePipelineTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.slots = []
        for slot, side in enumerate("ABBA", 1):
            root = Path(self.tmp.name, str(slot))
            root.mkdir()
            self.slots.append(root)
            config = {"serial": "test-tv", "profile": "default", "block": "test",
                      "side": side, "slot": slot, "workloads": ["vertical"], "trials": 2,
                      "skip_idle": True, "app": []}
            (root / "run.json").write_text(json.dumps(config))
            (root / "apk-sha256.txt").write_text(f"hash-{side}  /app.apk\n")
            (root / "animator_duration_scale.txt").write_text("1.0\n")
            self.write_rows(root, ["vertical-01", "vertical-02"])

    @staticmethod
    def write_rows(root, names):
        rows = [{"sample": name, "status": "ok", "frames": 12, "p99_ms": 10} for name in names]
        rows.append({"sample": "run", "status": "ok"})
        (root / "results.jsonl").write_text("".join(json.dumps(row) + "\n" for row in rows))

    def test_complete_block_compares_and_missing_trial_never_prints_a_partial_report(self):
        report = io.StringIO()
        with contextlib.redirect_stdout(report):
            bench.compare(self.slots)
        self.assertIn("p99_ms,4,10", report.getvalue())
        self.write_rows(self.slots[-1], ["vertical-01"])
        report = io.StringIO()
        with contextlib.redirect_stdout(report), self.assertRaisesRegex(ValueError, "vertical-02"):
            bench.compare(self.slots)
        self.assertEqual("", report.getvalue())

    def test_duplicate_sample_cannot_bias_comparison(self):
        self.write_rows(self.slots[1], ["vertical-01", "vertical-01", "vertical-02"])
        with self.assertRaisesRegex(ValueError, "Duplicate sample"):
            bench.compare(self.slots)

    def test_changed_animation_scale_rejects_comparison(self):
        (self.slots[-1] / "animator_duration_scale.txt").write_text("0.0\n")
        with self.assertRaisesRegex(ValueError, "animator_duration_scale"):
            bench.compare(self.slots)

    def test_strict_requires_hardware_evidence(self):
        with self.assertRaisesRegex(ValueError, "Missing device evidence"):
            bench.compare(self.slots, strict=True)


    def test_strict_replay_matches_raw_counters_and_rejects_altered_summaries(self):
        for root in self.slots:
            for name in bench.DEVICE_EVIDENCE:
                value = "16683350" if name == "display-refresh-ns" else "same"
                (root / (name + ".txt")).write_text(value + "\n")
            for row in ("vertical-01", "vertical-02"):
                capture = root / row
                capture.mkdir()
                (capture / "frames.txt").write_text(
                    "Total frames rendered: 12\n99th percentile: 10ms\n"
                    "Number Frame deadline missed: 0\n"
                )
                for shot in ("start.png", "end.png"):
                    (capture / shot).write_bytes(b"\x89PNG\r\n\x1a\n")
            results = root / "results.jsonl"
            results.write_text(results.read_text().replace('"frames": 12',
                                                           '"frames": 12, "deadline_misses": 0'))
        with contextlib.redirect_stdout(io.StringIO()) as report:
            bench.compare(self.slots, strict=True)
        self.assertIn("p99_ms,4,10", report.getvalue())
        summary = self.slots[0] / "results.jsonl"
        summary.write_text(summary.read_text().replace('"p99_ms": 10', '"p99_ms": 1'))
        with contextlib.redirect_stdout(io.StringIO()) as report:
            with self.assertRaisesRegex(ValueError, "matching raw p99_ms"):
                bench.compare(self.slots, strict=True)
        self.assertEqual("", report.getvalue())


if __name__ == "__main__":
    unittest.main()
