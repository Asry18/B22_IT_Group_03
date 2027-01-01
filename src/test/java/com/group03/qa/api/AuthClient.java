package com.group03.qa.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.microsoft.playwright.APIRequestContext;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.options.RequestOptions;

import java.io.IOException;
import java.util.Map;

/**
 * Shared authentication helper for QA Training App Admin & Client JWT logins.
 */
public class AuthClient {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private final APIRequestContext api;

    public AuthClient(APIRequestContext api) {
        this.api = api;
    }

    public String loginAdmin(String username, String password) {
        return login("/api/admin/auth/login", username, password);
    }

    public String loginClient(String username, String password) {
        return login("/api/client/public/auth/login", username, password);
    }

    public APIResponse attemptAdminLogin(String username, String password) {
        return submitLogin("/api/admin/auth/login", username, password);
    }

    public APIResponse attemptClientLogin(String username, String password) {
        return submitLogin("/api/client/public/auth/login", username, password);
    }

    private String login(String endpoint, String username, String password) {
        APIResponse response = submitLogin(endpoint, username, password);

        if (response.status() != 200) {
            throw new IllegalStateException(
                    "Login failed at " + endpoint + " (HTTP " + response.status() + "): " + response.text()
            );
        }

        try {
            JsonNode root = MAPPER.readTree(response.text());
            JsonNode tokenNode = root.path("data").path("token");
            if (tokenNode.isMissingNode() || tokenNode.asText().isBlank()) {
                throw new IllegalStateException("Login response missing data.token: " + response.text());
            }
            return tokenNode.asText();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to parse login response JSON", e);
        }
    }

    private APIResponse submitLogin(String endpoint, String username, String password) {
        return api.post(
                endpoint,
                RequestOptions.create().setData(Map.of(
                        "username", username,
                        "password", password
                ))
        );
    }
}
