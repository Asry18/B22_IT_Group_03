package com.group03.qa.steps.m5_client_registration;

import com.fasterxml.jackson.databind.JsonNode;
import com.group03.qa.api.AuthClient;
import com.group03.qa.api.ClientRegistrationApiClient;
import com.group03.qa.config.ConfigManager;
import com.group03.qa.context.TestContext;
import com.microsoft.playwright.APIResponse;
//import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ClientRegistrationApiSteps {

    private static final String REGISTRATION_PASSWORD = "Test@1234";

    private final TestContext ctx;
    private ClientRegistrationApiClient registrationApi;
    private String adminToken;
    private String username;
    private String email;
    private APIResponse guestPlantsResponse;

    public ClientRegistrationApiSteps(TestContext ctx) {
        this.ctx = ctx;
    }

    private ClientRegistrationApiClient registrationApi() {
        if (registrationApi == null) {
            registrationApi = new ClientRegistrationApiClient(ctx.api);
        }
        return registrationApi;
    }

    private String adminToken() {
        if (adminToken == null) {
            adminToken = new AuthClient(ctx.api).loginAdmin(
                    ConfigManager.adminUser(),
                    ConfigManager.adminPass());
        }
        return adminToken;
    }

    @When("I register a valid Client account through the API")
    public void registerValidClient() {
        Map<String, Object> payload = validRegistration();
        ctx.lastResponse = registrationApi().register(payload);
        ctx.lastResponseJson = ClientRegistrationApiClient.parseJson(ctx.lastResponse);
    }

    @When("I log in through the Client API with the registered credentials")
    public void loginAsRegisteredClient() {
        ctx.lastResponse = new AuthClient(ctx.api).attemptClientLogin(username, REGISTRATION_PASSWORD);
        ctx.lastResponseJson = ClientRegistrationApiClient.parseJson(ctx.lastResponse);
    }

    @When("I submit an empty registration body through the API")
    public void submitEmptyRegistration() {
        ctx.lastResponse = registrationApi().register(Map.of());
        ctx.lastResponseJson = ClientRegistrationApiClient.parseJson(ctx.lastResponse);
    }

    @When("I submit an API registration with invalid {string} value {string}")
    public void submitRegistrationWithInvalidValue(String field, String value) {
        Map<String, Object> payload = validRegistration();
        payload.put(field, value);
        ctx.lastResponse = registrationApi().register(payload);
        ctx.lastResponseJson = ClientRegistrationApiClient.parseJson(ctx.lastResponse);
    }

    @When("I submit an API registration using the default Admin username")
    public void submitAdminUsernameRegistration() {
        Map<String, Object> payload = validRegistration();
        payload.put("username", "ADMIN");
        ctx.lastResponse = registrationApi().register(payload);
        ctx.lastResponseJson = ClientRegistrationApiClient.parseJson(ctx.lastResponse);
    }

    @When("I register a Client and retry with the same email in different case")
    public void submitDuplicateEmailRegistration() {
        Map<String, Object> firstPayload = validRegistration();
        String registeredEmail = email;
        APIResponse firstResponse = registrationApi().register(firstPayload);
        assertEquals(201, firstResponse.status(), "Could not create duplicate-email test account: "
                + firstResponse.text());

        Map<String, Object> duplicatePayload = validRegistration();
        duplicatePayload.put("email", registeredEmail.toUpperCase());
        ctx.lastResponse = registrationApi().register(duplicatePayload);
        ctx.lastResponseJson = ClientRegistrationApiClient.parseJson(ctx.lastResponse);
    }

    @When("I submit an API registration with an extra ADMIN role")
    public void submitRegistrationWithAdminRole() {
        Map<String, Object> payload = validRegistration();
        payload.put("role", "ADMIN");
        ctx.lastResponse = registrationApi().register(payload);
        ctx.lastResponseJson = ClientRegistrationApiClient.parseJson(ctx.lastResponse);
    }

    @When("I attempt Admin login through the API with the registered Client credentials")
    public void attemptAdminLoginWithRegisteredClient() {
        ctx.lastResponse = new AuthClient(ctx.api).attemptAdminLogin(username, REGISTRATION_PASSWORD);
        ctx.lastResponseJson = ClientRegistrationApiClient.parseJson(ctx.lastResponse);
    }

    @When("I send GET to the Client registration API")
    public void getRegistrationEndpoint() {
        ctx.lastResponse = registrationApi().getRegistration();
        ctx.lastResponseJson = ClientRegistrationApiClient.parseJson(ctx.lastResponse);
    }

    @When("I request the application health API")
    public void getHealth() {
        ctx.lastResponse = registrationApi().getHealth();
        ctx.lastResponseJson = ClientRegistrationApiClient.parseJson(ctx.lastResponse);
    }

    @When("I request the public Plant Catalog API as a Guest")
    public void getPublicPlantsAsGuest() {
        guestPlantsResponse = registrationApi().getPublicPlants(null);
        ctx.lastResponse = guestPlantsResponse;
        ctx.lastResponseJson = ClientRegistrationApiClient.parseJson(ctx.lastResponse);
    }

    @When("I request the public Plant Catalog API with an invalid token")
    public void getPublicPlantsWithInvalidToken() {
        ctx.lastResponse = registrationApi().getPublicPlants("invalid.token.value");
        ctx.lastResponseJson = ClientRegistrationApiClient.parseJson(ctx.lastResponse);
    }

    @Then("the registration API should create an Active Client account")
    public void verifyCreatedClient() {
        assertEquals(201, ctx.lastResponse.status(), ctx.lastResponse.text());
        assertTrue(ctx.lastResponseJson.path("success").asBoolean());
        assertEquals("Registration successful. Please log in.",
                ctx.lastResponseJson.path("message").asText());
        assertEquals(username, ctx.lastResponseJson.path("data").path("username").asText());
        assertEquals("CLIENT", ctx.lastResponseJson.path("data").path("role").asText());
        assertEquals("ACTIVE", ctx.lastResponseJson.path("data").path("status").asText());
        assertAdminUserExists(username, "CLIENT", "ACTIVE");
    }

    @Then("the Client login API should return a successful login and token")
    public void verifyRegisteredClientCanLogIn() {
        assertEquals(200, ctx.lastResponse.status(), ctx.lastResponse.text());
        assertTrue(ctx.lastResponseJson.path("success").asBoolean());
        assertEquals("Login successful", ctx.lastResponseJson.path("message").asText());
        assertTrue(ctx.lastResponseJson.path("data").path("token").asText().length() > 0,
                "Successful Client login should return a token");
    }

    @Then("the API should reject the registration with status {int} and validation error {string} {string}")
    public void verifyValidationError(int expectedStatus, String field, String message) {
        assertEquals(expectedStatus, ctx.lastResponse.status(), ctx.lastResponse.text());
        assertFalse(ctx.lastResponseJson.path("success").asBoolean());
        assertEquals("Validation failed", ctx.lastResponseJson.path("message").asText());
        assertEquals(message, ctx.lastResponseJson.path("errors").path(field).asText());
        assertUserDoesNotExist(email);
    }

    @Then("the API should report every registration field as required")
    public void verifyRequiredRegistrationFields() {
        assertEquals(400, ctx.lastResponse.status(), ctx.lastResponse.text());
        assertFalse(ctx.lastResponseJson.path("success").asBoolean());
        assertEquals("Validation failed", ctx.lastResponseJson.path("message").asText());
        JsonNode errors = ctx.lastResponseJson.path("errors");
        assertEquals("Full name is required", errors.path("fullName").asText());
        assertEquals("Email is required", errors.path("email").asText());
        assertEquals("Username is required", errors.path("username").asText());
        assertEquals("Password is required", errors.path("password").asText());
        assertEquals("Please confirm your password", errors.path("confirmPassword").asText());
    }

    @Then("the API should reject the duplicate username with status {int}")
    public void verifyDuplicateUsername(int expectedStatus) {
        assertEquals(expectedStatus, ctx.lastResponse.status(), ctx.lastResponse.text());
        assertFalse(ctx.lastResponseJson.path("success").asBoolean());
        assertEquals("Validation failed", ctx.lastResponseJson.path("message").asText());
        assertEquals("Username is already taken",
                ctx.lastResponseJson.path("errors").path("username").asText());
        assertUserDoesNotExist(email);
    }

    @Then("the API should reject the duplicate email with status {int}")
    public void verifyDuplicateEmail(int expectedStatus) {
        assertEquals(expectedStatus, ctx.lastResponse.status(), ctx.lastResponse.text());
        assertFalse(ctx.lastResponseJson.path("success").asBoolean());
        assertEquals("Validation failed", ctx.lastResponseJson.path("message").asText());
        assertEquals("Email is already registered",
                ctx.lastResponseJson.path("errors").path("email").asText());
        assertUserDoesNotExist(username);
    }

    @Then("the API should ignore the requested ADMIN role and create a Client")
    public void verifyRoleCannotBeEscalated() {
        assertEquals(201, ctx.lastResponse.status(), ctx.lastResponse.text());
        assertTrue(ctx.lastResponseJson.path("success").asBoolean());
        assertEquals("CLIENT", ctx.lastResponseJson.path("data").path("role").asText());
        assertEquals("ACTIVE", ctx.lastResponseJson.path("data").path("status").asText());
        assertAdminUserExists(username, "CLIENT", "ACTIVE");
    }

    @Then("the Admin login API should reject the Client with status {int}")
    public void verifyClientCannotLogInAsAdmin(int expectedStatus) {
        assertEquals(expectedStatus, ctx.lastResponse.status(), ctx.lastResponse.text());
        assertFalse(ctx.lastResponseJson.path("success").asBoolean());
        assertEquals("You are not authorized to access the Admin App.",
                ctx.lastResponseJson.path("message").asText());
    }

    @Then("the API should respond with status {int} and message {string}")
    public void verifyStatusAndMessage(int expectedStatus, String expectedMessage) {
        assertEquals(expectedStatus, ctx.lastResponse.status(), ctx.lastResponse.text());
        assertFalse(ctx.lastResponseJson.path("success").asBoolean());
        assertEquals(expectedMessage, ctx.lastResponseJson.path("message").asText());
    }

    @Then("the health API should report status {int} and application UP")
    public void verifyHealth(int expectedStatus) {
        assertEquals(expectedStatus, ctx.lastResponse.status(), ctx.lastResponse.text());
        assertTrue(ctx.lastResponseJson.path("success").asBoolean());
        assertEquals("UP", ctx.lastResponseJson.path("data").path("status").asText());
    }

    @Then("the public Plant Catalog API should return a successful plant list with status {int}")
    public void verifyGuestPlantList(int expectedStatus) {
        assertEquals(expectedStatus, ctx.lastResponse.status(), ctx.lastResponse.text());
        assertTrue(ctx.lastResponseJson.path("success").asBoolean());
        assertTrue(ctx.lastResponseJson.path("data").path("content").isArray(),
                "Expected the catalog data.content list");
    }

    @Then("the invalid-token catalog response should match the Guest response with status {int}")
    public void verifyInvalidTokenIsTreatedAsGuest(int expectedStatus) {
        assertEquals(expectedStatus, ctx.lastResponse.status(), ctx.lastResponse.text());
        assertTrue(ctx.lastResponseJson.path("success").asBoolean());
        JsonNode guestData = ClientRegistrationApiClient.parseJson(guestPlantsResponse).path("data");
        assertEquals(guestData, ctx.lastResponseJson.path("data"));
    }

    private Map<String, Object> validRegistration() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        username = "tc_md5_" + suffix;
        email = "tc_md5_" + suffix + "@example.com";

        Map<String, Object> payload = new HashMap<>();
        payload.put("fullName", "Test Client");
        payload.put("email", email);
        payload.put("username", username);
        payload.put("password", REGISTRATION_PASSWORD);
        payload.put("confirmPassword", REGISTRATION_PASSWORD);
        return payload;
    }

    private void assertAdminUserExists(String search, String expectedRole, String expectedStatus) {
        APIResponse response = registrationApi().searchAdminUsers(search, adminToken());
        assertEquals(200, response.status(), "Admin user lookup failed: " + response.text());
        JsonNode users = ClientRegistrationApiClient.parseJson(response).path("data").path("content");
        for (JsonNode user : users) {
            if (search.equalsIgnoreCase(user.path("username").asText())) {
                assertEquals(expectedRole, user.path("role").asText());
                assertEquals(expectedStatus, user.path("status").asText());
                return;
            }
        }
        throw new AssertionError("Expected registered Client '" + search + "' in Admin user management");
    }

    private void assertUserDoesNotExist(String search) {
        APIResponse response = registrationApi().searchAdminUsers(search, adminToken());
        assertEquals(200, response.status(), "Admin user lookup failed: " + response.text());
        JsonNode users = ClientRegistrationApiClient.parseJson(response).path("data").path("content");
        for (JsonNode user : users) {
            assertFalse(search.equalsIgnoreCase(user.path("username").asText()),
                    "Unexpected account created for " + search);
            assertFalse(search.equalsIgnoreCase(user.path("email").asText()),
                    "Unexpected account created for " + search);
        }
    }
}
