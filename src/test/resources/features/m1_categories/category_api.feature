@m1 @api
Feature: M1 Admin Category Management API

  Background:
    Given I am authenticated as Admin via API

  @smoke @TC_API_MD1_01
  Scenario: Admin creates a main category with a valid name and no parent
    Given no main category named "Indoor" exists
    When I create a main category named "Indoor" via API
    Then the API response status should be 201
    And the API response should have success true and message "Category created successfully"
    And the created category should be a main category named "Indoor"
    And searching categories for "Indoor" should list it once as a main category
