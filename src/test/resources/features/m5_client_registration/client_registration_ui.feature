@m5 @ui
Feature: M5 Client Registration and Guest Navigation UI

  @TC_UI_MD5_01
  Scenario: Display all registration fields, password masks, hints, and login link
    Given I open the Client registration page as a Guest
    Then the registration page should display its required fields, hints and Guest login link

  @TC_UI_MD5_02
  Scenario: Register a Guest and redirect to Login without logging in
    Given I open the Client registration page as a Guest
    When I submit a valid registration with generated data
    Then registration should succeed, show the login message, and leave the Guest logged out

  @TC_UI_MD5_03
  Scenario: Show required-field messages for an empty registration form
    Given I open the Client registration page as a Guest
    When I submit the registration form with all fields empty
    Then the registration form should show the required message for each field

  @TC_UI_MD5_04
  Scenario: Show the Full Name length error for a one-character name
    Given I open the Client registration page as a Guest
    When I submit registration with invalid "fullName" value "A"
    Then the registration form should show the "fullName" error "Full name must be between 2 and 50 characters"

  @TC_UI_MD5_05
  Scenario: Show the email format error when the top-level domain is missing
    Given I open the Client registration page as a Guest
    When I submit registration with invalid "email" value "john@domain"
    Then the registration form should show the "email" error "Please enter a valid email address"

  @TC_UI_MD5_06
  Scenario: Show the Username length error for a three-character Username
    Given I open the Client registration page as a Guest
    When I submit registration with invalid "username" value "abc"
    Then the registration form should show the "username" error "Username must be between 4 and 20 characters"

  @TC_UI_MD5_07
  Scenario: Show the Username character error for spaces and special characters
    Given I open the Client registration page as a Guest
    When I submit registration with invalid "username" value "john-p 07"
    Then the registration form should show the "username" error "Username can only contain letters, numbers and underscores"

  @TC_UI_MD5_08
  Scenario: Show the Password rule error when the password has no uppercase letter
    Given I open the Client registration page as a Guest
    When I submit registration with invalid "password" value "test@1234"
    Then the registration form should show the "password" error "Password must contain at least one uppercase letter, one lowercase letter and one number"

  @TC_UI_MD5_09
  Scenario: Show the mismatch error when confirmPassword differs
    Given I open the Client registration page as a Guest
    When I submit registration with invalid "confirmPassword" value "Test@12345"
    Then the registration form should show the "confirmPassword" error "Passwords do not match"

  @TC_UI_MD5_10
  Scenario: Reject the default Admin username regardless of letter case
    Given I open the Client registration page as a Guest
    When I submit registration with the reserved Admin username
    Then the registration form should show the "username" error "Username is already taken"

  @TC_UI_MD5_11
  Scenario: Show Guest navigation links without Client-only controls
    When I open the Guest Plant Catalog
    Then the Guest header should show public navigation without Client-only controls

  @TC_UI_MD5_12
  Scenario: Redirect the Client root path to the Plant Catalog
    When I open the Client root page
    Then the Plant Catalog should be displayed

  @TC_UI_MD5_13
  Scenario: Open the registration page from the Guest header
    When I open the Guest Plant Catalog
    And I follow Register from the Guest header
    Then the registration page should display its required fields, hints and Guest login link

  @TC_UI_MD5_14
  Scenario: Return from Plant Details to the Plant Catalog
    When I open a plant from the catalog and return using Back to Catalog
    Then the Plant Details page and then the Plant Catalog should be displayed

  @TC_UI_MD5_15
  Scenario: Show the common Guest header on Catalog, Registration, and Login pages
    Then the common Guest header should be shown on the Catalog, Registration, and Login pages
