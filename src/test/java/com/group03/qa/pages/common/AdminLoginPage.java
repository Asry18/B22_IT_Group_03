package com.group03.qa.pages.common;

import com.group03.qa.config.ConfigManager;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.WaitForSelectorState;

/**
 * Shared Page Object for the Admin App login page (/admin).
 * Reusable across all Admin modules (M1, M2, M3, etc.).
 */
public class AdminLoginPage {

    private final Page page;

    public AdminLoginPage(Page page) {
        this.page = page;
    }

    public void open() {
        page.navigate(ConfigManager.baseUrl() + "/admin");
        page.locator("[data-testid='login-form']").waitFor(
                new com.microsoft.playwright.Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE)
        );
    }

    public void login(String username, String password) {
        page.locator("[data-testid='login-username']").fill(username);
        page.locator("[data-testid='login-password']").fill(password);
        page.locator("[data-testid='login-submit']").click();
        page.waitForURL("**/admin/dashboard**");
    }

    public void loginAsAdmin() {
        open();
        login(ConfigManager.adminUser(), ConfigManager.adminPass());
    }
}
