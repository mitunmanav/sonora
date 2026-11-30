package com.mitun.sonora.tools;

import android.util.Base64;
import com.mitun.sonora.SonyInputs;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.HttpCookie;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;

/** One bounded foreground operation. No shared cookie jar, redirects, wake-up or polling. */
final class SonyTv {
    static final class PairingRequired extends IOException {
        PairingRequired() { super("Pair with the TV to control its inputs"); }
    }
    static final class Input {
        final String uri, title;
        final boolean connected;
        Input(String uri, String title, boolean connected) {
            this.uri = uri; this.title = title; this.connected = connected;
        }
    }

    private volatile boolean cancelled;
    private volatile HttpURLConnection connection;
    private volatile DatagramSocket discovery;
    private String cookie;

    SonyTv(String cookie) { this.cookie = cookie == null ? "" : cookie; }

    void cancel() {
        cancelled = true;
        HttpURLConnection active = connection;
        if (active != null) active.disconnect();
        DatagramSocket socket = discovery;
        if (socket != null) socket.close();
    }

    void check() throws IOException {
        if (cancelled || Thread.currentThread().isInterrupted()) throw new IOException("Cancelled");
    }

    List<String> discover() throws Exception {
        LinkedHashSet<String> addresses = new LinkedHashSet<>();
        try (DatagramSocket socket = new DatagramSocket()) {
            discovery = socket;
            check();
            socket.setSoTimeout(400);
            byte[] request = ("M-SEARCH * HTTP/1.1\r\nHOST: 239.255.255.250:1900\r\n"
                    + "MAN: \"ssdp:discover\"\r\nMX: 2\r\nST: ssdp:all\r\n\r\n")
                    .getBytes(StandardCharsets.US_ASCII);
            socket.send(new DatagramPacket(request, request.length,
                    InetAddress.getByName("239.255.255.250"), 1900));
            long end = android.os.SystemClock.elapsedRealtime() + 3000;
            byte[] buffer = new byte[8192];
            while (android.os.SystemClock.elapsedRealtime() < end) {
                check();
                DatagramPacket reply = new DatagramPacket(buffer, buffer.length);
                try { socket.receive(reply); } catch (SocketTimeoutException timeout) { continue; }
                String headers = new String(reply.getData(), 0, reply.getLength(), StandardCharsets.US_ASCII)
                        .toLowerCase(Locale.US);
                if (headers.contains("sony") || headers.contains("scalarwebapi")) {
                    try { addresses.add(SonyInputs.address(reply.getAddress().getHostAddress())); }
                    catch (IllegalArgumentException ignored) {}
                }
                if (addresses.size() >= 16) break;
            }
        } finally { discovery = null; }
        return new ArrayList<>(addresses);
    }

    List<Input> inputs(String address) throws Exception {
        JSONArray data = call(address, "avContent", "getCurrentExternalInputsStatus", new JSONArray(), null)
                .getJSONArray("result").getJSONArray(0);
        return parseInputs(data);
    }

    static List<Input> parseInputs(JSONArray data) throws Exception {
        List<Input> result = new ArrayList<>();
        LinkedHashSet<String> seen = new LinkedHashSet<>();
        for (int i = 0; i < data.length(); i++) {
            JSONObject item = data.getJSONObject(i);
            String uri = item.optString("uri");
            if (SonyInputs.isHdmi(uri) && seen.add(uri)) {
                String title = item.optString("title", uri);
                String label = item.optString("label");
                result.add(new Input(uri, label.isEmpty() ? title : title + " · " + label,
                        item.optBoolean("connection")));
            }
        }
        return result;
    }

    String current(String address) throws Exception {
        return call(address, "avContent", "getPlayingContentInfo", new JSONArray(), null)
                .getJSONArray("result").getJSONObject(0).optString("uri");
    }

    boolean switchTo(String address, String uri) throws Exception {
        if (!SonyInputs.isHdmi(uri)) throw new IOException("This is not an HDMI input");
        call(address, "avContent", "setPlayContent",
                new JSONArray().put(new JSONObject().put("uri", uri)), null);
        // A finite read-back belongs to this press, not a background monitor.
        for (int i = 0; i < 3; i++) {
            check();
            Thread.sleep(400);
            if (uri.equals(current(address))) return true;
        }
        return false;
    }

    String pair(String address, String clientId, String pin) throws Exception {
        JSONObject identity = new JSONObject().put("clientid", clientId).put("nickname", "Sonora Launcher");
        call(address, "accessControl", "actRegister", new JSONArray().put(identity).put(new JSONArray()), pin);
        if (cookie.isEmpty()) throw new IOException("TV returned no pairing credential. Try pairing again.");
        return cookie;
    }

    private JSONObject call(String address, String service, String method, JSONArray params, String pin)
            throws Exception {
        check();
        URL url = new URL("http://" + SonyInputs.address(address) + "/sony/" + service);
        HttpURLConnection http = (HttpURLConnection) url.openConnection(java.net.Proxy.NO_PROXY);
        connection = http;
        try {
            check();
            http.setConnectTimeout(4000);
            http.setReadTimeout(4000);
            http.setInstanceFollowRedirects(false);
            http.setRequestMethod("POST");
            http.setDoOutput(true);
            http.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            if (!cookie.isEmpty()) http.setRequestProperty("Cookie", "auth=" + cookie);
            if (pin != null && !pin.isEmpty()) {
                http.setRequestProperty("Authorization", "Basic " + Base64.encodeToString(
                        (":" + pin).getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP));
            }
            byte[] body = new JSONObject().put("method", method).put("id", 1).put("params", params)
                    .put("version", "1.0").toString().getBytes(StandardCharsets.UTF_8);
            http.setFixedLengthStreamingMode(body.length);
            try (java.io.OutputStream output = http.getOutputStream()) { output.write(body); }
            int status = http.getResponseCode();
            if (status == 401 || status == 403) throw new PairingRequired();
            if (status != 200) throw new IOException("TV request failed (HTTP " + status + ")");
            JSONObject response = new JSONObject(read(http.getInputStream()));
            JSONArray error = response.optJSONArray("error");
            if (error != null) {
                int code = error.optInt(0);
                if (code == 403) throw new PairingRequired();
                throw new IOException("TV rejected " + method + " (code " + code + ")");
            }
            if (!response.has("result")) throw new IOException("TV returned an invalid response");
            if ("actRegister".equals(method)) {
                for (java.util.Map.Entry<String, List<String>> header : http.getHeaderFields().entrySet()) {
                    if ("Set-Cookie".equalsIgnoreCase(header.getKey())) {
                        for (String value : header.getValue()) for (HttpCookie candidate : HttpCookie.parse(value)) {
                            if ("auth".equals(candidate.getName()) && !candidate.hasExpired()) {
                                cookie = candidate.getValue();
                            }
                        }
                    }
                }
            }
            check();
            return response;
        } finally { http.disconnect(); connection = null; }
    }

    private String read(InputStream input) throws IOException {
        try (InputStream source = input; ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int count;
            while ((count = source.read(buffer)) != -1) {
                check();
                if (output.size() + count > 65536) throw new IOException("TV response is too large");
                output.write(buffer, 0, count);
            }
            return output.toString("UTF-8");
        }
    }
}
