package com.group03.qa.pages.m1_categories;

import com.group03.qa.config.ConfigManager;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.List;

/** Page Object for the Admin Category List page (/admin/categories). */
public class CategoryListPage {

    private final Page page;

    public CategoryListPage(Page page) {
        this.page = page;
    }

    // Used by TC_UI_MD1_01
    public void open() {
        page.navigate(ConfigManager.baseUrl() + "/admin/categories");
        rows().first().waitFor();
    }

    public Locator rows() {
        return page.locator("#categories-body tr[data-id]");
    }

    public List<Long> ids() {
        return rows().all().stream()
                .map(row -> Long.parseLong(row.getAttribute("data-id")))
                .toList();
    }

    public List<String> names() {
        return page.locator("#categories-body td.category-name").allTextContents();
    }

    public List<String> parents() {
        return page.locator("#categories-body td.category-parent").allTextContents()
                .stream().map(String::trim).toList();
    }


    public int editButtonCount() {
        return page.locator("#categories-body .btn-edit").count();
    }

    public int deleteButtonCount() {
        return page.locator("#categories-body .btn-delete").count();
    }

    public boolean isAddButtonVisible() {
        return page.locator("[data-testid='add-category']").isVisible();
    }

    public void goToPage(int number) {
        String oldFirstId = rows().first().getAttribute("data-id");
        page.locator("[data-testid='pagination']")
                .getByText(String.valueOf(number), new Locator.GetByTextOptions().setExact(true))
                .click();
        // wait until the table shows different rows
        page.waitForCondition(() -> !oldFirstId.equals(rows().first().getAttribute("data-id")));
    }

    public void search(String term) {
        page.locator("[data-testid='category-search']").fill(term);
        reloadBy(() -> page.locator("[data-testid='category-search-button']").click());
    }

    public Locator row(String name) {
        return rows().filter(new Locator.FilterOptions().setHas(
                page.locator("td.category-name")
                        .getByText(name, new Locator.GetByTextOptions().setExact(true))));
    }

    public void filterByParent(String parent) {
        reloadBy(() -> page.locator("[data-testid='category-parent-filter']")
                .selectOption(new com.microsoft.playwright.options.SelectOption().setLabel(parent)));
    }

    public void sortByParent() {
        reloadBy(() -> page.locator("th[data-sort='parent'] button").click());
    }
    public void open(String query) {
        page.navigate(ConfigManager.baseUrl() + "/admin/categories" + query);
        rows().first().waitFor();
    }

    public Locator addButton() {
        return page.locator("[data-testid='add-category']");
    }

    public String alertText() {
        Locator alert = page.locator("[data-testid='page-alert'] .alert-text");
        alert.waitFor();
        return alert.innerText().trim();
    }

    private void reloadBy(Runnable action) {
        page.waitForResponse(r -> r.url().contains("/api/admin/categories?"), action);
        page.waitForTimeout(500); // short wait for the rows to be redrawn
    }

    public void clickDelete(String name) {
        row(name).locator(".btn-delete").click();
    }

    public Locator confirmMessage() {
        return page.locator("[data-testid='confirm-message']");
    }

    public void confirmDelete() {
        page.locator("[data-testid='confirm-ok']").click();
    }

    public void navigate(String query) {
        page.navigate(ConfigManager.baseUrl() + "/admin/categories" + query);
    }

    public void clickReset() {
        reloadBy(() -> page.locator("[data-testid='category-reset-button']").click());
    }

    public String searchInputValue() {
        return page.locator("[data-testid='category-search']").inputValue();
    }

    public List<String> parentFilterOptions() {
        return page.locator("[data-testid='category-parent-filter'] option").allTextContents()
                .stream().map(String::trim).toList();
    }

}