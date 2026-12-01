# Complete Sonora screen capture and review

Status: ready-for-agent

Workspace cleanup update, 2026-12-01: this review is unfinished. Its source is
preserved on `codex/v1.1`; no new device captures were run during cleanup.
The owner's later local branch/commit cleanup request supersedes the original
Git restrictions below for that cleanup only. Resume from `progress.md`;
do not treat the old capture counts as newly verified coverage.

Owner request: root plans and reviews precisely; OpenCode HY4 executes and
reviews screenshots for improvements. Continue the split/TV verification.

Capture every Sonora screen and distinct reachable visual state on this TV,
in dark/light and default/technical mode where the screen actually differs.
Cover Home, overlays, settings, tools, setup, wallpaper, screensaver, bundled
Files and Share, pickers, confirmations, empty/error/denied states that can be
reproduced safely. Dynamic app/file rows need representative states, not one
capture per installed app or user file. Record unavailable hardware states as
blocked with a concrete reason; do not count them as captured.

HY4 must inspect real images, cite screenshot paths in its improvement report,
and distinguish observed problems from ideas. Root checks the exact evidence,
coverage and any changed code. Do not redesign or implement suggested UI changes.

Keep user settings/files, credentials and installed standalone Files intact.
No destructive confirmations or actual HDMI switches. Synthetic files belong
only in disposable app test/cache fixtures. Keep API 23, zero dependencies and
LOW-tier rules. WSL builds only. No Git commit, push, branch or reset. Work in
the existing dirty checkout; preserve every pre-existing change.

Only one agent controls the TV at a time. ADB target comes from SONORA_TV.
Use scripts/tv.sh keys with APP=com.mitun.sonora for physical keys; inspect
focus and lit before OK. Never OK a Home app tile or user file. Native test
fixtures can invoke labelled Sonora controls directly. No unattended external
apps. Finish on Sonora Home. Pull images before app-scoped gallery cleanup.

Known starting evidence: app/build/split-verification-2026-12-01/ contains
passing native logs and 73 pulled exports (70 completed Home/Files/wallpaper/
transition captures, three partial Tools captures). All 193 JVM +15 host tests
and release builds passed. Optimized perf APK currently installed; pre-existing
test helper present. Full audit and Tools capture fail when
UiAutomation.takeScreenshot returns null after switching ToolActivity pages.
The saver-info capture incorrectly sends Up (wakes saver); it does not prove
clock overlay coverage. Do not convert either gap into a success claim.
