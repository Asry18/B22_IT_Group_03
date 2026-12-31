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
}