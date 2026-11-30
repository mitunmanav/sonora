package com.mitun.sonora;

import org.junit.Test;
import static org.junit.Assert.*;

public class SonyInputsTest {
    @Test public void addressIsOnlyNumericPrivateIpv4() {
        assertEquals("192.168.68.101", SonyInputs.address(" 192.168.68.101 "));
        assertEquals("10.0.0.1", SonyInputs.address("10.0.0.1"));
        assertEquals("172.31.1.2", SonyInputs.address("172.31.1.2"));
        for (String bad : new String[]{"8.8.8.8", "127.0.0.1", "169.254.1.2", "172.32.0.1",
                "192.168.1.256", "192.168.01.1", "tv.local", "http://192.168.1.1", "192.168.1.1/path"}) {
            try { SonyInputs.address(bad); fail(bad); } catch (IllegalArgumentException expected) {}
        }
    }

    @Test public void onlyRealHdmiPortsAreSwitchable() {
        assertTrue(SonyInputs.isHdmi("extInput:hdmi?port=1"));
        assertTrue(SonyInputs.isHdmi("extInput:hdmi?port=12"));
        assertFalse(SonyInputs.isHdmi("extInput:cec?type=player&port=1"));
        assertFalse(SonyInputs.isHdmi("extInput:hdmi?port=0"));
        assertFalse(SonyInputs.isHdmi("extInput:hdmi?port=1&x=2"));
        assertFalse(SonyInputs.isHdmi(null));
    }
}
