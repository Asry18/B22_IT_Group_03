package com.group03.qa.pages.m2_plants;

import com.group03.qa.config.ConfigManager;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.SelectOption;
import com.microsoft.playwright.options.WaitForSelectorState;

import java.util.List;

/**
 * Page Object for Module M2: Admin Plant List page (/admin/plants).
 */
public class PlantListPage {

    private final Page page;

    public PlantListPage(Page page) {
        this.page = page;
    }

    public void open() {
        page.navigate(ConfigManager.baseUrl() + "/admin/plants");
        waitForTableLoaded();
    }

    public void waitForTableLoaded() {
        page.locator("[data-testid='plants-table']").waitFor(
                new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE)
        );
        // Wait until the initial "Loading…" placeholder row is replaced by real rows or empty state
        page.waitForCondition(() -> {
            String bodyText = page.locator("#plants-body").innerText();
            return !bodyText.contains("Loading");
        });
    }

    public List<String> getColumnHeaders() {
        return page.locator("#plants-table thead th").allInnerTexts()
                .stream()
                .map(String::trim)
                .toList();
    }

    public void search(String term) {
        page.locator("[data-testid='plant-search']").fill(term);
        page.waitForResponse(
                resp -> resp.url().contains("/api/admin/plants") && resp.status() == 200,
                () -> page.locator("[data-testid='plant-search-button']").click()
        );
        waitForTableLoaded();
    }

    public List<String> getPlantNames() {
        return page.locator("#plants-body td.plant-name").allInnerTexts()
                .stream()
                .map(String::trim)
                .toList();
    }

    public Locator rowForPlant(String plantName) {
        return page.locator("#plants-body tr")
                .filter(new Locator.FilterOptions().setHas(
                        page.locator("td.plant-name").getByText(plantName, new Locator.GetByTextOptions().setExact(true))
                ));
    }

    public boolean isPlantVisible(String plantName) {
        return rowForPlant(plantName).count() > 0 && rowForPlant(plantName).first().isVisible();
    }

    public String getPriceForPlant(String plantName) {
        return rowForPlant(plantName).first().locator("td.plant-price").innerText().trim();
    }

    public boolean hasEditAndDeleteActions(String plantName) {
        Locator row = rowForPlant(plantName).first();
        return row.locator(".btn-edit").isVisible() && row.locator(".btn-delete").isVisible();
    }

    public void selectCategoryByLabel(String optionLabel) {
        // Wait until async category dropdown options are populated
        page.waitForCondition(() ->
                page.locator("[data-testid='plant-category-filter'] option")
                        .allInnerTexts()
                        .stream()
                        .anyMatch(t -> t.trim().equals(optionLabel))
        );
        page.waitForResponse(
                resp -> resp.url().contains("/api/admin/plants") && resp.status() == 200,
                () -> page.locator("[data-testid='plant-category-filter']")
                        .selectOption(new SelectOption().setLabel(optionLabel))
        );
        waitForTableLoaded();
    }

    public String currentUrl() {
        return page.url();
    }

    public boolean hasLowBadge(String plantName) {
        Locator badge = rowForPlant(plantName).first().locator(".badge-low");
        return badge.count() > 0 && badge.first().isVisible();
    }

    public String getTableBodyText() {
        return page.locator("#plants-body").innerText().trim();
    }

    public String getSummaryText() {
        return page.locator("[data-testid='list-summary']").innerText().trim();
    }

    public String getPageAlertText() {
        Locator alert = page.locator("[data-testid='page-alert']");
        alert.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));
        return alert.innerText().trim();
    }

    public String getQuantityForPlant(String plantName) {
        return rowForPlant(plantName).first().locator(".quantity-value").innerText().trim();
    }

    public void clickEditForPlant(String plantName) {
        rowForPlant(plantName).first().locator(".btn-edit").click();
        page.waitForURL("**/admin/plants/edit/**");
    }

    public void clickDeleteForPlant(String plantName) {
        rowForPlant(plantName).first().locator(".btn-delete").click();
    }

    public void openWithCategory(long categoryId) {
        page.navigate(ConfigManager.baseUrl() + "/admin/plants?categoryId=" + categoryId);
        waitForTableLoaded();
    }

    public void clickPageNumber(int pageNumber) {
        page.waitForResponse(
                resp -> resp.url().contains("/api/admin/plants")
                        && resp.url().contains("page=" + pageNumber)
                        && resp.status() == 200,
                () -> page.locator("[data-testid='pagination'] a, [data-testid='pagination'] button")
                        .getByText(String.valueOf(pageNumber), new Locator.GetByTextOptions().setExact(true))
                        .click()
        );
        waitForTableLoaded();
    }

    public int getRowCount() {
        return page.locator("#plants-body td.plant-name").count();
    }

    public String getTopBarBrandText() {
        return page.locator("header.admin-topbar .navbar-brand").innerText().trim();
    }
}
