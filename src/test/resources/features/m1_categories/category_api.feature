@m1 @api
Feature: M1 Admin Category Management API

  Background:
    Given I am authenticated as Admin via API

  @TC_API_MD1_01
  Scenario: Admin creates a main category
    Given no category named "Indoor" exists
    When I create category "Indoor" as a main category via API
    Then the API response status should be 201
    And the API response should have success true and message "Category created successfully"
    And the returned category should be "Indoor" with no parent
    And searching categories for "Indoor" should find it exactly 1 time

  @TC_API_MD1_02
  Scenario: Admin creates a sub-category
    Given category "Indoor" exists
    And no category named "Ferns" exists
    When I create category "Ferns" under "Indoor" via API
    Then the API response status should be 201
    And the API response should have success true and message "Category created successfully"
    And the returned category should be "Ferns" under "Indoor"

  @TC_API_MD1_03
  Scenario: Empty name is rejected
    When I create category "" as a main category via API
    Then the API response status should be 400
    And the API response should have success false and message "Validation failed"
    And the API response field error for "name" should be "Category name is required"

  @TC_API_MD1_04
  Scenario: 2-character name is rejected
    When I create category "Ab" as a main category via API
    Then the API response status should be 400
    And the API response should have success false and message "Validation failed"
    And the API response field error for "name" should be "Category name must be between 3 and 10 characters"

  @TC_API_MD1_05
  Scenario: 11-character name is rejected
    When I create category "Flowering12" as a main category via API
    Then the API response status should be 400
    And the API response should have success false and message "Validation failed"
    And the API response field error for "name" should be "Category name must be between 3 and 10 characters"

  @TC_API_MD1_06
  Scenario: Case-insensitive duplicate name is rejected
    Given category "Indoor" exists
    When I create category "INDOOR" as a main category via API
    Then the API response status should be 409
    And the API response should have success false and message "Validation failed"
    And the API response field error for "name" should be "Category name already exists"
    And searching categories for "Indoor" should find it exactly 1 time

  @TC_API_MD1_07 @known-bug @BUG_MD_002
  Scenario: Non-existent parent is rejected
    Given no category named "Orphan" exists
    When I create category "Orphan" with parent ID 99999 via API
    Then the API response status should be 404
    And the API response should have success false and message "Parent category not found"

  @TC_API_MD1_08
  Scenario: Sub-category cannot be a parent
    Given category "Indoor" exists
    And category "Ferns" exists under "Indoor"
    When I create category "Baby" under "Ferns" via API
    Then the API response status should be 400
    And the API response should have success false and message "Validation failed"
    And the API response field error for "parentId" should be "Parent category must be a main category"

  @TC_API_MD1_09
  Scenario: Category cannot be its own parent
    Given category "Indoor" exists
    When I update category "Indoor" to have parent "Indoor" via API
    Then the API response status should be 400
    And the API response should have success false and message "Validation failed"
    And the API response field error for "parentId" should be "A category cannot be its own parent"
    And category "Indoor" should still be a main category

  @TC_API_MD1_10
  Scenario: Category with sub-categories cannot be moved
    Given category "Indoor" exists
    And category "Ferns" exists under "Indoor"
    And category "Outdoor" exists
    When I update category "Indoor" to have parent "Outdoor" via API
    Then the API response status should be 400
    And the API response should have success false and message "Validation failed"
    And the API response field error for "parentId" should be "A category with sub-categories cannot be moved under another category"
    And category "Indoor" should still be a main category

  @TC_API_MD1_11
  Scenario: Category with 2 sub-categories cannot be deleted
    Given category "Indoor" exists
    And category "Ferns" exists under "Indoor"
    And category "Cacti" exists under "Indoor"
    And category "Indoor" has exactly 2 sub-categories
    When I delete category "Indoor" via API
    Then the API response status should be 409
    And the API response should have success false and message "Category cannot be deleted because it has 2 sub-categories."
    And category "Indoor" should still be a main category

  @TC_API_MD1_12
  Scenario: Unused category is deleted
    Given category "Temp" exists
    When I delete category "Temp" via API
    Then the API response status should be 200
    And the API response should have success true and message "Category deleted successfully"
    And the API response should have no data field
    And getting the deleted category should return 404 with message "Category not found"

  @TC_API_MD1_13
  Scenario: Page size 101 is rejected
    When I request the category list with query "page=1&size=101" via API
    Then the API response status should be 400
    And the API response should have success false and message "Size must be between 1 and 100"

  @TC_API_MD1_14
  Scenario: Client token is forbidden
    When I request the category list with a Client token
    Then the API response status should be 403
    And the API response should have success false and message "You do not have permission to access this resource"

  @TC_API_MD1_15
  Scenario: Request without token is unauthorized
    Given no category named "NoAuth" exists
    When I create category "NoAuth" without a token
    Then the API response status should be 401
    And the API response should have success false and message "Authentication required"
    And searching categories for "NoAuth" should find it exactly 0 times
