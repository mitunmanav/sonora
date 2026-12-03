# Back release keeps its original window and press

Status: needs-info

See [peak engineering](../README.md). Home, Tools and Share intercept Back
before Android's dispatcher. Their one-bit tracker survives window focus loss
and accepts a release from a different input device.

Keep the same Back destinations and release timing. Clear tracking on focus
loss. Require the release to match the original device; an unrelated release
must not consume the current press. Do not compare down times; Android permits
a key chord to report the latest key's time. Do not change Files'
separate input handling in this slice.

Host checks: valid, duplicate, cancelled, repeated, unsupported and mismatched events;
both release builds and launcher test APK. Native follow-up: interrupt a held
Back with a system window and confirm no page moves on return.
[Android KeyEvent contract](https://developer.android.com/reference/android/view/KeyEvent).

Host regression fixed. Native test is under the existing `apps` check.
