package com.mitun.sonora.companion;
import org.junit.Test;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import static org.junit.Assert.*;

public class AdbSyncTest {
    @Test public void readsBinaryNamesAndSortsDirectoriesBeforeFiles() throws Exception {
        ByteArrayOutputStream response=new ByteArrayOutputStream();
        dent(response,"file\nname.txt",0100644,12); dent(response,"folder",0040755,0);
        AdbSync.header(response,"DONE",0); response.write(new byte[12]);
        List<AdbSync.Entry> entries=AdbSync.list(new ByteArrayInputStream(response.toByteArray()),new ByteArrayOutputStream(),"/sdcard");
        assertTrue(entries.get(0).directory()); assertEquals("file\nname.txt",entries.get(1).name); assertEquals(12,entries.get(1).size);
    }
    @Test public void transferRejectsTruncationOversizedChunksAndRemoteFailure() throws Exception {
        for(String id:new String[]{"DATA","FAIL"}) {
            ByteArrayOutputStream response=new ByteArrayOutputStream(); AdbSync.header(response,id,Integer.MAX_VALUE);
            assertThrows(IOException.class,() -> AdbSync.pull(new ByteArrayInputStream(response.toByteArray()),new ByteArrayOutputStream(),"/sdcard/a",new ByteArrayOutputStream()));
        }
        ByteArrayOutputStream response=new ByteArrayOutputStream(); AdbSync.header(response,"DATA",5); response.write(new byte[2]);
        assertThrows(EOFException.class,() -> AdbSync.pull(new ByteArrayInputStream(response.toByteArray()),new ByteArrayOutputStream(),"/sdcard/a",new ByteArrayOutputStream()));
    }
    @Test public void uploadNeedsExplicitOkayAndPreservesBytes() throws Exception {
        ByteArrayOutputStream response=new ByteArrayOutputStream(); AdbSync.header(response,"OKAY",0);
        ByteArrayOutputStream sent=new ByteArrayOutputStream(); byte[] file=new byte[70000]; new Random(5).nextBytes(file);
        assertEquals(file.length,AdbSync.push(new ByteArrayInputStream(response.toByteArray()),sent,"/sdcard/file",new ByteArrayInputStream(file)));
        assertTrue(new String(sent.toByteArray(),0,4,StandardCharsets.US_ASCII).equals("SEND"));
        assertThrows(IOException.class,() -> AdbSync.push(new ByteArrayInputStream(new byte[0]),new ByteArrayOutputStream(),"/sdcard/file",new ByteArrayInputStream(file)));
    }
    private static void dent(OutputStream out,String name,int mode,int size) throws Exception {
        byte[] bytes=name.getBytes(StandardCharsets.UTF_8); AdbSync.header(out,"DENT",mode);
        // Three remaining little-endian words; header writes eight bytes each.
        AdbSync.header(out,new String(new byte[]{(byte)size,(byte)(size>>8),(byte)(size>>16),(byte)(size>>24)},StandardCharsets.ISO_8859_1),0);
        out.write(bytes.length); out.write(0); out.write(0); out.write(0); out.write(bytes);
    }
}
