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
 * Playwright APIRequestContext client for Module M6 (Client Plant Catalog,
 * Details, Purchase, My Purchases).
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
     * GET /api/client/public/plants with a query string (Guest - no Authorization
     * header).
     */
    public APIResponse getPublicPlants(String queryString) {
        String path = (queryString == null || queryString.isBlank())
                ? "/api/client/public/plants"
                : "/api/client/public/plants?" + queryString;
        return api.get(path);
    }

    /**
     * GET /api/client/public/plants?search=<encoded> (Guest - no Authorization
     * header).
     */
    public APIResponse searchPublicPlants(String searchTerm) {
        String encoded = URLEncoder.encode(searchTerm, StandardCharsets.UTF_8);
        return getPublicPlants("search=" + encoded);
    }

    /**
     * GET /api/client/public/plants with an explicit Bearer token (e.g. invalid
     * token testing).
     */
    public APIResponse getPublicPlantsWithToken(String token) {
        return api.get("/api/client/public/plants", authOptions(token));
    }

    /**
     * GET /api/client/public/plants/{id} (Guest - no Authorization header).
     */
    public APIResponse getPublicPlantById(long id) {
        return api.get("/api/client/public/plants/" + id);
    }

    /**
     * GET /api/client/public/categories (Guest - no Authorization header).
     */
    public APIResponse getPublicCategories() {
        return api.get("/api/client/public/categories");
    }

    /**
     * POST /api/client/public/auth/register (simulates Client web app registration
     * with X-Requested-With header).
     */
    public APIResponse registerClient(String fullName, String email, String username, String password) {
        Map<String, Object> body = new HashMap<>();
        body.put("fullName", fullName);
        body.put("email", email);
        body.put("username", username);
        body.put("password", password);
        body.put("confirmPassword", password);
        return api.post(
                "/api/client/public/auth/register",
                RequestOptions.create()
                        .setHeader("X-Requested-With", "XMLHttpRequest")
                        .setData(body));
    }

    /**
     * GET /api/client/plants/{id}/buy-info (Client protected endpoint).
     */
    public APIResponse getBuyInfo(long plantId, String token) {
        return api.get("/api/client/plants/" + plantId + "/buy-info", authOptions(token));
    }

    /**
     * POST /api/client/purchases (Client protected endpoint; pass null token to
     * test 401).
     */
    public APIResponse createPurchase(long plantId, int quantity, String token) {
        return createPurchaseWithQuantity(plantId, quantity, token);
    }

    /**
     * POST /api/client/purchases with an arbitrary quantity value (e.g. decimal 1.5 for validation testing).
     */
    public APIResponse createPurchaseWithQuantity(long plantId, Object quantity, String token) {
        Map<String, Object> body = new HashMap<>();
        body.put("plantId", plantId);
        body.put("quantity", quantity);
        return api.post("/api/client/purchases", authOptions(token).setData(body));
    }

    /**
     * GET /api/client/purchases (Client protected endpoint; default sort
     * purchaseDate desc).
     */
    public APIResponse getMyPurchases(String token) {
        return api.get("/api/client/purchases", authOptions(token));
    }

    /**
     * GET /api/client/purchases with query string.
     */
    public APIResponse getMyPurchases(String queryString, String token) {
        String path = (queryString == null || queryString.isBlank())
                ? "/api/client/purchases"
                : "/api/client/purchases?" + queryString;
        return api.get(path, authOptions(token));
    }

    /**
     * GET /api/admin/sales?search=<encoded> (Admin helper for cross-app
     * verification & cleanup).
     */
    public APIResponse searchAdminSales(String searchTerm, String adminToken) {
        String encoded = URLEncoder.encode(searchTerm, StandardCharsets.UTF_8);
        return api.get("/api/admin/sales?search=" + encoded, authOptions(adminToken));
    }

    /**
     * DELETE /api/admin/sales/{id} (Admin helper for cleaning up test purchases
     * before deleting plants).
     */
    public APIResponse deleteAdminSale(long saleId, String adminToken) {
        return api.delete("/api/admin/sales/" + saleId, authOptions(adminToken));
    }

    /**
     * DELETE /api/admin/categories/{id} (Admin helper for cleaning up temporary
     * categories).
     */
    public APIResponse deleteAdminCategory(long categoryId, String adminToken) {
        return api.delete("/api/admin/categories/" + categoryId, authOptions(adminToken));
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
