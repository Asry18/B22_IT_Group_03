package com.group03.qa.steps.m3_sales;

import com.fasterxml.jackson.databind.JsonNode;
import com.group03.qa.api.PlantApiClient;
import com.group03.qa.context.TestContext;
import com.microsoft.playwright.APIResponse;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Cucumber Step Definitions for Module M3 Admin Sales Management API tests.
 * Status, message and field-error assertions are the shared steps in PlantApiSteps.
 */
public class SalesApiSteps {

    private final TestContext ctx;
    private final SalesTestData data;

    public SalesApiSteps(TestContext ctx, SalesTestData data) {
        this.ctx = ctx;
        this.data = data;
    }

    private void record(APIResponse response) {
        ctx.lastResponse = response;
        ctx.lastResponseJson = PlantApiClient.parseJson(response);
    }

    // ---------- Test data ----------

    @Given("a sales plant {string} with price {bigdecimal} and stock {int}")
    public void seedPlant(String name, BigDecimal price, int stock) {
        data.createPlant(name, price, stock);
    }

    @Given("an Admin sale of quantity {int} exists for the sales plant")
    public void seedAdminSale(int quantity) {
        data.adminSale(quantity);
    }

    @Given("a Client purchase of quantity {int} exists for the sales plant")
    public void seedClientPurchase(int quantity) {
        data.clientPurchase(quantity);
    }

    @Given("an Admin sale and a Client purchase exist for a sales plant")
    public void seedAdminAndClientSales() {
        data.createPlant("Aloe Vera", new BigDecimal("12.50"), 10);
        data.adminSale(1);
        data.clientPurchase(1);
    }

    @Given("at least {int} sales exist")
    public void seedManySales(int count) {
        data.createPlant("Aloe Vera", new BigDecimal("12.50"), count);
        for (int i = 0; i < count; i++) {
            data.adminSale(1);
        }
    }

    @Given("sales plants {string} stock {int}, {string} stock {int}, {string} stock {int} and {string} stock {int}")
    public void seedFourPlants(String n1, int s1, String n2, int s2, String n3, int s3, String n4, int s4) {
        BigDecimal price = new BigDecimal("5.00");
        data.createPlant(n1, price, s1);
        data.createPlant(n2, price, s2);
        data.createPlant(n3, price, s3);
        data.createPlant(n4, price, s4);
    }

    @Given("a sale of the sales plant was made at {string}")
    public void seedBackDatedSale(String soldAt) {
        SalesDbSeeder.requireDatabaseAccess();
        data.createPlant("Aloe Vera", new BigDecimal("12.50"), 10);
        SalesDbSeeder.setSoldAt(data.adminSale(1), Instant.parse(soldAt));
    }

    // ---------- Requests ----------

    @When("I POST a sale of quantity {bigdecimal} for the sales plant")
    public void postSale(BigDecimal quantity) {
        record(data.sales().createSale(
                Map.of("plantId", data.plant.id(), "quantity", quantity), data.adminToken()));
    }

    @When("I POST a sale of quantity {int} for the sales plant using the Client token")
    public void postSaleAsClient(int quantity) {
        record(data.sales().createSale(
                Map.of("plantId", data.plant.id(), "quantity", quantity), ctx.clientToken));
    }

    @When("I POST a sale of quantity {int} without a plantId")
    public void postSaleWithoutPlant(int quantity) {
        data.rememberTotalSales();
        record(data.sales().createSale(Map.of("quantity", quantity), data.adminToken()));
    }

    @When("I POST a sale of quantity {int} for plant ID {long}")
    public void postSaleForPlantId(int quantity, long plantId) {
        data.rememberTotalSales();
        record(data.sales().createSale(Map.of("plantId", plantId, "quantity", quantity), data.adminToken()));
    }

    @When("I GET the sales list with query {string}")
    public void getSales(String query) {
        record(data.sales().listSales(query, data.adminToken()));
    }

    @When("I DELETE the seeded sale")
    public void deleteSeededSale() {
        record(data.sales().deleteSale(data.saleId, data.adminToken()));
    }

    @When("I DELETE sale ID {long}")
    public void deleteSaleById(long saleId) {
        record(data.sales().deleteSale(saleId, data.adminToken()));
    }

    @When("I PUT the sales plant price to {bigdecimal}")
    public void updatePrice(BigDecimal price) {
        record(data.plantApi().updatePlant(data.plant.id(), Map.of(
                "name", data.plant.name(),
                "price", price,
                "quantity", data.stockOf(data.plant),
                "categoryId", data.plant.categoryId()
        ), data.adminToken()));
    }

    @When("I GET the in-stock plants")
    public void getInStockPlants() {
        record(data.sales().listInStockPlants(data.adminToken()));
    }

    // ---------- Assertions ----------

    @Then("the sale response should show customer {string} unit price {bigdecimal} quantity {int} and total {bigdecimal}")
    public void verifySale(String customer, BigDecimal unitPrice, int quantity, BigDecimal total) {
        JsonNode sale = ctx.lastResponseJson.path("data");
        assertTrue(ctx.lastResponseJson.path("success").asBoolean());
        assertEquals(customer, sale.path("customer").asText());
        assertEquals(quantity, sale.path("quantity").asInt());
        assertAmount(unitPrice, sale.path("unitPrice"));
        assertAmount(total, sale.path("totalPrice"));
    }

    @Then("the new sale should appear in the sales list")
    public void verifySaleListed() {
        long id = ctx.lastResponseJson.path("data").path("id").asLong();
        assertTrue(data.salesFor(data.plant).stream().anyMatch(s -> s.path("id").asLong() == id),
                "Sale " + id + " not found in the sales list");
    }

    @Then("the sales plant stock should be {int}")
    public void verifyStock(int expected) {
        assertEquals(expected, data.stockOf(data.plant));
    }

    @Then("no sale should be created and the sales plant stock should be unchanged")
    public void verifyNothingChanged() {
        assertTrue(data.salesFor(data.plant).isEmpty(), "A sale was created for the plant");
        assertEquals(data.plant.stock(), data.stockOf(data.plant));
    }

    @Then("the total number of sales should be unchanged")
    public void verifyTotalUnchanged() {
        assertEquals(data.totalSalesBefore(), data.totalSales());
    }

    @Then("page {int} and page {int} of the sales list should be continuous, newest first and in UTC")
    public void verifyPaging(int first, int second) {
        assertTrue(ctx.lastResponseJson.path("success").asBoolean());
        assertFalse(ctx.lastResponseJson.path("message").asText().isBlank());

        List<JsonNode> page1 = content(ctx.lastResponse);
        List<JsonNode> page2 = content(data.sales().listSales("page=" + second, data.adminToken()));
        List<JsonNode> combined = content(data.sales().listSales("size=100", data.adminToken()));

        assertEquals(10, page1.size(), "Page " + first + " should contain 10 records");
        assertEquals(Math.min(10, combined.size() - 10), page2.size(), "Unexpected page " + second + " size");

        List<Long> paged = new ArrayList<>(ids(page1));
        paged.addAll(ids(page2));
        assertEquals(ids(combined).subList(0, paged.size()), paged,
                "Pages should continue the default order without gaps or overlap");

        Instant previous = Instant.MAX;
        for (JsonNode sale : combined) {
            String soldDate = sale.path("soldDate").asText();
            assertTrue(soldDate.endsWith("Z"), "Sold date is not UTC: " + soldDate);
            Instant current = Instant.parse(soldDate);
            assertFalse(current.isAfter(previous), "Sales are not sorted newest first");
            previous = current;
        }
    }

    @Then("searching sales for {string} should return only {string} sales including the seeded one")
    public void verifySearch(String term, String customerType) {
        verifyAllPages("search=" + term, customerType);
    }

    @Then("filtering sales by customer type {string} should return only {string} sales including the seeded one")
    public void verifyFilter(String filter, String customerType) {
        verifyAllPages("customerType=" + filter, customerType);
    }

    private void verifyAllPages(String query, String customerType) {
        List<Long> found = new ArrayList<>();
        int page = 1;
        int totalPages;
        do {
            record(data.sales().listSales(query + "&size=100&page=" + page, data.adminToken()));
            assertEquals(200, ctx.lastResponse.status(), ctx.lastResponse.text());
            assertTrue(ctx.lastResponseJson.path("success").asBoolean());
            for (JsonNode sale : content(ctx.lastResponse)) {
                assertEquals(customerType, sale.path("customerType").asText(), "Unexpected sale: " + sale);
                found.add(sale.path("id").asLong());
            }
            totalPages = ctx.lastResponseJson.path("data").path("totalPages").asInt();
        } while (++page <= totalPages);

        // seededSaleIds holds the Admin sale first, then the Client purchase
        long expected = data.seededSaleIds.get("ADMIN".equals(customerType) ? 0 : 1);
        assertTrue(found.contains(expected), "Seeded " + customerType + " sale is missing");
    }

    @Then("the deleted sale should be absent and the response should omit data")
    public void verifyDeleted() {
        assertFalse(ctx.lastResponseJson.has("data"), "Delete response should omit data");
        assertTrue(data.salesFor(data.plant).stream().noneMatch(s -> s.path("id").asLong() == data.saleId));
    }

    @Then("the updated plant price should be {bigdecimal}")
    public void verifyUpdatedPrice(BigDecimal price) {
        assertAmount(price, ctx.lastResponseJson.path("data").path("price"));
    }

    @Then("the seeded sale should still show unit price {bigdecimal} and total {bigdecimal}")
    public void verifyPriceKept(BigDecimal unitPrice, BigDecimal total) {
        JsonNode sale = data.salesFor(data.plant).stream()
                .filter(s -> s.path("id").asLong() == data.saleId)
                .findFirst()
                .orElseThrow(() -> new AssertionError("Seeded sale not found"));
        assertAmount(unitPrice, sale.path("unitPrice"));
        assertAmount(total, sale.path("totalPrice"));
    }

    @Then("only in-stock plants should be listed in name order with quantities unchanged")
    public void verifyInStock() {
        List<String> names = new ArrayList<>();
        for (JsonNode option : ctx.lastResponseJson.path("data")) {
            assertTrue(option.path("quantity").asInt() > 0, "Out-of-stock plant listed: " + option);
            names.add(option.path("name").asText());
        }
        assertEquals(names.stream().sorted(String.CASE_INSENSITIVE_ORDER).toList(), names,
                "In-stock plants are not sorted by name");

        for (SalesTestData.Plant plant : data.plants) {
            assertEquals(plant.stock() > 0, names.contains(plant.name()), "Wrong listing for " + plant.name());
            assertEquals(plant.stock(), data.stockOf(plant));
        }
    }

    @Then("filtering sales from {string} to {string} should include that sale with a UTC sold date")
    public void verifyIncluded(String from, String to) {
        JsonNode sale = filtered(from, to).stream()
                .filter(s -> s.path("id").asLong() == data.saleId)
                .findFirst()
                .orElseThrow(() -> new AssertionError("Sale missing for " + from + " to " + to));
        assertTrue(sale.path("soldDate").asText().endsWith("Z"));
    }

    @Then("filtering sales from {string} to {string} should not include that sale")
    public void verifyExcluded(String from, String to) {
        assertTrue(filtered(from, to).stream().noneMatch(s -> s.path("id").asLong() == data.saleId),
                "Sale should be excluded for " + from + " to " + to);
    }

    private List<JsonNode> filtered(String from, String to) {
        record(data.sales().listSales("size=100&soldFrom=" + from + "&soldTo=" + to, data.adminToken()));
        assertEquals(200, ctx.lastResponse.status(), ctx.lastResponse.text());
        assertTrue(ctx.lastResponseJson.path("success").asBoolean());
        return content(ctx.lastResponse);
    }

    private static List<JsonNode> content(APIResponse response) {
        assertEquals(200, response.status(), response.text());
        List<JsonNode> result = new ArrayList<>();
        SalesTestData.data(response).path("content").forEach(result::add);
        return result;
    }

    private static List<Long> ids(List<JsonNode> sales) {
        return sales.stream().map(s -> s.path("id").asLong()).toList();
    }

    private static void assertAmount(BigDecimal expected, JsonNode actual) {
        assertEquals(0, expected.compareTo(actual.decimalValue()),
                "Expected " + expected + " but got " + actual);
    }
}
