# 32. QR code for the share address
Status: needs-triage
Type: task
Spec: [remaining product backlog](../spec.md), E2.8

## Remaining result

Offline QR rendering of the existing Share address. Keep the manual address
visible and usable. Entry points: `tools/ShareActivity` and `FileServer` address
presentation; a pure encoder belongs outside the Activity.

## Decisions and checks

Choose the supported address payload, QR capacity/error correction and TV size
before writing an encoder. Zero dependencies still applies. Verify encoded
output against independent known vectors/decoder and a real phone scan, plus
no-network/changed-address states and LOW memory bounds. The QR must track only
the current visible server and release its image on close. Removing QR must not
affect Share serving or its lifetime.
