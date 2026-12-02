package com.mitun.sonora.companion;

import android.app.*;
import android.content.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

/** Disposable emulator checks only; never run administration against an owner's TV. */
public final class CompanionChecks extends Instrumentation {
    private Bundle arguments;
    private int passed;
    @Override public void onCreate(Bundle args) { super.onCreate(args); arguments=args; start(); }
    @Override public void onStart() {
        Bundle result=new Bundle();
        try {
            identity(); pass("encrypted identity persists");
            crypto(); pass("native SPAKE2 agreement and TLS exporter");
            ui(); pass("native routes and invalid connection correction");
            String address=arguments.getString("target");
            if(address!=null) {
                if(!"true".equals(arguments.getString("disposable"))) throw new AssertionError("Administration requires an explicitly disposable target");
                administration(address); pass("real ADB package and binary file flow on disposable target");
            }
            result.putString("stream","PASS "+passed+" companion checks\n"); finish(Activity.RESULT_OK,result);
        } catch(Throwable error) {
            result.putString("stream","FAIL "+error.getClass().getSimpleName()+": "+error.getMessage()+"\n"); finish(Activity.RESULT_CANCELED,result);
        }
    }
    private void pass(String name) { passed++; Bundle progress=new Bundle(); progress.putString("stream","PASS: "+name+"\n"); sendStatus(0,progress); }
    private void identity() throws Exception {
        Identity first=Identity.load(getTargetContext()),second=Identity.load(getTargetContext());
        if(!Arrays.equals(first.certificate.getEncoded(),second.certificate.getEncoded())) throw new AssertionError("Identity changed");
        java.security.Signature signer=java.security.Signature.getInstance("SHA256withRSA"); signer.initSign(second.key); signer.update(new byte[]{1,2,3}); byte[] signature=signer.sign();
        signer.initVerify(first.certificate); signer.update(new byte[]{1,2,3}); if(!signer.verify(signature)) throw new AssertionError("Identity signature failed");
    }
    private void ui() throws Exception {
        Activity activity=startActivitySync(new Intent(getTargetContext(),MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); waitForIdleSync();
        try {
            capture("connect");
            runOnMainSync(() -> {
                EditText address=(EditText)find(activity.getWindow().getDecorView(),"TV address",EditText.class);
                EditText port=(EditText)find(activity.getWindow().getDecorView(),"Connection port",EditText.class);
                address.setText("8.8.8.8"); port.setText("5555"); find(activity.getWindow().getDecorView(),"Connect",Button.class).performClick();
                if(find(activity.getWindow().getDecorView(),"Use an address on your local network",TextView.class)==null) throw new AssertionError("Invalid address lost editable form");
            });
            for(String route:new String[]{"Remote","Apps","Sonora","Files","More"}) {
                runOnMainSync(() -> find(activity.getWindow().getDecorView(),route,Button.class).performClick()); waitForIdleSync();
                capture(route.toLowerCase(java.util.Locale.ROOT));
            }
            runOnMainSync(() -> find(activity.getWindow().getDecorView(),"Remote",Button.class).performClick());
            runOnMainSync(() -> find(activity.getWindow().getDecorView(),"Up",Button.class).performClick());
            long limit=android.os.SystemClock.uptimeMillis()+3000; boolean ready=false;
            while(android.os.SystemClock.uptimeMillis()<limit) {
                AtomicReference<Boolean> found=new AtomicReference<>(false);
                runOnMainSync(() -> found.set(find(activity.getWindow().getDecorView(),"Connect to the TV first",TextView.class)!=null));
                if(found.get()) { ready=true; break; } android.os.SystemClock.sleep(20);
            }
            if(!ready) throw new AssertionError("Disconnected command was not rejected");
        } finally { runOnMainSync(activity::finish); waitForIdleSync(); }
    }
    private void capture(String name) throws Exception {
        android.graphics.Bitmap bitmap=getUiAutomation().takeScreenshot();
        if(bitmap==null) throw new AssertionError("Screenshot unavailable");
        File directory=new File(getTargetContext().getExternalFilesDir(null),"checks");
        if(!directory.isDirectory() && !directory.mkdirs()) throw new IOException("Cannot save capture");
        try(FileOutputStream out=new FileOutputStream(new File(directory,name+".png"))) {
            if(!bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out)) throw new IOException("Cannot encode capture");
        } finally { bitmap.recycle(); }
    }
    private void crypto() throws Exception {
        byte[] alice="alice".getBytes(java.nio.charset.StandardCharsets.UTF_8),bob="bob".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        io.github.muntashirakon.crypto.spake2.Spake2Context a=new io.github.muntashirakon.crypto.spake2.Spake2Context(io.github.muntashirakon.crypto.spake2.Spake2Role.Alice,alice,bob);
        io.github.muntashirakon.crypto.spake2.Spake2Context b=new io.github.muntashirakon.crypto.spake2.Spake2Context(io.github.muntashirakon.crypto.spake2.Spake2Role.Bob,bob,alice);
        try {
            byte[] password="synthetic-pairing-password".getBytes(java.nio.charset.StandardCharsets.UTF_8);
            byte[] am=a.generateMessage(password),bm=b.generateMessage(password);
            if(!Arrays.equals(a.processMessage(bm),b.processMessage(am))) throw new AssertionError("SPAKE2 keys differ");
        } finally { a.destroy(); b.destroy(); }
        Identity identity=Identity.load(getTargetContext());
        java.security.KeyStore keys=java.security.KeyStore.getInstance(java.security.KeyStore.getDefaultType()); keys.load(null);
        keys.setKeyEntry("identity",identity.key,new char[0],new java.security.cert.Certificate[]{identity.certificate});
        javax.net.ssl.KeyManagerFactory km=javax.net.ssl.KeyManagerFactory.getInstance(javax.net.ssl.KeyManagerFactory.getDefaultAlgorithm()); km.init(keys,new char[0]);
        javax.net.ssl.X509TrustManager trust=new javax.net.ssl.X509TrustManager() {
            public java.security.cert.X509Certificate[] getAcceptedIssuers() { return new java.security.cert.X509Certificate[0]; }
            public void checkClientTrusted(java.security.cert.X509Certificate[] chain,String type) throws java.security.cert.CertificateException { check(chain); }
            public void checkServerTrusted(java.security.cert.X509Certificate[] chain,String type) throws java.security.cert.CertificateException { check(chain); }
            private void check(java.security.cert.X509Certificate[] chain) throws java.security.cert.CertificateException {
                if(chain.length!=1 || !Arrays.equals(chain[0].getPublicKey().getEncoded(),identity.certificate.getPublicKey().getEncoded())) throw new java.security.cert.CertificateException("Unexpected synthetic peer");
            }
        };
        javax.net.ssl.SSLContext tls=javax.net.ssl.SSLContext.getInstance("TLSv1.3",org.conscrypt.Conscrypt.newProvider());
        tls.init(km.getKeyManagers(),new javax.net.ssl.TrustManager[]{trust},new java.security.SecureRandom());
        java.util.concurrent.ExecutorService executor=java.util.concurrent.Executors.newSingleThreadExecutor();
        try(javax.net.ssl.SSLServerSocket server=(javax.net.ssl.SSLServerSocket)tls.getServerSocketFactory().createServerSocket(0,1,java.net.InetAddress.getByName("127.0.0.1"))) {
            server.setSoTimeout(10000); server.setNeedClientAuth(true);
            java.util.concurrent.Future<byte[]> exported=executor.submit(() -> {
                try(javax.net.ssl.SSLSocket peer=(javax.net.ssl.SSLSocket)server.accept()) { peer.setSoTimeout(10000); peer.startHandshake(); return org.conscrypt.Conscrypt.exportKeyingMaterial(peer,"adb-label\0",null,64); }
            });
            try(javax.net.ssl.SSLSocket peer=(javax.net.ssl.SSLSocket)tls.getSocketFactory().createSocket("127.0.0.1",server.getLocalPort())) {
                peer.setSoTimeout(10000); peer.startHandshake();
                if(!Arrays.equals(org.conscrypt.Conscrypt.exportKeyingMaterial(peer,"adb-label\0",null,64),exported.get(10,java.util.concurrent.TimeUnit.SECONDS))) throw new AssertionError("TLS exporter differs");
            }
        } finally { executor.shutdownNow(); }
    }
    private void administration(String address) throws Exception {
        String[] parts=address.split(":"); AdbClient client=new AdbClient(getTargetContext());
        String path="/sdcard/Download/sonora-check-"+UUID.randomUUID()+".bin";
        try {
            client.connect(new Endpoint(parts[0],parts[1]),true);
            TvApps apps=new TvApps(client);
            if(apps.list().isEmpty()) throw new AssertionError("No package results");
            apps.change("disable","com.mitun.files"); apps.change("restore","com.mitun.files");
            TvFiles files=new TvFiles(client); byte[] expected=new byte[131077]; new Random(42).nextBytes(expected);
            files.upload(path,new ByteArrayInputStream(expected)); ByteArrayOutputStream output=new ByteArrayOutputStream();
            if(files.download(path,output)!=expected.length || !Arrays.equals(expected,output.toByteArray())) throw new AssertionError("Binary transfer mismatch");
            files.change("copy",path,path+".copy"); files.change("move",path+".copy",path+".renamed"); files.change("delete",path+".renamed",""); files.change("delete",path,"");
            try { new SonoraClient(client).snapshot(); throw new AssertionError("Sonora access was not opt-in"); }
            catch(IOException expectedDenied) { /* Target has no enabled foreground Sonora session. */ }
        } finally {
            try { client.shell("pm enable --user 0 com.mitun.files; rm -f -- "+Commands.quote(path)+" "+Commands.quote(path+".copy")+" "+Commands.quote(path+".renamed")); } catch(Exception ignored) {}
            client.close();
        }
    }
    private static View find(View view,String text,Class<?> type) {
        if(type.isInstance(view) && (text.equals(view.getContentDescription()) || view instanceof TextView && text.contentEquals(((TextView)view).getText()))) return view;
        if(view instanceof ViewGroup) for(int i=0;i<((ViewGroup)view).getChildCount();i++) { View found=find(((ViewGroup)view).getChildAt(i),text,type); if(found!=null) return found; }
        return null;
    }
}
