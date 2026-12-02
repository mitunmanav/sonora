package com.mitun.sonora.companion;

import android.content.Context;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.AtomicFile;
import java.io.*;
import java.math.BigInteger;
import java.security.*;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.security.spec.PKCS8EncodedKeySpec;
import java.text.SimpleDateFormat;
import java.util.*;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import javax.security.auth.x500.X500Principal;

/** One installation identity; private key encrypted with a non-exportable wrapping key. */
final class Identity {
    final PrivateKey key;
    final Certificate certificate;
    private Identity(PrivateKey key, Certificate certificate) { this.key = key; this.certificate = certificate; }

    static Identity load(Context context) throws Exception {
        KeyStore store = KeyStore.getInstance("AndroidKeyStore"); store.load(null);
        String alias = "sonora-companion-identity";
        if (!store.containsAlias(alias)) {
            KeyGenerator generator = KeyGenerator.getInstance("AES", "AndroidKeyStore");
            generator.init(new KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
            generator.generateKey();
        }
        SecretKey wrapping = (SecretKey) store.getKey(alias, null);
        AtomicFile file = new AtomicFile(new File(context.getNoBackupFilesDir(), "adb-identity"));
        if (file.getBaseFile().exists()) {
            byte[] bytes = file.readFully();
            if (bytes.length < 30 || bytes.length > 16384) throw new IOException("Stored identity is unavailable");
            Cipher decrypt = Cipher.getInstance("AES/GCM/NoPadding");
            decrypt.init(Cipher.DECRYPT_MODE, wrapping, new GCMParameterSpec(128, Arrays.copyOf(bytes, 12)));
            byte[] plain = decrypt.doFinal(bytes, 12, bytes.length - 12);
            try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(plain))) {
                int length = in.readInt();
                if (length < 1 || length > 4096) throw new IOException("Stored identity is unavailable");
                byte[] privateBytes = new byte[length]; in.readFully(privateBytes);
                PrivateKey key = KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(privateBytes));
                Arrays.fill(privateBytes, (byte) 0);
                Certificate cert = CertificateFactory.getInstance("X.509").generateCertificate(in);
                return new Identity(key, cert);
            } finally { Arrays.fill(plain, (byte) 0); }
        }
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA"); generator.initialize(2048);
        KeyPair pair = generator.generateKeyPair();
        Certificate cert = certificate(pair);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bytes);
        byte[] privateBytes = pair.getPrivate().getEncoded();
        out.writeInt(privateBytes.length); out.write(privateBytes); out.write(cert.getEncoded());
        Cipher encrypt = Cipher.getInstance("AES/GCM/NoPadding"); encrypt.init(Cipher.ENCRYPT_MODE, wrapping);
        FileOutputStream disk = file.startWrite();
        try { disk.write(encrypt.getIV()); disk.write(encrypt.doFinal(bytes.toByteArray())); file.finishWrite(disk); }
        catch (Exception failure) { file.failWrite(disk); throw failure; }
        finally { Arrays.fill(privateBytes, (byte) 0); }
        return new Identity(pair.getPrivate(), cert);
    }

    static Certificate certificate(KeyPair pair) throws Exception {
        byte[] algorithm = der(0x30, new byte[]{6,9,42,(byte)134,72,(byte)134,(byte)247,13,1,1,11,5,0});
        byte[] name = new X500Principal("CN=Sonora Companion").getEncoded();
        SimpleDateFormat date = new SimpleDateFormat("yyyyMMddHHmmss'Z'", Locale.US); date.setTimeZone(TimeZone.getTimeZone("UTC"));
        long now = System.currentTimeMillis();
        byte[] validity = der(0x30, der(0x18, date.format(new Date(now - 86400000L)).getBytes("US-ASCII")),
                der(0x18, date.format(new Date(now + 315360000000L)).getBytes("US-ASCII")));
        byte[] tbs = der(0x30, der(0xa0, der(2, new byte[]{2})), der(2, new BigInteger(120, new SecureRandom()).add(BigInteger.ONE).toByteArray()),
                algorithm, name, validity, name, pair.getPublic().getEncoded());
        Signature signer = Signature.getInstance("SHA256withRSA"); signer.initSign(pair.getPrivate()); signer.update(tbs);
        byte[] signed = signer.sign(); byte[] bits = new byte[signed.length + 1]; System.arraycopy(signed, 0, bits, 1, signed.length);
        return CertificateFactory.getInstance("X.509").generateCertificate(new ByteArrayInputStream(der(0x30, tbs, algorithm, der(3, bits))));
    }

    private static byte[] der(int tag, byte[]... parts) throws IOException {
        ByteArrayOutputStream content = new ByteArrayOutputStream(); for (byte[] part : parts) content.write(part);
        byte[] bytes = content.toByteArray(); ByteArrayOutputStream out = new ByteArrayOutputStream(); out.write(tag);
        if (bytes.length < 128) out.write(bytes.length);
        else if (bytes.length < 256) { out.write(0x81); out.write(bytes.length); }
        else { out.write(0x82); out.write(bytes.length >> 8); out.write(bytes.length); }
        out.write(bytes); return out.toByteArray();
    }
}
