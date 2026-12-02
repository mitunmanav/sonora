package com.mitun.sonora.companion;

/** Numeric LAN addresses avoid DNS and accidental cloud connections. */
final class Endpoint {
    final String host;
    final int port;
    Endpoint(String host, String port) {
        if (host == null || !host.matches("[0-9]{1,3}(\\.[0-9]{1,3}){3}"))
            throw new IllegalArgumentException("Enter the TV's local IPv4 address");
        String[] octets = host.split("\\.");
        int[] n = new int[4];
        for (int i = 0; i < 4; i++) {
            n[i] = Integer.parseInt(octets[i]);
            if (n[i] > 255 || !Integer.toString(n[i]).equals(octets[i]))
                throw new IllegalArgumentException("Invalid TV address");
        }
        if (!(n[0] == 10 || n[0] == 192 && n[1] == 168 || n[0] == 172 && n[1] >= 16 && n[1] <= 31))
            throw new IllegalArgumentException("Use an address on your local network");
        try { this.port = Integer.parseInt(port); }
        catch (RuntimeException e) { throw new IllegalArgumentException("Enter a port from 1 to 65535"); }
        if (this.port < 1 || this.port > 65535) throw new IllegalArgumentException("Enter a port from 1 to 65535");
        this.host = host;
    }
}
