package com.group03.qa.pages.m6_client_catalog;

import com.group03.qa.config.ConfigManager;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.WaitForSelectorState;

/**
 * Page Object for Client App login page (/client/login), used in Module M6 flows.
 */
public class ClientLoginPage {

    private final Page page;

    public ClientLoginPage(Page page) {
        this.page = page;
    }

    public void open() {
        page.navigate(ConfigManager.baseUrl() + "/client/login");
        waitForLoaded();
    }

    public void waitForLoaded() {
        page.locator("[data-testid='login-form']").waitFor(
                new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE)
        );
    }

    public void submitCredentials(String username, String password) {
        waitForLoaded();
        page.locator("[data-testid='login-username']").fill(username);
        page.locator("[data-testid='login-password']").fill(password);
        page.locator("[data-testid='login-submit']").click();
    }

    public void loginAs(String username, String password) {
        open();
        var loginResp = page.waitForResponse(
                resp -> resp.url().contains("/api/client/public/auth/login"),
                () -> submitCredentials(username, password)
        );
        if (loginResp.status() != 200) {
            throw new IllegalStateException(
                    "Client UI login failed for '" + username + "' (HTTP " + loginResp.status() + "): " + loginResp.text()
            );
        }
        page.waitForURL("**/client/plants**");
    }

    public void loginAsDefaultClient() {
        loginAs(ConfigManager.clientUser(), ConfigManager.clientPass());
    }

    public String currentUrl() {
        return page.url();
    }
}
