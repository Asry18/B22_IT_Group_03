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

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Cucumber Step Definitions for Module M6 Client Plant Catalog & Purchase API
 * tests.
 */
public class ClientCatalogApiSteps {

    private static final Set<String> FORBIDDEN_CLIENT_FIELDS = Set.of(
            "username", "email", "password", "customer", "customerName",
            "clientId", "clientUsername", "userId", "fullName", "role", "token");

    private final TestContext ctx;
    private ClientCatalogApiClient catalogApi;
    private PlantApiClient plantApi;

    private String matchingPlantName;
    private String nonMatchingPlantName;

    private long seededPlantId;
    private String seededPlantName;
    private String seededCategoryPath;

    private String clientAToken;
    private final List<Long> clientAPurchaseIds = new ArrayList<>();
    private final List<Long> clientBPurchaseIds = new ArrayList<>();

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

    private String ensureClientToken() {
        if (ctx.clientToken == null) {
            ctx.clientToken = new AuthClient(ctx.api)
                    .loginClient(ConfigManager.clientUser(), ConfigManager.clientPass());
        }
        return ctx.clientToken;
    }

    @Given("I am authenticated as Client via API")
    public void authenticateAsClient() {
        ensureClientToken();
    }

    @Given("a matching plant with prefix {string} and a non-matching plant with prefix {string} exist in the catalog")
    public void seedMatchingAndNonMatchingPlants(String matchingPrefix, String nonMatchingPrefix) {
        String token = ensureAdminToken();
        long subCategoryId = plantApi().getFirstSubCategoryId(token);
        String suffix = String.valueOf(System.currentTimeMillis() % 100000);

        this.matchingPlantName = createSeedPlant(matchingPrefix + " " + suffix, subCategoryId, 12.50, 10, token)
                .path("name").asText();
        this.nonMatchingPlantName = createSeedPlant(nonMatchingPrefix + " " + suffix, subCategoryId, 8.00, 10, token)
                .path("name").asText();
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

    @Given("a seeded M6 plant exists with prefix {string} price {double} and stock quantity {int}")
    public void seedSingleM6Plant(String prefix, double price, int quantity) {
        String token = ensureAdminToken();
        long subCategoryId = plantApi().getFirstSubCategoryId(token);
        String suffix = String.valueOf(System.currentTimeMillis() % 100000);
        JsonNode created = createSeedPlant(prefix + " " + suffix, subCategoryId, price, quantity, token);
        this.seededPlantId = created.path("id").asLong();
        this.seededPlantName = created.path("name").asText();
        this.seededCategoryPath = created.path("parentCategoryName").asText() + " > "
                + created.path("categoryName").asText();
    }

    @Given("Client A has {int} completed purchases and Client B has {int} completed purchase via API")
    public void seedPurchasesForClientAAndClientB(int clientACount, int clientBCount) throws InterruptedException {
        String adminToken = ensureAdminToken();
        long subCategoryId = plantApi().getFirstSubCategoryId(adminToken);

        String tokenA = ensureClientToken();
        String tokenB = loginSecondClientOrRegister();
        this.clientAToken = tokenA;
        clientAPurchaseIds.clear();
        clientBPurchaseIds.clear();

        String batch = UUID.randomUUID().toString().replace("-", "").substring(0, 6);
        JsonNode plantA = createSeedPlant("M6 PlantA " + batch, subCategoryId, 12.50, 20, adminToken);
        JsonNode plantB = createSeedPlant("M6 PlantB " + batch, subCategoryId, 15.00, 20, adminToken);

        for (int i = 0; i < clientACount; i++) {
            APIResponse resp = catalogApi().createPurchase(plantA.path("id").asLong(), 1, tokenA);
            assertEquals(201, resp.status(), "Failed to create Client A purchase: " + resp.text());
            long purchaseId = ClientCatalogApiClient.parseJson(resp).path("data").path("id").asLong();
            clientAPurchaseIds.add(purchaseId);
            ctx.addCleanup(() -> catalogApi().deleteAdminSale(purchaseId, adminToken));
            if (i + 1 < clientACount) {
                Thread.sleep(1050);
            }
        }

        for (int i = 0; i < clientBCount; i++) {
            APIResponse resp = catalogApi().createPurchase(plantB.path("id").asLong(), 1, tokenB);
            assertEquals(201, resp.status(), "Failed to create Client B purchase: " + resp.text());
            long purchaseId = ClientCatalogApiClient.parseJson(resp).path("data").path("id").asLong();
            clientBPurchaseIds.add(purchaseId);
            ctx.addCleanup(() -> catalogApi().deleteAdminSale(purchaseId, adminToken));
        }
    }

    @When("a Guest searches the public plant catalog with query {string}")
    public void guestSearchesPublicCatalog(String query) {
        ctx.lastResponse = catalogApi().searchPublicPlants(query);
        ctx.lastResponseJson = ClientCatalogApiClient.parseJson(ctx.lastResponse);
    }

    @When("a Guest searches the public plant catalog for the seeded M6 plant")
    public void guestSearchesSeededM6Plant() {
        ctx.lastResponse = catalogApi().searchPublicPlants(seededPlantName);
        ctx.lastResponseJson = ClientCatalogApiClient.parseJson(ctx.lastResponse);
    }

    @When("a Guest requests the public plant catalog with default parameters")
    public void guestRequestsPublicCatalogDefault() {
        ctx.lastResponse = catalogApi().getPublicPlants();
        ctx.lastResponseJson = ClientCatalogApiClient.parseJson(ctx.lastResponse);
    }

    @When("a request is sent to the public plant catalog with invalid token {string}")
    public void requestPublicCatalogWithInvalidToken(String invalidToken) {
        ctx.lastResponse = catalogApi().getPublicPlantsWithToken(invalidToken);
        ctx.lastResponseJson = ClientCatalogApiClient.parseJson(ctx.lastResponse);
    }

    @When("a Guest requests public plant details for the seeded M6 plant")
    public void guestRequestsSeededPlantDetails() {
        ctx.lastResponse = catalogApi().getPublicPlantById(seededPlantId);
        ctx.lastResponseJson = ClientCatalogApiClient.parseJson(ctx.lastResponse);
    }

    @When("a Guest requests public plant details for unknown plant ID {long}")
    public void guestRequestsUnknownPlantDetails(long unknownId) {
        ctx.lastResponse = catalogApi().getPublicPlantById(unknownId);
        ctx.lastResponseJson = ClientCatalogApiClient.parseJson(ctx.lastResponse);
    }

    @When("the Client requests buy-info for the seeded M6 plant")
    public void clientRequestsBuyInfo() {
        ctx.lastResponse = catalogApi().getBuyInfo(seededPlantId, ensureClientToken());
        ctx.lastResponseJson = ClientCatalogApiClient.parseJson(ctx.lastResponse);
    }

    @When("the Client purchases quantity {int} of the seeded M6 plant via API")
    public void clientPurchasesSeededPlant(int quantity) {
        ctx.lastResponse = catalogApi().createPurchase(seededPlantId, quantity, ensureClientToken());
        ctx.lastResponseJson = ClientCatalogApiClient.parseJson(ctx.lastResponse);
        registerSaleCleanupIfCreated(ctx.lastResponse, ctx.lastResponseJson);
    }

    @When("the Client purchases decimal quantity {double} of the seeded M6 plant via API")
    public void clientPurchasesDecimalQuantitySeededPlant(double quantity) {
        ctx.lastResponse = catalogApi().createPurchaseWithQuantity(seededPlantId, quantity, ensureClientToken());
        ctx.lastResponseJson = ClientCatalogApiClient.parseJson(ctx.lastResponse);
        registerSaleCleanupIfCreated(ctx.lastResponse, ctx.lastResponseJson);
    }

    @When("the Client purchases quantity {int} of unknown plant ID {long} via API")
    public void clientPurchasesUnknownPlant(int quantity, long unknownId) {
        ctx.lastResponse = catalogApi().createPurchase(unknownId, quantity, ensureClientToken());
        ctx.lastResponseJson = ClientCatalogApiClient.parseJson(ctx.lastResponse);
    }

    @When("an unauthenticated user purchases quantity {int} of the seeded M6 plant via API")
    public void unauthenticatedPurchaseAttempt(int quantity) {
        ctx.lastResponse = catalogApi().createPurchase(seededPlantId, quantity, null);
        ctx.lastResponseJson = ClientCatalogApiClient.parseJson(ctx.lastResponse);
    }

    @When("an Admin attempts to purchase quantity {int} of the seeded M6 plant via the Client purchase API")
    public void adminPurchaseAttemptOnClientEndpoint(int quantity) {
        ctx.lastResponse = catalogApi().createPurchase(seededPlantId, quantity, ensureAdminToken());
        ctx.lastResponseJson = ClientCatalogApiClient.parseJson(ctx.lastResponse);
    }

    @When("Client A requests their My Purchases list with default parameters")
    public void clientARequestsMyPurchases() {
        ctx.lastResponse = catalogApi().getMyPurchases(clientAToken);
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
                    "Expected plants sorted by name ascending, but '" + prev + "' appeared before '" + curr + "' in "
                            + names);
        }
    }

    @Then("the public catalog response should contain no client-specific data")
    public void verifyNoClientSpecificData() {
        JsonNode data = ctx.lastResponseJson.path("data");
        assertNoForbiddenFields(data, "data");
    }

    @Then("the searched plant should show stockStatus {string}, stockLabel {string}, canBuy {word}, and hidden availableQuantity")
    public void verifySearchedPlantInStockWithoutExactQuantity(String expectedStatus,
            String expectedLabel,
            String expectedCanBuy) {
        JsonNode content = ctx.lastResponseJson.path("data").path("content");
        assertTrue(content.isArray(), "Expected data.content array");

        JsonNode matched = null;
        for (JsonNode item : content) {
            if (seededPlantName.equals(item.path("name").asText())) {
                matched = item;
                break;
            }
        }
        assertNotNull(matched, "Seeded plant '" + seededPlantName + "' not found in search results");
        assertEquals(expectedStatus, matched.path("stockStatus").asText());
        assertEquals(expectedLabel, matched.path("stockLabel").asText());
        assertEquals(Boolean.parseBoolean(expectedCanBuy), matched.path("canBuy").asBoolean());
        JsonNode qtyNode = matched.path("availableQuantity");
        assertTrue(qtyNode.isMissingNode() || qtyNode.isNull(),
                "Expected availableQuantity to be null/hidden for stock >= 5, but got: " + qtyNode);
    }

    @Then("the public catalog response should return normal catalog data")
    public void verifyNormalCatalogDataReturned() {
        JsonNode content = ctx.lastResponseJson.path("data").path("content");
        assertTrue(content.isArray() && !content.isEmpty(),
                "Expected non-empty data.content array when invalid token is ignored on public catalog");
    }

    @Then("the plant details response should match the seeded M6 plant with price {bigdecimal}, stockStatus {string}, stockLabel {string}, hidden availableQuantity, and canBuy {word}")
    public void verifyPlantDetailsResponse(BigDecimal expectedPrice,
            String expectedStatus,
            String expectedLabel,
            String expectedCanBuy) {
        JsonNode data = ctx.lastResponseJson.path("data");
        assertEquals(seededPlantId, data.path("id").asLong());
        assertEquals(seededPlantName, data.path("name").asText());
        assertEquals(seededCategoryPath, data.path("categoryPath").asText());
        assertEquals(0, expectedPrice.compareTo(data.path("price").decimalValue()),
                "Expected price " + expectedPrice + " but got " + data.path("price"));
        assertEquals(expectedStatus, data.path("stockStatus").asText());
        assertEquals(expectedLabel, data.path("stockLabel").asText());
        JsonNode qtyNode = data.path("availableQuantity");
        assertTrue(qtyNode.isMissingNode() || qtyNode.isNull(),
                "Expected availableQuantity to be null/hidden, got: " + qtyNode);
        assertEquals(Boolean.parseBoolean(expectedCanBuy), data.path("canBuy").asBoolean());
    }

    @Then("the buy-info response should match the seeded M6 plant with unitPrice {bigdecimal}, availableStock {int}, and outOfStock {word}")
    public void verifyBuyInfoResponse(BigDecimal expectedUnitPrice, int expectedStock, String expectedOutOfStock) {
        JsonNode data = ctx.lastResponseJson.path("data");
        assertEquals(seededPlantId, data.path("plantId").asLong());
        assertEquals(seededPlantName, data.path("plantName").asText());
        assertEquals(0, expectedUnitPrice.compareTo(data.path("unitPrice").decimalValue()),
                "Expected unitPrice " + expectedUnitPrice + " but got " + data.path("unitPrice"));
        assertEquals(expectedStock, data.path("availableStock").asInt());
        assertEquals(Boolean.parseBoolean(expectedOutOfStock), data.path("outOfStock").asBoolean());
    }

    @Then("the purchase response should have quantity {int}, unitPrice {bigdecimal}, totalPrice {bigdecimal}, and a UTC ISO 8601 purchaseDate")
    public void verifyPurchaseResponseFields(int expectedQty, BigDecimal expectedUnitPrice, BigDecimal expectedTotal) {
        JsonNode data = ctx.lastResponseJson.path("data");
        assertTrue(data.path("id").asLong() > 0, "Expected positive purchase id");
        assertEquals(seededPlantId, data.path("plantId").asLong());
        assertEquals(seededPlantName, data.path("plantName").asText());
        assertEquals(expectedQty, data.path("quantity").asInt());
        assertEquals(0, expectedUnitPrice.compareTo(data.path("unitPrice").decimalValue()),
                "Expected unitPrice " + expectedUnitPrice + " but got " + data.path("unitPrice"));
        assertEquals(0, expectedTotal.compareTo(data.path("totalPrice").decimalValue()),
                "Expected totalPrice " + expectedTotal + " but got " + data.path("totalPrice"));
        String purchaseDate = data.path("purchaseDate").asText();
        assertTrue(purchaseDate.endsWith("Z"),
                "Expected UTC ISO 8601 purchaseDate ending in 'Z', got: " + purchaseDate);
        Instant.parse(purchaseDate);
    }

    @Then("the public plant details for the seeded M6 plant should now show stockStatus {string}, stockLabel {string}, availableQuantity {int}, and canBuy {word}")
    public void verifyUpdatedPublicPlantStock(String expectedStatus,
            String expectedLabel,
            int expectedAvailableQty,
            String expectedCanBuy) {
        APIResponse resp = catalogApi().getPublicPlantById(seededPlantId);
        assertEquals(200, resp.status(), "Failed to fetch updated plant details: " + resp.text());
        JsonNode data = ClientCatalogApiClient.parseJson(resp).path("data");
        assertEquals(expectedStatus, data.path("stockStatus").asText(), "Unexpected stockStatus after purchase");
        assertEquals(expectedLabel, data.path("stockLabel").asText(), "Unexpected stockLabel after purchase");
        assertEquals(expectedAvailableQty, data.path("availableQuantity").asInt(),
                "Unexpected availableQuantity after purchase");
        assertEquals(Boolean.parseBoolean(expectedCanBuy), data.path("canBuy").asBoolean());
    }

    @Then("the M6 API validation error for field {string} should be {string}")
    public void verifyValidationFieldError(String field, String expectedMessage) {
        assertEquals(expectedMessage, ctx.lastResponseJson.path("errors").path(field).asText(),
                "Unexpected error for field '" + field + "'. Full body: " + ctx.lastResponse.text());
    }

    @Then("the buy-info API for the seeded M6 plant should still report availableStock {int}")
    public void verifyBuyInfoStockUnchanged(int expectedStock) {
        APIResponse resp = catalogApi().getBuyInfo(seededPlantId, ensureClientToken());
        assertEquals(200, resp.status(), "Failed to query buy-info: " + resp.text());
        JsonNode data = ClientCatalogApiClient.parseJson(resp).path("data");
        assertEquals(expectedStock, data.path("availableStock").asInt(),
                "Expected stock to remain unchanged at " + expectedStock);
    }

    @Then("the My Purchases API response should contain only Client A's purchases sorted newest first with valid fields")
    public void verifyClientAMyPurchasesIsolatedAndSorted() {
        JsonNode content = ctx.lastResponseJson.path("data").path("content");
        assertTrue(content.isArray(), "Expected data.content array");
        assertTrue(content.size() >= clientAPurchaseIds.size(),
                "Expected at least Client A's " + clientAPurchaseIds.size() + " purchases, got " + content.size());

        List<Long> returnedIds = new ArrayList<>();
        Instant previousInstant = null;

        for (JsonNode item : content) {
            long id = item.path("id").asLong();
            returnedIds.add(id);
            assertTrue(id > 0);
            assertTrue(item.path("plantId").asLong() > 0);
            assertFalse(item.path("plantName").asText().isBlank());
            assertTrue(item.path("quantity").asInt() > 0);
            assertTrue(item.path("unitPrice").decimalValue().compareTo(BigDecimal.ZERO) > 0);
            assertTrue(item.path("totalPrice").decimalValue().compareTo(BigDecimal.ZERO) > 0);

            String dateStr = item.path("purchaseDate").asText();
            assertTrue(dateStr.endsWith("Z"), "Expected UTC ISO 8601 purchaseDate, got: " + dateStr);
            Instant currentInstant = Instant.parse(dateStr);
            if (previousInstant != null) {
                assertFalse(currentInstant.isAfter(previousInstant),
                        "Expected purchases sorted newest first, but " + currentInstant + " came after "
                                + previousInstant);
            }
            previousInstant = currentInstant;
        }

        for (Long idA : clientAPurchaseIds) {
            assertTrue(returnedIds.contains(idA),
                    "Expected Client A purchase ID " + idA + " in results: " + returnedIds);
        }
        for (Long idB : clientBPurchaseIds) {
            assertFalse(returnedIds.contains(idB),
                    "BUG_M6_002: Client B's purchase ID " + idB + " leaked into Client A's My Purchases response: " + returnedIds);
        }
    }

    private String loginSecondClientOrRegister() {
        String secondUser = System.getProperty("client2.user", "client2");
        String secondPass = System.getProperty("client2.pass", "Client@123");
        try {
            return new AuthClient(ctx.api).loginClient(secondUser, secondPass);
        } catch (IllegalStateException ignored) {
            return registerAndLoginFreshClient("Client B");
        }
    }

    private String registerAndLoginFreshClient(String label) {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        String username = "m6_" + suffix;
        String email = "m6_" + suffix + "@example.com";
        String password = "User@1234";

        APIResponse regResp = catalogApi().registerClient("QA " + label, email, username, password);
        assertEquals(201, regResp.status(), "Failed to register fresh " + label + ": " + regResp.text());
        return new AuthClient(ctx.api).loginClient(username, password);
    }

    private void registerSaleCleanupIfCreated(APIResponse resp, JsonNode json) {
        if (resp.status() == 201) {
            long saleId = json.path("data").path("id").asLong(-1);
            if (saleId > 0) {
                String adminToken = ensureAdminToken();
                ctx.addCleanup(() -> catalogApi().deleteAdminSale(saleId, adminToken));
            }
        }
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

    private JsonNode createSeedPlant(String rawName, long subCategoryId, double price, int quantity, String token) {
        String name = rawName.length() > 25 ? rawName.substring(0, 25).trim() : rawName.trim();
        Map<String, Object> payload = new HashMap<>();
        payload.put("name", name);
        payload.put("categoryId", subCategoryId);
        payload.put("price", price);
        payload.put("quantity", quantity);

        APIResponse resp = plantApi().createPlant(payload, token);
        assertEquals(201, resp.status(), "Failed to seed plant '" + name + "': " + resp.text());
        JsonNode data = PlantApiClient.parseJson(resp).path("data");
        long id = data.path("id").asLong();
        ctx.addCleanup(() -> plantApi().deletePlant(id, token));
        return data;
    }
}
