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
import com.fasterxml.jackson.databind.JsonNode;
import com.group03.qa.pages.m1_categories.CategoryFormPage;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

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

    private CategoryListPage list() {
        return new CategoryListPage(ctx.page);
    }

    private CategoryApiClient categoryApi() {
        return new CategoryApiClient(ctx.api);
    }
    private CategoryFormPage form() {
        return new CategoryFormPage(ctx.page);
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
        list().open();
    }

    @Then("the category list should show {int} rows sorted by ID ascending")
    public void verifyRowsAndOrder(int expected) {
        firstPageIds = list().ids();
        assertEquals(expected, firstPageIds.size(), "Wrong row count");
        assertEquals(firstPageIds.stream().sorted().toList(), firstPageIds, "Not sorted by ID");
    }

    @Then("every category row should have Edit and Delete actions")
    public void verifyRowActions() {
        int rowCount = list().rows().count();
        assertEquals(rowCount, list().editButtonCount(), "Edit button missing");
        assertEquals(rowCount, list().deleteButtonCount(), "Delete button missing");
    }

    @Then("the Add Category button should be displayed")
    public void verifyAddButton() {
        assertTrue(list().isAddButtonVisible(), "Add Category button not visible");
    }

    @When("Admin goes to page {int} of the category list")
    public void goToCategoryPage(int number) {
        list().goToPage(number);
    }

    @Then("page 2 should show the remaining categories")
    public void verifySecondPage() {
        List<Long> secondPageIds = list().ids();
        assertEquals(Math.min(10, totalCategories - 10), secondPageIds.size(), "Wrong row count on page 2");
        assertTrue(secondPageIds.get(0) > firstPageIds.get(firstPageIds.size() - 1),
                "Page 2 does not continue from page 1");
    }


    @When("Admin searches categories for {string}")
    public void search(String term) {
        list().search(term);
    }

    @Then("every listed category name should contain {string}")
    public void verifyNamesContain(String term) {
        assertFalse(list().names().isEmpty(), "No results");
        for (String name : list().names()) {
            assertTrue(name.toLowerCase().contains(term.toLowerCase()), "Unexpected: " + name);
        }
    }

    @Then("the category {string} should be listed")
    public void verifyListed(String name) {
        list().search(name);
        assertEquals(1, list().row(name).count(), name + " not listed");
    }


    //===== TC_UI_MD1_03 =====
    @When("Admin filters categories by parent {string}")
    public void filterByParent(String parent) {
        list().filterByParent(parent);
    }

    @Then("only the categories {string} and {string} should be listed")
    public void verifyOnly(String first, String second) {
        assertEquals(List.of(first, second).stream().sorted().toList(),
                list().names().stream().sorted().toList());
    }

    // ===== TC_UI_MD1_04 =====
    @When("Admin opens the full Category List")
    public void openFullList() {
        list().open("?size=100"); // all rows on one page
    }

    @When("Admin sorts categories by Parent")
    public void sortByParent() {
        list().sortByParent();
    }

    @Then("main categories should appear first, then sub-categories by parent name")
    public void verifyAscending() {
        List<String> parents = list().parents();
        int mains = (int) parents.stream().filter("—"::equals).count();
        assertTrue(parents.subList(0, mains).stream().allMatch("—"::equals), "Mains not first");
        List<String> subs = parents.subList(mains, parents.size());
        assertEquals(subs.stream().sorted(String.CASE_INSENSITIVE_ORDER).toList(), subs);
    }

    @Then("main categories should appear last")
    public void verifyMainsLast() {
        List<String> parents = list().parents();
        int mains = (int) parents.stream().filter("—"::equals).count();
        assertTrue(parents.subList(parents.size() - mains, parents.size())
                .stream().allMatch("—"::equals), "Mains not last");
    }

    // ===== TC_UI_MD1_05 to 10 =====
    @When("Admin clicks Add Category")
    public void clickAdd() {
        list().addButton().click();
        ctx.page.waitForURL("**/admin/categories/add");
    }

    @When("Admin opens the Add Category page")
    public void openAdd() {
        form().openAdd();
    }

    @When("Admin saves a category named {string} with no parent")
    public void saveMain(String name) {
        // remove whatever this test creates
        if (name.trim().length() >= 3) {
            deleteAfterScenario(name.trim());
        }
        form().fill(name, null);
        form().save();
    }

    @When("Admin saves a category named {string} with parent {string}")
    public void saveSub(String name, String parent) {
        form().fill(name, parent);
        form().save();
    }

    // TC_UI_MD1_05, 09, 11, 13, 14
    @Then("the category list should show the message {string}")
    public void verifyMessage(String message) {
        ctx.page.waitForURL(url -> url.contains("/admin/categories")
                && !url.contains("/add") && !url.contains("/edit"));
        assertEquals(message, list().alertText());
    }

    // TC_UI_MD1_05, 09, 11
    @Then("{string} should be listed as a main category")
    public void verifyMainListed(String name) {
        list().search(name);
        assertEquals(1, list().row(name).count(), name + " not listed");
        assertTrue(list().names().contains(name), "Name has extra spaces or is wrong");
        assertEquals("—", list().row(name).locator(".category-parent").innerText().trim());
    }
    // TC_UI_MD1_0
    @Then("the parent dropdown should include {string} but not {string}")
    public void verifyDropdown(String included, String excluded) {
        assertTrue(form().parentOptions().contains(included));
        assertFalse(form().parentOptions().contains(excluded));
    }

    // TC_UI_MD1_07, 08, 10
    @Then("the category name error should be {string}")
    public void verifyNameError(String message) {
        assertEquals(message, form().nameError());
        assertTrue(ctx.page.url().endsWith("/admin/categories/add"), "Left the Add page");
    }

    // TC_UI_MD1_10
    @Then("there should be only one {string} under {string}")
    public void verifyNoDuplicate(String name, String parent) {
        list().open("");
        list().search(name);
        long count = list().rows().all().stream()
                .filter(r -> r.locator(".category-name").innerText().equalsIgnoreCase(name))
                .filter(r -> r.locator(".category-parent").innerText().equalsIgnoreCase(parent))
                .count();
        assertEquals(1, count);
    }

    // ===== TC_UI_MD1_11 =====
    @When("Admin renames the category {string} to {string}")
    public void rename(String oldName, String newName) {
        list().search(oldName);
        list().row(oldName).locator(".btn-edit").click();
        ctx.page.waitForURL("**/admin/categories/edit/**");
        form().fill(newName, null);
        form().save();
    }

    // TC_UI_MD1_11, 13
    @Then("the category {string} should not be listed")
    public void verifyNotListed(String name) {
        list().search(name);
        assertEquals(0, list().row(name).count(), name + " is still listed");
    }

    // ===== TC_UI_MD1_12 =====
    @When("Admin opens the edit page of category ID {int}")
    public void openEdit(int id) {
        form().openEdit(id);
    }

    @Then("the page should display {string}")
    public void verifyNotFound(String message) {
        form().notFound().waitFor();
        assertEquals(message, form().notFound().innerText().trim());
    }

    // ===== TC_UI_MD1_13, 14 =====
    @When("Admin clicks Delete on the category {string}")
    public void clickDelete(String name) {
        list().search(name);
        list().clickDelete(name);
    }

    @Then("a delete confirmation for {string} should be displayed")
    public void verifyConfirmation(String name) {
        list().confirmMessage().waitFor();
        assertTrue(list().confirmMessage().innerText().contains(name));
    }

    @When("Admin confirms the category deletion")
    public void confirmDeletion() {
        list().confirmDelete();
    }

    // ===== TC_UI_MD1_15 =====
    @When("a guest opens the Category List page")
    public void guestOpensList() {
        list().navigate("");
    }

    @Then("the guest should be redirected to the Admin login page")
    public void verifyRedirect() {
        ctx.page.waitForURL("**/admin/login");
        assertEquals(0, ctx.page.locator("[data-testid='categories-table']").count());
    }

    // ===== TC_UI_MD1_16 (BUG_M1_001) =====
    @When("Admin clicks Reset on the Category List page")
    public void clickReset() {
        list().clickReset();
    }

    @Then("the category search input should be empty")
    public void verifySearchInputEmpty() {
        assertEquals("", list().searchInputValue(),
                "BUG_M1_001: Search by name input box was not cleared after clicking Reset");
    }

    @Then("the category {string} should be visible in the current category list")
    public void verifyVisibleInCurrentList(String name) {
        assertTrue(list().names().contains(name),
                "Expected category '" + name + "' in current filtered list, got: " + list().names());
    }

    // ===== TC_UI_MD1_17 (BUG_M1_002) =====
    @Then("the parent filter dropdown should not contain {string}")
    public void verifyParentFilterDoesNotContain(String name) {
        List<String> options = list().parentFilterOptions();
        assertFalse(options.contains(name),
                "BUG_M1_002: Deleted main category '" + name + "' still appears in Parent category filter dropdown without page reload: " + options);
    }



    private int countCategories() {
        APIResponse response = categoryApi().list(1, 1, ctx.adminToken);
        assertEquals(200, response.status(), response.text());
        return CategoryApiClient.json(response).path("data").path("totalElements").asInt();
    }

    private void deleteAfterScenario(String name) {
        ctx.addCleanup(() -> {
            APIResponse response = categoryApi().search(name, ctx.adminToken);
            for (JsonNode item : CategoryApiClient.json(response).path("data").path("content")) {
                if (item.path("name").asText().equalsIgnoreCase(name) && item.path("parentId").isNull()) {
                    categoryApi().delete(item.path("id").asLong(), ctx.adminToken);
                }
            }
        });
    }


}
