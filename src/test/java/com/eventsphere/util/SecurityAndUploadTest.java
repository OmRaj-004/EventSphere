package com.eventsphere.util;

import com.eventsphere.security.AuthSecurityConfig;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SecurityAndUploadTest {

    @Test
    void validatesModelUrlsStrictly() {
        assertTrue(UploadUtil.isValidModelUrl("models/grand-ballroom.glb"));
        assertTrue(UploadUtil.isValidModelUrl("https://cdn.example.com/venue.glb"));

        assertFalse(UploadUtil.isValidModelUrl("javascript:alert(1)"));
        assertFalse(UploadUtil.isValidModelUrl("http://insecure.example.com/a.glb"));
        assertFalse(UploadUtil.isValidModelUrl("models/../secret.glb"));
        assertFalse(UploadUtil.isValidModelUrl("models/hall.txt"));
        assertFalse(UploadUtil.isValidModelUrl(""));
    }

    @Test
    void validatesGlbMagicHeader() throws IOException {
        byte[] valid = new byte[]{'g', 'l', 'T', 'F', 2, 0, 0, 0};
        assertTrue(UploadUtil.hasGlbMagicHeader(new ByteArrayInputStream(valid)));

        byte[] html = "<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8);
        assertFalse(UploadUtil.hasGlbMagicHeader(new ByteArrayInputStream(html)));

        byte[] tooShort = new byte[]{'g', 'l', 'T'};
        assertFalse(UploadUtil.hasGlbMagicHeader(new ByteArrayInputStream(tooShort)));
        assertFalse(UploadUtil.hasGlbMagicHeader(null));
    }

    @Test
    void generatesAndHashesTokensConsistently() {
        String t1 = TokenUtil.randomToken();
        String t2 = TokenUtil.randomToken();
        assertEquals(64, t1.length());
        assertNotEquals(t1, t2);

        String hash = TokenUtil.sha256("eventsphere-test-token");
        assertEquals(64, hash.length());
        assertEquals(hash, TokenUtil.sha256("eventsphere-test-token"));
        assertTrue(hash.matches("[0-9a-f]{64}"));
    }

    @Test
    void authSecurityConfigFailsClosedInProdWithoutHmacSecret() {
        AuthSecurityConfig prodMissing = new AuthSecurityConfig(
                Map.of("EVENTSPHERE_APP_PROFILE", "PROD")::get);
        assertFalse(prodMissing.isProductionReady());
        assertTrue(prodMissing.missingMandatorySettings().contains("EVENTSPHERE_HMAC_SECRET"));

        AuthSecurityConfig prodReady = new AuthSecurityConfig(Map.of(
                "EVENTSPHERE_APP_PROFILE", "PROD",
                "EVENTSPHERE_HMAC_SECRET", "0123456789abcdef0123456789abcdef",
                "EVENTSPHERE_TURNSTILE_MODE", "OFF")::get);
        assertTrue(prodReady.isProductionReady());
        assertTrue(prodReady.missingMandatorySettings().isEmpty());
    }

    @Test
    void dbUtilFailsFastInProdWhenPasswordMissing() {
        Map<String, String> prodMissing = Map.of("EVENTSPHERE_APP_PROFILE", "PROD");
        assertThrows(IllegalStateException.class, () -> DBUtil.resolveSettings(prodMissing::get));

        Map<String, String> prodOk = Map.of(
                "EVENTSPHERE_APP_PROFILE", "PROD",
                "EVENTSPHERE_DB_PASSWORD", "s3cr3t");
        DBUtil.DbSettings settings = DBUtil.resolveSettings(prodOk::get);
        assertEquals("s3cr3t", settings.password());

        Map<String, String> dev = Map.of();
        assertEquals("root", DBUtil.resolveSettings(dev::get).password());
    }
}
