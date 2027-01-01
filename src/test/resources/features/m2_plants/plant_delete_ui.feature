@m2 @ui
Feature: M2 Admin Plant Delete UI

  Background:
    Given Admin is logged into the Admin App

  @TC_UI_MD2_14
  Scenario: Delete an unused plant via confirmation modal and verify removal
    Given an isolated main category and sub-category exist for form verification
    And a UI test plant exists under the form sub-category with prefix "AAA DelUI" price 9.5 and quantity 5
    When Admin opens the Plant Management page
    And Admin clicks Delete on the seeded UI test plant
    Then the delete confirmation dialog should ask to confirm deleting the seeded UI test plant with Cancel and Delete buttons
    When Admin confirms deletion expecting status 200
    Then the Plant Management page should display alert "Plant deleted successfully"
    And the seeded UI test plant should no longer be visible in the plant list

  @TC_UI_MD2_15
  Scenario: Delete plant with existing sales cancels cleanly and blocks deletion with 409 alert on confirm
    Given an isolated main category and sub-category exist for form verification
    And a UI test plant exists under the form sub-category with prefix "AAA SoldUI" price 12.5 and quantity 10
    And a UI test sale of quantity 1 exists for the seeded UI test plant
    When Admin opens the Plant Management page
    And Admin clicks Delete on the seeded UI test plant
    Then the delete confirmation dialog should ask to confirm deleting the seeded UI test plant with Cancel and Delete buttons
    When Admin cancels the delete confirmation dialog
    Then the seeded UI test plant should still be visible in the plant list
    When Admin clicks Delete on the seeded UI test plant
    And Admin confirms deletion expecting status 409
    Then the Plant Management page should display alert "Plant cannot be deleted because it has sales records."
    And the seeded UI test plant should still be visible in the plant list
