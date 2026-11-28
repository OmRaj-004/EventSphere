package com.eventsphere.security;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/** Default TurnstileClient using the JDK HttpClient with bounded timeouts. */
public final class TurnstileHttpClient implements TurnstileClient {

    private final AuthSecurityConfig config;
    private final HttpClient httpClient;

    public TurnstileHttpClient(AuthSecurityConfig config) {
        this.config = config;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(config.turnstileConnectTimeoutMillis()))
                .build();
    }

    @Override
    public String verify(String secret, String token) throws IOException {
        String body = "secret=" + URLEncoder.encode(secret, StandardCharsets.UTF_8)
                + "&response=" + URLEncoder.encode(token, StandardCharsets.UTF_8);
        HttpRequest request = HttpRequest.newBuilder(URI.create(config.turnstileVerifyUrl()))
                .timeout(Duration.ofMillis(config.turnstileRequestTimeoutMillis()))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        try {
            HttpResponse<String> response = httpClient.send(request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IOException("Siteverify returned HTTP " + response.statusCode());
            }
            return response.body();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Siteverify interrupted", e);
        }
    }
}
