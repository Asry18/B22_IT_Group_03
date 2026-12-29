package com.group03.qa.hooks;

import com.group03.qa.config.ConfigManager;
import com.group03.qa.context.TestContext;
import com.microsoft.playwright.APIRequest;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Playwright;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;

import java.util.Map;

/**
 * Shared Cucumber lifecycle hooks:
 * - Initializes Playwright + APIRequestContext for every scenario.
 * - Launches Google Chrome only for @ui scenarios.
 * - Runs registered cleanup tasks and attaches failure screenshots in @After.
 */
public class Hooks {

    private final TestContext ctx;

    public Hooks(TestContext ctx) {
        this.ctx = ctx;
    }

    @Before
    public void setUp(Scenario scenario) {
        ctx.playwright = Playwright.create();
        ctx.api = ctx.playwright.request().newContext(
                new APIRequest.NewContextOptions()
                        .setBaseURL(ConfigManager.baseUrl())
                        .setExtraHTTPHeaders(Map.of("Accept", "application/json"))
        );

        if (scenario.getSourceTagNames().contains("@ui")) {
            BrowserType.LaunchOptions options = new BrowserType.LaunchOptions()
                    .setHeadless(ConfigManager.isHeadless());

            String channel = ConfigManager.browserChannel();
            if (!channel.isBlank()) {
                options.setChannel(channel);
            }

            ctx.browser = ctx.playwright.chromium().launch(options);
            ctx.browserContext = ctx.browser.newContext();
            ctx.page = ctx.browserContext.newPage();
        }
    }

    @After
    public void tearDown(Scenario scenario) {
        try {
            if (scenario.isFailed() && ctx.page != null) {
                byte[] screenshot = ctx.page.screenshot();
                scenario.attach(screenshot, "image/png", "failure-screenshot");
            }
        } catch (Exception ignored) {
            // Avoid masking the original test failure if screenshot capture fails
        }

        // Run registered cleanup tasks in reverse order (LIFO)
        for (int i = ctx.cleanupTasks.size() - 1; i >= 0; i--) {
            try {
                ctx.cleanupTasks.get(i).run();
            } catch (Exception ignored) {
                // Best-effort cleanup
            }
        }

        if (ctx.browserContext != null) {
            ctx.browserContext.close();
        }
        if (ctx.browser != null) {
            ctx.browser.close();
        }
        if (ctx.api != null) {
            ctx.api.dispose();
        }
        if (ctx.playwright != null) {
            ctx.playwright.close();
        }
    }
}
