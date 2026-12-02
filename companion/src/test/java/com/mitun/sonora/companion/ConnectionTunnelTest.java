package com.mitun.sonora.companion;
import org.junit.Test;
import java.net.*;
import java.io.*;
import java.util.concurrent.*;
import static org.junit.Assert.*;

public class ConnectionTunnelTest {
    @Test public void forwardsBothWaysAndCloseReleasesBlockedReads() throws Exception {
        ExecutorService executor=Executors.newSingleThreadExecutor();
        try(ServerSocket server=new ServerSocket(0,1,InetAddress.getByName("127.0.0.1"))) {
            Future<Boolean> remote=executor.submit(() -> {
                try(Socket socket=server.accept()) {
                    socket.setSoTimeout(3000); assertEquals(42,socket.getInputStream().read());
                    socket.getOutputStream().write(43); socket.getOutputStream().flush();
                    return socket.getInputStream().read()==-1;
                }
            });
            try(ConnectionTunnel tunnel=new ConnectionTunnel("127.0.0.1",server.getLocalPort());
                Socket local=new Socket("127.0.0.1",tunnel.port())) {
                local.setSoTimeout(3000); local.getOutputStream().write(42); local.getOutputStream().flush();
                assertEquals(43,local.getInputStream().read()); tunnel.close();
                assertTrue(remote.get(3,TimeUnit.SECONDS));
                assertEquals(-1,local.getInputStream().read());
            }
        } finally { executor.shutdownNow(); }
    }
}
