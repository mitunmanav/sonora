package com.mitun.sonora.companion;

import android.content.Context;
import io.github.muntashirakon.adb.AdbConnection;
import io.github.muntashirakon.adb.AdbStream;
import io.github.muntashirakon.adb.PairingConnectionCtx;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;

/** A single foreground connection; the Activity owns replacement and publication. */
final class AdbClient implements Closeable {
    private final Context context;
    private volatile ConnectionTunnel tunnel;
    private volatile AdbConnection connection;
    private volatile boolean closed;
    private final ScheduledExecutorService deadlines = Executors.newSingleThreadScheduledExecutor();

    AdbClient(Context context) { this.context = context.getApplicationContext(); }

    boolean connected() { AdbConnection active=connection; return !closed && active!=null && active.isConnectionEstablished() && active.isConnected(); }

    void pair(Endpoint endpoint, String code) throws Exception {
        if (!code.matches("[0-9]{6}")) throw new IllegalArgumentException("Enter the six-digit Android debugging pairing code");
        Identity identity = Identity.load(context);
        try (ConnectionTunnel link = openTunnel(endpoint,false)) {
            ScheduledFuture<?> deadline = deadlines.schedule(link::close, 30, TimeUnit.SECONDS);
            try (PairingConnectionCtx pair = new PairingConnectionCtx("127.0.0.1", link.port(),
                    code.getBytes(StandardCharsets.UTF_8), identity.key, identity.certificate, "SonoraCompanion")) {
                pair.start();
                if (closed) throw new IOException("Connection cancelled");
            } finally { deadline.cancel(false); }
        } finally { tunnel = null; }
    }

    void connect(Endpoint endpoint,boolean allowLegacy) throws Exception {
        Identity identity = Identity.load(context);
        ConnectionTunnel link = openTunnel(endpoint,!allowLegacy);
        ScheduledFuture<?> deadline = deadlines.schedule(link::close, 20, TimeUnit.SECONDS);
        try {
            AdbConnection next = AdbConnection.create("127.0.0.1", link.port(), identity.key, identity.certificate, 35);
            connection = next; next.setDeviceName("SonoraCompanion");
            if (closed || !next.connect(15, TimeUnit.SECONDS, true)) throw new IOException("Approve this phone on the TV, or pair first");
        } catch (Exception error) {
            link.close();
            if(link.tlsRejected()) throw new IOException("TV uses legacy unencrypted debugging. Use wireless debugging, or explicitly allow legacy on a trusted LAN");
            throw error;
        }
        finally { deadline.cancel(false); }
    }

    private ConnectionTunnel openTunnel(Endpoint endpoint,boolean requireTls) throws IOException {
        if (closed) throw new IOException("Connection cancelled");
        ConnectionTunnel next = new ConnectionTunnel();
        tunnel = next;
        if (closed) { next.close(); throw new IOException("Connection cancelled"); }
        next.connect(endpoint.host,endpoint.port,requireTls);
        return next;
    }

    AdbStream stream(String service) throws Exception {
        AdbConnection active = connection;
        if (closed || active == null || !active.isConnectionEstablished()) throw new IOException("Connect to the TV first");
        return active.open(service);
    }

    interface StreamWork<T> { T run(InputStream in, OutputStream out) throws Exception; }
    <T> T transfer(String service, long seconds, StreamWork<T> work) throws Exception {
        ConnectionTunnel active = tunnel;
        if(active!=null) active.responseBudget(8L*1024*1024);
        ScheduledFuture<?> deadline = deadlines.schedule(() -> { if (active != null) active.close(); }, seconds, TimeUnit.SECONDS);
        try (AdbStream stream = stream(service)) { return work.run(stream.openInputStream(), stream.openOutputStream()); }
        finally { deadline.cancel(false); }
    }

    String shell(String command) throws Exception {
        String wrapped = command + "; printf '\\nSONORA_EXIT:%s\\n' \"$?\"";
        String result = transfer("shell:" + wrapped, 20, (in, out) -> {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream(); byte[] buffer = new byte[8192]; int count;
            while ((count = in.read(buffer)) != -1) {
                if (bytes.size() + count > 262144) throw new IOException("TV response is too large; narrow the request");
                bytes.write(buffer, 0, count);
            }
            return new String(bytes.toByteArray(), StandardCharsets.UTF_8).replace("\r", "");
        });
        int marker = result.lastIndexOf("\nSONORA_EXIT:");
        if (marker < 0) throw new IOException("TV result is unknown. Refresh before retrying");
        if (!result.substring(marker).trim().equals("SONORA_EXIT:0")) throw new IOException("TV refused the operation. Refresh to check its state");
        return result.substring(0, marker).trim();
    }

    @Override public void close() {
        closed = true;
        ConnectionTunnel active = tunnel; if (active != null) active.close();
        deadlines.shutdownNow();
        AdbConnection adb = connection;
        if (adb != null) {
            // Closing the tunnel unblocks the reader before the library joins it.
            try { adb.close(); } catch (Exception ignored) {}
        }
        connection = null; tunnel = null;
    }
}
