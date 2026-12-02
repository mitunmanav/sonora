# Companion feature ideas

Brainstorm for owner review. The [companion spec](spec.md) owns accepted scope.

| Area | Ideas | Boundary |
|---|---|---|
| Everyday remote | Editable quick launch, a mute shortcut, left-handed controls, larger targets, adjustable swipe sensitivity, opt-in haptics | Phone preferences work offline. Send TV actions only when connected. |
| Connection | Named TV profiles, manual TV switching, separate connection and launcher access status, a connection checklist | Explicit foreground connection. Never scan or reconnect silently. |
| Launcher | Edit favourites and hidden tiles in one draft, preview wallpaper crops, compare before restoring a backup, type into Sonora Search | Requires visible launcher permission. Show a diff and check the revision before applying changes. |
| Apps | Filter by enabled state, pin frequently managed apps, inspect an APK before install, explain why an app is protected | Use supported package information. Confirm destructive actions individually. |
| Files | Bookmark folders, share a file from another phone app into Sonora, show transfer progress and cancel, preview name conflicts, add folder operations | Keep access within shared storage and protect existing files from accidental replacement. |
| Accessibility | Follow system appearance, text scaling, screen reader labels, reduced motion, alternatives to swipe gestures | Keep visible buttons available and validate accessibility on Android before release. |
| Recovery and privacy | Show the last connection failure, offer a redacted diagnostic copy, clear local history, guide users to revoke TV debugging authorisation | Keep diagnostics local unless the user shares them. Distinguish clearing phone history from revoking TV access. |
| Device-dependent | HDMI shortcuts and clearer fixed-volume states | Expose only supported controls. |

Start with editable quick launch, named TV profiles and larger remote targets.
These improve everyday use without adding background work. Then prototype a
transfer queue with progress and cancellation. Avoid cloud accounts, background
discovery, shell consoles and automatic bulk app changes.
