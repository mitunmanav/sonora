# Investigate TV sleep during the audit
Status: needs-info
Type: research
Spec: [remaining investigation](../spec.md)

The Mi TV disappeared from ADB and stopped answering ping during testing.
After reconnection, `dumpsys power` reported `mLastSleepReason=hdmi`.
Logcat recorded HDMI standby at 10:57:30 and a power-button wake at 11:00:18
on the TV's own clock. This supports system/display standby, rather than an
ADB-only transport failure. It does not identify which HDMI device or event
initiated standby and does not establish an app defect.

Temporarily enabled Android's plugged-in stay-awake setting for the test window.
Its original value was 0. This prevents idle timeout; explicit HDMI/CEC standby
can still override it. Keep vendor HDMI settings unchanged. If it repeats,
capture the preceding HDMI control events and identify the external source.

## Resume and acceptance

Owner/system reproduction is the missing input. Check fresh device state and
the current stay-awake setting; this old test does not authorize leaving it
enabled now. Capture bounded power/HDMI evidence around a repeat and distinguish
the initiating event from loss of ADB. No app fix until evidence points to one.
Any later change to device settings must save/restore its actual starting value.
