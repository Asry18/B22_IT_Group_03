package com.group03.qa.steps.m4_users_dashboard;

import com.fasterxml.jackson.databind.JsonNode;
import com.group03.qa.config.ConfigManager;
import com.group03.qa.context.TestContext;
import com.group03.qa.pages.common.AdminLoginPage;
import com.group03.qa.pages.m4_users_dashboard.DashboardPage;
import com.group03.qa.pages.m4_users_dashboard.UsersPage;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.WaitForSelectorState;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Cucumber Step Definitions for Module M4 UI tests: Admin Dashboard (SRS 6.2) and Users page (SRS 6.6).
 */
public class UserDashboardUiSteps {

    /** Dashboard card + label -> field in GET /api/admin/dashboard/summary. */
    private static final Map<String, String> DASHBOARD_FIELDS = Map.of(
            "Plants|Total plants", "plants.total",
            "Plants|Low stock", "plants.lowStock",
            "Sales|Total sales", "sales.total",
            "Sales|Total revenue", "sales.revenue",
            "Client Users|Total", "users.total",
            "Client Users|Active", "users.active",
            "Client Users|Inactive", "users.inactive");

    private final TestContext ctx;
    private final M4Context m4;
    private DashboardPage dashboardPage;
    private UsersPage usersPage;
    private BrowserContext clientContext;
    private Page clientPage;

    public UserDashboardUiSteps(TestContext ctx, M4Context m4) {
        this.ctx = ctx;
        this.m4 = m4;
    }

    private DashboardPage dashboard() {
        if (dashboardPage == null) dashboardPage = new DashboardPage(ctx.page);
        return dashboardPage;
    }

    private UsersPage users() {
        if (usersPage == null) usersPage = new UsersPage(ctx.page);
        return usersPage;
    }

    private static long before(JsonNode summary, String dottedPath) {
        JsonNode n = summary;
        for (String p : dottedPath.split("\\.")) n = n.path(p);
        return n.asLong();
    }

    private static int lastNumberIn(String text) {
        Matcher m = Pattern.compile("(\\d+)\\D*$").matcher(text.replace(",", ""));
        assertTrue(m.find(), "No number in: " + text);
        return Integer.parseInt(m.group(1));
    }

    // ---------------- Login and navigation ----------------

    @Given("the Admin is logged into the Admin App for M4")
    public void adminLogsIn() {
        new AdminLoginPage(ctx.page).loginAsAdmin();
    }

    @When("the Admin opens the M4 Dashboard page")
    public void openDashboard() {
        dashboard().open();
    }

    @Given("the Admin opens the M4 Users page")
    public void openUsers() {
        users().open();
    }

    // ---------------- Dashboard ----------------

    @Then("the Dashboard card {string} should show {string} and {string}")
    public void cardShowsTwo(String card, String label1, String label2) {
        assertTrue(dashboard().isCardVisible(card), card + " card is not shown");
        for (String label : new String[]{label1, label2}) {
            assertFalse(dashboard().stat(card, label).isBlank(), card + " > " + label + " is empty");
        }
    }

    @Then("the Dashboard card {string} should show {string}, {string} and {string}")
    public void cardShowsThree(String card, String l1, String l2, String l3) {
        assertTrue(dashboard().isCardVisible(card), card + " card is not shown");
        for (String label : new String[]{l1, l2, l3}) {
            assertFalse(dashboard().stat(card, label).isBlank(), card + " > " + label + " is empty");
        }
    }

    @Then("the Dashboard Categories counts should match the main and sub-categories in the Category list")
    public void categoriesMatchList() {
        int dashMain = Integer.parseInt(dashboard().stat("Categories", "Main categories"));
        int dashSub = Integer.parseInt(dashboard().stat("Categories", "Sub-categories"));

        ctx.page.navigate(ConfigManager.baseUrl() + "/admin/categories");
        Locator summary = ctx.page.locator("[data-testid='list-summary']");
        summary.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));
        ctx.page.waitForCondition(() -> summary.innerText().contains("Showing"));
        int totalCategories = lastNumberIn(summary.innerText().replaceAll("categor.*", ""));
        // The Parent filter lists "All" followed by every main category (SRS 6.3.1)
        ctx.page.waitForCondition(() -> ctx.page.locator("[data-testid='category-parent-filter'] option").count() > 1);
        int mainInList = ctx.page.locator("[data-testid='category-parent-filter'] option").count() - 1;

        assertEquals(mainInList, dashMain, "Main categories: Dashboard vs Category list");
        assertEquals(totalCategories - mainInList, dashSub, "Sub-categories: Dashboard vs Category list");
    }

    @Then("the Dashboard {string} {string} should have increased by {int}")
    public void dashboardIncreased(String card, String label, int delta) {
        String field = DASHBOARD_FIELDS.get(card + "|" + label);
        long expected = before(m4.dashboardBefore, field) + delta;
        assertEquals(String.valueOf(expected), dashboard().stat(card, label), card + " > " + label);
    }

    @Then("the Dashboard {string} {string} should have increased by {bigdecimal} and show two decimals")
    public void dashboardMoneyIncreased(String card, String label, BigDecimal delta) {
        String shown = dashboard().stat(card, label).replace(",", "");
        assertTrue(shown.matches("\\d+\\.\\d{2}"), card + " > " + label + " is not shown with two decimals: " + shown);
        BigDecimal before = new BigDecimal(m4.dashboardBefore.path("sales").path("revenue").asText("0"));
        assertEquals(0, before.add(delta).compareTo(new BigDecimal(shown)), "Expected " + before.add(delta) + " but shown " + shown);
    }

    @Then("the Dashboard Client Users Total should equal the number of users on the Users page")
    public void clientTotalMatchesUsersPage() {
        String total = dashboard().stat("Client Users", "Total");
        users().open();
        String summary = ctx.page.locator("[data-testid='list-summary']").innerText();
        assertEquals(Integer.parseInt(total), lastNumberIn(summary.replaceAll("user.*", "")),
                "Dashboard Total vs Users page summary: " + summary);
    }

    @Then("the menu item {string} should be highlighted and no other item")
    public void menuHighlighted(String item) {
        assertTrue(dashboard().isMenuItemActive(item), item + " is not highlighted");
        assertEquals(1, dashboard().activeMenuItemCount(), "More than one menu item is highlighted");
    }

    // ---------------- Plants page (used by the Low stock scenario) ----------------

    @When("the Admin searches the Plant list for the M4 test plants")
    public void searchPlants() {
        ctx.page.navigate(ConfigManager.baseUrl() + "/admin/plants");
        ctx.page.locator("[data-testid='plant-search']").fill(m4.plantPrefix);
        ctx.page.waitForResponse(r -> r.url().contains("/api/admin/plants"),
                () -> ctx.page.locator("[data-testid='plant-search-button']").click());
        ctx.page.waitForCondition(() -> ctx.page.locator("td.plant-name").count() == 4);
    }

    @Then("only the M4 test plants with quantity {int} and {int} should show the {string} badge")
    public void lowBadges(int q1, int q2, String badge) {
        List<String> withBadge = new ArrayList<>();
        for (Locator row : ctx.page.locator("tbody tr").all()) {
            if (row.locator(".badge-low").filter(new Locator.FilterOptions().setHasText(badge)).count() > 0) {
                withBadge.add(row.locator("td.plant-name").innerText().trim());
            }
        }
        assertEquals(List.of(m4.plantPrefix + " Q" + q1, m4.plantPrefix + " Q" + q2),
                withBadge.stream().sorted().toList(), "Plants showing the Low badge");
    }

    // ---------------- Users page ----------------

    @Then("the Users table should have the columns {string}")
    public void columns(String expected) {
        assertEquals(List.of(expected.split(",\\s*")), users().columnHeaders());
    }

    @Then("the Users table should list both M4 test clients")
    public void listsBoth() {
        List<String> names = users().usernames();
        assertTrue(names.contains(m4.johnUsername), m4.johnUsername + " not listed: " + names);
        assertTrue(names.contains(m4.mariaUsername), m4.mariaUsername + " not listed: " + names);
    }

    @When("the Admin searches the Users page for {string}")
    public void searchFor(String term) {
        users().search(term);
    }

    @When("the Admin searches the Users page for the M4 test clients")
    public void searchForTestClients() {
        users().search(m4.suffix);
    }

    @When("the Admin searches the Users page with the upper-case partial name of the Active client")
    public void searchUpperPartial() {
        users().search(m4.johnUsername.substring(2).toUpperCase());
    }

    @Then("the Users table should not list {string}")
    public void notListed(String username) {
        assertFalse(users().usernames().contains(username), username + " should not be listed");
    }

    @Then("the Users table should list only the Active M4 client")
    public void onlyActive() {
        assertEquals(List.of(m4.johnUsername), users().usernames());
    }

    @Then("the Users table should list only the Inactive M4 client")
    public void onlyInactive() {
        assertEquals(List.of(m4.mariaUsername), users().usernames());
    }

    @Then("the M4 status filter should show {string}")
    public void statusFilterShows(String label) {
        assertEquals(label, users().selectedStatusFilter());
    }

    @When("the Admin filters the Users page by status {string}")
    public void filterStatus(String label) {
        users().filterStatus(label);
    }

    @Then("the Users table should be empty with the message {string}")
    public void emptyWithMessage(String message) {
        assertTrue(users().usernames().isEmpty(), "Rows are listed: " + users().usernames());
        assertTrue(users().tableText().contains(message), "Table shows: " + users().tableText());
    }

    private void assertBadge(String username, String colour, String label, String action) {
        assertEquals(label, users().badgeText(username), username + " badge text");
        assertEquals(colour, UsersPage.colourName(users().badgeBackgroundColour(username)), username + " badge colour");
        assertTrue(users().hasActionButton(username, action), username + " should have a " + action + " button");
    }

    @Then("the Active M4 client should show a {string} {string} badge and a(n) {string} action")
    public void activeBadge(String colour, String label, String action) {
        assertBadge(m4.johnUsername, colour, label, action);
    }

    @Then("the Inactive M4 client should show a {string} {string} badge and a(n) {string} action")
    public void inactiveBadge(String colour, String label, String action) {
        assertBadge(m4.mariaUsername, colour, label, action);
    }

    @When("the Admin clicks {string} for the Active M4 client")
    public void clickForActive(String action) {
        users().clickAction(m4.johnUsername, action);
    }

    @When("the Admin clicks {string} for the Inactive M4 client")
    public void clickForInactive(String action) {
        users().clickAction(m4.mariaUsername, action);
        ctx.page.waitForTimeout(800);
    }

    @Then("the M4 confirmation prompt should say {string} the Active M4 client")
    public void promptSays(String text) {
        assertEquals(text + " " + m4.johnUsername + "?", users().confirmMessage());
    }

    @When("the Admin clicks {string} in the M4 confirmation prompt")
    public void clickInPrompt(String button) {
        users().clickConfirmButton(button);
    }

    @Then("no M4 confirmation prompt should be shown")
    public void noPrompt() {
        assertFalse(users().confirmDialog().isVisible(), "A confirmation prompt is shown");
    }

    @Then("no M4 success message should be shown")
    public void noSuccessMessage() {
        assertFalse(users().alertText().toLowerCase().contains("success"), "Message shown: " + users().alertText());
    }

    @Then("the M4 page message should be {string}")
    public void pageMessage(String message) {
        ctx.page.waitForCondition(() -> users().alertText().contains(message));
    }

    @Then("after reloading, the Active M4 client should still be {string}")
    public void afterReload(String label) {
        users().reload();
        users().search(m4.suffix);
        assertEquals(label, users().badgeText(m4.johnUsername));
    }

    // ---------------- Second browser session for the Client ----------------

    @Given("the Active M4 client is logged into the Client App in a second browser")
    public void clientLogsIn() {
        clientContext = ctx.browser.newContext();
        ctx.addCleanup(() -> clientContext.close());
        clientPage = clientContext.newPage();
        clientPage.navigate(ConfigManager.baseUrl() + "/client/login");
        clientPage.locator("[data-testid='login-username']").fill(m4.johnUsername);
        clientPage.locator("[data-testid='login-password']").fill(m4.clientPassword);
        clientPage.locator("[data-testid='login-submit']").click();
        assertDoesNotThrow(() -> clientPage.waitForURL("**/client/plants**", new Page.WaitForURLOptions().setTimeout(5000)),
                "Client " + m4.johnUsername + " could not log in. Page shows: " + clientPage.locator("body").innerText());
    }

    @When("the M4 Client reloads the page")
    public void clientReloads() {
        clientPage.reload();
    }

    @Then("the M4 Client should be on {string} with the message {string}")
    public void clientRedirected(String path, String message) {
        clientPage.waitForURL("**" + path + "**", new Page.WaitForURLOptions().setTimeout(5000));
        clientPage.getByText(message).first().waitFor(new Locator.WaitForOptions().setTimeout(5000));
    }
}
