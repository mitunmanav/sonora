"""Deployment must never install a stale APK after a failed build."""
from pathlib import Path
import shutil
import subprocess
import tempfile
import unittest


class DeployTest(unittest.TestCase):
    def run_deploy(self, build_status):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            (root / "scripts").mkdir()
            shutil.copyfile(Path(__file__).with_name("deploy.sh"), root / "scripts/deploy.sh")
            (root / "scripts/tv.sh").write_text(
                'tv() { echo "$*" >> tv.log; }\n', encoding="utf-8")
            gradle = root / "gradlew"
            gradle.write_text(f"#!/bin/bash\necho build-diagnostic\nexit {build_status}\n",
                              encoding="utf-8")
            gradle.chmod(0o755)
            result = subprocess.run(["bash", "scripts/deploy.sh"], cwd=root,
                                    capture_output=True, text=True)
            log = root / "tv.log"
            return result, log.read_text() if log.exists() else ""

    def test_failed_build_cannot_touch_tv(self):
        result, log = self.run_deploy(42)
        self.assertEqual(result.returncode, 42, result.stdout + result.stderr)
        self.assertEqual(log, "")
        self.assertIn("build-diagnostic", result.stdout)

    def test_success_still_installs_compiles_and_launches(self):
        result, log = self.run_deploy(0)
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertIn("install -r -t app/build/outputs/apk/perf/app-perf.apk", log)
        self.assertIn("shell cmd package compile -m speed -f com.mitun.sonora", log)
        self.assertIn("shell am start -n com.mitun.sonora/.HomeActivity", log)


if __name__ == "__main__":
    unittest.main()
