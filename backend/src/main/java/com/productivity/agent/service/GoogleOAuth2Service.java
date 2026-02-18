package com.productivity.agent.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

@Service
public class GoogleOAuth2Service {

    private static final Logger log = LoggerFactory.getLogger(GoogleOAuth2Service.class);

    private static final String SCOPE = "https://www.googleapis.com/auth/calendar.events";
    private static final String AUTH_URL = "https://accounts.google.com/o/oauth2/v2/auth";
    private static final String TOKEN_URL = "https://oauth2.googleapis.com/token";

    @Value("${google.client-id:}")
    private String clientId;

    @Value("${google.client-secret:}")
    private String clientSecret;

    @Value("${google.redirect-uri:}")
    private String redirectUri;

    /** Returns true if Google OAuth is configured (client_id and client_secret set). */
    public boolean isConfigured() {
        return clientId != null && !clientId.isBlank()
            && clientSecret != null && !clientSecret.isBlank();
    }

    public String buildAuthorizationUrl() {
        return buildAuthorizationUrl(UUID.randomUUID().toString());
    }

    public String buildAuthorizationUrl(String state) {
        String cid = clientId != null ? clientId : "";
        String redirect = redirectUri != null ? redirectUri : "";
        String st = state != null ? state : UUID.randomUUID().toString();
        return AUTH_URL + "?response_type=code&client_id=" + URLEncoder.encode(cid, StandardCharsets.UTF_8)
            + "&redirect_uri=" + URLEncoder.encode(redirect, StandardCharsets.UTF_8)
            + "&scope=" + URLEncoder.encode(SCOPE, StandardCharsets.UTF_8)
            + "&access_type=offline&prompt=consent&state=" + URLEncoder.encode(st, StandardCharsets.UTF_8);
    }

    public String exchangeCodeForRefreshToken(String code) {
        if (clientId.isBlank() || clientSecret.isBlank()) {
            throw new IllegalStateException("Google OAuth not configured");
        }
        String body = "code=" + URLEncoder.encode(code, StandardCharsets.UTF_8)
            + "&client_id=" + URLEncoder.encode(clientId, StandardCharsets.UTF_8)
            + "&client_secret=" + URLEncoder.encode(clientSecret, StandardCharsets.UTF_8)
            + "&redirect_uri=" + URLEncoder.encode(redirectUri, StandardCharsets.UTF_8)
            + "&grant_type=authorization_code";
        java.net.http.HttpClient client = java.net.http.HttpClient.newHttpClient();
        java.net.http.HttpRequest request = java.net.http.HttpRequest.newBuilder()
            .uri(java.net.URI.create(TOKEN_URL))
            .header("Content-Type", "application/x-www-form-urlencoded")
            .POST(java.net.http.HttpRequest.BodyPublishers.ofString(body))
            .build();
        try {
            java.net.http.HttpResponse<String> response = client.send(request, java.net.http.HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new RuntimeException("Token exchange failed: " + response.body());
            }
            com.fasterxml.jackson.databind.JsonNode node = new com.fasterxml.jackson.databind.ObjectMapper().readTree(response.body());
            if (!node.has("refresh_token")) {
                throw new RuntimeException("No refresh_token in response");
            }
            return node.get("refresh_token").asText();
        } catch (Exception e) {
            log.warn("OAuth token exchange failed: {}", e.getMessage());
            throw new RuntimeException(e);
        }
    }
}
