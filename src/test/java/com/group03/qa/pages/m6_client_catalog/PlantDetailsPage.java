package com.group03.qa.pages.m6_client_catalog;

import com.group03.qa.config.ConfigManager;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.WaitForSelectorState;

/**
 * Page Object for Module M6: Client Plant Details page (/client/plants/{id}).
 */
public class PlantDetailsPage {

    private final Page page;

    public PlantDetailsPage(Page page) {
        this.page = page;
    }

    public void open(long plantId) {
        page.navigate(ConfigManager.baseUrl() + "/client/plants/" + plantId);
    }

    public void waitForDetailsLoaded() {
        page.locator("[data-testid='plant-details']").waitFor(
                new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE)
        );
    }

    public void waitForNotFound() {
        page.locator("[data-testid='plant-not-found']").waitFor(
                new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE)
        );
    }

    public String getPlantName() {
        return page.locator("[data-testid='plant-name']").innerText().trim();
    }

    public String getCategoryPath() {
        return page.locator("[data-testid='plant-category']").innerText().trim();
    }

    public String getPrice() {
        return page.locator("[data-testid='plant-price']").innerText().trim();
    }

    public String getStockBadgeText() {
        return page.locator("[data-testid='stock-badge']").innerText().trim();
    }

    public boolean isStockBadgeGreen() {
        String classAttr = page.locator("[data-testid='stock-badge']").getAttribute("class");
        return classAttr != null && classAttr.contains("text-bg-success");
    }

    public boolean isBuyButtonEnabled() {
        Locator button = page.locator("[data-testid='buy-button']");
        return button.isVisible() && button.isEnabled();
    }

    public String getNotFoundMessage() {
        return page.locator("[data-testid='not-found-message']").innerText().trim();
    }

    public String getPageTitle() {
        return page.title();
    }

    public void clickBackToCatalog() {
        page.locator("[data-testid='back-to-catalog']").click();
        page.waitForURL("**/client/plants**");
    }
}
