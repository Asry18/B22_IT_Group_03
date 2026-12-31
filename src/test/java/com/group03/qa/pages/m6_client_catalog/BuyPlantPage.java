package com.group03.qa.pages.m6_client_catalog;

import com.group03.qa.config.ConfigManager;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.WaitForSelectorState;

/**
 * Page Object for Module M6: Client Buy Plant page (/client/plants/{id}/buy).
 */
public class BuyPlantPage {

    private final Page page;

    public BuyPlantPage(Page page) {
        this.page = page;
    }

    public void open(long plantId) {
        page.navigate(ConfigManager.baseUrl() + "/client/plants/" + plantId + "/buy");
    }

    public void waitForBuyCardLoaded() {
        page.locator("[data-testid='buy-card']").waitFor(
                new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE)
        );
    }

    public void waitForNotFound() {
        page.locator("[data-testid='plant-not-found']").waitFor(
                new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE)
        );
    }

    public String currentUrl() {
        return page.url();
    }

    public String getPlantName() {
        return page.locator("[data-testid='buy-plant-name']").innerText().trim();
    }

    public String getUnitPrice() {
        return page.locator("[data-testid='buy-unit-price']").innerText().trim();
    }

    public String getAvailableStock() {
        return page.locator("[data-testid='buy-available-stock']").innerText().trim();
    }

    public String getQuantityValue() {
        return page.locator("[data-testid='buy-quantity']").inputValue().trim();
    }

    public void setQuantity(String quantity) {
        page.locator("[data-testid='buy-quantity']").fill(quantity);
    }

    public String getTotalPrice() {
        return page.locator("[data-testid='buy-total-price']").innerText().trim();
    }

    public void clickConfirmPurchase() {
        page.locator("[data-testid='confirm-purchase']").click();
    }

    public boolean isConfirmPurchaseEnabled() {
        Locator button = page.locator("[data-testid='confirm-purchase']");
        return button.isVisible() && button.isEnabled();
    }

    public String getQuantityError() {
        Locator error = page.locator("[data-testid='buy-quantity-error']");
        error.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));
        return error.innerText().trim();
    }

    public boolean isQuantityErrorVisibleInRed() {
        Locator error = page.locator("[data-testid='buy-quantity-error']");
        if (!error.isVisible()) {
            return false;
        }
        String classAttr = error.getAttribute("class");
        String color = (String) error.evaluate("el => getComputedStyle(el).color");
        // Bootstrap .invalid-feedback renders in red (rgb(220, 53, 69) / #dc3545)
        return classAttr != null && classAttr.contains("invalid-feedback") && color != null && color.startsWith("rgb(");
    }

    public boolean isOutOfStockYellowBannerVisible() {
        Locator banner = page.locator("[data-testid='out-of-stock-message']");
        if (!banner.isVisible()) {
            return false;
        }
        String classAttr = banner.getAttribute("class");
        return classAttr != null && classAttr.contains("alert-warning");
    }

    public String getOutOfStockBannerText() {
        return page.locator("[data-testid='out-of-stock-message']").innerText().trim();
    }

    public boolean isBuyCardVisible() {
        return page.locator("[data-testid='buy-card']").isVisible();
    }

    public String getNotFoundMessage() {
        return page.locator("[data-testid='not-found-message']").innerText().trim();
    }

    public boolean isBackToCatalogButtonVisible() {
        return page.locator("[data-testid='plant-not-found'] [data-testid='back-to-catalog']").isVisible();
    }
}
