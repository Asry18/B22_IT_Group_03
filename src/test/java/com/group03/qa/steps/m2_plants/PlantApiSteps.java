package com.group03.qa.steps.m2_plants;

import com.fasterxml.jackson.databind.JsonNode;
import com.group03.qa.api.AuthClient;
import com.group03.qa.api.PlantApiClient;
import com.group03.qa.config.ConfigManager;
import com.group03.qa.context.TestContext;
import com.microsoft.playwright.APIResponse;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Cucumber Step Definitions for Module M2 Admin Plant Management API tests.
 */
public class PlantApiSteps {

    private final TestContext ctx;
    private PlantApiClient plantApi;
    private String lastCreatedPlantName;

    public PlantApiSteps(TestContext ctx) {
        this.ctx = ctx;
    }

    private PlantApiClient plantApi() {
        if (plantApi == null) {
            plantApi = new PlantApiClient(ctx.api);
        }
        return plantApi;
    }

    private String uniquePlantName(String namePrefix) {
        String uniqueSuffix = String.valueOf(System.currentTimeMillis() % 100000);
        String plantName = (namePrefix + " " + uniqueSuffix).trim();
        return plantName.length() > 25 ? plantName.substring(0, 25).trim() : plantName;
    }

    private void submitCreatePlant(Map<String, Object> payload) {
        ctx.lastResponse = plantApi().createPlant(payload, ctx.adminToken);
        ctx.lastResponseJson = PlantApiClient.parseJson(ctx.lastResponse);

        // Register automatic cleanup whenever a plant is created
        if (ctx.lastResponse.status() == 201) {
            long createdId = ctx.lastResponseJson.path("data").path("id").asLong(-1);
            if (createdId > 0) {
                final long idToDelete = createdId;
                ctx.addCleanup(() -> plantApi().deletePlant(idToDelete, ctx.adminToken));
            }
        }
    }

    @Given("I am authenticated as Admin via API")
    public void authenticateAsAdmin() {
        AuthClient authClient = new AuthClient(ctx.api);
        ctx.adminToken = authClient.loginAdmin(ConfigManager.adminUser(), ConfigManager.adminPass());
    }

    @Given("a plant already exists with name prefix {string} price {double} and quantity {int}")
    public void seedExistingPlant(String namePrefix, double price, int quantity) {
        postNewPlantWithUniqueName(namePrefix, price, quantity);
        assertEquals(201, ctx.lastResponse.status(), "Failed to seed plant: " + ctx.lastResponse.text());
    }

    @When("I POST a new plant with name prefix {string} price {double} and quantity {int} in a valid sub-category")
    public void postNewPlantWithUniqueName(String namePrefix, double price, int quantity) {
        long subCategoryId = plantApi().getFirstSubCategoryId(ctx.adminToken);
        this.lastCreatedPlantName = uniquePlantName(namePrefix);

        Map<String, Object> payload = new HashMap<>();
        payload.put("name", lastCreatedPlantName);
        payload.put("categoryId", subCategoryId);
        payload.put("price", price);
        payload.put("quantity", quantity);

        submitCreatePlant(payload);
    }

    @When("I POST a new plant with name prefix {string} raw price {string} and quantity {int} in a valid sub-category")
    public void postNewPlantWithRawPrice(String namePrefix, String rawPrice, int quantity) {
        long subCategoryId = plantApi().getFirstSubCategoryId(ctx.adminToken);
        this.lastCreatedPlantName = uniquePlantName(namePrefix);

        Map<String, Object> payload = new HashMap<>();
        payload.put("name", lastCreatedPlantName);
        payload.put("categoryId", subCategoryId);
        payload.put("price", rawPrice);
        payload.put("quantity", quantity);

        submitCreatePlant(payload);
    }

    @When("I POST a duplicate plant with the same name in uppercase price {double} and quantity {int}")
    public void postDuplicateUppercasePlant(double price, int quantity) {
        long subCategoryId = plantApi().getFirstSubCategoryId(ctx.adminToken);

        Map<String, Object> payload = new HashMap<>();
        payload.put("name", lastCreatedPlantName.toUpperCase());
        payload.put("categoryId", subCategoryId);
        payload.put("price", price);
        payload.put("quantity", quantity);

        submitCreatePlant(payload);
    }

    @When("I POST a new plant with name prefix {string} price {double} and quantity {int} in a main category")
    public void postPlantInMainCategory(String namePrefix, double price, int quantity) {
        long mainCategoryId = plantApi().getFirstMainCategoryId(ctx.adminToken);
        this.lastCreatedPlantName = uniquePlantName(namePrefix);

        Map<String, Object> payload = new HashMap<>();
        payload.put("name", lastCreatedPlantName);
        payload.put("categoryId", mainCategoryId);
        payload.put("price", price);
        payload.put("quantity", quantity);

        submitCreatePlant(payload);
    }

    @Then("the API response status should be {int}")
    public void verifyStatus(int expectedStatus) {
        assertEquals(
                expectedStatus,
                ctx.lastResponse.status(),
                "Unexpected HTTP status. Body: " + ctx.lastResponse.text()
        );
    }

    @Then("the API response should have success {word} and message {string}")
    public void verifySuccessAndMessage(String expectedSuccess, String expectedMessage) {
        assertEquals(Boolean.parseBoolean(expectedSuccess), ctx.lastResponseJson.path("success").asBoolean());
        assertEquals(expectedMessage, ctx.lastResponseJson.path("message").asText());
    }

    @Then("the created plant should have price {bigdecimal} quantity {int} and lowStock {word}")
    public void verifyCreatedPlantFields(BigDecimal expectedPrice, int expectedQuantity, String expectedLowStock) {
        JsonNode data = ctx.lastResponseJson.path("data");
        assertEquals(lastCreatedPlantName, data.path("name").asText());
        assertEquals(0, expectedPrice.compareTo(data.path("price").decimalValue()),
                "Expected price " + expectedPrice + " but got " + data.path("price"));
        assertEquals(expectedQuantity, data.path("quantity").asInt());
        assertEquals(Boolean.parseBoolean(expectedLowStock), data.path("lowStock").asBoolean());
    }

    @Then("searching plants by the created name should return it with price {bigdecimal} and quantity {int}")
    public void verifyPlantPersistedInSearch(BigDecimal expectedPrice, int expectedQuantity) {
        APIResponse searchResp = plantApi().searchPlantsByName(lastCreatedPlantName, ctx.adminToken);
        assertEquals(200, searchResp.status(), "Search failed: " + searchResp.text());

        JsonNode content = PlantApiClient.parseJson(searchResp).path("data").path("content");
        assertTrue(content.isArray(), "Expected data.content array");

        JsonNode matched = null;
        for (JsonNode item : content) {
            if (lastCreatedPlantName.equals(item.path("name").asText())) {
                matched = item;
                break;
            }
        }

        assertNotNull(matched, "Created plant '" + lastCreatedPlantName + "' not found in GET search results");
        assertEquals(0, expectedPrice.compareTo(matched.path("price").decimalValue()),
                "Expected persisted price " + expectedPrice + " but got " + matched.path("price"));
        assertEquals(expectedQuantity, matched.path("quantity").asInt());
    }

    @Then("the API response field error for {string} should be {string}")
    public void verifyFieldError(String fieldName, String expectedError) {
        JsonNode errors = ctx.lastResponseJson.path("errors");
        assertEquals(
                expectedError,
                errors.path(fieldName).asText(),
                "Unexpected field error for '" + fieldName + "'. Full body: " + ctx.lastResponse.text()
        );
    }

    @Then("searching plants by the created name should return no results")
    public void verifyPlantNotPersistedInSearch() {
        APIResponse searchResp = plantApi().searchPlantsByName(lastCreatedPlantName, ctx.adminToken);
        assertEquals(200, searchResp.status(), "Search failed: " + searchResp.text());

        JsonNode content = PlantApiClient.parseJson(searchResp).path("data").path("content");
        assertTrue(content.isArray(), "Expected data.content array");
        assertEquals(0, content.size(),
                "Expected no plant matching '" + lastCreatedPlantName + "', but found: " + content);
    }
}
