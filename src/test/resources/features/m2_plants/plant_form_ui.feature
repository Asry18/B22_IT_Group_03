@m2 @ui
Feature: M2 Admin Plant Add and Edit Form UI

  Background:
    Given Admin is logged into the Admin App

  @TC_UI_MD2_06
  Scenario: Add Plant page displays required layout, plain-text inputs, and sub-category-only dropdown
    Given an isolated main category and sub-category exist for form verification
    When Admin opens the Add Plant page
    Then the Add Plant page should have tab title "Add Plant | QA Training App Admin", heading "Add Plant", and Plants breadcrumb
    And the Price and Quantity inputs should be plain text inputs
    And the Add Plant category dropdown should start with "Select a category", include the sub-category, and exclude the main category

  @smoke @TC_UI_MD2_07
  Scenario: Admin adds a valid plant with 1-decimal price via UI and sees 12.50 in the list
    Given an isolated main category and sub-category exist for form verification
    When Admin opens the Add Plant page
    And Admin submits a new plant with name prefix "AAA Fern" price "12.5" and quantity "8" in the form sub-category
    Then Admin should be redirected to the Plant Management page with alert "Plant created successfully"
    And the UI-created plant should appear in the list with price "12.50" and quantity "8"

  @TC_UI_MD2_08
  Scenario: Submitting an empty Add Plant form shows required-field errors without saving
    When Admin opens the Add Plant page
    And Admin clicks Save on the Plant form without filling any fields
    Then Admin should remain on the Add Plant page
    And the Plant form should show required-field errors for name, category, price, and quantity

  @TC_UI_MD2_09
  Scenario: Add Plant rejects a 26-character plant name without truncating input
    Given an isolated main category and sub-category exist for form verification
    When Admin opens the Add Plant page
    And Admin fills the Add Plant form with exact name "ABCDEFGHIJKLMNOPQRSTUVWXYZ" price "5" and quantity "1" in the form sub-category
    And Admin clicks Save on the Plant form
    Then the Plant Name field value should have length 26
    And Admin should remain on the Add Plant page
    And the Plant form error "plant-name-error" should be "Plant name must be between 3 and 25 characters"

  @TC_UI_MD2_10
  Scenario: Add Plant rejects a price above maximum 10000.01
    Given an isolated main category and sub-category exist for form verification
    When Admin opens the Add Plant page
    And Admin fills the Add Plant form with exact name "Rich Palm" price "10000.01" and quantity "1" in the form sub-category
    And Admin clicks Save on the Plant form
    Then Admin should remain on the Add Plant page
    And the Plant form error "plant-price-error" should be "Price cannot exceed 10000.00"

  @TC_UI_MD2_11
  Scenario: Add Plant rejects a case-insensitive duplicate plant name with 409 field error
    Given an isolated main category and sub-category exist for form verification
    And a UI test plant exists under the form sub-category with prefix "AAA DupUI" price 12.5 and quantity 5
    When Admin opens the Add Plant page
    And Admin submits the duplicate UI test plant name in uppercase with price "10.00" and quantity "5"
    Then Admin should remain on the Add Plant page
    And the Plant form error "plant-name-error" should be "Plant name already exists"

  @TC_UI_MD2_12
  Scenario: Edit Plant updates quantity from 8 to 3 and displays Low badge on Plant List
    Given an isolated main category and sub-category exist for form verification
    And a UI test plant exists under the form sub-category with prefix "AAA EditUI" price 12.5 and quantity 8
    When Admin opens the Plant Management page
    And Admin clicks Edit on the seeded UI test plant
    Then the Edit Plant page should have tab title "Edit Plant | QA Training App Admin", heading "Edit Plant", and pre-filled price "12.50"
    When Admin updates the quantity to "3" and saves the Plant form
    Then Admin should be redirected to the Plant Management page with alert "Plant updated successfully"
    And the seeded UI test plant should show quantity "3" with the Low badge

  @TC_UI_MD2_13
  Scenario: Navigating to Edit Plant with unknown or non-numeric ID shows Plant not found
    When Admin navigates directly to the Edit Plant page for "99999"
    Then the Edit Plant page should display "Plant not found" with a "Back to Plants" button
    When Admin navigates directly to the Edit Plant page for "abc"
    Then the Edit Plant page should display "Plant not found" with a "Back to Plants" button

  @TC_UI_MD2_17 @known-bug @BUG_M2_002
  Scenario: Add Plant form rejects Price = 0 with validation error "Price must be greater than 0"
    Given an isolated main category and sub-category exist for form verification
    When Admin opens the Add Plant page
    And Admin attempts to save a new plant with name prefix "AAA ZeroUI" price "0" and quantity "5" in the form sub-category
    Then Admin should remain on the Add Plant page
    And the Plant form error "plant-price-error" should be "Price must be greater than 0"
