package com.group03.qa.pages.m5_client_registration;

import com.group03.qa.config.ConfigManager;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.WaitForSelectorState;

import java.util.Map;

/**
 * Page object for the public Client registration and catalog navigation pages.
 */
public class ClientRegistrationPage {

    private final Page page;

    public ClientRegistrationPage(Page page) {
        this.page = page;
    }

    public void openRegistration() {
        page.navigate(ConfigManager.baseUrl() + "/client/register");
        testId("register-form").waitFor(
                new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE)
        );
    }

    public void openCatalog() {
        page.navigate(ConfigManager.baseUrl() + "/client/plants");
        testId("page-title").waitFor(
                new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE)
        );
        testId("plant-grid").waitFor(
                new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE)
        );
    }

    public void fillAndSubmitRegistration(Map<String, String> values) {
        testId("register-full-name").fill(values.getOrDefault("fullName", ""));
        testId("register-email").fill(values.getOrDefault("email", ""));
        testId("register-username").fill(values.getOrDefault("username", ""));
        testId("register-password").fill(values.getOrDefault("password", ""));
        testId("register-confirm-password").fill(values.getOrDefault("confirmPassword", ""));
        testId("register-submit").click();
    }

    public void submitRegistration() {
        testId("register-submit").click();
    }

    public String fieldError(String field) {
        return testId("register-" + field + "-error").innerText().trim();
    }

    public void clickFirstCatalogPlant() {
        Locator plantLink = page.locator("[data-testid='plant-grid'] .plant-name").first();
        plantLink.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));
        plantLink.click();
    }

    public void clickBackToCatalog() {
        testId("back-to-catalog").click();
    }

    public void clickRegisterInHeader() {
        testId("header-register").click();
    }

    public Locator testId(String id) {
        return page.locator("[data-testid='" + id + "']");
    }

    public Locator page() {
        return page.locator("body");
    }
}
