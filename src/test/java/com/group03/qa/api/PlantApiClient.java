package com.group03.qa.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.microsoft.playwright.APIRequestContext;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.options.RequestOptions;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Playwright APIRequestContext client for Module M2 (Admin Plant Management).
 */
public class PlantApiClient {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private final APIRequestContext api;

    public PlantApiClient(APIRequestContext api) {
        this.api = api;
    }

    public APIResponse createPlant(Map<String, Object> payload, String token) {
        return api.post(
                "/api/admin/plants",
                authOptions(token).setData(payload)
        );
    }

    public APIResponse listPlants(String queryString, String token) {
        String path = (queryString == null || queryString.isBlank())
                ? "/api/admin/plants"
                : "/api/admin/plants?" + queryString;
        return api.get(path, authOptions(token));
    }

    public APIResponse searchPlantsByName(String name, String token) {
        String encoded = URLEncoder.encode(name, StandardCharsets.UTF_8);
        return listPlants("search=" + encoded, token);
    }

    public APIResponse getPlant(long id, String token) {
        return api.get("/api/admin/plants/" + id, authOptions(token));
    }

    public APIResponse updatePlant(long id, Map<String, Object> payload, String token) {
        return api.put(
                "/api/admin/plants/" + id,
                authOptions(token).setData(payload)
        );
    }

    public APIResponse deletePlant(long id, String token) {
        return api.delete("/api/admin/plants/" + id, authOptions(token));
    }

    public APIResponse listSubCategories(String token) {
        return api.get("/api/admin/categories/sub", authOptions(token));
    }

    public APIResponse listMainCategories(String token) {
        return api.get("/api/admin/categories/main", authOptions(token));
    }

    public APIResponse createCategory(String name, Long parentId, String token) {
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("parentId", parentId);
        return api.post("/api/admin/categories", authOptions(token).setData(body));
    }

    public APIResponse deleteCategory(long id, String token) {
        return api.delete("/api/admin/categories/" + id, authOptions(token));
    }

    public APIResponse createSale(long plantId, int quantity, String token) {
        Map<String, Object> body = new HashMap<>();
        body.put("plantId", plantId);
        body.put("quantity", quantity);
        return api.post("/api/admin/sales", authOptions(token).setData(body));
    }

    public APIResponse deleteSale(long saleId, String token) {
        return api.delete("/api/admin/sales/" + saleId, authOptions(token));
    }

    /**
     * Returns the ID of an existing sub-category, or creates a fallback main + sub-category
     * if the database has no sub-categories yet.
     */
    public long getFirstSubCategoryId(String token) {
        APIResponse response = listSubCategories(token);
        if (response.status() != 200) {
            throw new IllegalStateException(
                    "Failed to list sub-categories (HTTP " + response.status() + "): " + response.text()
            );
        }

        JsonNode data = parseJson(response).path("data");
        if (data.isArray() && !data.isEmpty()) {
            return data.get(0).path("id").asLong();
        }

        // Fallback for a fresh empty DB: create a main category and a sub-category under it
        APIResponse mainResp = createCategory("Indoor", null, token);
        long mainId;
        if (mainResp.status() == 201) {
            mainId = parseJson(mainResp).path("data").path("id").asLong();
        } else {
            JsonNode mainList = parseJson(listMainCategories(token)).path("data");
            mainId = mainList.get(0).path("id").asLong();
        }

        APIResponse subResp = createCategory("Ferns", mainId, token);
        if (subResp.status() != 201) {
            throw new IllegalStateException(
                    "Failed to create fallback sub-category (HTTP " + subResp.status() + "): " + subResp.text()
            );
        }
        return parseJson(subResp).path("data").path("id").asLong();
    }

    /**
     * Returns the ID of an existing main category, or creates a fallback main category if none exist.
     */
    public long getFirstMainCategoryId(String token) {
        APIResponse response = listMainCategories(token);
        if (response.status() != 200) {
            throw new IllegalStateException(
                    "Failed to list main categories (HTTP " + response.status() + "): " + response.text()
            );
        }

        JsonNode data = parseJson(response).path("data");
        if (data.isArray() && !data.isEmpty()) {
            return data.get(0).path("id").asLong();
        }

        APIResponse mainResp = createCategory("Indoor", null, token);
        if (mainResp.status() != 201) {
            throw new IllegalStateException(
                    "Failed to create fallback main category (HTTP " + mainResp.status() + "): " + mainResp.text()
            );
        }
        return parseJson(mainResp).path("data").path("id").asLong();
    }

    public static JsonNode parseJson(APIResponse response) {
        try {
            return MAPPER.readTree(response.text());
        } catch (IOException e) {
            throw new IllegalStateException("Failed to parse JSON response: " + response.text(), e);
        }
    }

    private RequestOptions authOptions(String token) {
        RequestOptions options = RequestOptions.create();
        if (token != null && !token.isBlank()) {
            options.setHeader("Authorization", "Bearer " + token);
        }
        return options;
    }
}
