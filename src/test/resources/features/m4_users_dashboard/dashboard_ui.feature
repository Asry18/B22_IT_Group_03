@m4 @ui
Feature: M4 Admin Dashboard UI
  SRS 6.2. Counts are checked as differences after the scenario creates its own data,
  because other modules add data to the same database.

  Background:
    Given the Admin is logged into the Admin App for M4

  @smoke @TC_UI_MD4_01
  Scenario: Dashboard shows the Categories, Plants, Sales and Client Users summary sections
    When the Admin opens the M4 Dashboard page
    Then the Dashboard card "Categories" should show "Main categories" and "Sub-categories"
    And the Dashboard card "Plants" should show "Total plants" and "Low stock"
    And the Dashboard card "Sales" should show "Total sales" and "Total revenue"
    And the Dashboard card "Client Users" should show "Total", "Active" and "Inactive"

  @TC_UI_MD4_02
  Scenario: Dashboard category counts match the main and sub-categories in the Category list
    When the Admin opens the M4 Dashboard page
    Then the Dashboard Categories counts should match the main and sub-categories in the Category list

  @TC_UI_MD4_03 @known-bug
  Scenario: Low stock count includes quantity 0 and 4 and excludes quantity 5
    Given the M4 dashboard summary has been recorded
    And M4 test plants exist with quantities 0, 4, 5 and 20
    When the Admin opens the M4 Dashboard page
    Then the Dashboard "Plants" "Total plants" should have increased by 4
    And the Dashboard "Plants" "Low stock" should have increased by 2
    When the Admin searches the Plant list for the M4 test plants
    Then only the M4 test plants with quantity 0 and 4 should show the "Low" badge

  @TC_UI_MD4_04
  Scenario: Total sales counts an Admin sale and a Client purchase and revenue has two decimals
    Given the M4 dashboard summary has been recorded
    And an M4 Admin sale of 2 and a Client purchase of 3 exist for a 10.00 test plant
    When the Admin opens the M4 Dashboard page
    Then the Dashboard "Sales" "Total sales" should have increased by 2
    And the Dashboard "Sales" "Total revenue" should have increased by 50.00 and show two decimals

  @TC_UI_MD4_05
  Scenario: Client Users counts change by Total 2, Active 1, Inactive 1 and do not count the admin
    Given the M4 dashboard summary has been recorded
    And M4 test clients exist: one Active and one Inactive
    When the Admin opens the M4 Dashboard page
    Then the Dashboard "Client Users" "Total" should have increased by 2
    And the Dashboard "Client Users" "Active" should have increased by 1
    And the Dashboard "Client Users" "Inactive" should have increased by 1
    And the Dashboard Client Users Total should equal the number of users on the Users page

  @TC_UI_MD4_06
  Scenario: The navigation menu highlights Dashboard as the active page
    When the Admin opens the M4 Dashboard page
    Then the menu item "Dashboard" should be highlighted and no other item
