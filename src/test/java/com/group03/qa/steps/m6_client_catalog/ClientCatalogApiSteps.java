package com.group03.qa.steps.m6_client_catalog;

import com.fasterxml.jackson.databind.JsonNode;
import com.group03.qa.api.AuthClient;
import com.group03.qa.api.ClientCatalogApiClient;
import com.group03.qa.api.PlantApiClient;
import com.group03.qa.config.ConfigManager;
import com.group03.qa.context.TestContext;
import com.microsoft.playwright.APIResponse;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Cucumber Step Definitions for Module M6 Client Plant Catalog API tests.
 */
public class ClientCatalogApiSteps {

    private static final Set<String> FORBIDDEN_CLIENT_FIELDS = Set.of(
            "username", "email", "password", "customer", "customerName",
            "clientId", "clientUsername", "userId", "fullName", "role", "token"
    );

    private final TestContext ctx;
    private ClientCatalogApiClient catalogApi;
    private PlantApiClient plantApi;

    private String matchingPlantName;
    private String nonMatchingPlantName;

    public ClientCatalogApiSteps(TestContext ctx) {
        this.ctx = ctx;
    }

    private ClientCatalogApiClient catalogApi() {
        if (catalogApi == null) {
            catalogApi = new ClientCatalogApiClient(ctx.api);
        }
        return catalogApi;
    }

    private PlantApiClient plantApi() {
        if (plantApi == null) {
            plantApi = new PlantApiClient(ctx.api);
        }
        return plantApi;
    }

    private String ensureAdminToken() {
        if (ctx.adminToken == null) {
            ctx.adminToken = new AuthClient(ctx.api)
                    .loginAdmin(ConfigManager.adminUser(), ConfigManager.adminPass());
        }
        return ctx.adminToken;
    }

    @Given("a matching plant with prefix {string} and a non-matching plant with prefix {string} exist in the catalog")
    public void seedMatchingAndNonMatchingPlants(String matchingPrefix, String nonMatchingPrefix) {
        String token = ensureAdminToken();
        long subCategoryId = plantApi().getFirstSubCategoryId(token);
        String suffix = String.valueOf(System.currentTimeMillis() % 100000);

        this.matchingPlantName = createSeedPlant(matchingPrefix + " " + suffix, subCategoryId, 12.50, 10, token);
        this.nonMatchingPlantName = createSeedPlant(nonMatchingPrefix + " " + suffix, subCategoryId, 8.00, 10, token);
    }

    @Given("at least {int} plants exist in the catalog")
    public void ensureMinimumPlantsExist(int minCount) {
        APIResponse initialResp = catalogApi().getPublicPlants();
        assertEquals(200, initialResp.status(), "Failed to query public catalog: " + initialResp.text());
        int existingCount = ClientCatalogApiClient.parseJson(initialResp).path("data").path("totalElements").asInt(0);

        if (existingCount >= minCount) {
            return;
        }

        String token = ensureAdminToken();
        long subCategoryId = plantApi().getFirstSubCategoryId(token);
        String batch = String.valueOf(System.currentTimeMillis() % 10000);
        int needed = minCount - existingCount;

        for (int i = 1; i <= needed; i++) {
            String name = String.format("QA Cat %02d %s", i, batch);
            createSeedPlant(name, subCategoryId, 10.00 + i, 10, token);
        }
    }

    @When("a Guest searches the public plant catalog with query {string}")
    public void guestSearchesPublicCatalog(String query) {
        ctx.lastResponse = catalogApi().searchPublicPlants(query);
        ctx.lastResponseJson = ClientCatalogApiClient.parseJson(ctx.lastResponse);
    }

    @When("a Guest requests the public plant catalog with default parameters")
    public void guestRequestsPublicCatalogDefault() {
        ctx.lastResponse = catalogApi().getPublicPlants();
        ctx.lastResponseJson = ClientCatalogApiClient.parseJson(ctx.lastResponse);
    }

    @Then("the public catalog response should include the matching plant and exclude the non-matching plant")
    public void verifyMatchingIncludedAndNonMatchingExcluded() {
        JsonNode content = ctx.lastResponseJson.path("data").path("content");
        assertTrue(content.isArray(), "Expected data.content to be an array");

        List<String> names = new ArrayList<>();
        for (JsonNode item : content) {
            names.add(item.path("name").asText());
        }

        assertTrue(names.contains(matchingPlantName),
                "Expected matching plant '" + matchingPlantName + "' in results, got: " + names);
        assertFalse(names.contains(nonMatchingPlantName),
                "Expected non-matching plant '" + nonMatchingPlantName + "' to be excluded, got: " + names);
    }

    @Then("the public catalog response should contain {int} plants sorted by name ascending on page {int} of size {int} with at least {int} total plants and at least {int} total pages")
    public void verifyDefaultCatalogPaginationAndSort(int expectedCount,
                                                      int expectedPage,
                                                      int expectedSize,
                                                      int minTotalElements,
                                                      int minTotalPages) {
        JsonNode data = ctx.lastResponseJson.path("data");
        JsonNode content = data.path("content");
        assertTrue(content.isArray(), "Expected data.content to be an array");
        assertEquals(expectedCount, content.size(), "Expected " + expectedCount + " plants on page 1");
        assertEquals(expectedPage, data.path("page").asInt(), "Unexpected data.page");
        assertEquals(expectedSize, data.path("size").asInt(), "Unexpected data.size");
        assertTrue(data.path("totalElements").asLong() >= minTotalElements,
                "Expected totalElements >= " + minTotalElements + ", got " + data.path("totalElements").asLong());
        assertTrue(data.path("totalPages").asInt() >= minTotalPages,
                "Expected totalPages >= " + minTotalPages + ", got " + data.path("totalPages").asInt());

        List<String> names = new ArrayList<>();
        for (JsonNode item : content) {
            names.add(item.path("name").asText());
        }

        for (int i = 1; i < names.size(); i++) {
            String prev = names.get(i - 1);
            String curr = names.get(i);
            assertTrue(prev.compareToIgnoreCase(curr) <= 0,
                    "Expected plants sorted by name ascending, but '" + prev + "' appeared before '" + curr + "' in " + names);
        }
    }

    @Then("the public catalog response should contain no client-specific data")
    public void verifyNoClientSpecificData() {
        JsonNode data = ctx.lastResponseJson.path("data");
        assertNoForbiddenFields(data, "data");
    }

    private void assertNoForbiddenFields(JsonNode node, String path) {
        if (node.isObject()) {
            node.fieldNames().forEachRemaining(field -> {
                assertFalse(FORBIDDEN_CLIENT_FIELDS.contains(field),
                        "Public catalog response leaked client-specific field '" + path + "." + field + "'");
                assertNoForbiddenFields(node.get(field), path + "." + field);
            });
        } else if (node.isArray()) {
            for (int i = 0; i < node.size(); i++) {
                assertNoForbiddenFields(node.get(i), path + "[" + i + "]");
            }
        }
    }

    private String createSeedPlant(String rawName, long subCategoryId, double price, int quantity, String token) {
        String name = rawName.length() > 25 ? rawName.substring(0, 25).trim() : rawName.trim();
        Map<String, Object> payload = new HashMap<>();
        payload.put("name", name);
        payload.put("categoryId", subCategoryId);
        payload.put("price", price);
        payload.put("quantity", quantity);

        APIResponse resp = plantApi().createPlant(payload, token);
        assertEquals(201, resp.status(), "Failed to seed plant '" + name + "': " + resp.text());
        long id = PlantApiClient.parseJson(resp).path("data").path("id").asLong();
        ctx.addCleanup(() -> plantApi().deletePlant(id, token));
        return name;
    }
}
