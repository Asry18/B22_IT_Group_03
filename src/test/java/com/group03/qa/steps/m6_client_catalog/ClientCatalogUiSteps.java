package com.group03.qa.steps.m6_client_catalog;

import com.group03.qa.api.AuthClient;
import com.group03.qa.api.ClientCatalogApiClient;
import com.group03.qa.api.PlantApiClient;
import com.group03.qa.config.ConfigManager;
import com.group03.qa.context.TestContext;
import com.group03.qa.pages.m6_client_catalog.PlantCatalogPage;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Locator;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Cucumber Step Definitions for Module M6 Client Plant Catalog UI tests (Google Chrome).
 */
public class ClientCatalogUiSteps {

    private static final Pattern TWO_DECIMAL_PRICE = Pattern.compile("^[0-9,]+\\.\\d{2}$");

    private final TestContext ctx;
    private PlantCatalogPage catalogPage;
    private ClientCatalogApiClient catalogApi;
    private PlantApiClient plantApi;

    private String seededPlantName;
    private long totalCatalogPlants;

    public ClientCatalogUiSteps(TestContext ctx) {
        this.ctx = ctx;
    }

    private PlantCatalogPage catalogPage() {
        if (catalogPage == null) {
            catalogPage = new PlantCatalogPage(ctx.page);
        }
        return catalogPage;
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

    @Given("a catalog test plant exists with prefix {string} price {double} and stock quantity {int}")
    public void seedCatalogTestPlant(String prefix, double price, int quantity) {
        if (ctx.adminToken == null) {
            ctx.adminToken = new AuthClient(ctx.api)
                    .loginAdmin(ConfigManager.adminUser(), ConfigManager.adminPass());
        }
        long subCategoryId = plantApi().getFirstSubCategoryId(ctx.adminToken);
        String suffix = String.valueOf(System.currentTimeMillis() % 10000);
        String rawName = prefix + " " + suffix;
        String name = rawName.length() > 25 ? rawName.substring(0, 25).trim() : rawName.trim();

        Map<String, Object> payload = new HashMap<>();
        payload.put("name", name);
        payload.put("categoryId", subCategoryId);
        payload.put("price", price);
        payload.put("quantity", quantity);

        APIResponse resp = plantApi().createPlant(payload, ctx.adminToken);
        assertEquals(201, resp.status(), "Failed to seed plant '" + name + "': " + resp.text());
        long id = PlantApiClient.parseJson(resp).path("data").path("id").asLong();
        ctx.addCleanup(() -> plantApi().deletePlant(id, ctx.adminToken));
        this.seededPlantName = name;
    }

    @When("a Guest opens the Plant Catalog page")
    public void guestOpensPlantCatalog() {
        APIResponse apiResp = catalogApi().getPublicPlants();
        assertEquals(200, apiResp.status(), "Failed to read catalog total: " + apiResp.text());
        this.totalCatalogPlants = ClientCatalogApiClient.parseJson(apiResp)
                .path("data").path("totalElements").asLong();

        catalogPage().open();
    }

    @When("the Guest clicks page {int} in the catalog pagination")
    public void guestClicksPaginationPage(int pageNumber) {
        catalogPage().clickPage(pageNumber);
    }

    @Then("the catalog page 1 should display {int} plant cards sorted by Name ascending with icon, details link, category path, two-decimal price, stock badge, and Buy button")
    public void verifyCatalogPage1Cards(int expectedCount) {
        assertEquals(expectedCount, catalogPage().getCardCount(),
                "Expected " + expectedCount + " plant cards on page 1");

        List<String> names = catalogPage().getPlantNames();
        assertEquals(expectedCount, names.size());
        for (int i = 1; i < names.size(); i++) {
            String prev = names.get(i - 1);
            String curr = names.get(i);
            assertTrue(prev.compareToIgnoreCase(curr) <= 0,
                    "Expected cards sorted by Name ascending, but '" + prev + "' appeared before '" + curr + "' in " + names);
        }

        Locator cards = catalogPage().cards();
        for (int i = 0; i < expectedCount; i++) {
            Locator card = cards.nth(i);
            assertTrue(catalogPage().hasPlantIcon(card), "Card " + i + " missing plant icon");
            assertTrue(catalogPage().getPlantNameHref(card).matches("^/client/plants/\\d+$"),
                    "Card " + i + " name link should point to /client/plants/{id}, got: " + catalogPage().getPlantNameHref(card));
            String category = catalogPage().getCategoryText(card);
            assertTrue(category.contains(" > "),
                    "Card " + i + " category should be 'Main category > Sub-category', got: " + category);
            String price = catalogPage().getPriceText(card);
            assertTrue(TWO_DECIMAL_PRICE.matcher(price).matches(),
                    "Card " + i + " price should have 2 decimal places, got: " + price);
            assertFalse(catalogPage().getStockBadgeText(card).isBlank(),
                    "Card " + i + " stock badge text should not be blank");
            assertTrue(catalogPage().isBuyButtonVisible(card),
                    "Card " + i + " missing Buy button");
        }
    }

    @Then("the catalog summary should show page 1 of {int} plants")
    public void verifyPage1Summary(int pageSize) {
        String expectedSummary = "Showing 1\u2013" + pageSize + " of " + totalCatalogPlants + " plants";
        assertEquals(expectedSummary, catalogPage().getSummaryText(),
                "Unexpected page 1 catalog summary");
    }

    @Then("the catalog page 2 should display the remaining plants with a matching summary")
    public void verifyPage2CardsAndSummary() {
        int expectedPage2Count = (int) Math.min(12, totalCatalogPlants - 12);
        assertTrue(expectedPage2Count >= 1, "Expected at least 1 plant on page 2");
        assertEquals(expectedPage2Count, catalogPage().getCardCount(),
                "Unexpected number of plant cards on page 2");

        String expectedSummary = (expectedPage2Count == 1)
                ? "Showing 13 of " + totalCatalogPlants + " plants"
                : "Showing 13\u2013" + (12 + expectedPage2Count) + " of " + totalCatalogPlants + " plants";
        assertEquals(expectedSummary, catalogPage().getSummaryText(),
                "Unexpected page 2 catalog summary");
    }

    @Then("the catalog test plant should show an orange {string} stock badge and an enabled Buy button")
    public void verifyLowStockBadgeAndBuyButton(String expectedBadgeText) {
        assertTrue(catalogPage().findPlantInCatalog(seededPlantName),
                "Seeded plant '" + seededPlantName + "' was not found in the Plant Catalog");

        Locator card = catalogPage().cardForPlant(seededPlantName).first();
        assertEquals(expectedBadgeText, catalogPage().getStockBadgeText(card),
                "Unexpected stock badge text for '" + seededPlantName + "'");
        assertTrue(catalogPage().isStockBadgeOrange(card),
                "Expected orange stock badge (.badge-orange / rgb(253, 126, 20)) for '" + seededPlantName + "'");
        assertTrue(catalogPage().isBuyButtonEnabled(card),
                "Expected Buy button to be enabled for '" + seededPlantName + "'");
    }
}
