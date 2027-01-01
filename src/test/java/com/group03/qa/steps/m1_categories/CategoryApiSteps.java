package com.group03.qa.steps.m1_categories;

import com.fasterxml.jackson.databind.JsonNode;
import com.group03.qa.api.AuthClient;
import com.group03.qa.api.CategoryApiClient;
import com.group03.qa.api.ClientCatalogApiClient;
import com.group03.qa.api.UserManagementApiClient;
import com.group03.qa.context.TestContext;
import com.microsoft.playwright.APIResponse;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

/** Step definitions for M1 Category Management API tests. */
public class CategoryApiSteps {

    private final TestContext ctx;
    private int countBefore;
    private long selectedId;
    private String deactivatedClientToken;

    public CategoryApiSteps(TestContext ctx) {
        this.ctx = ctx;
    }

    // ctx.api is created in Hooks, so build the client only when a step needs it
    private CategoryApiClient categoryApi() {
        return new CategoryApiClient(ctx.api);
    }

    // === Preconditions =======
    @Given("no main category named {string} exists")
    public void removeMainCategory(String name) {
        for (JsonNode category : findMainCategories(name)) {
            APIResponse response = categoryApi().delete(category.path("id").asLong(), ctx.adminToken);
            assertEquals(200, response.status(),
                    "Precondition failed, cannot delete '" + name + "': " + response.text());
        }
    }

    // Precondition: the sub-category must NOT exist under this parent
    @Given("no sub-category named {string} exists under {string}")
    public void removeSubCategory(String name, String parentName) {
        for (JsonNode category : findSubCategories(name, parentName)) {
            APIResponse response = categoryApi().delete(category.path("id").asLong(), ctx.adminToken);
            assertEquals(200, response.status(),
                    "Precondition failed, cannot delete '" + name + "': " + response.text());
        }
    }



    @Given("main category {string} exists")
    public void ensureMainCategory(String name) {
        if (findMainCategories(name).isEmpty()) {
            APIResponse response = categoryApi().create(name, null, ctx.adminToken);
            assertEquals(201, response.status(),
                    "Precondition failed, cannot create '" + name + "': " + response.text());

            long id = CategoryApiClient.json(response).path("data").path("id").asLong();
            ctx.addCleanup(() -> categoryApi().delete(id, ctx.adminToken));
        }
    }

    @Given("no category with ID {int} exists")
    public void verifyIdIsUnused(int id) {
        assertEquals(404, categoryApi().get(id, ctx.adminToken).status(),
                "Precondition failed, category " + id + " exists");
    }

    @Given("sub-category {string} exists under {string}")
    public void ensureSubCategory(String name, String parentName) {
        if (findSubCategories(name, parentName).isEmpty()) {
            createTestData(name, idOf(parentName));
        }
    }

    @Given("category {string} has exactly {int} sub-categories")
    public void verifyChildCount(String name, int expected) {
        APIResponse response = categoryApi().listChildren(idOf(name), ctx.adminToken);
        assertEquals(200, response.status(), "List failed: " + response.text());
        assertEquals(expected,
                CategoryApiClient.json(response).path("data").path("totalElements").asInt(),
                "Precondition failed, wrong number of sub-categories under " + name);
    }


    //==== Actions ====

    @When("I create a main category named {string} via API")
    public void createMainCategory(String name) {
        countBefore = countCategories();   // the missing line
        record(categoryApi().create(name, null, ctx.adminToken));
    }

    @When("I create a sub-category named {string} under {string} via API")
    public void createSubCategory(String name, String parentName) {
        long parentId = idOf(parentName);
        countBefore = countCategories();
        record(categoryApi().create(name, parentId, ctx.adminToken));
    }

    @When("I create a category named {string} with parent ID {int} via API")
    public void createWithParentId(String name, int parentId) {
        countBefore = countCategories();
        record(categoryApi().create(name, (long) parentId, ctx.adminToken));
    }

    @When("I move category {string} under category {string} via API")
    public void moveCategory(String name, String parentName) {
        record(categoryApi().update(idOf(name), name, idOf(parentName), ctx.adminToken));
    }

    @When("I delete category {string} via API")
    public void deleteCategory(String name) {
        selectedId = idOf(name);
        record(categoryApi().delete(selectedId, ctx.adminToken));
    }

    @When("I request the category list with page {int} and size {int}")
    public void listCategories(int page, int size) {
        record(categoryApi().list(page, size, ctx.adminToken));
    }

    @When("I request the category list with the Client token")
    public void listAsClient() {
        record(categoryApi().list(1, 10, ctx.clientToken));
    }

    @When("I create a main category named {string} without a token via API")
    public void createWithoutToken(String name) {
        countBefore = countCategories();
        record(categoryApi().create(name, null, null));
    }

    // ===== TC_API_MD1_16 (BUG_M1_003) =====
    @Given("a fresh Client logs in and is then deactivated by Admin via API")
    public void registerLoginAndDeactivateFreshClient() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        String username = "m1c_" + suffix;
        String password = "User@1234";

        ClientCatalogApiClient catalogApi = new ClientCatalogApiClient(ctx.api);
        APIResponse reg = catalogApi.registerClient(
                "M1 Test " + suffix,
                username + "@example.com",
                username,
                password
        );
        assertEquals(201, reg.status(), "Failed to register fresh M1 test client: " + reg.text());

        deactivatedClientToken = new AuthClient(ctx.api).loginClient(username, password);

        UserManagementApiClient userApi = new UserManagementApiClient(ctx.api);
        JsonNode user = userApi.findUser(username, ctx.adminToken);
        assertTrue(user != null && user.path("id").asLong() > 0, "Registered client not found in Admin users: " + username);

        APIResponse deact = userApi.deactivate(user.path("id").asLong(), ctx.adminToken);
        assertEquals(200, deact.status(), "Failed to deactivate M1 test client: " + deact.text());
    }

    @When("I request the category list with the deactivated Client token")
    public void listAsDeactivatedClient() {
        record(categoryApi().list(1, 10, deactivatedClientToken));
    }

    // ====  Expected result =====

    @Then("category {string} should still be a main category")
    public void verifyStillMain(String name) {
        assertEquals(1, findMainCategories(name).size(), name + " is no longer a main category");
    }


    @Then("the created category should be a main category named {string}")
    public void verifyCreatedMainCategory(String name) {
        JsonNode data = ctx.lastResponseJson.path("data");
        assertTrue(data.path("id").asLong() > 0, "data.id is missing");
        assertEquals(name, data.path("name").asText());
        assertTrue(data.path("parentId").isNull() || data.path("parentId").isMissingNode(),
                "Expected main category with null parentId, got: " + data);
    }

    @Then("the created category should be a sub-category named {string} under {string}")
    public void verifyCreatedSubCategory(String name, String parentName) {
        JsonNode data = ctx.lastResponseJson.path("data");
        assertTrue(data.path("id").asLong() > 0, "data.id is missing");
        assertEquals(name, data.path("name").asText());
        assertEquals(mainCategoryId(parentName), data.path("parentId").asLong());
        assertEquals(parentName, data.path("parentName").asText());
    }



    @Then("searching categories for {string} should list it once as a main category")
    public void verifyListedOnce(String name) {
        assertEquals(1, findMainCategories(name).size(),
                "Expected exactly one main category named " + name);
    }

    @Then("no new category should be created")
    public void verifyNothingCreated() {
        assertEquals(countBefore, countCategories(), "Category count changed");
    }

    @Then("getting the selected category should return status {int}")
    public void verifyGetStatus(int status) {
        record(categoryApi().get(selectedId, ctx.adminToken));
        assertEquals(status, ctx.lastResponse.status(), ctx.lastResponse.text());
    }

    @Then("the API response should not contain data")
    public void verifyNoData() {
        assertFalse(ctx.lastResponseJson.has("data"), "Unexpected data field");
    }

    // === Helper methods =====

    private List<JsonNode> findMainCategories(String name) {
        APIResponse response = categoryApi().search(name, ctx.adminToken);
        assertEquals(200, response.status(), "Search failed: " + response.text());

        List<JsonNode> matches = new ArrayList<>();
        for (JsonNode item : CategoryApiClient.json(response).path("data").path("content")) {
            // search is a partial match, so compare the full name
            if (item.path("name").asText().equalsIgnoreCase(name) && item.path("parentId").isNull()) {
                matches.add(item);
            }
        }
        return matches;
    }



    private long mainCategoryId(String name) {
        List<JsonNode> matches = findMainCategories(name);
        assertTrue(!matches.isEmpty(), "Main category not found: " + name);
        return matches.get(0).path("id").asLong();
    }

    private List<JsonNode> findSubCategories(String name, String parentName) {
        APIResponse response = categoryApi().search(name, ctx.adminToken);
        assertEquals(200, response.status(), "Search failed: " + response.text());

        List<JsonNode> matches = new ArrayList<>();
        for (JsonNode item : CategoryApiClient.json(response).path("data").path("content")) {
            if (item.path("name").asText().equalsIgnoreCase(name)
                    && item.path("parentName").asText().equalsIgnoreCase(parentName)) {
                matches.add(item);
            }
        }
        return matches;
    }
    private int countCategories() {
        APIResponse response = categoryApi().list(1, 1, ctx.adminToken);
        assertEquals(200, response.status(), "List failed: " + response.text());
        return CategoryApiClient.json(response).path("data").path("totalElements").asInt();
    }

    private long idOf(String name) {
        List<JsonNode> matches = findByName(name);
        assertFalse(matches.isEmpty(), "Category not found: " + name);
        return matches.get(0).path("id").asLong();
    }

    // Saves the response for the Then steps; anything created is deleted after the scenario
    private void record(APIResponse response) {
        ctx.lastResponse = response;
        ctx.lastResponseJson = CategoryApiClient.json(response);
        if (response.status() == 201) {
            deleteAfterScenario(ctx.lastResponseJson.path("data").path("id").asLong());
        }
    }

    private void deleteAfterScenario(long id) {
        ctx.addCleanup(() -> categoryApi().delete(id, ctx.adminToken));
    }

    // All categories whose full name matches (search itself is a partial match)
    private List<JsonNode> findByName(String name) {
        APIResponse response = categoryApi().search(name, ctx.adminToken);
        assertEquals(200, response.status(), "Search failed: " + response.text());

        List<JsonNode> matches = new ArrayList<>();
        for (JsonNode item : CategoryApiClient.json(response).path("data").path("content")) {
            if (item.path("name").asText().equalsIgnoreCase(name)) {
                matches.add(item);
            }
        }
        return matches;
    }

    private void createTestData(String name, Long parentId) {
        APIResponse response = categoryApi().create(name, parentId, ctx.adminToken);
        assertEquals(201, response.status(),
                "Precondition failed, cannot create '" + name + "': " + response.text());
        deleteAfterScenario(CategoryApiClient.json(response).path("data").path("id").asLong());
    }


}