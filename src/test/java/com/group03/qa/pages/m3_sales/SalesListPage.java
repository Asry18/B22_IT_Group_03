package com.group03.qa.pages.m3_sales;

import com.group03.qa.config.ConfigManager;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.SelectOption;
import com.microsoft.playwright.options.WaitForSelectorState;

import java.util.List;

/**
 * Page Object for Module M3: Admin Sales List page (/admin/sales).
 */
public class SalesListPage {

    private final Page page;

    public SalesListPage(Page page) {
        this.page = page;
    }

    public void open() {
        page.navigate(ConfigManager.baseUrl() + "/admin/sales");
        waitForTableLoaded();
    }

    public void waitForTableLoaded() {
        page.locator("[data-testid='sales-table']").waitFor(
                new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE)
        );
        page.waitForCondition(() -> !page.locator("#sales-body").innerText().contains("Loading"));
    }

    public List<String> getColumnHeaders() {
        return texts("#sales-table thead th");
    }

    public List<String> getPlantNames() {
        return texts("#sales-body td.sale-plant");
    }

    public List<String> getCustomers() {
        return texts("#sales-body td.sale-customer");
    }

    public List<String> getTotalTexts() {
        return texts("#sales-body td.sale-total");
    }

    public Locator rowForPlant(String plantName) {
        return page.locator("#sales-body tr")
                .filter(new Locator.FilterOptions().setHas(
                        page.locator("td.sale-plant").getByText(plantName, new Locator.GetByTextOptions().setExact(true))
                ));
    }

    public boolean hasDeleteAction(String plantName) {
        return rowForPlant(plantName).first().locator(".btn-delete").isVisible();
    }

    public String getRowQuantity(String plantName) {
        return rowForPlant(plantName).first().locator("td.sale-quantity").innerText().trim();
    }

    public String getRowTotal(String plantName) {
        return rowForPlant(plantName).first().locator("td.sale-total").innerText().trim();
    }

    public String getRowCustomer(String plantName) {
        return rowForPlant(plantName).first().locator("td.sale-customer").innerText().trim();
    }

    public boolean isSellPlantButtonVisible() {
        return page.locator("[data-testid='sell-plant']").isVisible();
    }

    public void search(String term) {
        page.locator("[data-testid='sale-search']").fill(term);
        reloadBy(() -> page.locator("[data-testid='sale-search-button']").click());
    }

    public String getSelectedCustomerType() {
        return page.locator("[data-testid='sale-customer-type'] option:checked").innerText().trim();
    }

    public void selectCustomerType(String label) {
        reloadBy(() -> page.locator("[data-testid='sale-customer-type']")
                .selectOption(new SelectOption().setLabel(label)));
    }

    public void filterByDate(String from, String to) {
        page.locator("[data-testid='sale-sold-from']").fill(from);
        page.locator("[data-testid='sale-sold-to']").fill(to);
        reloadBy(() -> page.locator("[data-testid='sale-search-button']").click());
    }

    /** A reversed range is rejected on the page, so no reload is expected. */
    public void enterReversedDateRange(String from, String to) {
        page.locator("[data-testid='sale-sold-from']").fill(from);
        page.locator("[data-testid='sale-sold-to']").fill(to);
        page.locator("[data-testid='sale-search-button']").click();
    }

    public Locator soldToError() {
        return page.locator("[data-testid='sale-sold-to-error']");
    }

    public List<String> getRowTexts() {
        return texts("#sales-body tr");
    }

    public List<String> getSoldDates() {
        return texts("#sales-body td.sale-date");
    }

    public Locator adminBadge(String plantName) {
        return rowForPlant(plantName).filter(new Locator.FilterOptions().setHasText("Admin"))
                .locator("td.sale-customer .badge");
    }

    public void sortByTotalPrice() {
        reloadBy(() -> page.locator("#sales-table th[data-sort='totalPrice']").click());
    }

    public void clickDelete(String plantName) {
        rowForPlant(plantName).first().locator(".btn-delete").click();
        page.locator("[data-testid='confirm-dialog']").waitFor(
                new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE)
        );
    }

    public Locator confirmMessage() {
        return page.locator("[data-testid='confirm-message']");
    }

    public Locator confirmCancelButton() {
        return page.locator("[data-testid='confirm-cancel']");
    }

    public Locator confirmDeleteButton() {
        return page.locator("[data-testid='confirm-ok']");
    }

    public void confirmDelete() {
        page.waitForResponse(
                resp -> resp.url().contains("/api/admin/sales/")
                        && "DELETE".equalsIgnoreCase(resp.request().method())
                        && resp.status() == 200,
                () -> page.locator("[data-testid='confirm-ok']").click()
        );
        waitForTableLoaded();
    }

    private void reloadBy(Runnable action) {
        page.waitForResponse(
                resp -> resp.url().contains("/api/admin/sales") && resp.status() == 200,
                action
        );
        waitForTableLoaded();
    }

    private List<String> texts(String selector) {
        return page.locator(selector).allInnerTexts()
                .stream()
                .map(String::trim)
                .toList();
    }
}
