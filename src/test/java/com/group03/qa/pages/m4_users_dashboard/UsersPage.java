package com.group03.qa.pages.m4_users_dashboard;

import com.group03.qa.config.ConfigManager;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.SelectOption;
import com.microsoft.playwright.options.WaitForSelectorState;

import java.util.List;

/**
 * Page Object for Module M4: Admin User Management page (/admin/users).
 */
public class UsersPage {

    private final Page page;

    public UsersPage(Page page) {
        this.page = page;
    }

    public void open() {
        page.navigate(ConfigManager.baseUrl() + "/admin/users");
        waitForTableLoaded();
    }

    public void waitForTableLoaded() {
        page.locator("[data-testid='users-table']").waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));
        page.waitForCondition(() -> !page.locator("#users-table tbody").innerText().contains("Loading"));
    }

    public List<String> columnHeaders() {
        return page.locator("#users-table thead th").allInnerTexts().stream().map(String::trim).toList();
    }

    public List<String> usernames() {
        return page.locator("#users-table tbody td.user-username").allInnerTexts().stream().map(String::trim).toList();
    }

    public String tableText() {
        return page.locator("#users-table tbody").innerText();
    }

    /** Summary line under the table, e.g. "Showing 1–10 of 23 users". */
    public String summaryText() {
        return page.getByText(java.util.regex.Pattern.compile("^Showing ")).first().innerText().trim();
    }

    public void search(String term) {
        page.locator("[data-testid='user-search']").fill(term);
        page.waitForResponse(r -> r.url().contains("/api/admin/users") && r.request().method().equals("GET"),
                () -> page.locator("[data-testid='user-search-button']").click());
        waitForTableLoaded();
    }

    public String selectedStatusFilter() {
        return (String) page.locator("[data-testid='user-status-filter']").evaluate("s => s.options[s.selectedIndex].text");
    }

    public void filterStatus(String label) {
        page.waitForResponse(r -> r.url().contains("/api/admin/users") && r.request().method().equals("GET"),
                () -> page.locator("[data-testid='user-status-filter']").selectOption(new SelectOption().setLabel(label)));
        waitForTableLoaded();
    }

    public Locator row(String username) {
        return page.locator("#users-table tbody tr").filter(new Locator.FilterOptions().setHas(
                page.locator("td.user-username").getByText(username, new Locator.GetByTextOptions().setExact(true))));
    }

    public String badgeText(String username) {
        return row(username).locator("td.user-status .badge").innerText().trim();
    }

    public String badgeBackgroundColour(String username) {
        return (String) row(username).locator("td.user-status .badge").evaluate("e => getComputedStyle(e).backgroundColor");
    }

    public boolean hasActionButton(String username, String action) {
        return row(username).locator("button").filter(new Locator.FilterOptions().setHasText(action)).count() == 1;
    }

    public void clickAction(String username, String action) {
        row(username).locator("button").filter(new Locator.FilterOptions().setHasText(action)).click();
    }

    public Locator confirmDialog() {
        return page.locator("[data-testid='confirm-dialog']");
    }

    public String confirmMessage() {
        confirmDialog().waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));
        return page.locator("[data-testid='confirm-message']").innerText().trim();
    }

    public void clickConfirmButton(String button) {
        String testId = button.equalsIgnoreCase("Cancel") ? "confirm-cancel" : "confirm-ok";
        page.locator("[data-testid='" + testId + "']").click();
        confirmDialog().waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.HIDDEN));
        page.waitForTimeout(800);   // allow any request triggered by the dialog to finish
        waitForTableLoaded();
    }

    public String alertText() {
        return page.locator("[data-testid='page-alert']").innerText().trim();
    }

    public void reload() {
        page.reload();
        waitForTableLoaded();
    }

    /** Classifies a CSS colour such as "rgb(25, 135, 84)" as green, grey or other. */
    public static String colourName(String rgb) {
        String[] p = rgb.replaceAll("[^0-9,]", "").split(",");
        int r = Integer.parseInt(p[0]), g = Integer.parseInt(p[1]), b = Integer.parseInt(p[2]);
        if (g > r + 30 && g > b) return "green";
        if (Math.abs(r - g) < 20 && Math.abs(g - b) < 20) return "grey";
        return "other " + rgb;
    }
}
