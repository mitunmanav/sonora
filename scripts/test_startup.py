import unittest
import json
from pathlib import Path
import subprocess
import tempfile
from unittest.mock import MagicMock, patch

from startup import launch_command, main


class StartupTest(unittest.TestCase):
    def test_observation_never_launches(self):
        self.assertIsNone(launch_command("observe"))

    def test_only_cold_force_stops(self):
        self.assertIn("-S", launch_command("cold"))
        self.assertNotIn("-S", launch_command("resume"))

    def test_launches_only_explicit_sonora_home(self):
        for mode in ("cold", "resume"):
            command = launch_command(mode)
            self.assertEqual(command[-2:], ["-n", "com.mitun.sonora/.HomeActivity"])
            self.assertNotIn("android.intent.category.HOME", command)

    def test_another_app_with_focus_blocks_control_and_leaves_failure_evidence(self):
        with tempfile.TemporaryDirectory() as folder:
            output = Path(folder) / "evidence"
            replies = [subprocess.CompletedProcess([], 0, text, "") for text in
                       ("boot-123", "123.0 456.0", "mCurrentFocus=Window{other/Miracast}")]
            with patch("sys.argv", ["startup.py", "cold", "--device", "fixture", "--output", str(output)]), \
                    patch("startup.subprocess.run", side_effect=replies) as commands:
                self.assertEqual(main(), 1)
            self.assertFalse(json.loads((output / "evidence.json").read_text())["complete"])
            self.assertFalse(any("am" in call.args[0] for call in commands.call_args_list))

    def test_disconnection_is_incomplete_evidence(self):
        with tempfile.TemporaryDirectory() as folder:
            output = Path(folder) / "evidence"
            with patch("sys.argv", ["startup.py", "observe", "--device", "fixture", "--output", str(output)]), \
                    patch("startup.subprocess.run", side_effect=subprocess.TimeoutExpired("adb", 15)):
                self.assertEqual(main(), 1)
            self.assertFalse(json.loads((output / "evidence.json").read_text())["complete"])

    def test_video_streams_to_absolute_local_path_before_device_cleanup(self):
        def adb(command, **kwargs):
            if "exec-out" in command:
                kwargs["stdout"].write(b"captured-video")
                return subprocess.CompletedProcess(command, 0, None, b"")
            text = ""
            if "window" in command:
                text = "mCurrentFocus=Window{com.mitun.sonora/.HomeActivity}"
            elif "start" in command:
                text = "Status: ok"
            elif "/proc/sys/kernel/random/boot_id" in command:
                text = "same-boot"
            return subprocess.CompletedProcess(command, 0, text, "")

        with tempfile.TemporaryDirectory() as folder:
            output = Path(folder) / "absolute-output"
            recorder = MagicMock()
            recorder.poll.side_effect = [None, 0]
            recorder.communicate.return_value = (b"", b"")
            recorder.returncode = 0
            with patch("sys.argv", ["startup.py", "cold", "--device", "fixture", "--video",
                                    "--output", str(output)]), \
                    patch("startup.subprocess.run", side_effect=adb) as commands, \
                    patch("startup.subprocess.Popen", return_value=recorder), \
                    patch("startup.time.sleep"):
                self.assertEqual(main(), 0)
            self.assertEqual((output / "startup.mp4").read_bytes(), b"captured-video")
            all_commands = [call.args[0] for call in commands.call_args_list]
            pull = next(i for i, command in enumerate(all_commands) if "exec-out" in command)
            cleanup = next(i for i, command in enumerate(all_commands) if "rm" in command)
            self.assertLess(pull, cleanup)


if __name__ == "__main__":
    unittest.main()
