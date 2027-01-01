package com.group03.qa.steps.m4_users_dashboard;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * Per-scenario state shared by the M4 API and UI step classes (injected by PicoContainer).
 * Kept inside the M4 folder so the shared TestContext does not need to change.
 */
public class M4Context {

    /** Unique suffix for this scenario, so M4 data never clashes with other modules or earlier runs. */
    public final String suffix = String.valueOf(System.currentTimeMillis() % 1_000_000);

    public final String johnUsername = "m4john_" + suffix;    // Active test client
    public final String mariaUsername = "m4maria_" + suffix;  // Inactive test client
    public final String clientPassword = "M4Test@123";
    public long johnId;
    public long mariaId;

    public String plantPrefix = "M4 Plant " + suffix;

    /** Dashboard summary recorded before a scenario created its own data (to compare differences). */
    public JsonNode dashboardBefore;

    public String johnToken;
}
