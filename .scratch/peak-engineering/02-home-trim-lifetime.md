# 02. Ignore hidden-app trim signals for foreground quality

Status: resolved in host checks; native verification pending

**Journey:** Home is covered, Android signals it is hidden, and Home may be
resumed when that event is handled. The foreground handler inherited a
numeric threshold that includes hidden and background trim levels. It
could degrade wallpaper quality even though the trim signal didn't mean the
running app's memory was critically low.

**Fix:** Keep foreground critical pressure separate from hidden/background
notifications. Do not change existing hidden resource release. Keep the
system's foreground critical response on platforms where it is delivered.
No new timer, dependency, manual GC or default tier change.

**Proof:** Old predicate must fail the new level tests. Run full host checks.
Actual callback ordering, fast Back/HOME and memory pressure on a physical
TV remain separate device checks.
