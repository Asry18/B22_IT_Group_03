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

  @TC_UI_MD4_12 @known-bug
  Scenario: Clicking Cancel on the deactivate prompt makes no change
    When the Admin searches the Users page for the M4 test clients
    And the Admin clicks "Deactivate" for the Active M4 client
    Then the M4 confirmation prompt should say "Are you sure you want to deactivate" the Active M4 client
    When the Admin clicks "Cancel" in the M4 confirmation prompt
    Then the Active M4 client should show a "green" "Active" badge and a "Deactivate" action
    And no M4 success message should be shown
    And after reloading, the Active M4 client should still be "Active"

  @TC_UI_MD4_13
  Scenario: Confirming the prompt deactivates an Active user
    When the Admin searches the Users page for the M4 test clients
    And the Admin clicks "Deactivate" for the Active M4 client
    Then the M4 confirmation prompt should say "Are you sure you want to deactivate" the Active M4 client
    When the Admin clicks "Deactivate" in the M4 confirmation prompt
    Then the M4 page message should be "User deactivated successfully."
    And the Active M4 client should show a "grey" "Inactive" badge and an "Activate" action

  @TC_UI_MD4_14
  Scenario: Activate works without a confirmation prompt
    When the Admin searches the Users page for the M4 test clients
    And the Admin clicks "Activate" for the Inactive M4 client
    Then no M4 confirmation prompt should be shown
    And the M4 page message should be "User activated successfully."
    And the Inactive M4 client should show a "green" "Active" badge and a "Deactivate" action

  @TC_UI_MD4_15 @known-bug
  Scenario: A logged-in Client is logged out with the inactive message after deactivation
    Given the Active M4 client is logged into the Client App in a second browser
    When the Admin searches the Users page for the M4 test clients
    And the Admin clicks "Deactivate" for the Active M4 client
    And the Admin clicks "Deactivate" in the M4 confirmation prompt
    Then the Active M4 client should show a "grey" "Inactive" badge and an "Activate" action
    When the M4 Client reloads the page
    Then the M4 Client should be on "/client/login" with the message "Your account is inactive. Please contact support."
