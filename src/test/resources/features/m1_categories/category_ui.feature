@m1 @ui
Feature: M1 Admin Category Management UI

  Background:
    # needed because the preconditions create test data through the API
    Given I am authenticated as Admin via API

  # TC_UI_MD1_01 : 10 rows per page, sorted by ID, actions, page 2
  @TC_UI_MD1_01
  Scenario: Category list is paginated and sorted by ID
    Given Admin is logged into the Admin App
    And at least 12 categories exist
    When Admin opens the Category List page
    Then the category list should show 10 rows sorted by ID ascending
    And every category row should have Edit and Delete actions
    And the Add Category button should be displayed
    When Admin goes to page 2 of the category list
    Then page 2 should show the remaining categories


