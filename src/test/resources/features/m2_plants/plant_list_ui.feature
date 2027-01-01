@m2 @ui
Feature: M2 Admin Plant List UI

  Background:
    Given Admin is logged into the Admin App

  @smoke @TC_UI_MD2_01
  Scenario: Plant list displays required columns, two-decimal prices, actions, and Name ascending order
    Given two test plants exist with prefixes "AAA Alpha" (price 12.5, quantity 10) and "AAB Beta" (price 3.0, quantity 6)
    When Admin opens the Plant Management page
    Then the plant table should display columns "Name", "Category", "Price", "Quantity", and "Actions"
    And the first test plant should appear above the second test plant in Name ascending order
    And the first test plant should display price "12.50" with Edit and Delete actions
    And the second test plant should display price "3.00" with Edit and Delete actions

  @TC_UI_MD2_02
  Scenario: Partial case-insensitive search filters the plant list
    Given two test plants exist with prefixes "QA Aloe" (price 12.5, quantity 10) and "QA Cactus" (price 5.0, quantity 6)
    When Admin opens the Plant Management page
    And Admin searches for "aLoE" in the plant search box
    Then the first test plant should be visible in the plant list
    And the second test plant should not be visible in the plant list

  @TC_UI_MD2_03
  Scenario: Category filter by grouped main category applies immediately and filters plants
    Given isolated UI categories and plants exist across two sub-categories of a main category and another main category
    When Admin opens the Plant Management page
    And Admin selects the grouped "All" option for the first main category
    Then the browser URL should contain the first main category filter parameter
    And both plants under the first main category should be visible and the other main category plant should be hidden

  @TC_UI_MD2_04 @known-bug @BUG_M2_004
  Scenario: Low stock badge displays for quantities 0 and 4 and is hidden for quantity 5
    Given three test plants exist with quantities 0, 4, and 5
    When Admin opens the Plant Management page
    Then the Low badge should be visible for the quantity 0 plant and quantity 4 plant
    And the Low badge should not be visible for the quantity 5 plant

  @TC_UI_MD2_05
  Scenario: Empty search query displays "No plants found" and empty summary line
    When Admin opens the Plant Management page
    And Admin searches for "zzzzz" in the plant search box
    Then the plant list should display "No plants found" with an empty summary line

  @TC_UI_MD2_16 @known-bug @BUG_M2_003
  Scenario: Plant list Page 2 displays remaining 3 of 13 plants without skipping record 11
    Given 13 UI test plants exist under an isolated sub-category for UI pagination
    When Admin opens the Plant Management page filtered to the UI pagination sub-category
    And Admin clicks page 2 in the pagination bar
    Then Page 2 should display 3 plants with summary "Showing 11–13 of 13 plants"

  @TC_UI_MD2_18 @known-bug @BUG_M2_005
  Scenario: Admin top bar displays exact application name "QA Training App · Admin" on Plant Management page
    When Admin opens the Plant Management page
    Then the Admin top bar brand text should be "QA Training App · Admin"
