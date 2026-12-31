package com.group03.qa.pages.m1_categories;

import com.group03.qa.config.ConfigManager;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.SelectOption;

import java.util.List;

/** Page Object for /admin/categories/add and /admin/categories/edit/{id}. */
public class CategoryFormPage {

    private final Page page;

    public CategoryFormPage(Page page) {
        this.page = page;
    }

    public void openAdd() {
        page.navigate(ConfigManager.baseUrl() + "/admin/categories/add");
        nameInput().waitFor();
    }

    // TC_UI_MD1_12
    public void openEdit(int id) {
        page.navigate(ConfigManager.baseUrl() + "/admin/categories/edit/" + id);
    }

    public Locator nameInput() {
        return page.locator("[data-testid='category-name']");
    }

    // TC_UI_MD1_06
    public List<String> parentOptions() {
        return page.locator("[data-testid='category-parent'] option").allTextContents();
    }

    // parent = null means main category
    public void fill(String name, String parent) {
        nameInput().waitFor();
        nameInput().fill(name);
        if (parent != null) {
            page.locator("[data-testid='category-parent']")
                    .selectOption(new SelectOption().setLabel(parent));
        }
    }

    public void save() {
        page.locator("[data-testid='category-save']").click();
    }

    // TC_UI_MD1_07, 08, 10
    public String nameError() {
        Locator error = page.locator("[data-testid='category-name-error']");
        error.waitFor();
        return error.innerText().trim();
    }

    public Locator notFound() {
        return page.locator("[data-testid='category-not-found']");
    }
}