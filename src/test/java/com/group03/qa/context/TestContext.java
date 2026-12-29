package com.group03.qa.context;

import com.fasterxml.jackson.databind.JsonNode;
import com.microsoft.playwright.APIRequestContext;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;

import java.util.ArrayList;
import java.util.List;

/**
 * Per-scenario shared state injected by Cucumber PicoContainer.
 * Zero static globals so scenarios remain isolated and parallel-safe.
 */
public class TestContext {

    public Playwright playwright;
    public APIRequestContext api;
    public Browser browser;
    public BrowserContext browserContext;
    public Page page;

    public String adminToken;
    public String clientToken;

    public APIResponse lastResponse;
    public JsonNode lastResponseJson;

    /**
     * Cleanup actions registered by steps (e.g. deleting test data created during a scenario).
     * Executed in reverse order inside Hooks.@After.
     */
    public final List<Runnable> cleanupTasks = new ArrayList<>();

    public void addCleanup(Runnable task) {
        cleanupTasks.add(task);
    }
}
