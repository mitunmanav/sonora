package com.mitun.sonora.companion;

import java.util.Set;
import java.util.Arrays;
import java.util.HashSet;

/** Only named operations cross the shell boundary. No user-entered command text. */
final class Commands {
    private static final Set<String> PROTECTED = new HashSet<>(Arrays.asList("android", "com.android.systemui",
            "com.android.settings", "com.android.shell", "com.android.bluetooth",
            "com.android.networkstack", "com.google.android.networkstack",
            "com.google.android.gms", "com.google.android.gsf", "com.android.providers.settings",
            "com.android.permissioncontroller", "com.google.android.permissioncontroller",
            "com.mitun.sonora", "com.mitun.sonora.companion"));

    static String quote(String value) {
        if (value == null || value.indexOf('\0') >= 0 || value.length() > 4096)
            throw new IllegalArgumentException("Invalid value");
        return "'" + value.replace("'", "'\"'\"'") + "'";
    }

    static String packageName(String value) {
        if ("android".equals(value)) return value;
        if (value == null || value.length() > 255 || !value.matches("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+"))
            throw new IllegalArgumentException("Invalid package name");
        return value;
    }

    static String appAction(String action, String pkg, int user, String home, String keyboard) {
        packageName(pkg);
        if (user < 0) throw new IllegalArgumentException("Invalid TV user");
        if (!Arrays.asList("disable", "restore", "uninstall", "clear").contains(action))
            throw new IllegalArgumentException("Unknown app action");
        if (!action.equals("restore") && (PROTECTED.contains(pkg) || pkg.equals(home)
                || pkg.equals(keyboard) || pkg.contains(".inputmethod.") || pkg.contains(".permissioncontroller")))
            throw new IllegalArgumentException("This app is needed for TV control or recovery");
        String target = " --user " + user + " " + quote(pkg);
        return switch (action) {
            case "disable" -> "pm disable-user" + target;
            case "restore" -> "pm enable" + target;
            case "uninstall" -> "pm uninstall" + target;
            default -> "pm clear" + target;
        };
    }

    static String writablePath(String value) {
        if (value == null || value.length() > 1024 || value.contains("\n") || value.contains("\r")
                || value.contains("\0") || value.contains("/../") || value.endsWith("/..")
                || value.contains("/./") || value.contains("//")
                || !(value.startsWith("/sdcard/") || value.startsWith("/storage/")))
            throw new IllegalArgumentException("Choose a file inside shared storage");
        return value;
    }

    static String fileAction(String action, String source, String destination) {
        writablePath(source);
        if (action.equals("delete")) return "rm -f -- " + quote(source);
        writablePath(destination);
        if (source.equals(destination)) throw new IllegalArgumentException("Choose a different destination");
        if (!action.equals("copy") && !action.equals("move")) throw new IllegalArgumentException("Unknown file action");
        // Refuse overwrite rather than allowing a failed copy to destroy a previous file.
        return "test ! -e " + quote(destination) + " && " + (action.equals("copy") ? "cp -n" : "mv -n")
                + " -- " + quote(source) + " " + quote(destination)
                + " && test -e " + quote(destination)
                + (action.equals("move") ? " && test ! -e " + quote(source) : "");
    }

    private Commands() {}
}
