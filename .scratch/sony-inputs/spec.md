# Sony Inputs

Status: resolved

Owner approved Control Center Inputs, real Sony HDMI inputs, one-time on-device
pairing, checked switching and honest return guidance. No renewed design approval
needed. Work in the existing dirty checkout; no commit or push.

Use platform Java, minSdk 23. Only explicit Inputs actions send LAN traffic.
Discover Sony TVs once on request, with a private IPv4 address fallback. Pair
with a TV PIN; keep this installation's cookie encrypted with Android Keystore
in no-backup storage. Never import the computer's credential. No WOL request.
Cancel outstanding work when the screen leaves or the activity stops.

List HDMI port rows returned by the TV, not duplicate CEC players. Show connection
and current-input status. Selection sends setPlayContent and reads back actual
input. Explain before switching that Sonora disappears, Home may return through
BRAVIA Sync, and the TV remote Input button is the fallback.

Trial: KDL-42W670A accepted HDMI2; getPlayingContentInfo confirmed port 2.
Android KEYCODE_HOME returned port 1; independently restored/confirmed port 1.
Owner also pressed the physical stick Home button during a later HDMI2 trial
and confirmed Sonora returned. TV read-back independently showed HDMI1.
This verifies this setup, not every BRAVIA Sync configuration.

Alternatives: Android local input API has no hardware inputs on this stick;
privileged CEC control is unavailable. Owner selected Sony LAN control.
