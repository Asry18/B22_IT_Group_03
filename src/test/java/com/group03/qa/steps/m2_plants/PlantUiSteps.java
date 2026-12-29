package com.group03.qa.steps.m2_plants;

import com.group03.qa.api.AuthClient;
import com.group03.qa.api.PlantApiClient;
import com.group03.qa.config.ConfigManager;
import com.group03.qa.context.TestContext;
import com.group03.qa.pages.common.AdminLoginPage;
import com.group03.qa.pages.m2_plants.PlantListPage;
import com.microsoft.playwright.APIResponse;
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
    private PlantApiClient plantApi;

    private String firstPlantName;
    private String secondPlantName;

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
        ctx.addCleanup(() -> plantApi().deletePlant(id, ctx.adminToken));
        return name;
    }
}
