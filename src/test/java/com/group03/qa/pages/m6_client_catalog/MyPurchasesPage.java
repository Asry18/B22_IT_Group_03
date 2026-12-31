package com.group03.qa.pages.m6_client_catalog;

import com.group03.qa.config.ConfigManager;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.WaitForSelectorState;

import java.util.List;

/**
 * Page Object for Module M6: Client My Purchases page (/client/purchases).
 */
public class MyPurchasesPage {

    private final Page page;

    public MyPurchasesPage(Page page) {
        this.page = page;
    }

    public void open() {
        page.navigate(ConfigManager.baseUrl() + "/client/purchases");
        waitForTableLoaded();
    }

    public void waitForTableLoaded() {
        page.locator("[data-testid='purchases-table']").waitFor(
                new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE)
        );
        page.waitForCondition(() -> {
            String bodyText = page.locator("#purchases-body").innerText();
            return !bodyText.contains("Loading");
        });
    }

    public String currentUrl() {
        return page.url();
    }

    public String getAlertMessage() {
        Locator alert = page.locator("[data-testid='page-alert']");
        alert.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));
        return alert.innerText().trim();
    }

    public List<String> getColumnHeaders() {
        return page.locator("#purchases-table thead th").allInnerTexts()
                .stream()
                .map(String::trim)
                .toList();
    }

    public Locator purchaseRows() {
        return page.locator("#purchases-body tr[data-id]");
    }

    public int getRowCount() {
        return purchaseRows().count();
    }

    public List<String> getPurchasePlantNames() {
        return page.locator("#purchases-body tr[data-id] td.purchase-plant a.plant-link").allInnerTexts()
                .stream()
                .map(String::trim)
                .toList();
    }

    public List<String> getPurchaseDateTexts() {
        return page.locator("#purchases-body tr[data-id] td.purchase-date").allInnerTexts()
                .stream()
                .map(String::trim)
                .toList();
    }

    public List<String> getPurchaseDateIsoTitles() {
        return page.locator("#purchases-body tr[data-id] td.purchase-date")
                .evaluateAll("els => els.map(e => e.getAttribute('title') || '')") instanceof List<?> raw
                ? raw.stream().map(Object::toString).toList()
                : List.of();
    }

    public Locator rowForPlant(String plantName) {
        return purchaseRows().filter(new Locator.FilterOptions().setHas(
                page.locator("td.purchase-plant a.plant-link")
                        .getByText(plantName, new Locator.GetByTextOptions().setExact(true))
        ));
    }

    public String getRowQuantity(Locator row) {
        return row.locator("td.purchase-quantity").innerText().trim();
    }

    public String getRowUnitPrice(Locator row) {
        return row.locator("td.purchase-unit-price").innerText().trim();
    }

    public String getRowTotalPrice(Locator row) {
        return row.locator("td.purchase-total").innerText().trim();
    }

    public String getRowPlantLinkHref(Locator row) {
        String href = row.locator("td.purchase-plant a.plant-link").getAttribute("href");
        return href != null ? href.trim() : "";
    }

    public String getSummaryText() {
        return page.locator("[data-testid='list-summary']").innerText().trim();
    }

    public boolean isMyPurchasesHighlightedInHeader() {
        Locator navLink = page.locator("[data-testid='header-my-purchases']");
        String classAttr = navLink.getAttribute("class");
        String ariaCurrent = navLink.getAttribute("aria-current");
        return classAttr != null && classAttr.contains("active") && "page".equals(ariaCurrent);
    }

    public boolean hasEditOrCancelActions() {
        Locator actions = page.locator("#purchases-table").locator("button, a.btn")
                .filter(new Locator.FilterOptions().setHasText(java.util.regex.Pattern.compile("edit|cancel|delete", java.util.regex.Pattern.CASE_INSENSITIVE)));
        return actions.count() > 0;
    }

    public boolean isEmptyStateVisible() {
        return page.locator("[data-testid='purchases-empty']").isVisible();
    }

    public String getEmptyStateMessage() {
        return page.locator("[data-testid='purchases-empty']").innerText().trim();
    }

    public boolean isBrowsePlantsButtonVisible() {
        return page.locator("[data-testid='browse-plants']").isVisible();
    }

    public void clickBrowsePlants() {
        page.locator("[data-testid='browse-plants']").click();
        page.waitForURL("**/client/plants**");
    }
}
