# App and test audit

Status: claimed

Owner asks to audit and optimize the entire app and its tests, and make features
easier to add, remove and debug. No perfect-code guarantee. Preserve the dirty
checkout and the completed audio/HDMI work. No commit/push or dependencies.

Review launcher lifecycle/caches, screensaver/image work, navigation, tool screens,
file operations/provider/share, network/pairing, permissions, shrinking, JVM/native
tests and script checks. Expected load: one user on a 1 GB TV, dozens of launchable
apps, hundreds of installed packages, potentially large/slow USB directories.

Fix verified bugs and waste; do not rewrite whole Activities by line count or
introduce feature frameworks. Platform Java, minSdk23, WSL builds. Keep pure logic
testable and native platform behavior in explicitly selected device suites.
No automatic device destructive operations or package changes for test fixtures.

Baseline: 132 app +45 files-core unit tests; 9 script tests pass. JUnit reported
execution time 0.231s +0.256s (single cached run, not a benchmark). Scripts 0.074s.
Release APK/DEX bytes: app 3,353,112/335,100; files 48,084/90,788.
