package com.group03.qa.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.microsoft.playwright.APIRequestContext;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.options.RequestOptions;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Playwright API client for public Client registration and catalog endpoints.
 */
public class ClientRegistrationApiClient {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private final APIRequestContext api;

    public ClientRegistrationApiClient(APIRequestContext api) {
        this.api = api;
    }

    public APIResponse register(Map<String, Object> payload) {
        return api.post(
                "/api/client/public/auth/register",
                RequestOptions.create().setData(payload)
        );
    }

    public APIResponse getRegistration() {
        return api.get("/api/client/public/auth/register");
    }

    public APIResponse getHealth() {
        return api.get("/api/health");
    }

    public APIResponse getPublicPlants(String token) {
        RequestOptions options = RequestOptions.create();
        if (token != null && !token.isBlank()) {
            options.setHeader("Authorization", "Bearer " + token);
        }
        return api.get("/api/client/public/plants", options);
    }

    public APIResponse searchAdminUsers(String search, String token) {
        String encodedSearch = URLEncoder.encode(search, StandardCharsets.UTF_8);
        return api.get(
                "/api/admin/users?search=" + encodedSearch + "&status=ALL&size=100",
                RequestOptions.create().setHeader("Authorization", "Bearer " + token)
        );
    }

    public static JsonNode parseJson(APIResponse response) {
        try {
            return MAPPER.readTree(response.text());
        } catch (IOException e) {
            throw new IllegalStateException("Failed to parse JSON response: " + response.text(), e);
        }
    }
}
