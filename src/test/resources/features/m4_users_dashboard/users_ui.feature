@m4 @ui
Feature: M4 Admin User Management UI
  SRS 6.6. Each scenario registers its own Active and Inactive client (m4john_<n>, m4maria_<n>).

  Background:
    Given the Admin is logged into the Admin App for M4
    And M4 test clients exist: one Active and one Inactive
    And the Admin opens the M4 Users page

  @smoke @TC_UI_MD4_07
  Scenario: Users page lists Client accounts with the required columns and not the Admin
    Then the Users table should have the columns "Username, Full Name, Email, Registered Date, Status, Action"
    And the Users table should list both M4 test clients
    When the Admin searches the Users page for "admin"
    Then the Users table should not list "admin"

  @TC_UI_MD4_08
  Scenario: Active users show a green badge with Deactivate, Inactive users a grey badge with Activate
    When the Admin searches the Users page for the M4 test clients
    Then the Active M4 client should show a "green" "Active" badge and a "Deactivate" action
    And the Inactive M4 client should show a "grey" "Inactive" badge and an "Activate" action

  @TC_UI_MD4_09
  Scenario: Search is a partial, case-insensitive match
    When the Admin searches the Users page with the upper-case partial name of the Active client
    Then the Users table should list only the Active M4 client

  @TC_UI_MD4_10
  Scenario: Default status filter is All and Inactive lists only Inactive users
    Then the M4 status filter should show "All"
    When the Admin searches the Users page for the M4 test clients
    Then the Users table should list both M4 test clients
    When the Admin filters the Users page by status "Inactive"
    Then the Users table should list only the Inactive M4 client

  @TC_UI_MD4_11
  Scenario: Searching for a user that does not exist shows "No users found"
    When the Admin searches the Users page for "zzz999"
    Then the Users table should be empty with the message "No users found"
