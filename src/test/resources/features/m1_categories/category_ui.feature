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

  @TC_UI_MD1_02
    Scenario: Search categories by partial name
      Given main category "Indoor" exists
      And main category "Outdoor" exists
      And Admin is logged into the Admin App
      When Admin opens the Category List page
      And Admin searches categories for "INDO"
      Then every listed category name should contain "INDO"
      And the category "Indoor" should be listed

  @TC_UI_MD1_03
    Scenario: Filter categories by parent
      Given main category "Indoor" exists
      And sub-category "Ferns" exists under "Indoor"
      And sub-category "Cacti" exists under "Indoor"
      And category "Indoor" has exactly 2 sub-categories
      And Admin is logged into the Admin App
      When Admin opens the Category List page
      And Admin filters categories by parent "Indoor"
      Then only the categories "Ferns" and "Cacti" should be listed

   @TC_UI_MD1_04
    Scenario: Sort categories by parent
      Given main category "Indoor" exists
      And main category "Outdoor" exists
      And sub-category "Ferns" exists under "Indoor"
      And sub-category "Roses" exists under "Outdoor"
      And Admin is logged into the Admin App
      When Admin opens the full Category List
      And Admin sorts categories by Parent
      Then main categories should appear first, then sub-categories by parent name
      When Admin sorts categories by Parent
      Then main categories should appear last


  @TC_UI_MD1_05
   Scenario: Add a main category
     Given no main category named "Succulent" exists
     And Admin is logged into the Admin App
     When Admin opens the Category List page
     And Admin clicks Add Category
     And Admin saves a category named "Succulent" with no parent
     Then the category list should show the message "Category created successfully"
     And "Succulent" should be listed as a main category

       @TC_UI_MD1_06
       Scenario: Parent dropdown lists only main categories
         Given main category "Indoor" exists
         And sub-category "Ferns" exists under "Indoor"
         And Admin is logged into the Admin App
         When Admin opens the Add Category page
         Then the parent dropdown should include "Indoor" but not "Ferns"


      # TC_UI_MD1_07 : empty name
      @TC_UI_MD1_07
      Scenario: Empty name shows an error
        Given Admin is logged into the Admin App
        When Admin opens the Add Category page
        And Admin saves a category named "" with no parent
        Then the category name error should be "Category name is required"

      @TC_UI_MD1_08
      Scenario: Too short name shows an error
        Given Admin is logged into the Admin App
        When Admin opens the Add Category page
        And Admin saves a category named "ab" with no parent
        Then the category name error should be "Category name must be between 3 and 10 characters"


        @TC_UI_MD1_09
        Scenario: Spaces around the name are trimmed
          Given no main category named "Herbs" exists
          And Admin is logged into the Admin App
          When Admin opens the Add Category page
          And Admin saves a category named "   Herbs   " with no parent
          Then the category list should show the message "Category created successfully"
          And "Herbs" should be listed as a main category

# TC_UI_MD1_10 : duplicate under the same parent
  @TC_UI_MD1_10
  Scenario: Duplicate sub-category name is rejected
    Given main category "Indoor" exists
    And sub-category "Ferns" exists under "Indoor"
    And Admin is logged into the Admin App
    When Admin opens the Add Category page
    And Admin saves a category named "ferns" with parent "Indoor"
    Then the category name error should be "Category name already exists"
    And there should be only one "Ferns" under "Indoor"


    # TC_UI_MD1_11 : rename
     @TC_UI_MD1_11
     Scenario: Rename a category
       Given no main category named "M1Old" exists
       And main category "M1Old" exists
       And main category "Indoor" exists
       And no main category named "M1New" exists
       And Admin is logged into the Admin App
       When Admin opens the Category List page
       And Admin renames the category "M1Old" to "M1New"
       Then the category list should show the message "Category updated successfully"
       And "M1New" should be listed as a main category
       And the category "M1Old" should not be listed

    @TC_UI_MD1_12
    Scenario: Editing a missing category shows not found
      Given no category with ID 99999 exists
      And Admin is logged into the Admin App
      When Admin opens the edit page of category ID 99999
      Then the page should display "Category not found"

    @TC_UI_MD1_13
    Scenario: Delete an unused category
      Given main category "Temp" exists
      And Admin is logged into the Admin App
      When Admin opens the Category List page
      And Admin clicks Delete on the category "Temp"
      Then a delete confirmation for "Temp" should be displayed
      When Admin confirms the category deletion
      Then the category list should show the message "Category deleted successfully"
      And the category "Temp" should not be listed


     # TC_UI_MD1_14 : delete is blocked
      @TC_UI_MD1_14
      Scenario: Category with a sub-category cannot be deleted
        Given main category "M1Par" exists
        And sub-category "M1Chd" exists under "M1Par"
        And category "M1Par" has exactly 1 sub-categories
        And Admin is logged into the Admin App
        When Admin opens the Category List page
        And Admin clicks Delete on the category "M1Par"
        Then a delete confirmation for "M1Par" should be displayed
        When Admin confirms the category deletion
        Then the category list should show the message "Category cannot be deleted because it has 1 sub-category."
        And the category "M1Par" should be listed

      # TC_UI_MD1_15 : guest is redirected (no login step here)
      @TC_UI_MD1_15
      Scenario: Guest cannot open the category list
        When a guest opens the Category List page
        Then the guest should be redirected to the Admin login page

      # TC_UI_MD1_16 : BUG_M1_001 - Reset does not clear the Search by name input box
      @TC_UI_MD1_16 @known-bug @BUG_M1_001
      Scenario: Clicking Reset on Categories page clears the search input box
        Given main category "M1RstP" exists
        And sub-category "M1RstC" exists under "M1RstP"
        And Admin is logged into the Admin App
        When Admin opens the Category List page
        And Admin searches categories for "F"
        And Admin clicks Reset on the Category List page
        Then the category search input should be empty
        When Admin filters categories by parent "M1RstP"
        Then the category "M1RstC" should be visible in the current category list

      # TC_UI_MD1_17 : BUG_M1_002 - Deleted main category remains in Parent category filter dropdown
      @TC_UI_MD1_17 @known-bug @BUG_M1_002
      Scenario: Deleted main category is removed from Parent category filter dropdown without page reload
        Given no main category named "M1DelF" exists
        And main category "M1DelF" exists
        And Admin is logged into the Admin App
        When Admin opens the Category List page
        And Admin clicks Delete on the category "M1DelF"
        And Admin confirms the category deletion
        Then the category list should show the message "Category deleted successfully"
        And the parent filter dropdown should not contain "M1DelF"





