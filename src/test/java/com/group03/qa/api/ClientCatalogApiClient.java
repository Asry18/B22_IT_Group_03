package com.group03.qa.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.microsoft.playwright.APIRequestContext;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.options.RequestOptions;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Playwright APIRequestContext client for Module M6 (Client Plant Catalog & Purchase).
 */
public class ClientCatalogApiClient {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private final APIRequestContext api;

    public ClientCatalogApiClient(APIRequestContext api) {
        this.api = api;
    }

    /**
     * GET /api/client/public/plants (Guest - no Authorization header).
     */
    public APIResponse getPublicPlants() {
        return api.get("/api/client/public/plants");
    }

    /**
     * GET /api/client/public/plants with a query string (Guest - no Authorization header).
     */
    public APIResponse getPublicPlants(String queryString) {
        String path = (queryString == null || queryString.isBlank())
                ? "/api/client/public/plants"
                : "/api/client/public/plants?" + queryString;
        return api.get(path);
    }

    /**
     * GET /api/client/public/plants?search=<encoded> (Guest - no Authorization header).
     */
    public APIResponse searchPublicPlants(String searchTerm) {
        String encoded = URLEncoder.encode(searchTerm, StandardCharsets.UTF_8);
        return getPublicPlants("search=" + encoded);
    }

    /**
     * GET /api/client/public/plants with an explicit Bearer token (e.g. invalid token testing).
     */
    public APIResponse getPublicPlantsWithToken(String token) {
        RequestOptions options = RequestOptions.create();
        if (token != null && !token.isBlank()) {
            options.setHeader("Authorization", "Bearer " + token);
        }
        return api.get("/api/client/public/plants", options);
    }

    /**
     * GET /api/client/public/plants/{id} (Guest - no Authorization header).
     */
    public APIResponse getPublicPlantById(long id) {
        return api.get("/api/client/public/plants/" + id);
    }

    public static JsonNode parseJson(APIResponse response) {
        try {
            return MAPPER.readTree(response.text());
        } catch (IOException e) {
            throw new IllegalStateException("Failed to parse JSON response: " + response.text(), e);
        }
    }
}
