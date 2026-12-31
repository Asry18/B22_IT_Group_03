package com.group03.qa.steps.m1_categories;

import com.group03.qa.api.AuthClient;
import com.group03.qa.api.CategoryApiClient;
import com.group03.qa.config.ConfigManager;
import com.group03.qa.context.TestContext;
import com.group03.qa.pages.m1_categories.CategoryListPage;
import com.microsoft.playwright.APIResponse;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Step definitions for M1 Category Management UI tests. */
public class CategoryUiSteps {

    private final TestContext ctx;
    private List<Long> firstPageIds;
    private int totalCategories;

    public CategoryUiSteps(TestContext ctx) {
        this.ctx = ctx;
    }

    private CategoryListPage listPage() {
        return new CategoryListPage(ctx.page);
    }

    private CategoryApiClient categoryApi() {
        return new CategoryApiClient(ctx.api);
    }

    // ===== TC_UI_MD1_01 =====

    // Precondition: create test data through the API (faster than the UI)
    @Given("at least {int} categories exist")
    public void ensureCategoryCount(int minimum) {
        ctx.adminToken = new AuthClient(ctx.api)
                .loginAdmin(ConfigManager.adminUser(), ConfigManager.adminPass());

        String tag = String.valueOf(System.currentTimeMillis() % 10000);
        totalCategories = countCategories();

        for (int i = 0; totalCategories < minimum; i++) {
            APIResponse response = categoryApi().create("U" + tag + "-" + i, null, ctx.adminToken);
            assertEquals(201, response.status(), response.text());

            long id = CategoryApiClient.json(response).path("data").path("id").asLong();
            ctx.addCleanup(() -> categoryApi().delete(id, ctx.adminToken));
            totalCategories++;
        }
    }

    @When("Admin opens the Category List page")
    public void openCategoryList() {
        listPage().open();
    }

    @Then("the category list should show {int} rows sorted by ID ascending")
    public void verifyRowsAndOrder(int expected) {
        firstPageIds = listPage().ids();
        assertEquals(expected, firstPageIds.size(), "Wrong row count");
        assertEquals(firstPageIds.stream().sorted().toList(), firstPageIds, "Not sorted by ID");
    }

    @Then("every category row should have Edit and Delete actions")
    public void verifyRowActions() {
        int rowCount = listPage().rows().count();
        assertEquals(rowCount, listPage().editButtonCount(), "Edit button missing");
        assertEquals(rowCount, listPage().deleteButtonCount(), "Delete button missing");
    }

    @Then("the Add Category button should be displayed")
    public void verifyAddButton() {
        assertTrue(listPage().isAddButtonVisible(), "Add Category button not visible");
    }

    @When("Admin goes to page {int} of the category list")
    public void goToCategoryPage(int number) {
        listPage().goToPage(number);
    }

    @Then("page 2 should show the remaining categories")
    public void verifySecondPage() {
        List<Long> secondPageIds = listPage().ids();
        assertEquals(Math.min(10, totalCategories - 10), secondPageIds.size(), "Wrong row count on page 2");
        assertTrue(secondPageIds.get(0) > firstPageIds.get(firstPageIds.size() - 1),
                "Page 2 does not continue from page 1");
    }

    private int countCategories() {
        APIResponse response = categoryApi().list(1, 1, ctx.adminToken);
        assertEquals(200, response.status(), response.text());
        return CategoryApiClient.json(response).path("data").path("totalElements").asInt();
    }
}
