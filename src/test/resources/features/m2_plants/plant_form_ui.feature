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
