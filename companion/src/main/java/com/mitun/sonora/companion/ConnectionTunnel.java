package com.mitun.sonora.companion;

import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;

/** Gives the upstream library's blocking connect a cancellable, timed LAN socket. */
final class ConnectionTunnel implements Closeable {
    private final ServerSocket listener;
    private final Socket remote = new Socket();
    private volatile Socket local;
    private volatile boolean closed;
    private volatile boolean requireTls, tlsRejected;
    private final java.util.concurrent.atomic.AtomicLong inboundBudget=new java.util.concurrent.atomic.AtomicLong(1048576);

    ConnectionTunnel() throws IOException {
        listener = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"));
        listener.setSoTimeout(10000);
    }
    ConnectionTunnel(String host, int port) throws IOException { this(); connect(host,port,false); }
    void connect(String host,int port,boolean requireTls) throws IOException {
        this.requireTls=requireTls;
        try { remote.connect(new InetSocketAddress(host, port), 8000); }
        catch (IOException error) { close(); throw error; }
        remote.setTcpNoDelay(true);
        Thread accept = new Thread(() -> {
            try {
                local = listener.accept();
                if (closed) { close(); return; }
                local.setTcpNoDelay(true);
                Thread outgoing = new Thread(() -> pump(local, remote), "companion-send");
                outgoing.setDaemon(true);
                outgoing.start();
                pump(remote, local);
            } catch (IOException ignored) { close(); }
        }, "companion-link");
        accept.setDaemon(true);
        accept.start();
    }

    int port() { return listener.getLocalPort(); }
    boolean tlsRejected() { return tlsRejected; }
    void responseBudget(long bytes) { inboundBudget.set(bytes); }

    private void pump(Socket source, Socket target) {
        try {
            InputStream in = source.getInputStream();
            OutputStream out = target.getOutputStream();
            if(source==remote && requireTls) {
                byte[] first=new byte[4]; new java.io.DataInputStream(in).readFully(first);
                if(!java.util.Arrays.equals(first,new byte[]{'S','T','L','S'})) { tlsRejected=true; return; }
                out.write(first); out.flush();
            }
            byte[] buffer = new byte[8192];
            int count;
            while (!closed && (count = in.read(buffer)) != -1) {
                // LibADB queues received packets, so cap bytes before they reach that queue.
                if(source==remote && inboundBudget.addAndGet(-count)<0) throw new IOException("Response limit exceeded");
                out.write(buffer, 0, count); out.flush();
            }
        } catch (IOException ignored) {
            // The operation owner reports the bounded failure, without socket/user data.
        } finally { close(); }
    }

    @Override public void close() {
        closed = true;
        try { listener.close(); } catch (IOException ignored) {}
        try { remote.close(); } catch (IOException ignored) {}
        Socket accepted = local;
        if (accepted != null) try { accepted.close(); } catch (IOException ignored) {}
    }
}
