package com.eventsphere.security;

import java.io.IOException;

/** Transport seam for Cloudflare Siteverify; allows deterministic tests. */
public interface TurnstileClient {

    /** Returns the raw Siteverify JSON body; throws on transport/HTTP failure. */
    String verify(String secret, String token) throws IOException;
}
