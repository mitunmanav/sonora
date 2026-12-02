package com.mitun.sonora.companion;

import java.io.*;
import java.util.*;

/** Package administration belongs to the phone, not the launcher. */
final class TvApps {
    private final AdbClient adb;
    TvApps(AdbClient adb) { this.adb = adb; }
    static final class App {
        final String pkg; final boolean enabled;
        App(String pkg, boolean enabled) { this.pkg = pkg; this.enabled = enabled; }
    }
    int user() throws Exception {
        String result = adb.shell("am get-current-user").trim();
        if (!result.matches("[0-9]{1,5}")) throw new IOException("Cannot determine the active TV user");
        return Integer.parseInt(result);
    }
    List<App> list() throws Exception {
        int user = user();
        Set<String> disabled = packages(adb.shell("pm list packages -d --user " + user));
        List<App> apps = new ArrayList<>();
        for (String pkg : packages(adb.shell("pm list packages --user " + user))) apps.add(new App(pkg, !disabled.contains(pkg)));
        return apps;
    }
    void change(String action, String pkg) throws Exception {
        int user = user();
        String home = componentPackage(adb.shell("cmd package resolve-activity --brief --user " + user
                + " -a android.intent.action.MAIN -c android.intent.category.HOME"));
        String keyboard = componentPackage(adb.shell("settings --user " + user + " get secure default_input_method"));
        if (home.isEmpty() || keyboard.isEmpty()) throw new IOException("Cannot establish TV control/recovery apps; operation blocked");
        String result = adb.shell(Commands.appAction(action, pkg, user, home, keyboard));
        if ((action.equals("clear") || action.equals("uninstall")) && !result.contains("Success"))
            throw new IOException("TV did not confirm the operation");
        Set<String> installed = packages(adb.shell("pm list packages --user " + user));
        Set<String> disabled = packages(adb.shell("pm list packages -d --user " + user));
        if (action.equals("disable") && !disabled.contains(pkg) || action.equals("restore") && (!installed.contains(pkg) || disabled.contains(pkg))
                || action.equals("uninstall") && installed.contains(pkg)) throw new IOException("TV state did not match the requested change");
    }
    void install(InputStream apk) throws Exception {
        String path = "/data/local/tmp/sonora-" + UUID.randomUUID() + ".apk";
        try {
            adb.transfer("sync:", 180, (in,out) -> AdbSync.push(in, out, path, apk));
            String result = adb.shell("pm install -r --user " + user() + " " + Commands.quote(path));
            if (!result.contains("Success")) throw new IOException("Android did not confirm installation. Existing app data was not cleared");
        } finally {
            try { adb.shell("rm -f -- " + Commands.quote(path)); } catch (Exception ignored) {}
        }
    }
    private static String componentPackage(String result) {
        for (String line : result.split("\n")) {
            int slash = line.indexOf('/');
            if (slash > 0) {
                try { return Commands.packageName(line.substring(0, slash).trim()); }
                catch (IllegalArgumentException ignored) {}
            }
        }
        return "";
    }
    static Set<String> packages(String result) {
        Set<String> packages = new TreeSet<>();
        for (String line : result.split("\n")) if (line.startsWith("package:")) {
            String pkg = line.substring(8).trim(); Commands.packageName(pkg); packages.add(pkg);
            if (packages.size() > 2000) throw new IllegalArgumentException("Too many apps in TV response");
        }
        return packages;
    }
}
