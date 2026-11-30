# Stop deployment when the build fails
Status: resolved

`deploy.sh` pipes Gradle through grep/head and ends with `|| true`. A failed
build can therefore install a stale APK and invalidate the performance result.
Reproduce with a fake Gradle process exiting 42 and an install log; require the
script to return 42 with no TV mutation. A successful build must still install,
compile and launch the selected target. Preserve full Gradle diagnostics.

## Outcome

The failing-build regression first returned 0 and logged TV mutations. It now
returns 42 and leaves the TV untouched. The successful-deploy check also passes.
