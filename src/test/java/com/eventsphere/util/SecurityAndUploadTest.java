package com.eventsphere.util;

import org.junit.jupiter.api.Test;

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
