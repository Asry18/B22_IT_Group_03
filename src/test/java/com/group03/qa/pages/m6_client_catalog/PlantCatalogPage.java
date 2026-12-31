package com.group03.qa.pages.m6_client_catalog;

import com.group03.qa.config.ConfigManager;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.WaitForSelectorState;

import java.util.List;

/**
 * Page Object for Module M6: Client Plant Catalog page (/client/plants).
 */
public class PlantCatalogPage {

    private final Page page;

    public PlantCatalogPage(Page page) {
        this.page = page;
    }

    public void open() {
        page.navigate(ConfigManager.baseUrl() + "/client/plants");
        waitForCatalogLoaded();
    }

    public void waitForCatalogLoaded() {
        page.locator("[data-testid='plant-grid']").waitFor(
                new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE)
        );
        // Wait until the initial "Loading…" placeholder is replaced by plant cards or empty state
        page.waitForCondition(() -> {
            String gridText = page.locator("#plant-grid").innerText();
            return !gridText.contains("Loading");
        });
    }

    public Locator cards() {
        return page.locator("#plant-grid .plant-card");
    }

    public int getCardCount() {
        return cards().count();
    }

    public List<String> getPlantNames() {
        return page.locator("#plant-grid .plant-card a.plant-name").allInnerTexts()
                .stream()
                .map(String::trim)
                .toList();
    }

    public String getSummaryText() {
        return page.locator("[data-testid='list-summary']").innerText().trim();
    }

    public void clickPage(int pageNumber) {
        Locator pageButton = page.locator("[data-testid='pagination'] button.page-link[aria-label='Page " + pageNumber + "']");
        pageButton.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));
        page.waitForResponse(
                resp -> resp.url().contains("/api/client/public/plants")
                        && resp.url().contains("page=" + pageNumber)
                        && resp.status() == 200,
                pageButton::click
        );
        waitForCatalogLoaded();
    }

    public Locator cardForPlant(String plantName) {
        return page.locator("#plant-grid .plant-card")
                .filter(new Locator.FilterOptions().setHas(
                        page.locator("a.plant-name").getByText(plantName, new Locator.GetByTextOptions().setExact(true))
                ));
    }

    /**
     * Locates a plant card on the current page, advancing through pagination if needed.
     */
    public boolean findPlantInCatalog(String plantName) {
        if (cardForPlant(plantName).count() > 0 && cardForPlant(plantName).first().isVisible()) {
            return true;
        }
        Locator nextButton = page.locator("[data-testid='pagination'] button.page-link[aria-label='Next page']");
        while (nextButton.count() > 0 && nextButton.isEnabled()) {
            page.waitForResponse(
                    resp -> resp.url().contains("/api/client/public/plants") && resp.status() == 200,
                    nextButton::click
            );
            waitForCatalogLoaded();
            if (cardForPlant(plantName).count() > 0 && cardForPlant(plantName).first().isVisible()) {
                return true;
            }
        }
        return false;
    }

    public boolean hasPlantIcon(Locator card) {
        return card.locator(".plant-thumb i.bi-flower2").isVisible();
    }

    public String getPlantNameHref(Locator card) {
        String href = card.locator("a.plant-name").getAttribute("href");
        return href != null ? href.trim() : "";
    }

    public String getCategoryText(Locator card) {
        return card.locator(".plant-category").innerText().trim();
    }

    public String getPriceText(Locator card) {
        return card.locator(".plant-price").innerText().trim();
    }

    public String getStockBadgeText(Locator card) {
        return card.locator(".stock-badge").innerText().trim();
    }

    public boolean isStockBadgeOrange(Locator card) {
        Locator badge = card.locator(".stock-badge");
        String classAttr = badge.getAttribute("class");
        boolean hasOrangeClass = classAttr != null && classAttr.contains("badge-orange");
        String bgColor = (String) badge.evaluate("el => getComputedStyle(el).backgroundColor");
        // #fd7e14 -> rgb(253, 126, 20)
        return hasOrangeClass && "rgb(253, 126, 20)".equals(bgColor);
    }

    public boolean isBuyButtonVisible(Locator card) {
        return card.locator("button.btn-buy").isVisible();
    }

    public boolean isBuyButtonEnabled(Locator card) {
        Locator buyButton = card.locator("button.btn-buy");
        return buyButton.isVisible() && buyButton.isEnabled();
    }
}
