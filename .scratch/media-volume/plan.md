# Media Volume Implementation Plan

> Execute inline with superpowers:executing-plans. Required subagent models unavailable.

**Goal:** Expose the real Android media volume in Sonora and trial it on the TV.
**Architecture:** Add an adjustable SettingRow, backed by AudioManager in SoundPanel.
Both existing Sound entry points use it through QuickPanel. ToolActivity refreshes
the visible page on resume and local volume keys.
**Tech Stack:** Android platform Java, minSdk 23, JUnit4, native instrumentation.
**Spec:** spec.md

## Constraints and review focus

No dependencies, background work, automatic volume changes, or interception of
volume keys in other apps. Preserve existing working-tree changes.
Check key release/cancellation, min/max, readback, mute, fixed/denied controls,
both entry points, system settings return, and focus restoration.

## Task 1: Sound screen

- [x] Add native device checks; run against current implementation to establish failure.
- [x] Add SettingRow.adjustable with key and accessibility increment/decrement actions.
- [x] Add SoundPanel with actual level, guarded writes and system sound-settings link.
- [x] Route QuickPanel.openSound through ToolActivity; refresh visible Sound on return.
- [x] Add only the normal MODIFY_AUDIO_SETTINGS permission.
- [x] Run WSL unit tests and release builds, plus perf build for TV.
- [x] Install and test native checks and actual Control Center navigation. Quick settings route reviewed; remote walkthrough interrupted by owner playback.
- [x] Review the diff, update requirements, architecture and append PLAN.md session.

No commit requested. Owner resumed playback during checks; leave their playback alone. Owner judges audible improvement.
