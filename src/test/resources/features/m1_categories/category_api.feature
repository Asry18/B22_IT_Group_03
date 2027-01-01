@m1 @api
Feature: M1 Admin Category Management API

  Background:
    Given I am authenticated as Admin via API

  @smoke @TC_API_MD1_01
  Scenario: Admin creates a main category with a valid name and no parent
    Given no main category named "M1Main" exists
    When I create a main category named "M1Main" via API
    Then the API response status should be 201
    And the API response should have success true and message "Category created successfully"
    And the created category should be a main category named "M1Main"
    And searching categories for "M1Main" should list it once as a main category



  @TC_API_MD1_02
  Scenario: Admin creates a sub-category under a main category
    # Preconditions
    Given main category "Indoor" exists
    And no sub-category named "M1Sub" exists under "Indoor"
    # Action
    When I create a sub-category named "M1Sub" under "Indoor" via API
    # Expected results
    Then the API response status should be 201
    And the API response should have success true and message "Category created successfully"
    And the created category should be a sub-category named "M1Sub" under "Indoor"

      # TC_API_MD1_03 : empty name
      @TC_API_MD1_03
      Scenario: Empty category name is rejected
        When I create a main category named "" via API
        Then the API response status should be 400
        And the API response should have success false and message "Validation failed"
        And the API response field error for "name" should be "Category name is required"
        And no new category should be created

         # TC_API_MD1_04 : 2 characters (below minimum)
         @TC_API_MD1_04
         Scenario: 2-character category name is rejected
            When I create a main category named "Ab" via API
            Then the API response status should be 400
            And the API response should have success false and message "Validation failed"
            And the API response field error for "name" should be "Category name must be between 3 and 10 characters"
            And no new category should be created


      # TC_API_MD1_05 : 11 characters (above maximum)
      @TC_API_MD1_05
      Scenario: 11-character category name is rejected
        When I create a main category named "Flowering12" via API
        Then the API response status should be 400
        And the API response should have success false and message "Validation failed"
        And the API response field error for "name" should be "Category name must be between 3 and 10 characters"
        And no new category should be created

   # TC_API_MD1_06 : duplicate name, different letter case
    @TC_API_MD1_06
    Scenario: Case-insensitive duplicate main category is rejected
      Given main category "Indoor" exists
      When I create a main category named "INDOOR" via API
      Then the API response status should be 409
      And the API response should have success false and message "Validation failed"
      And the API response field error for "name" should be "Category name already exists"
      And no new category should be created


  # TC_API_MD1_07 : parent does not exist
  # The app returns 400 with a field error (the test case document says 404)
  @TC_API_MD1_07
  Scenario: Non-existent parent ID is rejected
    Given no category with ID 99999 exists
    When I create a category named "Orphan" with parent ID 99999 via API
    Then the API response status should be 400
    And the API response should have success false and message "Validation failed"
    And the API response field error for "parentId" should be "Parent category not found"
    And no new category should be created

# TC_API_MD1_08 : sub-category used as parent
  @TC_API_MD1_08
  Scenario: Sub-category cannot be a parent
    Given main category "Indoor" exists
    And sub-category "Ferns" exists under "Indoor"
    When I create a sub-category named "Baby" under "Ferns" via API
    Then the API response status should be 400
    And the API response should have success false and message "Validation failed"
    And the API response field error for "parentId" should be "Parent category must be a main category"
    And no new category should be created

    # TC_API_MD1_09 : category as its own parent
    @TC_API_MD1_09
    Scenario: Category cannot be its own parent
      Given main category "Indoor" exists
      When I move category "Indoor" under category "Indoor" via API
      Then the API response status should be 400
      And the API response should have success false and message "Validation failed"
      And the API response field error for "parentId" should be "A category cannot be its own parent"
      And category "Indoor" should still be a main category


      # TC_API_MD1_10 : move a main category that has sub-categories
      @TC_API_MD1_10
      Scenario: Main category with sub-categories cannot be moved
        Given main category "Indoor" exists
        And sub-category "Ferns" exists under "Indoor"
        And main category "Outdoor" exists
        When I move category "Indoor" under category "Outdoor" via API
        Then the API response status should be 400
        And the API response should have success false and message "Validation failed"
        And the API response field error for "parentId" should be "A category with sub-categories cannot be moved under another category"
        And category "Indoor" should still be a main category

      # TC_API_MD1_11 : delete a category that has 2 sub-categories
      @TC_API_MD1_11
      Scenario: Category with sub-categories cannot be deleted
        Given main category "Indoor" exists
        And sub-category "Ferns" exists under "Indoor"
        And sub-category "Cacti" exists under "Indoor"
        And category "Indoor" has exactly 2 sub-categories
        When I delete category "Indoor" via API
        Then the API response status should be 409
        And the API response should have success false and message "Category cannot be deleted because it has 2 sub-categories."
        And getting the selected category should return status 200

    # TC_API_MD1_12 : delete an unused category
    @TC_API_MD1_12
    Scenario: Admin deletes an unused category
      Given main category "Temp" exists
      When I delete category "Temp" via API
      Then the API response status should be 200
      And the API response should have success true and message "Category deleted successfully"
      And the API response should not contain data
      And getting the selected category should return status 404
      And the API response should have success false and message "Category not found"


       # TC_API_MD1_13 : page size above maximum
       @TC_API_MD1_13
       Scenario: Page size 101 is rejected
         When I request the category list with page 1 and size 101
         Then the API response status should be 400
         And the API response should have success false and message "Size must be between 1 and 100"
  # TC_API_MD1_14 : Client token on an Admin API
  @TC_API_MD1_14
  Scenario: Client token cannot list admin categories
    Given I am authenticated as Client via API
    When I request the category list with the Client token
    Then the API response status should be 403
    And the API response should have success false and message "You do not have permission to access this resource"

  # TC_API_MD1_15 : no token
  @TC_API_MD1_15
  Scenario: Creating a category without a token is rejected
    When I create a main category named "NoAuth" without a token via API
    Then the API response status should be 401
    And the API response should have success false and message "Authentication required"
    And no new category should be created

  # TC_API_MD1_16 : BUG_M1_003 - deactivated Client token granted Admin access on /api/admin/categories
  @TC_API_MD1_16 @known-bug @BUG_M1_003
  Scenario: Deactivated Client token is rejected on Admin categories API
    Given a fresh Client logs in and is then deactivated by Admin via API
    When I request the category list with the deactivated Client token
    Then the API response status should be 401
    And the API response should have success false and message "Your account is inactive. Please contact support."





















