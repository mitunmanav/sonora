#!/usr/bin/env python3
"""Run Sonora's host verification from any working directory."""

import argparse
from pathlib import Path
import re
import shlex
import subprocess
import sys

ROOT = Path(__file__).resolve().parents[1]
JAVA_SUITES = [":app:testDebugUnitTest", ":files-core:testDebugUnitTest"]
RELEASE_GATES = [":app:assembleRelease", ":files:assembleRelease", ":app:assembleDebugAndroidTest"]


def python_tests(pattern):
    return [sys.executable, "-m", "unittest", "discover", "-s", "scripts", "-p", pattern]


def run(command):
    print(f"+ {shlex.join(command)}", flush=True)
    try:
        return subprocess.run(command, cwd=ROOT, check=False).returncode
    except OSError as error:
        print(f"Could not start {command[0]}: {error}", file=sys.stderr)
        return 1


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__)
    phases = parser.add_subparsers(dest="phase", required=True)
    quick = phases.add_parser("quick", help="one named JVM suite or Python test file")
    quick.add_argument("area", choices=["app", "files-core", "scripts"])
    quick.add_argument("target", help="qualified Java test class or test_*.py file")
    phases.add_parser("medium", help="all root JVM and host script suites")
    phases.add_parser("full", help="medium plus APK builds; does not run device checks")
    args = parser.parse_args(argv)

    if args.phase == "quick":
        if args.area == "scripts":
            target = args.target
            if (not re.fullmatch(r"test_\w+\.py", target)
                    or not (ROOT / "scripts" / target).is_file()):
                quick.error("target must be an existing test_*.py file in scripts/")
            return run(python_tests(target))
        if not re.fullmatch(r"[A-Za-z_]\w*(\.[A-Za-z_]\w*)+", args.target):
            quick.error("target must be one fully qualified Java test class")
        return run(["./gradlew", f":{args.area}:testDebugUnitTest", "--tests", args.target])

    gradle = ["./gradlew", *JAVA_SUITES]
    if args.phase == "full":
        gradle.extend(RELEASE_GATES)
    gradle_status = run(gradle)
    script_status = run(python_tests("test_*.py"))
    if args.phase == "full":
        print("Device checks not run. Host results do not sign off an Android TV release.")
    return gradle_status or script_status


if __name__ == "__main__":
    sys.exit(main())
