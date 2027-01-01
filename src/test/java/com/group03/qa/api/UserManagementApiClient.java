package com.group03.qa.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.microsoft.playwright.APIRequestContext;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.options.RequestOptions;

import java.io.IOException;
import java.util.Map;

/**
 * Playwright API client for Module M4: Admin User Management (SRS 6.6) and Dashboard (SRS 6.2).
 * Also creates and removes the isolated test data (clients, plants, sales) that M4 scenarios need.
 */
public class UserManagementApiClient {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private final APIRequestContext api;

    public UserManagementApiClient(APIRequestContext api) {
        this.api = api;
    }

    private static RequestOptions auth(String token) {
        RequestOptions options = RequestOptions.create();
        if (token != null && !token.isBlank()) {
            options.setHeader("Authorization", "Bearer " + token);
        }
        return options;
    }

    // ---------- Dashboard ----------
    public APIResponse getDashboardSummary(String token) {
        return api.get("/api/admin/dashboard/summary", auth(token));
    }

    // ---------- Users ----------
    public APIResponse getUsers(String query, String token) {
        String path = "/api/admin/users" + (query == null || query.isBlank() ? "" : "?" + query);
        return api.get(path, auth(token));
    }

    public APIResponse deactivate(long id, String token) {
        return api.patch("/api/admin/users/" + id + "/deactivate", auth(token));
    }

    public APIResponse activate(long id, String token) {
        return api.patch("/api/admin/users/" + id + "/activate", auth(token));
    }

    public APIResponse getClientMe(String clientToken) {
        return api.get("/api/client/me", auth(clientToken));
    }

    /** Finds a Client by exact username, or returns null. */
    public JsonNode findUser(String username, String adminToken) {
        JsonNode body = parseJson(getUsers("search=" + username + "&size=100", adminToken));
        for (JsonNode user : body.path("data").path("content")) {
            if (user.path("username").asText().equals(username)) {
                return user;
            }
        }
        return null;
    }

    /** Registers a new Client through the public registration API and returns its admin-side id. */
    public long registerClient(String username, String password, String adminToken) {
        APIResponse response = api.post("/api/client/public/auth/register", RequestOptions.create().setData(Map.of(
                "fullName", "M4 Test " + username,
                "email", username.toLowerCase() + "@m4test.com",
                "username", username,
                "password", password,
                "confirmPassword", password
        )));
        if (response.status() != 201) {
            throw new IllegalStateException("Failed to register M4 client " + username + ": " + response.text());
        }
        return findUser(username, adminToken).path("id").asLong();
    }

    // ---------- Test data used by Dashboard scenarios ----------
    public long firstSubCategoryId(String adminToken) {
        JsonNode body = parseJson(api.get("/api/admin/categories?size=100", auth(adminToken)));
        for (JsonNode c : body.path("data").path("content")) {
            if (!c.path("parentId").isNull() && !c.path("parentId").isMissingNode()) {
                return c.path("id").asLong();
            }
        }
        throw new IllegalStateException("No sub-category exists. Create one in the Admin App first.");
    }

    public APIResponse createPlant(String name, long categoryId, double price, int quantity, String adminToken) {
        return api.post("/api/admin/plants", auth(adminToken).setData(Map.of(
                "name", name, "categoryId", categoryId, "price", price, "quantity", quantity)));
    }

    public APIResponse deletePlant(long id, String adminToken) {
        return api.delete("/api/admin/plants/" + id, auth(adminToken));
    }

    public APIResponse createAdminSale(long plantId, int quantity, String adminToken) {
        return api.post("/api/admin/sales", auth(adminToken).setData(Map.of("plantId", plantId, "quantity", quantity)));
    }

    public APIResponse createClientPurchase(long plantId, int quantity, String clientToken) {
        return api.post("/api/client/purchases", auth(clientToken).setData(Map.of("plantId", plantId, "quantity", quantity)));
    }

    public APIResponse deleteSale(long id, String adminToken) {
        return api.delete("/api/admin/sales/" + id, auth(adminToken));
    }

    public static JsonNode parseJson(APIResponse response) {
        try {
            String text = response.text();
            return MAPPER.readTree(text == null || text.isBlank() ? "{}" : text);
        } catch (IOException e) {
            throw new IllegalStateException("Response is not JSON: " + response.text(), e);
        }
    }
}
