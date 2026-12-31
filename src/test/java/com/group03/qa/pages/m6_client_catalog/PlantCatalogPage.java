package com.group03.qa.pages.m6_client_catalog;

import com.group03.qa.config.ConfigManager;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.SelectOption;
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
                new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));
        // Wait until the initial "Loading…" placeholder is replaced by plant cards or
        // empty state
        page.waitForCondition(() -> {
            String gridText = page.locator("#plant-grid").innerText();
            return !gridText.contains("Loading");
        });
    }

    public String currentUrl() {
        return page.url();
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

    public List<String> getPlantPrices() {
        return page.locator("#plant-grid .plant-card .plant-price").allInnerTexts()
                .stream()
                .map(String::trim)
                .toList();
    }

    public String getSummaryText() {
        return page.locator("[data-testid='list-summary']").innerText().trim();
    }

    public void search(String term) {
        page.locator("[data-testid='catalog-search']").fill(term);
        page.waitForResponse(
                resp -> resp.url().contains("/api/client/public/plants") && resp.status() == 200,
                () -> page.locator("[data-testid='catalog-search-button']").click());
        waitForCatalogLoaded();
    }

    public String getFirstCategoryOptionText() {
        return page.locator("[data-testid='catalog-category-filter'] > option").first().innerText().trim();
    }

    public List<String> getCategoryGroupLabels() {
        return page.locator("[data-testid='catalog-category-filter'] optgroup")
                .evaluateAll("els => els.map(e => e.getAttribute('label'))") instanceof List<?> raw
                        ? raw.stream().map(Object::toString).toList()
                        : List.of();
    }

    public List<String> getCategoryGroupOptions(String mainCategoryName) {
        return page.locator("[data-testid='catalog-category-filter'] optgroup[label='" + mainCategoryName + "'] option")
                .allInnerTexts()
                .stream()
                .map(String::trim)
                .toList();
    }

    public void selectCategoryByLabel(String label) {
        Locator select = page.locator("[data-testid='catalog-category-filter']");
        page.waitForResponse(
                resp -> resp.url().contains("/api/client/public/plants") && resp.status() == 200,
                () -> select.selectOption(new SelectOption().setLabel(label)));
        waitForCatalogLoaded();
    }

    public void selectSortByLabel(String label) {
        Locator select = page.locator("[data-testid='catalog-sort']");
        page.waitForResponse(
                resp -> resp.url().contains("/api/client/public/plants") && resp.status() == 200,
                () -> select.selectOption(new SelectOption().setLabel(label)));
        waitForCatalogLoaded();
    }

    public void clickPage(int pageNumber) {
        Locator pageButton = page
                .locator("[data-testid='pagination'] button.page-link[aria-label='Page " + pageNumber + "']");
        pageButton.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));
        page.waitForResponse(
                resp -> resp.url().contains("/api/client/public/plants")
                        && resp.url().contains("page=" + pageNumber)
                        && resp.status() == 200,
                pageButton::click);
        waitForCatalogLoaded();
    }

    public Locator cardForPlant(String plantName) {
        return page.locator("#plant-grid .plant-card")
                .filter(new Locator.FilterOptions().setHas(
                        page.locator("a.plant-name").getByText(plantName,
                                new Locator.GetByTextOptions().setExact(true))));
    }

    public boolean isPlantVisibleOnCurrentPage(String plantName) {
        return cardForPlant(plantName).count() > 0 && cardForPlant(plantName).first().isVisible();
    }

    /**
     * Locates a plant card on the current page, advancing through pagination if needed.
     */
    public boolean findPlantInCatalog(String plantName) {
        if (isPlantVisibleOnCurrentPage(plantName)) {
            return true;
        }
        Locator nextButton = page.locator("[data-testid='pagination'] button.page-link[aria-label='Next page']");
        while (nextButton.count() > 0 && nextButton.isEnabled()) {
            page.waitForResponse(
                    resp -> resp.url().contains("/api/client/public/plants") && resp.status() == 200,
                    nextButton::click
            );
            waitForCatalogLoaded();
            if (isPlantVisibleOnCurrentPage(plantName)) {
                return true;
            }
        }
        return false;
    }

    public void clickPlantName(String plantName) {
        Locator card = cardForPlant(plantName).first();
        card.locator("a.plant-name").click();
        page.waitForURL("**/client/plants/*");
    }

    public void clickBuyButton(String plantName) {
        Locator card = cardForPlant(plantName).first();
        card.locator("button.btn-buy").click();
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

    public boolean isStockBadgeRed(Locator card) {
        Locator badge = card.locator(".stock-badge");
        String classAttr = badge.getAttribute("class");
        return classAttr != null && classAttr.contains("text-bg-danger");
    }

    public boolean isBuyButtonVisible(Locator card) {
        return card.locator("button.btn-buy").isVisible();
    }

    public boolean isBuyButtonEnabled(Locator card) {
        Locator buyButton = card.locator("button.btn-buy");
        return buyButton.isVisible() && buyButton.isEnabled();
    }
}
