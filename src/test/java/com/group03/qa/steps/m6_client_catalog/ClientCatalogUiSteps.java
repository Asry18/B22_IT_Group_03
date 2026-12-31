package com.group03.qa.steps.m6_client_catalog;

import com.fasterxml.jackson.databind.JsonNode;
import com.group03.qa.api.AuthClient;
import com.group03.qa.api.ClientCatalogApiClient;
import com.group03.qa.api.PlantApiClient;
import com.group03.qa.config.ConfigManager;
import com.group03.qa.context.TestContext;
import com.group03.qa.pages.m6_client_catalog.BuyPlantPage;
import com.group03.qa.pages.m6_client_catalog.ClientLoginPage;
import com.group03.qa.pages.m6_client_catalog.MyPurchasesPage;
import com.group03.qa.pages.m6_client_catalog.PlantCatalogPage;
import com.group03.qa.pages.m6_client_catalog.PlantDetailsPage;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Locator;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.math.BigDecimal;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Cucumber Step Definitions for Module M6 Client Plant Catalog, Details, Buy
 * Plant, and My Purchases UI tests.
 */
public class ClientCatalogUiSteps {

    private static final Pattern TWO_DECIMAL_PRICE = Pattern.compile("^[0-9,]+\\.\\d{2}$");
    private static final ZoneId SRI_LANKA_ZONE = ZoneId.of("Asia/Colombo");
    private static final DateTimeFormatter SL_DATE_FORMAT = DateTimeFormatter
            .ofPattern("d MMM yyyy, HH:mm", Locale.ENGLISH).withZone(SRI_LANKA_ZONE);

    private final TestContext ctx;
    private PlantCatalogPage catalogPage;
    private ClientLoginPage clientLoginPage;
    private PlantDetailsPage plantDetailsPage;
    private BuyPlantPage buyPlantPage;
    private MyPurchasesPage myPurchasesPage;
    private ClientCatalogApiClient catalogApi;
    private PlantApiClient plantApi;

    private long seededPlantId;
    private String seededPlantName;
    private String seededCategoryPath;
    private long totalCatalogPlants;
    private String savedCatalogUrl;

    // Category filter test state (TC_UI_MD6_03)
    private String mainCat1Name;
    private String subCat1AName;
    private String subCat1BName;
    private String mainCat1PlantA;
    private String mainCat1PlantB;
    private String mainCat2Plant;

    // Price sort test state (TC_UI_MD6_04)
    private final List<String> priceSortPlantNames = new ArrayList<>();

    // My Purchases isolation test state (TC_UI_MD6_14)
    private final List<String> clientAPlantNames = new ArrayList<>();
    private String clientBPlantName;

    public ClientCatalogUiSteps(TestContext ctx) {
        this.ctx = ctx;
    }

    private PlantCatalogPage catalogPage() {
        if (catalogPage == null) {
            catalogPage = new PlantCatalogPage(ctx.page);
        }
        return catalogPage;
    }

    private ClientLoginPage clientLoginPage() {
        if (clientLoginPage == null) {
            clientLoginPage = new ClientLoginPage(ctx.page);
        }
        return clientLoginPage;
    }

    private PlantDetailsPage plantDetailsPage() {
        if (plantDetailsPage == null) {
            plantDetailsPage = new PlantDetailsPage(ctx.page);
        }
        return plantDetailsPage;
    }

    private BuyPlantPage buyPlantPage() {
        if (buyPlantPage == null) {
            buyPlantPage = new BuyPlantPage(ctx.page);
        }
        return buyPlantPage;
    }

    private MyPurchasesPage myPurchasesPage() {
        if (myPurchasesPage == null) {
            myPurchasesPage = new MyPurchasesPage(ctx.page);
        }
        return myPurchasesPage;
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

    @Given("a Client is logged into the Client App")
    public void clientLogsIntoClientApp() {
        clientLoginPage().loginAsDefaultClient();
    }

    @Given("a catalog test plant exists with prefix {string} price {double} and stock quantity {int}")
    public void seedCatalogTestPlant(String prefix, double price, int quantity) {
        String token = ensureAdminToken();
        long subCategoryId = plantApi().getFirstSubCategoryId(token);
        String suffix = String.valueOf(System.currentTimeMillis() % 10000);
        JsonNode created = createSeedPlant(prefix + " " + suffix, subCategoryId, price, quantity, token);
        this.seededPlantId = created.path("id").asLong();
        this.seededPlantName = created.path("name").asText();
        this.seededCategoryPath = created.path("parentCategoryName").asText() + " > "
                + created.path("categoryName").asText();
    }

    @Given("two temporary main categories with sub-categories and plants exist for catalog filtering")
    public void seedTwoMainCategoriesWithSubCategoriesAndPlants() {
        String token = ensureAdminToken();
        String code = UUID.randomUUID().toString().replace("-", "").substring(0, 4);

        this.mainCat1Name = "In" + code;
        String mainCat2Name = "Out" + code;
        this.subCat1AName = "SubA" + code;
        this.subCat1BName = "SubB" + code;
        String subCat2Name = "SubC" + code;

        // Register category deletions FIRST so LIFO cleanup deletes plants ->
        // sub-categories -> main categories
        long main1Id = createCategoryWithCleanup(mainCat1Name, null, token);
        long main2Id = createCategoryWithCleanup(mainCat2Name, null, token);
        long sub1AId = createCategoryWithCleanup(subCat1AName, main1Id, token);
        long sub1BId = createCategoryWithCleanup(subCat1BName, main1Id, token);
        long sub2Id = createCategoryWithCleanup(subCat2Name, main2Id, token);

        this.mainCat1PlantA = createSeedPlant("AAA InA " + code, sub1AId, 11.00, 10, token).path("name").asText();
        this.mainCat1PlantB = createSeedPlant("AAA InB " + code, sub1BId, 12.00, 10, token).path("name").asText();
        this.mainCat2Plant = createSeedPlant("AAA OutC " + code, sub2Id, 13.00, 10, token).path("name").asText();
    }

    @Given("three catalog plants exist with prices {double}, {double}, and {double}")
    public void seedThreeCatalogPlantsWithPrices(double p1, double p2, double p3) {
        String token = ensureAdminToken();
        long subCategoryId = plantApi().getFirstSubCategoryId(token);
        String code = UUID.randomUUID().toString().replace("-", "").substring(0, 5);

        priceSortPlantNames.clear();
        priceSortPlantNames
                .add(createSeedPlant("PriceLow " + code, subCategoryId, p1, 10, token).path("name").asText());
        priceSortPlantNames
                .add(createSeedPlant("PriceMid " + code, subCategoryId, p2, 10, token).path("name").asText());
        priceSortPlantNames
                .add(createSeedPlant("PriceHigh " + code, subCategoryId, p3, 10, token).path("name").asText());
    }

    @Given("Client A has {int} purchases and Client B has {int} purchase, and Client A is logged into the Client App")
    public void seedPurchasesForClientAAndClientBAndLoginA(int countA, int countB) throws InterruptedException {
        String adminToken = ensureAdminToken();
        long subCategoryId = plantApi().getFirstSubCategoryId(adminToken);

        String tokenA = ensureClientToken();
        String tokenB = loginSecondClientOrRegister();

        String code = UUID.randomUUID().toString().replace("-", "").substring(0, 5);
        clientAPlantNames.clear();

        for (int i = 1; i <= countA; i++) {
            JsonNode plant = createSeedPlant("M6 PurA" + i + " " + code, subCategoryId, 10.00 + i, 10, adminToken);
            clientAPlantNames.add(plant.path("name").asText());
            APIResponse resp = catalogApi().createPurchase(plant.path("id").asLong(), 1, tokenA);
            assertEquals(201, resp.status(), "Failed to create Client A purchase #" + i + ": " + resp.text());
            long saleId = ClientCatalogApiClient.parseJson(resp).path("data").path("id").asLong();
            ctx.addCleanup(() -> catalogApi().deleteAdminSale(saleId, adminToken));
            if (i < countA) {
                Thread.sleep(1050);
            }
        }

        for (int i = 1; i <= countB; i++) {
            JsonNode plant = createSeedPlant("M6 PurB" + i + " " + code, subCategoryId, 20.00, 10, adminToken);
            this.clientBPlantName = plant.path("name").asText();
            APIResponse resp = catalogApi().createPurchase(plant.path("id").asLong(), 1, tokenB);
            assertEquals(201, resp.status(), "Failed to create Client B purchase: " + resp.text());
            long saleId = ClientCatalogApiClient.parseJson(resp).path("data").path("id").asLong();
            ctx.addCleanup(() -> catalogApi().deleteAdminSale(saleId, adminToken));
        }

        clientLoginPage().loginAsDefaultClient();
    }

    @Given("a fresh Client with no purchases is logged into the Client App")
    public void registerAndLoginFreshClientWithNoPurchases() {
        String[] creds = registerFreshClient("EmptyClient");
        clientLoginPage().loginAs(creds[0], creds[1]);
    }

    @When("a Guest opens the Plant Catalog page")
    public void guestOpensPlantCatalog() {
        APIResponse apiResp = catalogApi().getPublicPlants();
        assertEquals(200, apiResp.status(), "Failed to read catalog total: " + apiResp.text());
        this.totalCatalogPlants = ClientCatalogApiClient.parseJson(apiResp)
                .path("data").path("totalElements").asLong();

        catalogPage().open();
    }

    @When("a Guest opens the Plant Catalog page and searches for the catalog test plant")
    public void guestOpensCatalogAndSearchesSeededPlant() {
        catalogPage().open();
        catalogPage().search(seededPlantName);
        this.savedCatalogUrl = catalogPage().currentUrl();
    }

    @When("the Guest clicks the catalog test plant name to open Plant Details")
    public void guestClicksSeededPlantName() {
        assertTrue(catalogPage().isPlantVisibleOnCurrentPage(seededPlantName),
                "Expected seeded plant '" + seededPlantName + "' in catalog");
        catalogPage().clickPlantName(seededPlantName);
        plantDetailsPage().waitForDetailsLoaded();
    }

    @When("the Guest clicks Back to Catalog on Plant Details")
    public void guestClicksBackToCatalog() {
        plantDetailsPage().clickBackToCatalog();
        catalogPage().waitForCatalogLoaded();
    }

    @When("a Guest navigates directly to Plant Details for unknown plant ID {long}")
    public void guestNavigatesToUnknownPlantDetails(long unknownId) {
        plantDetailsPage().open(unknownId);
        plantDetailsPage().waitForNotFound();
    }

    @When("a Guest opens the Plant Catalog page and clicks Buy on the catalog test plant")
    public void guestOpensCatalogAndClicksBuy() {
        catalogPage().open();
        assertTrue(catalogPage().findPlantInCatalog(seededPlantName),
                "Seeded plant '" + seededPlantName + "' not found in catalog");
        catalogPage().clickBuyButton(seededPlantName);
        ctx.page.waitForURL("**/client/login**");
        clientLoginPage().waitForLoaded();
    }

    @When("the Guest logs in with valid Client credentials on the redirected login page")
    public void guestLogsInOnRedirectedLoginPage() {
        clientLoginPage().submitCredentials(ConfigManager.clientUser(), ConfigManager.clientPass());
        ctx.page.waitForURL("**/client/plants/" + seededPlantId + "/buy**");
        buyPlantPage().waitForBuyCardLoaded();
    }

    @When("the Guest clicks page {int} in the catalog pagination")
    public void guestClicksPaginationPage(int pageNumber) {
        catalogPage().clickPage(pageNumber);
    }

    @When("the Guest filters the catalog by the first main category")
    public void guestFiltersCatalogByFirstMainCategory() {
        catalogPage().selectCategoryByLabel("All " + mainCat1Name);
    }

    @When("the Guest sorts the catalog by {string}")
    public void guestSortsCatalogByLabel(String sortLabel) {
        catalogPage().selectSortByLabel(sortLabel);
    }

    @When("the Client opens the Buy Plant page for the catalog test plant")
    public void clientOpensBuyPlantPage() {
        buyPlantPage().open(seededPlantId);
        buyPlantPage().waitForBuyCardLoaded();
    }

    @When("the Client navigates directly to the Buy Plant page for unknown plant ID {long}")
    public void clientNavigatesToUnknownBuyPlantPage(long unknownId) {
        buyPlantPage().open(unknownId);
        buyPlantPage().waitForNotFound();
    }

    @When("the Client changes the Buy Plant quantity to {string}")
    public void clientChangesBuyPlantQuantity(String quantity) {
        buyPlantPage().setQuantity(quantity);
    }

    @When("the Client enters quantity {string} and clicks Confirm Purchase")
    public void clientEntersQuantityAndConfirms(String quantity) {
        buyPlantPage().setQuantity(quantity);
        buyPlantPage().clickConfirmPurchase();
    }

    @When("the Client opens the My Purchases page")
    public void clientOpensMyPurchasesPage() {
        myPurchasesPage().open();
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
                    "Expected cards sorted by Name ascending, but '" + prev + "' appeared before '" + curr + "' in "
                            + names);
        }

        Locator cards = catalogPage().cards();
        for (int i = 0; i < expectedCount; i++) {
            Locator card = cards.nth(i);
            assertTrue(catalogPage().hasPlantIcon(card), "Card " + i + " missing plant icon");
            assertTrue(catalogPage().getPlantNameHref(card).matches("^/client/plants/\\d+$"),
                    "Card " + i + " name link should point to /client/plants/{id}, got: "
                            + catalogPage().getPlantNameHref(card));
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

    @Then("the catalog test plant should show a red {string} stock badge and a disabled Buy button")
    public void verifyOutOfStockCatalogBadgeAndDisabledBuyButton(String expectedBadgeText) {
        assertTrue(catalogPage().findPlantInCatalog(seededPlantName),
                "Seeded plant '" + seededPlantName + "' was not found in the Plant Catalog");

        Locator card = catalogPage().cardForPlant(seededPlantName).first();
        assertAll("Out-of-stock plant card on Plant Catalog (BUG_M6_005)",
                () -> assertEquals(expectedBadgeText, catalogPage().getStockBadgeText(card),
                        "BUG_M6_005: Expected '" + expectedBadgeText + "' badge text for 0-stock plant"),
                () -> assertTrue(catalogPage().isStockBadgeRed(card),
                        "BUG_M6_005: Expected red stock badge (text-bg-danger) for 0-stock plant"),
                () -> assertFalse(catalogPage().isBuyButtonEnabled(card),
                        "BUG_M6_005: Expected Buy button to be disabled for 0-stock plant")
        );
    }

    @Then("the catalog category dropdown should start with {string} and group the first main category with its sub-categories")
    public void verifyCategoryDropdownGrouping(String expectedFirstOption) {
        assertEquals(expectedFirstOption, catalogPage().getFirstCategoryOptionText());
        List<String> groups = catalogPage().getCategoryGroupLabels();
        assertTrue(groups.contains(mainCat1Name),
                "Expected optgroup '" + mainCat1Name + "' in category dropdown, got: " + groups);
        List<String> options = catalogPage().getCategoryGroupOptions(mainCat1Name);
        assertEquals("All " + mainCat1Name, options.get(0),
                "Expected first option of group to be 'All " + mainCat1Name + "', got: " + options);
        assertTrue(options.contains(subCat1AName), "Missing sub-category " + subCat1AName + " in " + options);
        assertTrue(options.contains(subCat1BName), "Missing sub-category " + subCat1BName + " in " + options);
    }

    @Then("plants from all sub-categories of the first main category should be visible and the other main category plant should be hidden")
    public void verifyMainCategoryFilterResults() {
        List<String> visibleNames = catalogPage().getPlantNames();
        assertTrue(visibleNames.contains(mainCat1PlantA),
                "Expected plant '" + mainCat1PlantA + "' under main category " + mainCat1Name + ", got: "
                        + visibleNames);
        assertTrue(visibleNames.contains(mainCat1PlantB),
                "Expected plant '" + mainCat1PlantB + "' under main category " + mainCat1Name + ", got: "
                        + visibleNames);
        assertFalse(visibleNames.contains(mainCat2Plant),
                "Expected plant '" + mainCat2Plant + "' from other category to be hidden, got: " + visibleNames);
    }

    @Then("the catalog plants should be ordered from highest to lowest price with two decimal places")
    public void verifyCatalogSortedByPriceDescending() {
        List<String> priceTexts = catalogPage().getPlantPrices();
        assertTrue(priceTexts.size() >= 3, "Expected at least 3 plants displayed");

        BigDecimal previous = null;
        for (String priceText : priceTexts) {
            assertTrue(TWO_DECIMAL_PRICE.matcher(priceText).matches(),
                    "Expected 2-decimal price format, got: " + priceText);
            BigDecimal current = new BigDecimal(priceText.replace(",", ""));
            if (previous != null) {
                assertTrue(previous.compareTo(current) >= 0,
                        "Expected prices in descending order, but " + previous + " came before " + current + " in "
                                + priceTexts);
            }
            previous = current;
        }

        List<String> names = catalogPage().getPlantNames();
        int idxHigh = names.indexOf(priceSortPlantNames.get(2));
        int idxMid = names.indexOf(priceSortPlantNames.get(1));
        int idxLow = names.indexOf(priceSortPlantNames.get(0));
        assertTrue(idxHigh >= 0 && idxMid >= 0 && idxLow >= 0,
                "Expected all 3 seeded plants on page 1 when sorted by highest price, got: " + names);
        assertTrue(idxHigh < idxMid && idxMid < idxLow,
                "Expected seeded plants in descending price order, got: " + names);
    }

    @Then("the Plant Details page should display the plant name, category path, price {string}, green {string} badge, enabled Buy button, and matching tab title")
    public void verifyPlantDetailsPageContent(String expectedPrice, String expectedBadge) {
        assertEquals(seededPlantName, plantDetailsPage().getPlantName());
        assertEquals(seededCategoryPath, plantDetailsPage().getCategoryPath());
        assertEquals(expectedPrice, plantDetailsPage().getPrice());
        assertEquals(expectedBadge, plantDetailsPage().getStockBadgeText());
        assertTrue(plantDetailsPage().isStockBadgeGreen(), "Expected green 'In Stock' badge (text-bg-success)");
        assertTrue(plantDetailsPage().isBuyButtonEnabled(), "Expected Buy button to be enabled");
        assertEquals(seededPlantName + " | QA Training App", plantDetailsPage().getPageTitle());
    }

    @Then("the browser should return to the Plant Catalog preserving the previous search query")
    public void verifyReturnedToCatalogWithPreviousState() {
        assertEquals(savedCatalogUrl, catalogPage().currentUrl(),
                "Expected Back to Catalog to preserve search query URL");
        assertTrue(catalogPage().isPlantVisibleOnCurrentPage(seededPlantName),
                "Expected previously searched plant to remain visible after Back to Catalog");
    }

    @Then("the Plant Details page should display {string}")
    public void verifyPlantDetailsNotFound(String expectedMessage) {
        assertEquals(expectedMessage, plantDetailsPage().getNotFoundMessage());
    }

    @Then("the Guest should be redirected to the Client login page with a returnTo parameter for that plant's Buy page")
    public void verifyRedirectToClientLoginWithReturnTo() {
        String url = clientLoginPage().currentUrl();
        String decoded = URLDecoder.decode(url, StandardCharsets.UTF_8);
        assertTrue(decoded.contains("/client/login"), "Expected redirect to /client/login, got: " + url);
        assertTrue(decoded.contains("returnTo=/client/plants/" + seededPlantId + "/buy"),
                "Expected returnTo=/client/plants/" + seededPlantId + "/buy in URL, got: " + decoded);
    }

    @Then("the Client should be returned to the Buy Plant page for the catalog test plant")
    public void verifyReturnedToBuyPlantPageAfterLogin() {
        String url = buyPlantPage().currentUrl();
        assertTrue(url.endsWith("/client/plants/" + seededPlantId + "/buy"),
                "Expected Client to be returned to /client/plants/" + seededPlantId + "/buy, got: " + url);
        assertEquals(seededPlantName, buyPlantPage().getPlantName());
    }

    @Then("the Buy Plant page should show the plant name, unit price {string}, available stock {string}, default quantity {string}, and total price {string}")
    public void verifyBuyPlantInitialState(String expectedPrice, String expectedStock, String expectedQty,
            String expectedTotal) {
        assertEquals(seededPlantName, buyPlantPage().getPlantName());
        assertEquals(expectedPrice, buyPlantPage().getUnitPrice());
        assertEquals(expectedStock, buyPlantPage().getAvailableStock());
        assertEquals(expectedQty, buyPlantPage().getQuantityValue());
        assertEquals(expectedTotal, buyPlantPage().getTotalPrice());
    }

    @Then("the Buy Plant total price should automatically update to {string}")
    public void verifyBuyPlantTotalPrice(String expectedTotal) {
        assertEquals(expectedTotal, buyPlantPage().getTotalPrice());
    }

    @Then("the Client should be redirected to My Purchases with success message {string}")
    public void verifyRedirectToMyPurchasesWithSuccess(String expectedMessage) {
        ctx.page.waitForURL("**/client/purchases**");
        myPurchasesPage().waitForTableLoaded();
        assertTrue(myPurchasesPage().getAlertMessage().contains(expectedMessage),
                "Expected success alert '" + expectedMessage + "', got: " + myPurchasesPage().getAlertMessage());
    }

    @Then("My Purchases should list the catalog test plant with quantity {string}, unit price {string}, and total price {string}")
    public void verifyNewPurchaseRowInMyPurchases(String expectedQty, String expectedUnitPrice, String expectedTotal) {
        Locator row = myPurchasesPage().rowForPlant(seededPlantName);
        assertTrue(row.count() > 0, "Expected purchase row for '" + seededPlantName + "' in My Purchases");
        Locator firstRow = row.first();
        assertEquals(expectedQty, myPurchasesPage().getRowQuantity(firstRow));
        assertEquals(expectedUnitPrice, myPurchasesPage().getRowUnitPrice(firstRow));
        assertEquals(expectedTotal, myPurchasesPage().getRowTotalPrice(firstRow));
    }

    @Then("the catalog test plant stock should be reduced to {int} and Admin Sales should list the sale for customer {string}")
    public void verifyStockReducedAndAdminSaleRecorded(int expectedStock, String expectedCustomer) {
        // First locate and register the sale for cleanup so LIFO deletes sale before
        // plant even if stock assertion fails
        String adminToken = ensureAdminToken();
        APIResponse salesResp = catalogApi().searchAdminSales(seededPlantName, adminToken);
        assertEquals(200, salesResp.status(), "Failed to query Admin Sales: " + salesResp.text());
        JsonNode salesContent = ClientCatalogApiClient.parseJson(salesResp).path("data").path("content");

        JsonNode matchedSale = null;
        for (JsonNode sale : salesContent) {
            if (seededPlantName.equals(sale.path("plantName").asText())) {
                matchedSale = sale;
                long saleId = sale.path("id").asLong();
                ctx.addCleanup(() -> catalogApi().deleteAdminSale(saleId, adminToken));
                break;
            }
        }
        assertNotNull(matchedSale, "Expected Admin Sales to list sale for '" + seededPlantName + "'");
        assertEquals(expectedCustomer, matchedSale.path("customer").asText(),
                "Expected Admin Sales customer '" + expectedCustomer + "'");

        APIResponse buyInfoResp = catalogApi().getBuyInfo(seededPlantId, ensureClientToken());
        assertEquals(200, buyInfoResp.status(), "Failed to check updated stock: " + buyInfoResp.text());
        int actualStock = ClientCatalogApiClient.parseJson(buyInfoResp).path("data").path("availableStock").asInt();
        assertEquals(expectedStock, actualStock, "Expected stock to be reduced to " + expectedStock);
    }

    @Then("the Buy Plant page should display quantity error {string}")
    public void verifyBuyPlantQuantityError(String expectedError) {
        assertEquals(expectedError, buyPlantPage().getQuantityError());
    }

    @Then("the Buy Plant page should display red quantity error {string}")
    public void verifyBuyPlantRedQuantityError(String expectedError) {
        assertEquals(expectedError, buyPlantPage().getQuantityError());
        assertTrue(buyPlantPage().isQuantityErrorVisibleInRed(),
                "Expected quantity error to be displayed in red (.invalid-feedback)");
    }

    @Then("the Client should remain on the Buy Plant page with stock unchanged at {int} and no sale created")
    public void verifyRemainedOnBuyPageWithNoSaleAndUnchangedStock(int expectedStock) {
        assertTrue(buyPlantPage().currentUrl().contains("/client/plants/" + seededPlantId + "/buy"),
                "Expected Client to stay on Buy Plant page, got: " + buyPlantPage().currentUrl());

        APIResponse buyInfoResp = catalogApi().getBuyInfo(seededPlantId, ensureClientToken());
        assertEquals(200, buyInfoResp.status());
        assertEquals(expectedStock,
                ClientCatalogApiClient.parseJson(buyInfoResp).path("data").path("availableStock").asInt(),
                "Expected stock to remain unchanged at " + expectedStock);

        APIResponse salesResp = catalogApi().searchAdminSales(seededPlantName, ensureAdminToken());
        assertEquals(200, salesResp.status());
        assertEquals(0, ClientCatalogApiClient.parseJson(salesResp).path("data").path("content").size(),
                "Expected no sale record to be created for rejected purchase");
    }

    @Then("the Buy Plant page should display yellow banner {string} and disable Confirm Purchase")
    public void verifyOutOfStockBannerAndDisabledConfirm(String expectedBannerText) {
        assertTrue(buyPlantPage().isOutOfStockYellowBannerVisible(),
                "Expected yellow out-of-stock banner (.alert-warning) inside card");
        assertTrue(buyPlantPage().getOutOfStockBannerText().contains(expectedBannerText),
                "Expected banner text '" + expectedBannerText + "', got: " + buyPlantPage().getOutOfStockBannerText());
        assertFalse(buyPlantPage().isConfirmPurchaseEnabled(),
                "Expected Confirm Purchase button to be disabled for out-of-stock plant");
    }

    @Then("the Buy Plant page should display {string} instead of the buy card with a {string} button")
    public void verifyBuyPlantNotFound(String expectedMessage, String expectedButtonLabel) {
        assertFalse(buyPlantPage().isBuyCardVisible(), "Buy card should not be visible for unknown plant ID");
        assertEquals(expectedMessage, buyPlantPage().getNotFoundMessage());
        assertTrue(buyPlantPage().isBackToCatalogButtonVisible(),
                "Expected '" + expectedButtonLabel + "' button on Buy Plant not-found panel");
    }

    @Then("My Purchases should list only Client A's purchases newest first in Sri Lanka time with valid columns, header highlight, no Edit or Cancel actions, and valid summary")
    public void verifyClientAMyPurchasesUi() {
        assertEquals(List.of("Plant", "Quantity", "Unit Price", "Total Price", "Purchase Date"),
                myPurchasesPage().getColumnHeaders());
        assertTrue(myPurchasesPage().isMyPurchasesHighlightedInHeader(),
                "Expected 'My Purchases' link to be highlighted in header");
        assertFalse(myPurchasesPage().hasEditOrCancelActions(),
                "Expected no Edit or Cancel actions on My Purchases table");

        List<String> displayedPlants = myPurchasesPage().getPurchasePlantNames();

        // Verify Client A's 3 new purchases appear in newest-first order: PurA3 ->
        // PurA2 -> PurA1
        List<Integer> clientAIndices = new ArrayList<>();
        for (int i = clientAPlantNames.size() - 1; i >= 0; i--) {
            String expectedPlant = clientAPlantNames.get(i);
            int idx = displayedPlants.indexOf(expectedPlant);
            assertTrue(idx >= 0,
                    "Expected Client A purchase '" + expectedPlant + "' in My Purchases: " + displayedPlants);
            clientAIndices.add(idx);
        }
        for (int i = 1; i < clientAIndices.size(); i++) {
            assertTrue(clientAIndices.get(i - 1) < clientAIndices.get(i),
                    "Expected Client A's purchases ordered newest first, got: " + displayedPlants);
        }

        // Verify Plant links and 2-decimal prices on every row
        Locator rows = myPurchasesPage().purchaseRows();
        for (int i = 0; i < rows.count(); i++) {
            Locator row = rows.nth(i);
            assertTrue(myPurchasesPage().getRowPlantLinkHref(row).matches("^/client/plants/\\d+$"),
                    "Expected Plant cell to link to /client/plants/{id}");
            assertTrue(TWO_DECIMAL_PRICE.matcher(myPurchasesPage().getRowUnitPrice(row)).matches(),
                    "Expected 2-decimal Unit Price");
            assertTrue(TWO_DECIMAL_PRICE.matcher(myPurchasesPage().getRowTotalPrice(row)).matches(),
                    "Expected 2-decimal Total Price");
        }

        String summary = myPurchasesPage().getSummaryText();
        assertTrue(summary.matches("^Showing 1\u2013\\d+ of \\d+ purchases$"),
                "Unexpected My Purchases summary format: " + summary);

        // Check both BUG_M6_002 (client isolation) and BUG_M6_003 (Sri Lanka time)
        // together so both defects report clearly
        List<String> dateTexts = myPurchasesPage().getPurchaseDateTexts();
        List<String> isoTitles = myPurchasesPage().getPurchaseDateIsoTitles();
        int firstRowIdx = clientAIndices.get(0);
        Instant utcInstant = Instant.parse(isoTitles.get(firstRowIdx));
        String expectedSriLankaDate = SL_DATE_FORMAT.format(utcInstant);
        String actualDateText = dateTexts.get(firstRowIdx);

        assertAll("My Purchases data isolation (BUG_M6_002) and Sri Lanka time (BUG_M6_003)",
                () -> assertFalse(displayedPlants.contains(clientBPlantName),
                        "BUG_M6_002: Client B's purchase '" + clientBPlantName
                                + "' leaked into Client A's My Purchases: " + displayedPlants),
                () -> assertEquals(expectedSriLankaDate, actualDateText,
                        "BUG_M6_003: Expected Purchase Date in Sri Lanka time (UTC+05:30)"));
    }

    private String loginSecondClientOrRegister() {
        String secondUser = System.getProperty("client2.user", "client2");
        String secondPass = System.getProperty("client2.pass", "Client@123");
        try {
            return new AuthClient(ctx.api).loginClient(secondUser, secondPass);
        } catch (IllegalStateException ignored) {
            String[] creds = registerFreshClient("ClientB");
            return new AuthClient(ctx.api).loginClient(creds[0], creds[1]);
        }
    }

    @Then("My Purchases should display {string} and a Browse plants button that opens the Plant Catalog")
    public void verifyEmptyMyPurchasesAndBrowseButton(String expectedMessage) {
        assertTrue(myPurchasesPage().isEmptyStateVisible(),
                "BUG_M6_002: Expected empty purchases state '" + expectedMessage
                        + "' for a 0-purchase Client, but found " + myPurchasesPage().getRowCount()
                        + " leaked purchase row(s): " + myPurchasesPage().getPurchasePlantNames());
        assertEquals(expectedMessage, myPurchasesPage().getEmptyStateMessage());
        assertTrue(myPurchasesPage().isBrowsePlantsButtonVisible(), "Expected 'Browse plants' button");

        myPurchasesPage().clickBrowsePlants();
        catalogPage().waitForCatalogLoaded();
        assertTrue(catalogPage().currentUrl().contains("/client/plants"),
                "Expected 'Browse plants' button to open Plant Catalog");
    }

    private String[] registerFreshClient(String label) {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        String username = "m6u_" + suffix;
        String email = "m6u_" + suffix + "@example.com";
        String password = "User@1234";

        APIResponse regResp = catalogApi().registerClient("QA " + label, email, username, password);
        assertEquals(201, regResp.status(), "Failed to register fresh " + label + ": " + regResp.text());
        return new String[] { username, password };
    }

    private long createCategoryWithCleanup(String name, Long parentId, String token) {
        APIResponse resp = plantApi().createCategory(name, parentId, token);
        assertEquals(201, resp.status(), "Failed to create category '" + name + "': " + resp.text());
        long id = PlantApiClient.parseJson(resp).path("data").path("id").asLong();
        ctx.addCleanup(() -> catalogApi().deleteAdminCategory(id, token));
        return id;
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
