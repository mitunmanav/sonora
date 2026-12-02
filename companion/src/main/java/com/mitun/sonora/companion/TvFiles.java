package com.mitun.sonora.companion;

import java.io.*;
import java.util.*;

final class TvFiles {
    private final AdbClient adb;
    TvFiles(AdbClient adb) { this.adb = adb; }
    List<AdbSync.Entry> list(String path) throws Exception {
        Commands.writablePath(path.endsWith("/") ? path : path + "/");
        return adb.transfer("sync:", 20, (in,out) -> AdbSync.list(in, out, path));
    }
    long download(String path, OutputStream file) throws Exception {
        checked(path,false);
        long[] before=adb.transfer("sync:",20,(in,out) -> AdbSync.stat(in,out,path));
        if((before[0]&0170000)!=0100000 || before[1]>2147483647L) throw new IOException("Choose a regular file below 2 GB");
        long total=0;
        for(long offset=0;offset<before[1];offset+=1048576) {
            if(Thread.currentThread().isInterrupted()) throw new IOException("Transfer cancelled");
            final long chunk=offset/1048576,expected=Math.min(1048576,before[1]-offset);
            total+=adb.transfer("exec:dd if="+Commands.quote(path)+" bs=1048576 skip="+chunk+" count=1 2>/dev/null",30,(in,out) -> {
                byte[] buffer=new byte[8192]; int count; long received=0;
                while((count=in.read(buffer))!=-1) { received+=count; if(received>expected) throw new IOException("File changed during download"); file.write(buffer,0,count); }
                if(received!=expected) throw new IOException("Download is incomplete"); return received;
            });
        }
        long[] after=adb.transfer("sync:",20,(in,out) -> AdbSync.stat(in,out,path));
        if(before[1]!=after[1] || before[2]!=after[2]) throw new IOException("File changed during download");
        return total;
    }
    void upload(String path, InputStream file) throws Exception {
        checked(path,true);
        String temporary = path + ".sonora-" + UUID.randomUUID() + ".part";
        try {
            adb.transfer("sync:", 300, (in,out) -> AdbSync.push(in, out, temporary, file));
            adb.shell(Commands.fileAction("move", temporary, path));
        } finally { try { adb.shell("rm -f -- " + Commands.quote(temporary)); } catch (Exception ignored) {} }
    }
    void change(String action, String source, String target) throws Exception {
        checked(source,false);
        if(!action.equals("delete")) checked(target,true);
        if(!action.equals("copy")) { adb.shell(Commands.fileAction(action,source,target)); return; }
        String temporary=target+".sonora-"+UUID.randomUUID()+".part";
        try {
            adb.shell(Commands.fileAction("copy",source,temporary));
            adb.shell(Commands.fileAction("move",temporary,target));
        } finally { try { adb.shell("rm -f -- "+Commands.quote(temporary)); } catch(Exception ignored) {} }
    }
    void mkdir(String path) throws Exception { checked(path,true); adb.shell("mkdir -- " + Commands.quote(Commands.writablePath(path))); }
    private void checked(String path,boolean newTarget) throws Exception {
        Commands.writablePath(path);
        String check=newTarget?path.substring(0,path.lastIndexOf('/')):path;
        String canonical=adb.shell("readlink -f -- "+Commands.quote(check));
        Commands.writablePath(canonical.endsWith("/")?canonical:canonical+"/");
    }
}
