package com.group03.qa.steps.m1_categories;

import com.fasterxml.jackson.databind.JsonNode;
import com.group03.qa.api.CategoryApiClient;
import com.group03.qa.context.TestContext;
import com.microsoft.playwright.APIResponse;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Step definitions for M1 Category Management API tests. */
public class CategoryApiSteps {

    private final TestContext ctx;

    public CategoryApiSteps(TestContext ctx) {
        this.ctx = ctx;
    }

    // ctx.api is created in Hooks, so build the client only when a step needs it
    private CategoryApiClient categoryApi() {
        return new CategoryApiClient(ctx.api);
    }

    // Precondition
    @Given("no main category named {string} exists")
    public void removeMainCategory(String name) {
        for (JsonNode category : findMainCategories(name)) {
            APIResponse response = categoryApi().delete(category.path("id").asLong(), ctx.adminToken);
            assertEquals(200, response.status(),
                    "Precondition failed, cannot delete '" + name + "': " + response.text());
        }
    }

    // Action
    @When("I create a main category named {string} via API")
    public void createMainCategory(String name) {
        ctx.lastResponse = categoryApi().create(name, null, ctx.adminToken);
        ctx.lastResponseJson = CategoryApiClient.json(ctx.lastResponse);

        // Delete the test data after the scenario, so the test can be run again
        if (ctx.lastResponse.status() == 201) {
            long id = ctx.lastResponseJson.path("data").path("id").asLong();
            ctx.addCleanup(() -> categoryApi().delete(id, ctx.adminToken));
        }
    }

    // Expected result 5.1
    @Then("the created category should be a main category named {string}")
    public void verifyCreatedMainCategory(String name) {
        JsonNode data = ctx.lastResponseJson.path("data");
        assertTrue(data.path("id").asLong() > 0, "data.id is missing");
        assertEquals(name, data.path("name").asText());
        assertTrue(data.path("parentId").isNull(), "Expected no parent, got: " + data);
    }

    // Expected result 6.1
    @Then("searching categories for {string} should list it once as a main category")
    public void verifyListedOnce(String name) {
        assertEquals(1, findMainCategories(name).size(),
                "Expected exactly one main category named " + name);
    }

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

    // ===== TC_API_MD1_02 : create a sub-category =====

    // Precondition: the main category must exist (create it only if missing)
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

    // Precondition: the sub-category must NOT exist under this parent
    @Given("no sub-category named {string} exists under {string}")
    public void removeSubCategory(String name, String parentName) {
        for (JsonNode category : findSubCategories(name, parentName)) {
            APIResponse response = categoryApi().delete(category.path("id").asLong(), ctx.adminToken);
            assertEquals(200, response.status(),
                    "Precondition failed, cannot delete '" + name + "': " + response.text());
        }
    }

    // Action
    @When("I create a sub-category named {string} under {string} via API")
    public void createSubCategory(String name, String parentName) {
        ctx.lastResponse = categoryApi().create(name, mainCategoryId(parentName), ctx.adminToken);
        ctx.lastResponseJson = CategoryApiClient.json(ctx.lastResponse);

        // Cleanups run in reverse order, so the child is deleted before the parent
        if (ctx.lastResponse.status() == 201) {
            long id = ctx.lastResponseJson.path("data").path("id").asLong();
            ctx.addCleanup(() -> categoryApi().delete(id, ctx.adminToken));
        }
    }

    // Expected result 5.1
    @Then("the created category should be a sub-category named {string} under {string}")
    public void verifyCreatedSubCategory(String name, String parentName) {
        JsonNode data = ctx.lastResponseJson.path("data");
        assertTrue(data.path("id").asLong() > 0, "data.id is missing");
        assertEquals(name, data.path("name").asText());
        assertEquals(mainCategoryId(parentName), data.path("parentId").asLong());
        assertEquals(parentName, data.path("parentName").asText());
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
}