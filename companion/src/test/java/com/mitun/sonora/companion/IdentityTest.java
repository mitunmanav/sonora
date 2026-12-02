package com.mitun.sonora.companion;
import org.junit.Test;
import java.security.*;
import java.security.cert.X509Certificate;
import static org.junit.Assert.*;

public class IdentityTest {
    @Test public void generatedCertificateParsesAndVerifiesItsOwnSignature() throws Exception {
        KeyPairGenerator generator=KeyPairGenerator.getInstance("RSA"); generator.initialize(2048);
        KeyPair pair=generator.generateKeyPair(); X509Certificate cert=(X509Certificate)Identity.certificate(pair);
        cert.checkValidity(); cert.verify(pair.getPublic());
        assertArrayEquals(pair.getPublic().getEncoded(),cert.getPublicKey().getEncoded());
        assertEquals("CN=Sonora Companion",cert.getSubjectX500Principal().getName());
    }
}
