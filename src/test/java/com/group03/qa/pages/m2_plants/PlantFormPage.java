package com.group03.qa.pages.m2_plants;

import com.group03.qa.config.ConfigManager;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.SelectOption;
import com.microsoft.playwright.options.WaitForSelectorState;

import java.util.List;

/**
 * Page Object for Module M2: Add Plant (/admin/plants/add) and Edit Plant (/admin/plants/edit/{id}).
 */
public class PlantFormPage {

    private final Page page;

    public PlantFormPage(Page page) {
        this.page = page;
    }

    public void openAdd() {
        page.navigate(ConfigManager.baseUrl() + "/admin/plants/add");
        waitForFormVisible();
    }

    public void openEdit(String plantIdOrSlug) {
        page.navigate(ConfigManager.baseUrl() + "/admin/plants/edit/" + plantIdOrSlug);
        page.waitForCondition(() ->
                page.locator("#form-card").isVisible() || page.locator("#not-found").isVisible()
        );
    }

    public void waitForFormVisible() {
        page.locator("[data-testid='plant-form']").waitFor(
                new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE)
        );
    }

    public String getTabTitle() {
        return page.title();
    }

    public String getHeading() {
        return page.locator("[data-testid='page-title']").innerText().trim();
    }

    public boolean hasPlantsBreadcrumbLink() {
        return page.locator("nav[aria-label='breadcrumb'] a[href='/admin/plants']").isVisible();
    }

    public String getInputType(String testId) {
        return page.locator("[data-testid='" + testId + "']").getAttribute("type");
    }

    public List<String> getSelectableCategoryOptionLabels() {
        // Wait until async categories have loaded (> 1 option)
        page.waitForCondition(() -> page.locator("[data-testid='plant-category'] option").count() > 1);
        return page.locator("[data-testid='plant-category'] option").allInnerTexts()
                .stream()
                .map(String::trim)
                .toList();
    }

    public void fillName(String name) {
        page.locator("[data-testid='plant-name']").fill(name);
    }

    public String getNameInputValue() {
        return page.locator("[data-testid='plant-name']").inputValue();
    }

    public String getPriceInputValue() {
        return page.locator("[data-testid='plant-price']").inputValue();
    }

    public void clickSaveAndWaitForApiStatus(int expectedStatus) {
        page.waitForResponse(
                resp -> resp.url().contains("/api/admin/plants") && resp.status() == expectedStatus,
                () -> page.locator("[data-testid='plant-save']").click()
        );
    }

    public void selectCategory(String subCategoryLabel) {
        page.waitForCondition(() ->
                page.locator("[data-testid='plant-category'] option")
                        .allInnerTexts()
                        .stream()
                        .anyMatch(t -> t.trim().equals(subCategoryLabel))
        );
        page.locator("[data-testid='plant-category']").selectOption(new SelectOption().setLabel(subCategoryLabel));
    }

    public void fillPrice(String price) {
        page.locator("[data-testid='plant-price']").fill(price);
    }

    public void fillQuantity(String quantity) {
        page.locator("[data-testid='plant-quantity']").fill(quantity);
    }

    public void clickSave() {
        page.locator("[data-testid='plant-save']").click();
    }

    public void clickSaveAndWaitForRedirectToList() {
        page.locator("[data-testid='plant-save']").click();
        page.waitForURL(url -> url.endsWith("/admin/plants") || url.contains("/admin/plants?"));
    }

    public String currentUrl() {
        return page.url();
    }

    public String getFieldError(String errorTestId) {
        Locator err = page.locator("[data-testid='" + errorTestId + "']");
        return err.isVisible() ? err.innerText().trim() : "";
    }

    public boolean isNotFoundDisplayedWithBackButton() {
        return page.locator("[data-testid='plant-not-found']").isVisible()
                && "Plant not found".equals(page.locator("[data-testid='plant-not-found']").innerText().trim())
                && page.locator("[data-testid='back-to-plants']").isVisible()
                && !page.locator("#form-card").isVisible();
    }
}
