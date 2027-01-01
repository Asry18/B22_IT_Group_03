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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Cucumber Step Definitions for Module M2 Admin Plant Management API tests.
 */
public class PlantApiSteps {

    private final TestContext ctx;
    private PlantApiClient plantApi;
    private String lastCreatedPlantName;
    private long lastCreatedPlantId;
    private long lastCreatedCategoryId;
    private long filterMainCategoryId;
    private String filterPlantA;
    private String filterPlantB;
    private String otherCategoryPlant;
    private long paginationSubCategoryId;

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
                this.lastCreatedPlantId = createdId;
                this.lastCreatedCategoryId = ctx.lastResponseJson.path("data").path("categoryId").asLong(-1);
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

    @Given("I am authenticated as a Client user via API")
    public void authenticateAsClient() {
        AuthClient authClient = new AuthClient(ctx.api);
        ctx.clientToken = authClient.loginClient(ConfigManager.clientUser(), ConfigManager.clientPass());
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

    @When("I POST a new plant with an empty JSON body")
    public void postEmptyPlantBody() {
        submitCreatePlant(new HashMap<>());
    }

    @Given("plants exist across two sub-categories of a main category and one plant under another main category")
    public void seedCategoryFilterPlants() {
        String tag = String.valueOf(System.currentTimeMillis() % 10000);

        // Main category 1 + two sub-categories (names <= 10 chars per CategoryRequest constraint)
        long main1Id = createCategoryWithCleanup("M1" + tag, null);
        long sub1AId = createCategoryWithCleanup("S1A" + tag, main1Id);
        long sub1BId = createCategoryWithCleanup("S1B" + tag, main1Id);

        // Main category 2 + one sub-category
        long main2Id = createCategoryWithCleanup("M2" + tag, null);
        long sub2AId = createCategoryWithCleanup("S2A" + tag, main2Id);

        this.filterMainCategoryId = main1Id;
        this.filterPlantA = createPlantWithCleanup("AAA Fern " + tag, sub1AId, 12.5, 10);
        this.filterPlantB = createPlantWithCleanup("AAB Cactus " + tag, sub1BId, 8.0, 6);
        this.otherCategoryPlant = createPlantWithCleanup("AAA Rose " + tag, sub2AId, 15.0, 5);
    }

    @When("I GET plants filtered by the first main category ID")
    public void getPlantsFilteredByMainCategory() {
        ctx.lastResponse = plantApi().listPlants("categoryId=" + filterMainCategoryId, ctx.adminToken);
        ctx.lastResponseJson = PlantApiClient.parseJson(ctx.lastResponse);
    }

    @When("I GET admin plants using the Client token")
    public void getAdminPlantsAsClient() {
        ctx.lastResponse = plantApi().listPlants("", ctx.clientToken);
        ctx.lastResponseJson = PlantApiClient.parseJson(ctx.lastResponse);
    }

    @When("I GET plant by ID {long}")
    public void getPlantById(long id) {
        ctx.lastResponse = plantApi().getPlant(id, ctx.adminToken);
        ctx.lastResponseJson = PlantApiClient.parseJson(ctx.lastResponse);
    }

    @When("I PUT an update to the created plant with price {double} and quantity {int}")
    public void putUpdateCreatedPlant(double price, int quantity) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("name", lastCreatedPlantName);
        payload.put("categoryId", lastCreatedCategoryId);
        payload.put("price", price);
        payload.put("quantity", quantity);

        ctx.lastResponse = plantApi().updatePlant(lastCreatedPlantId, payload, ctx.adminToken);
        ctx.lastResponseJson = PlantApiClient.parseJson(ctx.lastResponse);
    }

    @When("I DELETE the created plant")
    public void deleteCreatedPlant() {
        ctx.lastResponse = plantApi().deletePlant(lastCreatedPlantId, ctx.adminToken);
        ctx.lastResponseJson = PlantApiClient.parseJson(ctx.lastResponse);
    }

    @Then("getting the created plant by ID should return price {bigdecimal} quantity {int} and lowStock {word}")
    public void verifyGetCreatedPlantFields(BigDecimal expectedPrice, int expectedQuantity, String expectedLowStock) {
        APIResponse getResp = plantApi().getPlant(lastCreatedPlantId, ctx.adminToken);
        assertEquals(200, getResp.status(), "Follow-up GET failed: " + getResp.text());

        JsonNode data = PlantApiClient.parseJson(getResp).path("data");
        assertEquals(lastCreatedPlantName, data.path("name").asText());
        assertEquals(0, expectedPrice.compareTo(data.path("price").decimalValue()),
                "Expected price " + expectedPrice + " but got " + data.path("price"));
        assertEquals(expectedQuantity, data.path("quantity").asInt());
        assertEquals(Boolean.parseBoolean(expectedLowStock), data.path("lowStock").asBoolean());
    }

    @Then("getting the created plant by ID should return {int} with message {string}")
    public void verifyGetCreatedPlantStatusAndMessage(int expectedStatus, String expectedMessage) {
        APIResponse getResp = plantApi().getPlant(lastCreatedPlantId, ctx.adminToken);
        assertEquals(expectedStatus, getResp.status(), "Unexpected follow-up GET status: " + getResp.text());
        assertEquals(expectedMessage, PlantApiClient.parseJson(getResp).path("message").asText());
    }

    @Given("a sale of quantity {int} exists for the created plant")
    public void createSaleForCreatedPlant(int quantity) {
        APIResponse saleResp = plantApi().createSale(lastCreatedPlantId, quantity, ctx.adminToken);
        assertEquals(201, saleResp.status(), "Failed to create sale for plant: " + saleResp.text());
        long saleId = PlantApiClient.parseJson(saleResp).path("data").path("id").asLong();
        // LIFO cleanup deletes this sale BEFORE deleting the plant!
        ctx.addCleanup(() -> plantApi().deleteSale(saleId, ctx.adminToken));
    }

    @Then("getting the created plant by ID should still return {int} with the created plant name")
    public void verifyGetCreatedPlantStillExists(int expectedStatus) {
        APIResponse getResp = plantApi().getPlant(lastCreatedPlantId, ctx.adminToken);
        assertEquals(expectedStatus, getResp.status(), "Expected plant to still exist: " + getResp.text());
        assertEquals(lastCreatedPlantName, PlantApiClient.parseJson(getResp).path("data").path("name").asText());
    }

    @Given("{int} plants exist under an isolated sub-category for pagination testing")
    public void seedPlantsForPagination(int count) {
        String tag = String.valueOf(System.currentTimeMillis() % 10000);
        long mainId = createCategoryWithCleanup("PM" + tag, null);
        this.paginationSubCategoryId = createCategoryWithCleanup("PS" + tag, mainId);
        for (int i = 1; i <= count; i++) {
            createPlantWithCleanup(String.format("QA Pg%02d %s", i, tag), paginationSubCategoryId, 10.0 + i, 5);
        }
    }

    @When("I GET page {int} with size {int} for the pagination sub-category")
    public void getPaginatedPlants(int page, int size) {
        String query = "categoryId=" + paginationSubCategoryId + "&page=" + page + "&size=" + size;
        ctx.lastResponse = plantApi().listPlants(query, ctx.adminToken);
        ctx.lastResponseJson = PlantApiClient.parseJson(ctx.lastResponse);
    }

    @Then("the paginated response should contain {int} plant on page {int} out of {int} total elements")
    public void verifyPaginatedCount(int expectedCount, int expectedPage, int expectedTotal) {
        JsonNode data = ctx.lastResponseJson.path("data");
        assertEquals(expectedPage, data.path("page").asInt());
        assertEquals(expectedTotal, data.path("totalElements").asInt());
        assertEquals(
                expectedCount,
                data.path("content").size(),
                "Pagination off-by-one bug! Expected " + expectedCount + " item(s) on page " + expectedPage
                        + " but got " + data.path("content").size() + ". Full data: " + data
        );
    }

    @Then("the paginated plant list should include both first-category plants in ascending name order and exclude the other-category plant")
    public void verifyFilteredPlantList() {
        JsonNode data = ctx.lastResponseJson.path("data");
        assertEquals(1, data.path("page").asInt());
        assertEquals(10, data.path("size").asInt());

        JsonNode content = data.path("content");
        assertTrue(content.isArray(), "Expected data.content array");

        List<String> names = new ArrayList<>();
        for (JsonNode item : content) {
            names.add(item.path("name").asText());
        }

        int idxA = names.indexOf(filterPlantA);
        int idxB = names.indexOf(filterPlantB);
        assertTrue(idxA >= 0, "Expected '" + filterPlantA + "' in filtered list: " + names);
        assertTrue(idxB >= 0, "Expected '" + filterPlantB + "' in filtered list: " + names);
        assertTrue(idxA < idxB, "Expected ascending order (" + filterPlantA + " before " + filterPlantB + "): " + names);
        assertFalse(names.contains(otherCategoryPlant),
                "Did not expect '" + otherCategoryPlant + "' from another main category: " + names);
    }

    private long createCategoryWithCleanup(String name, Long parentId) {
        APIResponse resp = plantApi().createCategory(name, parentId, ctx.adminToken);
        assertEquals(201, resp.status(), "Failed to create category '" + name + "': " + resp.text());
        long id = PlantApiClient.parseJson(resp).path("data").path("id").asLong();
        ctx.addCleanup(() -> plantApi().deleteCategory(id, ctx.adminToken));
        return id;
    }

    private String createPlantWithCleanup(String name, long subCategoryId, double price, int quantity) {
        String trimmed = name.length() > 25 ? name.substring(0, 25).trim() : name.trim();
        Map<String, Object> payload = new HashMap<>();
        payload.put("name", trimmed);
        payload.put("categoryId", subCategoryId);
        payload.put("price", price);
        payload.put("quantity", quantity);

        APIResponse resp = plantApi().createPlant(payload, ctx.adminToken);
        assertEquals(201, resp.status(), "Failed to create plant '" + trimmed + "': " + resp.text());
        long id = PlantApiClient.parseJson(resp).path("data").path("id").asLong();
        ctx.addCleanup(() -> plantApi().deletePlant(id, ctx.adminToken));
        return trimmed;
    }
}
