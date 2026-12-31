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


}