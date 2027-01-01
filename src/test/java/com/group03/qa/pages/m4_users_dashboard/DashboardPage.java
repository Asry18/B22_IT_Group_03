package com.group03.qa.pages.m4_users_dashboard;

import com.group03.qa.config.ConfigManager;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.WaitForSelectorState;

import java.util.regex.Pattern;

/**
 * Page Object for Module M4: Admin Dashboard page (/admin/dashboard).
 */
public class DashboardPage {

    private final Page page;

    public DashboardPage(Page page) {
        this.page = page;
    }

    public void open() {
        page.navigate(ConfigManager.baseUrl() + "/admin/dashboard");
        page.locator("#dashboard-cards").waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));
        page.waitForCondition(() -> !page.locator("#dashboard-cards dd").first().innerText().isBlank());
    }

    public Locator card(String title) {
        return page.locator("section.dashboard-card").filter(new Locator.FilterOptions()
                .setHas(page.locator(".card-title").getByText(title, new Locator.GetByTextOptions().setExact(true))));
    }

    public boolean isCardVisible(String title) {
        return card(title).count() == 1 && card(title).isVisible();
    }

    /** Value shown next to a label inside a card, e.g. stat("Plants", "Low stock") -> "2". */
    public String stat(String cardTitle, String label) {
        return card(cardTitle).locator(".stat")
                .filter(new Locator.FilterOptions().setHas(page.locator("dt").getByText(label, new Locator.GetByTextOptions().setExact(true))))
                .locator("dd").innerText().trim();
    }

    public boolean isMenuItemActive(String item) {
        String cls = page.locator("a.nav-link").filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + item + "\\s*$")))
                .getAttribute("class");
        return cls != null && cls.matches(".*\\bactive\\b.*");
    }

    public int activeMenuItemCount() {
        return page.locator("a.nav-link.active").count();
    }
}
