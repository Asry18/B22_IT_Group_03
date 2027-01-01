@m5 @api
Feature: M5 Client Registration API

  @TC_API_MD5_01 @known-bug
  Scenario: Register a valid Guest as an Active Client
    When I register a valid Client account through the API
    Then the registration API should create an Active Client account
    When I log in through the Client API with the registered credentials
    Then the Client login API should return a successful login and token

  @TC_API_MD5_02
  Scenario: Return required-field messages for an empty registration body
    When I submit an empty registration body through the API
    Then the API should report every registration field as required

  @TC_API_MD5_03
  Scenario: Reject a Full Name of 51 characters
    When I submit an API registration with invalid "fullName" value "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
    Then the API should reject the registration with status 400 and validation error "fullName" "Full name must be between 2 and 50 characters"

  @TC_API_MD5_04
  Scenario: Reject an email with a one-letter top-level domain
    When I submit an API registration with invalid "email" value "john@domain.c"
    Then the API should reject the registration with status 400 and validation error "email" "Please enter a valid email address"

  @TC_API_MD5_05
  Scenario: Reject a Username of 21 characters
    When I submit an API registration with invalid "username" value "aaaaaaaaaaaaaaaaaaaaa"
    Then the API should reject the registration with status 400 and validation error "username" "Username must be between 4 and 20 characters"

  @TC_API_MD5_06
  Scenario: Reject a Username containing hyphen and special characters
    When I submit an API registration with invalid "username" value "john-p@06"
    Then the API should reject the registration with status 400 and validation error "username" "Username can only contain letters, numbers and underscores"

  @TC_API_MD5_07
  Scenario: Reject a password with no digit
    When I submit an API registration with invalid "password" value "Testtest"
    Then the API should reject the registration with status 400 and validation error "password" "Password must contain at least one uppercase letter, one lowercase letter and one number"

  @TC_API_MD5_08
  Scenario: Reject a confirmPassword that does not match the password
    When I submit an API registration with invalid "confirmPassword" value "Test@9999"
    Then the API should reject the registration with status 400 and validation error "confirmPassword" "Passwords do not match"

  @TC_API_MD5_09
  Scenario: Reject the default Admin username regardless of letter case
    When I submit an API registration using the default Admin username
    Then the API should reject the duplicate username with status 409

  @TC_API_MD5_10
  Scenario: Reject an email already registered in a different letter case
    When I register a Client and retry with the same email in different case
    Then the API should reject the duplicate email with status 409

  @TC_API_MD5_11 @known-bug
  Scenario: Ignore an extra ADMIN role and create a Client account
    When I submit an API registration with an extra ADMIN role
    Then the API should ignore the requested ADMIN role and create a Client
    When I attempt Admin login through the API with the registered Client credentials
    Then the Admin login API should reject the Client with status 403

  @TC_API_MD5_12
  Scenario: Reject GET on the registration endpoint
    When I send GET to the Client registration API
    Then the API should respond with status 405 and message "Method GET is not supported for this endpoint"

  @TC_API_MD5_13
  Scenario: Report application health
    When I request the application health API
    Then the health API should report status 200 and application UP

  @TC_API_MD5_14
  Scenario: Allow a Guest to access the public Plant Catalog API
    When I request the public Plant Catalog API as a Guest
    Then the public Plant Catalog API should return a successful plant list with status 200

  @TC_API_MD5_15
  Scenario: Ignore an invalid token on the public Plant Catalog API
    When I request the public Plant Catalog API as a Guest
    And I request the public Plant Catalog API with an invalid token
    Then the invalid-token catalog response should match the Guest response with status 200
