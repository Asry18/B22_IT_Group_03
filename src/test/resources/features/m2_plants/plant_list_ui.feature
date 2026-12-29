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
