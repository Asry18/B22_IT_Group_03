package com.group03.qa.steps.m2_plants;

import com.fasterxml.jackson.databind.JsonNode;
import com.group03.qa.api.AuthClient;
import com.group03.qa.api.PlantApiClient;
import com.group03.qa.config.ConfigManager;
import com.group03.qa.context.TestContext;
import com.group03.qa.pages.common.AdminLoginPage;
import com.group03.qa.pages.m2_plants.DeleteModal;
import com.group03.qa.pages.m2_plants.PlantFormPage;
import com.group03.qa.pages.m2_plants.PlantListPage;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.options.RequestOptions;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Cucumber Step Definitions for Module M2 Admin Plant Management UI tests (Google Chrome).
 */
public class PlantUiSteps {

    private final TestContext ctx;
    private AdminLoginPage loginPage;
    private PlantListPage plantListPage;
    private PlantFormPage plantFormPage;
    private DeleteModal deleteModal;
    private PlantApiClient plantApi;

    private String firstPlantName;
    private String secondPlantName;

    private long uiFilterMainCatId;
    private String uiFilterMainCatName;
    private String uiFilterPlantA;
    private String uiFilterPlantB;
    private String uiOtherMainPlant;

    private String qty0PlantName;
    private String qty4PlantName;
    private String qty5PlantName;

    private String formMainCatName;
    private String formSubCatName;
    private long formSubCatId;
    private String uiCreatedPlantName;
    private String seededUiPlantName;
    private long seededUiPlantId;
    private long uiPaginationSubCatId;

    public PlantUiSteps(TestContext ctx) {
        this.ctx = ctx;
    }

    private AdminLoginPage loginPage() {
        if (loginPage == null) {
            loginPage = new AdminLoginPage(ctx.page);
        }
        return loginPage;
    }

    private PlantListPage plantListPage() {
        if (plantListPage == null) {
            plantListPage = new PlantListPage(ctx.page);
        }
        return plantListPage;
    }

    private PlantFormPage plantFormPage() {
        if (plantFormPage == null) {
            plantFormPage = new PlantFormPage(ctx.page);
        }
        return plantFormPage;
    }

    private DeleteModal deleteModal() {
        if (deleteModal == null) {
            deleteModal = new DeleteModal(ctx.page);
        }
        return deleteModal;
    }

    private PlantApiClient plantApi() {
        if (plantApi == null) {
            plantApi = new PlantApiClient(ctx.api);
        }
        return plantApi;
    }

    @Given("Admin is logged into the Admin App")
    public void adminLogsIn() {
        loginPage().loginAsAdmin();
    }

    @Given("two test plants exist with prefixes {string} \\(price {double}, quantity {int}) and {string} \\(price {double}, quantity {int})")
    public void seedTwoTestPlants(String prefix1, double price1, int qty1,
                                  String prefix2, double price2, int qty2) {
        if (ctx.adminToken == null) {
            ctx.adminToken = new AuthClient(ctx.api).loginAdmin(ConfigManager.adminUser(), ConfigManager.adminPass());
        }
        long subCategoryId = plantApi().getFirstSubCategoryId(ctx.adminToken);
        String suffix = String.valueOf(System.currentTimeMillis() % 10000);

        this.firstPlantName = createSeedPlant(prefix1 + " " + suffix, subCategoryId, price1, qty1);
        this.secondPlantName = createSeedPlant(prefix2 + " " + suffix, subCategoryId, price2, qty2);
    }

    @When("Admin opens the Plant Management page")
    public void openPlantManagementPage() {
        plantListPage().open();
    }

    @When("Admin searches for {string} in the plant search box")
    public void searchPlants(String term) {
        plantListPage().search(term);
    }

    @Then("the plant table should display columns {string}, {string}, {string}, {string}, and {string}")
    public void verifyTableColumns(String c1, String c2, String c3, String c4, String c5) {
        List<String> expected = List.of(c1, c2, c3, c4, c5);
        assertEquals(expected, plantListPage().getColumnHeaders());
    }

    @Then("the first test plant should appear above the second test plant in Name ascending order")
    public void verifyFirstAppearsAboveSecond() {
        List<String> names = plantListPage().getPlantNames();
        int idx1 = names.indexOf(firstPlantName);
        int idx2 = names.indexOf(secondPlantName);
        assertTrue(idx1 >= 0, "First plant not found on page 1: " + firstPlantName + " in " + names);
        assertTrue(idx2 >= 0, "Second plant not found on page 1: " + secondPlantName + " in " + names);
        assertTrue(idx1 < idx2, "Expected '" + firstPlantName + "' above '" + secondPlantName + "', got " + names);
    }

    @Then("the first test plant should display price {string} with Edit and Delete actions")
    public void verifyFirstPlantPriceAndActions(String expectedPrice) {
        assertEquals(expectedPrice, plantListPage().getPriceForPlant(firstPlantName));
        assertTrue(plantListPage().hasEditAndDeleteActions(firstPlantName),
                "Expected Edit & Delete buttons for " + firstPlantName);
    }

    @Then("the second test plant should display price {string} with Edit and Delete actions")
    public void verifySecondPlantPriceAndActions(String expectedPrice) {
        assertEquals(expectedPrice, plantListPage().getPriceForPlant(secondPlantName));
        assertTrue(plantListPage().hasEditAndDeleteActions(secondPlantName),
                "Expected Edit & Delete buttons for " + secondPlantName);
    }

    @Then("the first test plant should be visible in the plant list")
    public void verifyFirstPlantVisible() {
        assertTrue(plantListPage().isPlantVisible(firstPlantName),
                "Expected plant to be visible: " + firstPlantName);
    }

    @Then("the second test plant should not be visible in the plant list")
    public void verifySecondPlantNotVisible() {
        assertFalse(plantListPage().isPlantVisible(secondPlantName),
                "Expected plant NOT to be visible: " + secondPlantName);
    }

    @Given("isolated UI categories and plants exist across two sub-categories of a main category and another main category")
    public void seedIsolatedUiCategoriesAndPlants() {
        ensureAdminToken();
        String tag = String.valueOf(System.currentTimeMillis() % 10000);

        this.uiFilterMainCatName = "U1" + tag;
        this.uiFilterMainCatId = createSeedCategory(uiFilterMainCatName, null);
        long sub1A = createSeedCategory("UA" + tag, uiFilterMainCatId);
        long sub1B = createSeedCategory("UB" + tag, uiFilterMainCatId);

        long main2Id = createSeedCategory("U2" + tag, null);
        long sub2A = createSeedCategory("UC" + tag, main2Id);

        this.uiFilterPlantA = createSeedPlant("AAA IndA " + tag, sub1A, 12.5, 10);
        this.uiFilterPlantB = createSeedPlant("AAB IndB " + tag, sub1B, 8.0, 6);
        this.uiOtherMainPlant = createSeedPlant("AAA Out " + tag, sub2A, 15.0, 5);
    }

    @When("Admin selects the grouped \"All\" option for the first main category")
    public void selectGroupedAllFirstMainCategory() {
        plantListPage().selectCategoryByLabel("All " + uiFilterMainCatName);
    }

    @Then("the browser URL should contain the first main category filter parameter")
    public void verifyUrlContainsMainCategoryId() {
        String url = plantListPage().currentUrl();
        assertTrue(url.contains("categoryId=" + uiFilterMainCatId),
                "Expected URL to contain categoryId=" + uiFilterMainCatId + " but was: " + url);
    }

    @Then("both plants under the first main category should be visible and the other main category plant should be hidden")
    public void verifyFilteredCategoryUiRows() {
        assertTrue(plantListPage().isPlantVisible(uiFilterPlantA),
                "Expected plant visible: " + uiFilterPlantA);
        assertTrue(plantListPage().isPlantVisible(uiFilterPlantB),
                "Expected plant visible: " + uiFilterPlantB);
        assertFalse(plantListPage().isPlantVisible(uiOtherMainPlant),
                "Expected plant hidden: " + uiOtherMainPlant);
    }

    @Given("three test plants exist with quantities {int}, {int}, and {int}")
    public void seedThreePlantsWithQuantities(int q1, int q2, int q3) {
        ensureAdminToken();
        long subCategoryId = plantApi().getFirstSubCategoryId(ctx.adminToken);
        String tag = String.valueOf(System.currentTimeMillis() % 10000);

        this.qty0PlantName = createSeedPlant("AAA Qty0 " + tag, subCategoryId, 10.0, q1);
        this.qty4PlantName = createSeedPlant("AAA Qty4 " + tag, subCategoryId, 10.0, q2);
        this.qty5PlantName = createSeedPlant("AAA Qty5 " + tag, subCategoryId, 10.0, q3);
    }

    @Then("the Low badge should be visible for the quantity 0 plant and quantity 4 plant")
    public void verifyLowBadgeVisibleForQty0And4() {
        assertTrue(plantListPage().hasLowBadge(qty0PlantName),
                "Expected Low badge for qty=0 plant: " + qty0PlantName);
        assertTrue(plantListPage().hasLowBadge(qty4PlantName),
                "Expected Low badge for qty=4 plant: " + qty4PlantName);
    }

    @Then("the Low badge should not be visible for the quantity 5 plant")
    public void verifyLowBadgeHiddenForQty5() {
        assertFalse(plantListPage().hasLowBadge(qty5PlantName),
                "BUG_M2_004: Expected NO Low badge for qty=5 plant: " + qty5PlantName);
    }

    @Then("the plant list should display {string} with an empty summary line")
    public void verifyEmptySearchState(String expectedMessage) {
        assertTrue(plantListPage().getTableBodyText().contains(expectedMessage),
                "Expected '" + expectedMessage + "' in table body, got: " + plantListPage().getTableBodyText());
        assertEquals("", plantListPage().getSummaryText(), "Expected empty summary line");
    }

    @Given("an isolated main category and sub-category exist for form verification")
    public void seedCategoriesForForm() {
        ensureAdminToken();
        String tag = String.valueOf(System.currentTimeMillis() % 10000);
        this.formMainCatName = "FM" + tag;
        this.formSubCatName = "FS" + tag;
        long mainId = createSeedCategory(formMainCatName, null);
        this.formSubCatId = createSeedCategory(formSubCatName, mainId);
    }

    @When("Admin opens the Add Plant page")
    public void openAddPlantPage() {
        plantFormPage().openAdd();
    }

    @Then("the Add Plant page should have tab title {string}, heading {string}, and Plants breadcrumb")
    public void verifyAddPlantHeader(String expectedTitle, String expectedHeading) {
        assertEquals(expectedTitle, plantFormPage().getTabTitle());
        assertEquals(expectedHeading, plantFormPage().getHeading());
        assertTrue(plantFormPage().hasPlantsBreadcrumbLink(), "Expected breadcrumb link to /admin/plants");
    }

    @Then("the Price and Quantity inputs should be plain text inputs")
    public void verifyPlainTextInputs() {
        assertEquals("text", plantFormPage().getInputType("plant-price"));
        assertEquals("text", plantFormPage().getInputType("plant-quantity"));
    }

    @Then("the Add Plant category dropdown should start with {string}, include the sub-category, and exclude the main category")
    public void verifyAddPlantCategoryDropdown(String placeholder) {
        List<String> options = plantFormPage().getSelectableCategoryOptionLabels();
        assertFalse(options.isEmpty(), "Expected category options");
        assertEquals(placeholder, options.get(0));
        assertTrue(options.contains(formSubCatName), "Expected sub-category '" + formSubCatName + "' in " + options);
        assertFalse(options.contains(formMainCatName), "Main category '" + formMainCatName + "' must NOT be selectable in " + options);
    }

    @When("Admin submits a new plant with name prefix {string} price {string} and quantity {string} in the form sub-category")
    public void submitNewPlantViaForm(String namePrefix, String price, String quantity) {
        String tag = String.valueOf(System.currentTimeMillis() % 10000);
        String name = (namePrefix + " " + tag).trim();
        this.uiCreatedPlantName = name.length() > 25 ? name.substring(0, 25).trim() : name;

        plantFormPage().fillName(uiCreatedPlantName);
        plantFormPage().selectCategory(formSubCatName);
        plantFormPage().fillPrice(price);
        plantFormPage().fillQuantity(quantity);
        plantFormPage().clickSaveAndWaitForRedirectToList();
        plantListPage().waitForTableLoaded();

        // Register automatic @After cleanup for the UI-created plant
        registerCleanupByPlantName(uiCreatedPlantName);
    }

    @Then("Admin should be redirected to the Plant Management page with alert {string}")
    public void verifyRedirectWithAlert(String expectedAlert) {
        String url = plantListPage().currentUrl();
        assertTrue(url.endsWith("/admin/plants") || url.contains("/admin/plants?"),
                "Expected redirect to /admin/plants, got: " + url);
        String alertText = plantListPage().getPageAlertText();
        assertTrue(alertText.contains(expectedAlert),
                "Expected alert containing '" + expectedAlert + "', got: " + alertText);
    }

    @Then("the UI-created plant should appear in the list with price {string} and quantity {string}")
    public void verifyUiCreatedPlantInList(String expectedPrice, String expectedQuantity) {
        assertTrue(plantListPage().isPlantVisible(uiCreatedPlantName),
                "Expected UI-created plant visible: " + uiCreatedPlantName);
        assertEquals(expectedPrice, plantListPage().getPriceForPlant(uiCreatedPlantName));
        assertEquals(expectedQuantity, plantListPage().getQuantityForPlant(uiCreatedPlantName));
    }

    @When("Admin clicks Save on the Plant form without filling any fields")
    public void clickSaveEmptyForm() {
        plantFormPage().clickSave();
    }

    @Then("Admin should remain on the Add Plant page")
    public void verifyStillOnAddPlantPage() {
        assertTrue(plantFormPage().currentUrl().contains("/admin/plants/add"),
                "Expected to remain on /admin/plants/add, got: " + plantFormPage().currentUrl());
    }

    @Then("the Plant form should show required-field errors for name, category, price, and quantity")
    public void verifyAllRequiredFieldErrors() {
        assertEquals("Plant name is required", plantFormPage().getFieldError("plant-name-error"));
        assertEquals("Category is required", plantFormPage().getFieldError("plant-category-error"));
        assertEquals("Price is required", plantFormPage().getFieldError("plant-price-error"));
        assertEquals("Quantity is required", plantFormPage().getFieldError("plant-quantity-error"));
    }

    @When("Admin fills the Add Plant form with exact name {string} price {string} and quantity {string} in the form sub-category")
    public void fillAddPlantFormExact(String name, String price, String quantity) {
        plantFormPage().fillName(name);
        plantFormPage().selectCategory(formSubCatName);
        plantFormPage().fillPrice(price);
        plantFormPage().fillQuantity(quantity);
    }

    @When("Admin clicks Save on the Plant form")
    public void clickSaveOnPlantForm() {
        plantFormPage().clickSave();
    }

    @Then("the Plant Name field value should have length {int}")
    public void verifyNameInputLength(int expectedLength) {
        assertEquals(expectedLength, plantFormPage().getNameInputValue().length());
    }

    @Then("the Plant form error {string} should be {string}")
    public void verifySpecificFormFieldError(String errorTestId, String expectedMessage) {
        assertEquals(expectedMessage, plantFormPage().getFieldError(errorTestId));
    }

    @Given("a UI test plant exists under the form sub-category with prefix {string} price {double} and quantity {int}")
    public void seedPlantUnderFormSubCategory(String prefix, double price, int quantity) {
        ensureAdminToken();
        String tag = String.valueOf(System.currentTimeMillis() % 10000);
        this.seededUiPlantName = createSeedPlant(prefix + " " + tag, formSubCatId, price, quantity);
    }

    @When("Admin submits the duplicate UI test plant name in uppercase with price {string} and quantity {string}")
    public void submitDuplicatePlantViaForm(String price, String quantity) {
        plantFormPage().fillName(seededUiPlantName.toUpperCase());
        plantFormPage().selectCategory(formSubCatName);
        plantFormPage().fillPrice(price);
        plantFormPage().fillQuantity(quantity);
        plantFormPage().clickSaveAndWaitForApiStatus(409);
    }

    @When("Admin clicks Edit on the seeded UI test plant")
    public void clickEditSeededUiPlant() {
        plantListPage().clickEditForPlant(seededUiPlantName);
        plantFormPage().waitForFormVisible();
    }

    @Then("the Edit Plant page should have tab title {string}, heading {string}, and pre-filled price {string}")
    public void verifyEditPlantHeaderAndPrefilledPrice(String expectedTitle, String expectedHeading, String expectedPrice) {
        assertEquals(expectedTitle, plantFormPage().getTabTitle());
        assertEquals(expectedHeading, plantFormPage().getHeading());
        assertEquals(expectedPrice, plantFormPage().getPriceInputValue());
    }

    @When("Admin updates the quantity to {string} and saves the Plant form")
    public void updateQuantityAndSave(String newQuantity) {
        plantFormPage().fillQuantity(newQuantity);
        plantFormPage().clickSaveAndWaitForRedirectToList();
        plantListPage().waitForTableLoaded();
    }

    @Then("the seeded UI test plant should show quantity {string} with the Low badge")
    public void verifySeededPlantUpdatedWithLowBadge(String expectedQuantity) {
        assertTrue(plantListPage().isPlantVisible(seededUiPlantName),
                "Expected plant visible: " + seededUiPlantName);
        assertEquals(expectedQuantity, plantListPage().getQuantityForPlant(seededUiPlantName));
        assertTrue(plantListPage().hasLowBadge(seededUiPlantName),
                "Expected Low badge for updated plant: " + seededUiPlantName);
    }

    @When("Admin navigates directly to the Edit Plant page for {string}")
    public void navigateDirectlyToEdit(String idOrSlug) {
        plantFormPage().openEdit(idOrSlug);
    }

    @Then("the Edit Plant page should display \"Plant not found\" with a \"Back to Plants\" button")
    public void verifyEditPlantNotFound() {
        assertTrue(plantFormPage().isNotFoundDisplayedWithBackButton(),
                "Expected 'Plant not found' card with 'Back to Plants' button and hidden form");
    }

    @When("Admin clicks Delete on the seeded UI test plant")
    public void clickDeleteSeededPlant() {
        plantListPage().clickDeleteForPlant(seededUiPlantName);
    }

    @Then("the delete confirmation dialog should ask to confirm deleting the seeded UI test plant with Cancel and Delete buttons")
    public void verifyDeleteConfirmationDialog() {
        String expected = "Are you sure you want to delete the plant \"" + seededUiPlantName + "\"?";
        assertEquals(expected, deleteModal().getMessage());
        assertTrue(deleteModal().hasCancelAndDeleteButtons(), "Expected Cancel and Delete buttons in confirmation modal");
    }

    @When("Admin confirms deletion expecting status {int}")
    public void confirmDeleteExpectingStatus(int expectedStatus) {
        deleteModal().confirmDeleteAndWaitForStatus(expectedStatus);
        if (expectedStatus == 200) {
            // Wait for the deleted row to disappear after table reloads
            ctx.page.waitForCondition(() -> !plantListPage().isPlantVisible(seededUiPlantName));
        }
    }

    @Then("the Plant Management page should display alert {string}")
    public void verifyPageAlert(String expectedAlert) {
        String alertText = plantListPage().getPageAlertText();
        assertTrue(alertText.contains(expectedAlert),
                "Expected alert containing '" + expectedAlert + "', got: " + alertText);
    }

    @Then("the seeded UI test plant should no longer be visible in the plant list")
    public void verifySeededPlantRemoved() {
        assertFalse(plantListPage().isPlantVisible(seededUiPlantName),
                "Expected deleted plant to be removed: " + seededUiPlantName);
    }

    @Given("a UI test sale of quantity {int} exists for the seeded UI test plant")
    public void createSaleForSeededUiPlant(int quantity) {
        ensureAdminToken();
        Map<String, Object> body = new HashMap<>();
        body.put("plantId", seededUiPlantId);
        body.put("quantity", quantity);

        APIResponse resp = ctx.api.post(
                "/api/admin/sales",
                RequestOptions.create()
                        .setHeader("Authorization", "Bearer " + ctx.adminToken)
                        .setData(body)
        );
        assertEquals(201, resp.status(), "Failed to create UI test sale: " + resp.text());
        long saleId = PlantApiClient.parseJson(resp).path("data").path("id").asLong();
        ctx.addCleanup(() -> ctx.api.delete(
                "/api/admin/sales/" + saleId,
                RequestOptions.create().setHeader("Authorization", "Bearer " + ctx.adminToken)
        ));
    }

    @When("Admin cancels the delete confirmation dialog")
    public void cancelDeleteModal() {
        deleteModal().cancel();
    }

    @Then("the seeded UI test plant should still be visible in the plant list")
    public void verifySeededPlantStillVisible() {
        assertTrue(plantListPage().isPlantVisible(seededUiPlantName),
                "Expected plant to remain visible: " + seededUiPlantName);
    }

    @Given("{int} UI test plants exist under an isolated sub-category for UI pagination")
    public void seedPlantsForUiPagination(int count) {
        ensureAdminToken();
        String tag = String.valueOf(System.currentTimeMillis() % 10000);
        long mainId = createSeedCategory("UP" + tag, null);
        this.uiPaginationSubCatId = createSeedCategory("US" + tag, mainId);
        for (int i = 1; i <= count; i++) {
            createSeedPlant(String.format("UPg%02d %s", i, tag), uiPaginationSubCatId, 10.0 + i, 6);
        }
    }

    @When("Admin opens the Plant Management page filtered to the UI pagination sub-category")
    public void openPlantListForPaginationSubCategory() {
        plantListPage().openWithCategory(uiPaginationSubCatId);
    }

    @When("Admin clicks page {int} in the pagination bar")
    public void clickPaginationPage(int pageNumber) {
        plantListPage().clickPageNumber(pageNumber);
    }

    @Then("Page 2 should display {int} plants with summary {string}")
    public void verifyPage2RowsAndSummary(int expectedRows, String expectedSummary) {
        int actualRows = plantListPage().getRowCount();
        String actualSummary = plantListPage().getSummaryText();
        assertEquals(expectedRows, actualRows,
                "BUG_M2_003: Expected " + expectedRows + " rows on Page 2, got " + actualRows
                        + " (summary: '" + actualSummary + "')");
        assertEquals(expectedSummary, actualSummary);
    }

    @When("Admin attempts to save a new plant with name prefix {string} price {string} and quantity {string} in the form sub-category")
    public void attemptSavePlantExpectingValidation(String namePrefix, String price, String quantity) {
        String tag = String.valueOf(System.currentTimeMillis() % 10000);
        String name = (namePrefix + " " + tag).trim();
        this.uiCreatedPlantName = name.length() > 25 ? name.substring(0, 25).trim() : name;

        plantFormPage().fillName(uiCreatedPlantName);
        plantFormPage().selectCategory(formSubCatName);
        plantFormPage().fillPrice(price);
        plantFormPage().fillQuantity(quantity);
        plantFormPage().clickSave();

        // Wait briefly for either validation error or (buggy) redirect, and ensure cleanup if created
        ctx.page.waitForTimeout(800);
        ctx.addCleanup(() -> {
            ensureAdminToken();
            APIResponse searchResp = plantApi().searchPlantsByName(uiCreatedPlantName, ctx.adminToken);
            if (searchResp.status() == 200) {
                JsonNode content = PlantApiClient.parseJson(searchResp).path("data").path("content");
                for (JsonNode item : content) {
                    if (uiCreatedPlantName.equals(item.path("name").asText())) {
                        plantApi().deletePlant(item.path("id").asLong(), ctx.adminToken);
                        break;
                    }
                }
            }
        });
    }

    @Then("the Admin top bar brand text should be {string}")
    public void verifyTopBarBrandText(String expectedBrand) {
        assertEquals(expectedBrand, plantListPage().getTopBarBrandText());
    }

    private void registerCleanupByPlantName(String plantName) {
        ensureAdminToken();
        APIResponse searchResp = plantApi().searchPlantsByName(plantName, ctx.adminToken);
        if (searchResp.status() == 200) {
            JsonNode content = PlantApiClient.parseJson(searchResp).path("data").path("content");
            for (JsonNode item : content) {
                if (plantName.equals(item.path("name").asText())) {
                    long id = item.path("id").asLong();
                    ctx.addCleanup(() -> plantApi().deletePlant(id, ctx.adminToken));
                    break;
                }
            }
        }
    }

    private void ensureAdminToken() {
        if (ctx.adminToken == null) {
            ctx.adminToken = new AuthClient(ctx.api).loginAdmin(ConfigManager.adminUser(), ConfigManager.adminPass());
        }
    }

    private long createSeedCategory(String name, Long parentId) {
        APIResponse resp = plantApi().createCategory(name, parentId, ctx.adminToken);
        assertEquals(201, resp.status(), "Failed to seed category '" + name + "': " + resp.text());
        long id = PlantApiClient.parseJson(resp).path("data").path("id").asLong();
        ctx.addCleanup(() -> ctx.api.delete(
                "/api/admin/categories/" + id,
                RequestOptions.create().setHeader("Authorization", "Bearer " + ctx.adminToken)
        ));
        return id;
    }

    private String createSeedPlant(String rawName, long subCategoryId, double price, int quantity) {
        String name = rawName.length() > 25 ? rawName.substring(0, 25).trim() : rawName.trim();
        Map<String, Object> payload = new HashMap<>();
        payload.put("name", name);
        payload.put("categoryId", subCategoryId);
        payload.put("price", price);
        payload.put("quantity", quantity);

        APIResponse resp = plantApi().createPlant(payload, ctx.adminToken);
        assertEquals(201, resp.status(), "Failed to seed plant '" + name + "': " + resp.text());
        long id = PlantApiClient.parseJson(resp).path("data").path("id").asLong();
        this.seededUiPlantId = id;
        ctx.addCleanup(() -> plantApi().deletePlant(id, ctx.adminToken));
        return name;
    }
}
