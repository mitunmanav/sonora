package com.mitun.sonora;

/** Trust boundaries for the user-requested Sony LAN controls. No DNS or remote URLs. */
public final class SonyInputs {
    private SonyInputs() {}

    public static String address(String value) {
        String text = value == null ? "" : value.trim();
        String[] parts = text.split("\\.", -1);
        if (parts.length != 4) throw new IllegalArgumentException("Enter the TV's private IPv4 address");
        int[] octets = new int[4];
        for (int i = 0; i < 4; i++) {
            if (!parts[i].matches("0|[1-9][0-9]{0,2}")) throw new IllegalArgumentException("Invalid TV address");
            octets[i] = Integer.parseInt(parts[i]);
            if (octets[i] > 255) throw new IllegalArgumentException("Invalid TV address");
        }
        if (octets[0] != 10 && !(octets[0] == 172 && octets[1] >= 16 && octets[1] <= 31)
                && !(octets[0] == 192 && octets[1] == 168)) {
            throw new IllegalArgumentException("Use a private address on your home network");
        }
        return text;
    }

    public static boolean isHdmi(String uri) {
        return uri != null && uri.matches("extInput:hdmi\\?port=[1-9][0-9]*");
    }
}
