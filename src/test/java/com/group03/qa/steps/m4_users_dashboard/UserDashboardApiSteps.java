package com.group03.qa.steps.m4_users_dashboard;

import com.fasterxml.jackson.databind.JsonNode;
import com.group03.qa.api.AuthClient;
import com.group03.qa.api.UserManagementApiClient;
import com.group03.qa.config.ConfigManager;
import com.group03.qa.context.TestContext;
import com.microsoft.playwright.APIResponse;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Cucumber Step Definitions for Module M4 API tests (User Management SRS 6.6, Dashboard SRS 6.2),
 * plus the M4 test-data steps that the M4 UI features also use.
 */
public class UserDashboardApiSteps {

    private final TestContext ctx;
    private final M4Context m4;
    private UserManagementApiClient usersApi;

    public UserDashboardApiSteps(TestContext ctx, M4Context m4) {
        this.ctx = ctx;
        this.m4 = m4;
    }

    private UserManagementApiClient usersApi() {
        if (usersApi == null) {
            usersApi = new UserManagementApiClient(ctx.api);
        }
        return usersApi;
    }

    private String adminToken() {
        if (ctx.adminToken == null) {
            ctx.adminToken = new AuthClient(ctx.api).loginAdmin(ConfigManager.adminUser(), ConfigManager.adminPass());
        }
        return ctx.adminToken;
    }

    private void store(APIResponse response) {
        ctx.lastResponse = response;
        ctx.lastResponseJson = UserManagementApiClient.parseJson(response);
    }

    private List<JsonNode> listedUsers() {
        List<JsonNode> users = new ArrayList<>();
        ctx.lastResponseJson.path("data").path("content").forEach(users::add);
        return users;
    }

    private List<String> listedUsernames() {
        return listedUsers().stream().map(u -> u.path("username").asText()).toList();
    }

    private static JsonNode at(JsonNode node, String dottedPath) {
        JsonNode current = node;
        for (String part : dottedPath.split("\\.")) {
            current = current.path(part);
        }
        return current;
    }

    // ---------------- Authentication and test data ----------------

    @Given("the M4 Admin is authenticated via API")
    public void authenticateAdmin() {
        adminToken();
    }

    @Given("M4 test clients exist: one Active and one Inactive")
    public void createTestClients() {
        m4.johnId = usersApi().registerClient(m4.johnUsername, m4.clientPassword, adminToken());
        m4.mariaId = usersApi().registerClient(m4.mariaUsername, m4.clientPassword, adminToken());
        APIResponse r = usersApi().deactivate(m4.mariaId, adminToken());
        assertEquals(200, r.status(), "Could not make the M4 Inactive client: " + r.text());
    }

    @Given("the M4 dashboard summary has been recorded")
    public void recordDashboard() {
        APIResponse r = usersApi().getDashboardSummary(adminToken());
        assertEquals(200, r.status(), r.text());
        m4.dashboardBefore = UserManagementApiClient.parseJson(r).path("data");
    }

    @Given("M4 test plants exist with quantities {int}, {int}, {int} and {int}")
    public void createTestPlants(int q1, int q2, int q3, int q4) {
        long categoryId = usersApi().firstSubCategoryId(adminToken());
        for (int qty : new int[]{q1, q2, q3, q4}) {
            String name = m4.plantPrefix + " Q" + qty;
            APIResponse r = usersApi().createPlant(name, categoryId, 10.00, qty, adminToken());
            assertEquals(201, r.status(), "Could not create plant " + name + ": " + r.text());
            long id = UserManagementApiClient.parseJson(r).path("data").path("id").asLong();
            ctx.addCleanup(() -> usersApi().deletePlant(id, adminToken()));
        }
    }

    @Given("an M4 Admin sale of {int} and a Client purchase of {int} exist for a 10.00 test plant")
    public void createSales(int adminQty, int clientQty) {
        long categoryId = usersApi().firstSubCategoryId(adminToken());
        APIResponse plant = usersApi().createPlant(m4.plantPrefix + " Sale", categoryId, 10.00, 50, adminToken());
        assertEquals(201, plant.status(), plant.text());
        long plantId = UserManagementApiClient.parseJson(plant).path("data").path("id").asLong();
        ctx.addCleanup(() -> usersApi().deletePlant(plantId, adminToken()));   // runs last (cleanup is LIFO)

        APIResponse sale = usersApi().createAdminSale(plantId, adminQty, adminToken());
        assertEquals(201, sale.status(), "Admin sale failed: " + sale.text());
        long saleId = UserManagementApiClient.parseJson(sale).path("data").path("id").asLong();
        ctx.addCleanup(() -> usersApi().deleteSale(saleId, adminToken()));

        String clientToken = new AuthClient(ctx.api).loginClient(ConfigManager.clientUser(), ConfigManager.clientPass());
        APIResponse purchase = usersApi().createClientPurchase(plantId, clientQty, clientToken);
        assertEquals(201, purchase.status(), "Client purchase failed: " + purchase.text());
        long purchaseId = UserManagementApiClient.parseJson(purchase).path("data").path("id").asLong();
        ctx.addCleanup(() -> usersApi().deleteSale(purchaseId, adminToken()));
    }

    // ---------------- Requests ----------------

    @When("the M4 Admin requests the dashboard summary via API")
    public void dashboardAsAdmin() {
        store(usersApi().getDashboardSummary(adminToken()));
    }

    @When("the dashboard summary is requested via API without a token")
    public void dashboardWithoutToken() {
        store(usersApi().getDashboardSummary(null));
    }

    @When("the dashboard summary is requested via API with the seeded Client token")
    public void dashboardAsClient() {
        String clientToken = new AuthClient(ctx.api).loginClient(ConfigManager.clientUser(), ConfigManager.clientPass());
        store(usersApi().getDashboardSummary(clientToken));
    }

    @When("the M4 Admin requests the user list via API with query {string}")
    public void listUsers(String query) {
        store(usersApi().getUsers(query, adminToken()));
    }

    @When("the M4 Admin searches users via API with the upper-case partial name of the Active client")
    public void searchUpperPartial() {
        // "m4john_123456" -> search "JOHN_123456": partial (no "m4") and different case
        store(usersApi().getUsers("search=" + m4.johnUsername.substring(2).toUpperCase(), adminToken()));
    }

    @When("the M4 Admin sends {string} for the Active M4 client via API")
    public void actionOnActive(String action) {
        store(action.equals("activate") ? usersApi().activate(m4.johnId, adminToken()) : usersApi().deactivate(m4.johnId, adminToken()));
    }

    @When("the M4 Admin sends {string} for the Inactive M4 client via API")
    public void actionOnInactive(String action) {
        store(action.equals("activate") ? usersApi().activate(m4.mariaId, adminToken()) : usersApi().deactivate(m4.mariaId, adminToken()));
    }

    @When("the M4 Admin sends {string} for the Admin account id via API")
    public void actionOnAdminAccount(String action) {
        APIResponse login = new AuthClient(ctx.api).attemptAdminLogin(ConfigManager.adminUser(), ConfigManager.adminPass());
        long adminId = UserManagementApiClient.parseJson(login).path("data").path("user").path("id").asLong(1);
        store(action.equals("activate") ? usersApi().activate(adminId, adminToken()) : usersApi().deactivate(adminId, adminToken()));
    }

    @Given("the Active M4 client has logged in via API")
    public void activeClientLogsIn() {
        m4.johnToken = new AuthClient(ctx.api).loginClient(m4.johnUsername, m4.clientPassword);
    }

    @Given("the Active M4 client can read its own account via API")
    public void activeClientReadsMeOk() {
        store(usersApi().getClientMe(m4.johnToken));
        assertEquals(200, ctx.lastResponse.status(), ctx.lastResponse.text());
    }

    @When("the Active M4 client reads its own account via API with the old token")
    public void activeClientReadsMeAgain() {
        store(usersApi().getClientMe(m4.johnToken));
    }

    // ---------------- Assertions ----------------

    @Then("the M4 API response status should be {int}")
    public void statusShouldBe(int expected) {
        assertEquals(expected, ctx.lastResponse.status(), "Response body: " + ctx.lastResponse.text());
    }

    @Then("the M4 API response should have success {word} and message {string}")
    public void successAndMessage(String success, String message) {
        assertEquals(Boolean.parseBoolean(success), ctx.lastResponseJson.path("success").asBoolean());
        assertEquals(message, ctx.lastResponseJson.path("message").asText());
    }

    @Then("the M4 API response should not contain data")
    public void noData() {
        JsonNode data = ctx.lastResponseJson.path("data");
        assertTrue(data.isMissingNode() || data.isNull(), "Unexpected data: " + data);
    }

    @Then("the dashboard summary should contain the category, plant, sales and user counts")
    public void summaryHasAllCounts() {
        JsonNode data = ctx.lastResponseJson.path("data");
        for (String path : new String[]{"categories.mainCategories", "categories.subCategories", "plants.total",
                "plants.lowStock", "sales.total", "sales.revenue", "users.total", "users.active", "users.inactive"}) {
            assertTrue(at(data, path).isNumber(), "Missing or non-numeric data." + path);
        }
    }

    @Then("the dashboard {string} should have increased by {int}")
    public void dashboardIncreased(String path, int delta) {
        long before = at(m4.dashboardBefore, path).asLong();
        long after = at(ctx.lastResponseJson.path("data"), path).asLong();
        assertEquals(before + delta, after, path + " before=" + before + " after=" + after);
    }

    @Then("the M4 user list should include both M4 test clients and not the {string} account")
    public void listIncludesBoth(String excluded) {
        List<String> names = listedUsernames();
        assertTrue(names.contains(m4.johnUsername), m4.johnUsername + " missing from " + names);
        assertTrue(names.contains(m4.mariaUsername), m4.mariaUsername + " missing from " + names);
        assertFalse(names.contains(excluded), excluded + " must not be listed");
    }

    @Then("every M4 listed user should be a CLIENT with all fields and a UTC registeredAt")
    public void everyUserValid() {
        assertFalse(listedUsers().isEmpty(), "No users returned");
        for (JsonNode u : listedUsers()) {
            for (String f : new String[]{"id", "username", "fullName", "email", "role", "status", "registeredAt"}) {
                assertTrue(u.has(f), u.path("username").asText() + " has no field " + f);
            }
            assertEquals("CLIENT", u.path("role").asText());
            String at = u.path("registeredAt").asText();
            assertTrue(at.endsWith("Z"), "registeredAt is not UTC: " + at);
            assertDoesNotThrow(() -> Instant.parse(at), "registeredAt is not ISO 8601: " + at);
        }
    }

    @Then("the M4 user list should be page {int} of size {int} sorted newest registered first")
    public void pageAndOrder(int page, int size) {
        JsonNode data = ctx.lastResponseJson.path("data");
        assertEquals(page, data.path("page").asInt());
        assertEquals(size, data.path("size").asInt());
        assertTrue(listedUsers().size() <= size);
        List<Instant> dates = listedUsers().stream().map(u -> Instant.parse(u.path("registeredAt").asText())).toList();
        for (int i = 1; i < dates.size(); i++) {
            assertFalse(dates.get(i).isAfter(dates.get(i - 1)), "Users are not sorted newest first");
        }
    }

    @Then("the M4 user list should contain only the Active M4 client")
    public void onlyActive() {
        assertEquals(List.of(m4.johnUsername), listedUsernames());
    }

    @Then("every M4 listed user should have status {string}")
    public void everyStatus(String status) {
        assertFalse(listedUsers().isEmpty(), "No users returned");
        listedUsers().forEach(u -> assertEquals(status, u.path("status").asText(), u.path("username").asText()));
    }

    @Then("the M4 user list should include the Inactive M4 client but not the Active M4 client")
    public void includesInactiveOnly() {
        assertTrue(listedUsernames().contains(m4.mariaUsername));
        assertFalse(listedUsernames().contains(m4.johnUsername));
    }

    @Then("the M4 user list should be empty")
    public void listEmpty() {
        assertTrue(listedUsers().isEmpty(), "Expected an empty list but got " + listedUsernames());
    }

    @Then("the Active M4 client should now have status {string}")
    public void activeNowHas(String status) {
        JsonNode u = usersApi().findUser(m4.johnUsername, adminToken());
        assertNotNull(u);
        assertEquals(status, u.path("status").asText());
    }

    @Then("the Inactive M4 client should now have status {string}")
    public void inactiveNowHas(String status) {
        JsonNode u = usersApi().findUser(m4.mariaUsername, adminToken());
        assertNotNull(u);
        assertEquals(status, u.path("status").asText());
    }

    @Then("the Admin account should still be able to log in via API")
    public void adminStillLogsIn() {
        assertEquals(200, new AuthClient(ctx.api).attemptAdminLogin(ConfigManager.adminUser(), ConfigManager.adminPass()).status());
    }
}
