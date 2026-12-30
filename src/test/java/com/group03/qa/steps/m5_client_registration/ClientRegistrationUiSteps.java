package com.group03.qa.steps.m5_client_registration;

import com.fasterxml.jackson.databind.JsonNode;
import com.group03.qa.api.AuthClient;
import com.group03.qa.api.ClientRegistrationApiClient;
import com.group03.qa.api.PlantApiClient;
import com.group03.qa.config.ConfigManager;
import com.group03.qa.context.TestContext;
import com.group03.qa.pages.m5_client_registration.ClientRegistrationPage;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.WaitForSelectorState;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ClientRegistrationUiSteps {

    private final TestContext ctx;
    private ClientRegistrationPage registrationPage;
    private ClientRegistrationApiClient registrationApi;
    private Map<String, String> registrationData;
    private String adminToken;

    public ClientRegistrationUiSteps(TestContext ctx) {
        this.ctx = ctx;
    }

    private ClientRegistrationPage registrationPage() {
        if (registrationPage == null) {
            registrationPage = new ClientRegistrationPage(ctx.page);
        }
        return registrationPage;
    }

    private ClientRegistrationApiClient registrationApi() {
        if (registrationApi == null) {
            registrationApi = new ClientRegistrationApiClient(ctx.api);
        }
        return registrationApi;
    }

    @Given("I open the Client registration page as a Guest")
    public void openRegistrationPage() {
        registrationPage().openRegistration();
    }

    @When("I submit a valid registration with generated data")
    public void submitValidRegistration() {
        registrationData = validRegistration();
        registrationPage().fillAndSubmitRegistration(registrationData);
        ctx.page.waitForURL("**/client/login");
    }

    @When("I submit the registration form with all fields empty")
    public void submitEmptyRegistration() {
        registrationPage().submitRegistration();
    }

    @When("I submit registration with invalid {string} value {string}")
    public void submitRegistrationWithInvalidValue(String field, String value) {
        registrationData = validRegistration();
        registrationData.put(field, value);
        registrationPage().fillAndSubmitRegistration(registrationData);
    }

    @When("I submit registration with the reserved Admin username")
    public void submitRegistrationWithAdminUsername() {
        registrationData = validRegistration();
        registrationData.put("username", "ADMIN");
        registrationPage().fillAndSubmitRegistration(registrationData);
        waitForFieldError("username", "Username is already taken");
    }

    @When("I open the Guest Plant Catalog")
    public void openGuestPlantCatalog() {
        registrationPage().openCatalog();
    }

    @When("I open the Client root page")
    public void openClientRoot() {
        ctx.page.navigate(ConfigManager.baseUrl() + "/client");
        ctx.page.waitForURL("**/client/plants");
        registrationPage().testId("page-title").waitFor(
                new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE)
        );
    }

    @When("I follow Register from the Guest header")
    public void followRegisterLink() {
        registrationPage().clickRegisterInHeader();
        ctx.page.waitForURL("**/client/register");
        registrationPage().testId("register-form").waitFor(
                new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE)
        );
    }

    @When("I open a plant from the catalog and return using Back to Catalog")
    public void openPlantAndReturn() {
        seedPlantForCatalog();
        registrationPage().openCatalog();
        registrationPage().clickFirstCatalogPlant();
        ctx.page.waitForURL("**/client/plants/*");
        registrationPage().testId("plant-details").waitFor(
                new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE)
        );
        registrationPage().clickBackToCatalog();
        ctx.page.waitForURL("**/client/plants");
    }

    @Then("the registration page should display its required fields, hints and Guest login link")
    public void verifyRegistrationPage() {
        assertTrue(registrationPage().testId("register-logo").isVisible());
        assertEquals("QA Training App", registrationPage().testId("brand-name").innerText().trim());
        assertEquals("Create an account", registrationPage().testId("register-title").innerText().trim());

        Map<String, String> fields = Map.of(
                "full-name", "Full Name",
                "email", "Email",
                "username", "Username",
                "password", "Password",
                "confirm-password", "Confirm Password"
        );
        for (Map.Entry<String, String> field : fields.entrySet()) {
            assertTrue(registrationPage().testId("register-" + field.getKey()).isVisible(),
                    "Missing registration field " + field.getValue());
            assertTrue(registrationPage().testId("register-" + field.getKey())
                    .getAttribute("type").equals(field.getKey().contains("password") ? "password" : "text"));
        }
        assertEquals(5, ctx.page.locator("#register-form label .text-danger").count(),
                "Every registration field should be marked mandatory");
        assertTrue(ctx.page.getByText(
                "4 to 20 characters: letters, numbers and underscores.",
                new com.microsoft.playwright.Page.GetByTextOptions().setExact(true)
        ).isVisible());
        assertTrue(ctx.page.getByText(
                "8 to 20 characters, with an uppercase letter, a lowercase letter and a number.",
                new com.microsoft.playwright.Page.GetByTextOptions().setExact(true)
        ).isVisible());
        assertTrue(registrationPage().testId("register-submit").isVisible());
        assertTrue(registrationPage().testId("login-link").isVisible());
        assertEquals("Log in", registrationPage().testId("login-link").innerText().trim());

        registrationPage().testId("register-password").fill("Test@1234");
        registrationPage().testId("register-confirm-password").fill("Test@1234");
        assertEquals("password", registrationPage().testId("register-password").getAttribute("type"));
        assertEquals("password", registrationPage().testId("register-confirm-password").getAttribute("type"));
    }

    @Then("registration should succeed, show the login message, and leave the Guest logged out")
    public void verifySuccessfulRegistration() {
        registrationPage().testId("login-alert").waitFor(
                new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE)
        );
        assertTrue(registrationPage().testId("login-alert").innerText()
                .contains("Registration successful. Please log in."));
        assertGuestHeader();
        assertClientIsActive(registrationData.get("username"));
    }

    @Then("the registration form should show the required message for each field")
    public void verifyRequiredFieldErrors() {
        assertEquals("Full name is required", registrationPage().fieldError("full-name"));
        assertEquals("Email is required", registrationPage().fieldError("email"));
        assertEquals("Username is required", registrationPage().fieldError("username"));
        assertEquals("Password is required", registrationPage().fieldError("password"));
        assertEquals("Please confirm your password", registrationPage().fieldError("confirm-password"));
        assertTrue(ctx.page.url().endsWith("/client/register"));
    }

    @Then("the registration form should show the {string} error {string}")
    public void verifyFieldError(String field, String expectedMessage) {
        waitForFieldError(field, expectedMessage);
        assertTrue(ctx.page.url().endsWith("/client/register"));
    }

    @Then("the Guest header should show public navigation without Client-only controls")
    public void verifyGuestHeaderOnCatalog() {
        assertGuestHeader();
        assertTrue(registrationPage().testId("page-title").innerText().contains("Plant Catalog"));
    }

    @Then("the Plant Catalog should be displayed")
    public void verifyPlantCatalog() {
        assertTrue(registrationPage().testId("page-title").innerText().contains("Plant Catalog"));
    }

    @Then("the Plant Details page and then the Plant Catalog should be displayed")
    public void verifyCatalogAfterPlantDetails() {
        assertTrue(ctx.page.url().endsWith("/client/plants"));
        assertTrue(registrationPage().testId("page-title").isVisible());
    }

    @Then("the common Guest header should be shown on the Catalog, Registration, and Login pages")
    public void verifyCommonHeaderAcrossGuestPages() {
        registrationPage().openCatalog();
        assertGuestHeader();

        registrationPage().openRegistration();
        assertGuestHeader();

        ctx.page.navigate(ConfigManager.baseUrl() + "/client/login");
        ctx.page.locator("[data-testid='login-form']").waitFor(
                new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE)
        );
        assertGuestHeader();
    }

    private Map<String, String> validRegistration() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        Map<String, String> values = new HashMap<>();
        values.put("fullName", "Test Client");
        values.put("email", "tc_md5_" + suffix + "@example.com");
        values.put("username", "tc_md5_" + suffix);
        values.put("password", "Test@1234");
        values.put("confirmPassword", "Test@1234");
        return values;
    }

    private void waitForFieldError(String field, String expectedMessage) {
        String fieldName = switch (field) {
            case "fullName" -> "full-name";
            case "confirmPassword" -> "confirm-password";
            default -> field;
        };
        Locator error = registrationPage().testId("register-" + fieldName + "-error");
        ctx.page.waitForCondition(() -> expectedMessage.equals(error.textContent().trim()));
        assertEquals(expectedMessage, error.innerText().trim());
    }

    private void assertGuestHeader() {
        registrationPage().testId("brand-logo").waitFor(
                new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE)
        );
        assertTrue(registrationPage().testId("brand-logo").isVisible());
        assertTrue(registrationPage().testId("header-plants").isVisible());
        assertTrue(registrationPage().testId("header-login").isVisible());
        assertTrue(registrationPage().testId("header-register").isVisible());
        assertEquals(0, registrationPage().testId("header-username").count());
        assertEquals(0, registrationPage().testId("header-my-purchases").count());
        assertEquals(0, registrationPage().testId("header-logout").count());
    }

    private void assertClientIsActive(String username) {
        if (adminToken == null) {
            adminToken = new AuthClient(ctx.api).loginAdmin(
                    ConfigManager.adminUser(),
                    ConfigManager.adminPass()
            );
        }
        APIResponse response = registrationApi().searchAdminUsers(username, adminToken);
        assertEquals(200, response.status(), "Admin user lookup failed: " + response.text());
        JsonNode users = ClientRegistrationApiClient.parseJson(response).path("data").path("content");
        for (JsonNode user : users) {
            if (username.equalsIgnoreCase(user.path("username").asText())) {
                assertEquals("CLIENT", user.path("role").asText());
                assertEquals("ACTIVE", user.path("status").asText());
                return;
            }
        }
        throw new AssertionError("Expected registered user '" + username + "' in Admin user management");
    }

    private void seedPlantForCatalog() {
        String token = new AuthClient(ctx.api).loginAdmin(
                ConfigManager.adminUser(),
                ConfigManager.adminPass()
        );
        PlantApiClient plantApi = new PlantApiClient(ctx.api);
        long subCategoryId = plantApi.getFirstSubCategoryId(token);
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        String name = "MD5 Test " + suffix;
        Map<String, Object> payload = Map.of(
                "name", name,
                "categoryId", subCategoryId,
                "price", 12.5,
                "quantity", 10
        );
        APIResponse response = plantApi.createPlant(payload, token);
        assertEquals(201, response.status(), "Failed to seed plant for details navigation: " + response.text());
        long plantId = PlantApiClient.parseJson(response).path("data").path("id").asLong(-1);
        assertTrue(plantId > 0, "Plant creation response did not include an id");
        ctx.addCleanup(() -> plantApi.deletePlant(plantId, token));
    }
}
