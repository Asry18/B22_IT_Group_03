package com.group03.qa.steps.m1_categories;

import com.fasterxml.jackson.databind.JsonNode;
import com.group03.qa.api.PlantApiClient;
import com.group03.qa.context.TestContext;
import com.microsoft.playwright.APIResponse;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class CategoryApiSteps {

    private final TestContext ctx;
    private final CategoryData data;

    public CategoryApiSteps(TestContext ctx, CategoryData data) {
        this.ctx = ctx;
        this.data = data;
    }

    private void record(APIResponse response) {
        ctx.lastResponse = response;
        ctx.lastResponseJson = PlantApiClient.parseJson(response);
    }

    private void create(String name, Long parentId) {
        record(data.api().create(name, parentId, ctx.adminToken));
        if (ctx.lastResponse.status() == 201) {
            data.cleanupById(ctx.lastResponseJson.path("data").path("id").asLong());
        }
    }

    @Given("no category named {string} exists")
    public void noCategory(String name) {
        data.remove(name);
    }

    @When("I create category {string} as a main category via API")
    public void createMain(String name) {
        create(name, null);
    }

    @Then("the returned category should be {string} with no parent")
    public void returnedMain(String name) {
        JsonNode category = ctx.lastResponseJson.path("data");
        assertEquals(name, category.path("name").asText());
        assertTrue(category.path("id").asLong() > 0);
        assertTrue(category.path("parentId").isNull());
    }

    @Then("searching categories for {string} should find it exactly {int} time(s)")
    public void searchCount(String name, int expected) {
        APIResponse response = data.api().list("size=100&search=" + name, ctx.adminToken);
        int count = 0;
        for (JsonNode category : PlantApiClient.parseJson(response).path("data").path("content")) {
            if (category.path("name").asText().equalsIgnoreCase(name)) {
                count++;
            }
        }
        assertEquals(expected, count);
    }
}