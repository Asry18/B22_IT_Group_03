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
