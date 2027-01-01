@m4 @api
Feature: M4 Admin User Management and Dashboard API
  SRS 6.2 (Dashboard), 6.6 (User Management), 4.2 and 4.8.
  Each scenario creates its own uniquely named clients / plants so it does not depend on
  data created by other modules, and removes plants and sales it created afterwards.

  Background:
    Given the M4 Admin is authenticated via API

  @smoke @TC_API_MD4_01
  Scenario: Dashboard summary with a valid Admin token returns 200 with category, plant, sales and user counts
    When the M4 Admin requests the dashboard summary via API
    Then the M4 API response status should be 200
    And the M4 API response should have success true and message "Dashboard summary retrieved successfully"
    And the dashboard summary should contain the category, plant, sales and user counts

  @TC_API_MD4_02
  Scenario: Dashboard summary without a token is rejected with 401 "Authentication required"
    When the dashboard summary is requested via API without a token
    Then the M4 API response status should be 401
    And the M4 API response should have success false and message "Authentication required"
    And the M4 API response should not contain data

  @TC_API_MD4_03
  Scenario: Dashboard summary with a Client token is rejected with 403
    When the dashboard summary is requested via API with the seeded Client token
    Then the M4 API response status should be 403
    And the M4 API response should have success false and message "You do not have permission to access this resource"
    And the M4 API response should not contain data

  @TC_API_MD4_04
  Scenario: Dashboard lowStock counts plants with quantity 0 and 4 but not 5 or 20
    Given the M4 dashboard summary has been recorded
    And M4 test plants exist with quantities 0, 4, 5 and 20
    When the M4 Admin requests the dashboard summary via API
    Then the M4 API response status should be 200
    And the dashboard "plants.total" should have increased by 4
    And the dashboard "plants.lowStock" should have increased by 2

  @smoke @TC_API_MD4_05
  Scenario: User list without parameters returns Client accounts only, newest first, 10 per page
    Given M4 test clients exist: one Active and one Inactive
    When the M4 Admin requests the user list via API with query ""
    Then the M4 API response status should be 200
    And the M4 API response should have success true and message "Users retrieved successfully"
    And the M4 user list should include both M4 test clients and not the "admin" account
    And every M4 listed user should be a CLIENT with all fields and a UTC registeredAt
    And the M4 user list should be page 1 of size 10 sorted newest registered first

  @TC_API_MD4_06
  Scenario: User search is a partial, case-insensitive match
    Given M4 test clients exist: one Active and one Inactive
    When the M4 Admin searches users via API with the upper-case partial name of the Active client
    Then the M4 API response status should be 200
    And the M4 user list should contain only the Active M4 client

  @TC_API_MD4_07
  Scenario: status=INACTIVE returns only Inactive Client users
    Given M4 test clients exist: one Active and one Inactive
    When the M4 Admin requests the user list via API with query "status=INACTIVE&size=100"
    Then the M4 API response status should be 200
    And every M4 listed user should have status "INACTIVE"
    And the M4 user list should include the Inactive M4 client but not the Active M4 client

  @TC_API_MD4_08
  Scenario: sortDir=up is rejected with 400
    When the M4 Admin requests the user list via API with query "sortBy=username&sortDir=up"
    Then the M4 API response status should be 400
    And the M4 API response should have success false and message "Invalid sortDir value. Allowed: asc, desc"
    And the M4 API response should not contain data

  @TC_API_MD4_09
  Scenario: size=101 is rejected with 400
    When the M4 Admin requests the user list via API with query "size=101"
    Then the M4 API response status should be 400
    And the M4 API response should have success false and message "Size must be between 1 and 100"
    And the M4 API response should not contain data

  @TC_API_MD4_10
  Scenario: A page after the last page returns 200 with an empty list
    When the M4 Admin requests the user list via API with query "page=999"
    Then the M4 API response status should be 200
    And the M4 API response should have success true and message "Users retrieved successfully"
    And the M4 user list should be empty

  @TC_API_MD4_11
  Scenario: Deactivating an Active user returns 200 and the user becomes INACTIVE
    Given M4 test clients exist: one Active and one Inactive
    When the M4 Admin sends "deactivate" for the Active M4 client via API
    Then the M4 API response status should be 200
    And the M4 API response should have success true and message "User deactivated successfully."
    And the Active M4 client should now have status "INACTIVE"

  @TC_API_MD4_12
  Scenario: Deactivating an already Inactive user is rejected with 409
    Given M4 test clients exist: one Active and one Inactive
    When the M4 Admin sends "deactivate" for the Inactive M4 client via API
    Then the M4 API response status should be 409
    And the M4 API response should have success false and message "User is already inactive"

  @TC_API_MD4_13
  Scenario: Activating an Inactive user returns 200 and the user becomes ACTIVE
    Given M4 test clients exist: one Active and one Inactive
    When the M4 Admin sends "activate" for the Inactive M4 client via API
    Then the M4 API response status should be 200
    And the M4 API response should have success true and message "User activated successfully."
    And the Inactive M4 client should now have status "ACTIVE"

  @TC_API_MD4_14
  Scenario: Deactivating the Admin account id is rejected with 404 "User not found"
    When the M4 Admin sends "deactivate" for the Admin account id via API
    Then the M4 API response status should be 404
    And the M4 API response should have success false and message "User not found"
    And the Admin account should still be able to log in via API

  @TC_API_MD4_15 @known-bug
  Scenario: A Client token issued before deactivation is rejected with 401 after deactivation
    Given M4 test clients exist: one Active and one Inactive
    And the Active M4 client has logged in via API
    And the Active M4 client can read its own account via API
    When the M4 Admin sends "deactivate" for the Active M4 client via API
    And the Active M4 client reads its own account via API with the old token
    Then the M4 API response status should be 401
    And the M4 API response should have success false and message "Your account is inactive. Please contact support."
