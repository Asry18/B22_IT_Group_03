package com.group03.qa.pages.m3_sales;

import com.group03.qa.config.ConfigManager;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.SelectOption;
import com.microsoft.playwright.options.WaitForSelectorState;

import java.util.List;

/**
 * Page Object for Module M3: Sell Plant page (/admin/sales/new).
 */
public class SellPlantPage {

    private final Page page;

    public SellPlantPage(Page page) {
        this.page = page;
    }

    public void open() {
        page.navigate(ConfigManager.baseUrl() + "/admin/sales/new");
        page.locator("[data-testid='sell-form']").waitFor(
                new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE)
        );
    }

    /** Dropdown options without the "select a plant" placeholder. */
    public List<String> getPlantOptions() {
        // Wait until the in-stock plants have loaded (> 1 option)
        page.waitForCondition(() -> page.locator("[data-testid='sell-plant-select'] option").count() > 1);
        return page.locator("[data-testid='sell-plant-select'] option:not([value=''])").allInnerTexts()
                .stream()
                .map(String::trim)
                .toList();
    }

    public void selectPlant(String optionLabel) {
        page.waitForCondition(() -> getPlantOptions().contains(optionLabel));
        page.locator("[data-testid='sell-plant-select']").selectOption(new SelectOption().setLabel(optionLabel));
    }

    public void fillQuantity(String quantity) {
        page.locator("[data-testid='sell-quantity']").fill(quantity);
    }

    public void submit() {
        page.locator("[data-testid='sell-submit']").click();
    }

    public void cancel() {
        page.locator("[data-testid='sell-cancel']").click();
    }

    public Locator summaryLine() {
        return page.locator("[data-testid='sale-summary']");
    }

    public Locator plantError() {
        return page.locator("[data-testid='sell-plant-error']");
    }

    public Locator quantityError() {
        return page.locator("[data-testid='sell-quantity-error']");
    }
}
