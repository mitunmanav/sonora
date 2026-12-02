import contextlib
import io
import unittest
from unittest.mock import patch

import verify


class VerifyTest(unittest.TestCase):
    def test_quick_targets_only_the_named_jvm_suite(self):
        with patch("verify.run", return_value=0) as run:
            self.assertEqual(0, verify.main(["quick", "app", "com.mitun.sonora.GridTest"]))
        run.assert_called_once_with(
            ["./gradlew", ":app:testDebugUnitTest", "--tests", "com.mitun.sonora.GridTest"]
        )

    def test_quick_scripts_runs_only_the_named_file(self):
        with patch("verify.run", return_value=0) as run:
            self.assertEqual(0, verify.main(["quick", "scripts", "test_deploy.py"]))
        run.assert_called_once_with(verify.python_tests("test_deploy.py"))

    def test_invalid_quick_target_never_starts_a_command(self):
        with patch("verify.run") as run, contextlib.redirect_stderr(io.StringIO()):
            with self.assertRaises(SystemExit) as error:
                verify.main(["quick", "scripts", "../test_deploy.py"])
        self.assertEqual(2, error.exception.code)
        run.assert_not_called()

    def test_medium_runs_both_jvm_suites_and_host_scripts(self):
        with patch("verify.run", return_value=0) as run:
            self.assertEqual(0, verify.main(["medium"]))
        self.assertEqual(
            [
                ["./gradlew", ":app:testDebugUnitTest", ":files-core:testDebugUnitTest"],
                verify.python_tests("test_*.py"),
            ],
            [call.args[0] for call in run.call_args_list],
        )

    def test_full_adds_release_and_test_apk_builds_but_no_device_commands(self):
        report = io.StringIO()
        with patch("verify.run", return_value=0) as run, contextlib.redirect_stdout(report):
            self.assertEqual(0, verify.main(["full"]))
        self.assertEqual(
            [
                "./gradlew",
                ":app:testDebugUnitTest",
                ":files-core:testDebugUnitTest",
                ":app:assembleRelease",
                ":files:assembleRelease",
                ":app:assembleDebugAndroidTest",
            ],
            run.call_args_list[0].args[0],
        )
        self.assertEqual(2, run.call_count)
        self.assertIn("Device checks not run", report.getvalue())

    def test_medium_reports_failure_but_still_runs_independent_script_suite(self):
        with patch("verify.run", side_effect=[7, 0]) as run:
            self.assertEqual(7, verify.main(["medium"]))
        self.assertEqual(2, run.call_count)

    def test_full_returns_failure_from_script_suite(self):
        with patch("verify.run", side_effect=[0, 3]), contextlib.redirect_stdout(io.StringIO()):
            self.assertEqual(3, verify.main(["full"]))


if __name__ == "__main__":
    unittest.main()
