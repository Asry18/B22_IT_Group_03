package com.group03.qa.pages.m2_plants;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.WaitForSelectorState;

/**
 * Page Object for the Bootstrap delete confirmation modal (data-testid="confirm-dialog").
 */
public class DeleteModal {

    private final Page page;

    public DeleteModal(Page page) {
        this.page = page;
    }

    public void waitForVisible() {
        page.locator("[data-testid='confirm-dialog']").waitFor(
                new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE)
        );
    }

    public String getMessage() {
        waitForVisible();
        return page.locator("[data-testid='confirm-message']").innerText().trim();
    }

    public boolean hasCancelAndDeleteButtons() {
        return page.locator("[data-testid='confirm-cancel']").isVisible()
                && page.locator("[data-testid='confirm-ok']").isVisible();
    }

    public void cancel() {
        page.locator("[data-testid='confirm-cancel']").click();
        page.locator("[data-testid='confirm-dialog']").waitFor(
                new Locator.WaitForOptions().setState(WaitForSelectorState.HIDDEN)
        );
    }

    public void confirmDeleteAndWaitForStatus(int expectedStatus) {
        page.waitForResponse(
                resp -> resp.url().contains("/api/admin/plants/")
                        && "DELETE".equalsIgnoreCase(resp.request().method())
                        && resp.status() == expectedStatus,
                () -> page.locator("[data-testid='confirm-ok']").click()
        );
        page.locator("[data-testid='confirm-dialog']").waitFor(
                new Locator.WaitForOptions().setState(WaitForSelectorState.HIDDEN)
        );
    }
}
