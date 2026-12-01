# 25. Signed release on GitHub Releases
Status: ready-for-human
Type: task
Spec: [remaining product backlog](../spec.md), E2.1

## Remaining result

Owner-provided signing setup and a published release. Both apps already use
versionCode 2/versionName 1.1; numbering is not the remaining task.

## Scope and checks

Entry points: both app build files and `.github/workflows/ci.yml`. Owner must
choose signing-key custody, compatible install/update certificate and release
channel. Keep secrets outside Git. Require both unit suites/release builds,
the agreed device evidence and an update that preserves existing settings/files.
Publishing and credential setup require their own explicit instruction.
