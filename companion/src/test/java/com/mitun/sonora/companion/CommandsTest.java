package com.mitun.sonora.companion;

import org.junit.Test;
import static org.junit.Assert.*;

public class CommandsTest {
    @Test public void argumentsCannotBecomeCommands() {
        assertEquals("'a'\"'\"'; reboot'", Commands.quote("a'; reboot"));
        assertThrows(IllegalArgumentException.class, () -> Commands.packageName("a.b;reboot"));
        assertThrows(IllegalArgumentException.class, () -> Commands.quote("a\0b"));
    }
    @Test public void protectsControlAndRecoveryButAllowsRestoring() {
        for (String pkg : new String[]{"android", "com.android.settings", "com.mitun.sonora", "vendor.home", "vendor.keyboard"})
            assertThrows(IllegalArgumentException.class, () -> Commands.appAction("disable", pkg, 0, "vendor.home", "vendor.keyboard"));
        assertEquals("pm enable --user 10 'vendor.home'", Commands.appAction("restore", "vendor.home", 10, "vendor.home", "vendor.keyboard"));
        assertEquals("pm disable-user --user 0 'com.example.app'", Commands.appAction("disable", "com.example.app", 0, "vendor.home", "vendor.keyboard"));
    }
    @Test public void fileMutationsStayInSharedStorageAndDoNotOverwrite() {
        for (String path : new String[]{"/data/system/a", "/sdcard/../data/a", "/storage/a\nb", "/sdcard/a/.."})
            assertThrows(IllegalArgumentException.class, () -> Commands.writablePath(path));
        assertTrue(Commands.fileAction("copy", "/sdcard/a", "/sdcard/b").startsWith("test ! -e '/sdcard/b' && cp"));
        assertThrows(IllegalArgumentException.class, () -> Commands.fileAction("move", "/sdcard/a", "/sdcard/a"));
    }
    @Test public void endpointRejectsPublicAndMalformedAddresses() {
        assertEquals(37001, new Endpoint("192.168.1.4", "37001").port);
        for (String host : new String[]{"8.8.8.8", "127.0.0.1", "localhost", "192.168.1.256", "192.168.01.4"})
            assertThrows(IllegalArgumentException.class, () -> new Endpoint(host, "5555"));
        assertThrows(IllegalArgumentException.class, () -> new Endpoint("10.0.0.1", "0"));
    }
}
