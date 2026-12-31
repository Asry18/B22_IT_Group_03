@m6 @api
Feature: M6 Client Plant Catalog API

  @smoke @TC_API_MD6_01
  Scenario: Guest searches the public catalog using a partial case-insensitive plant name
    Given a matching plant with prefix "Aloe Vera" and a non-matching plant with prefix "Rose" exist in the catalog
    When a Guest searches the public plant catalog with query "ALoE"
    Then the API response status should be 200
    And the API response should have success true and message "Plants retrieved successfully"
    And the public catalog response should include the matching plant and exclude the non-matching plant

  @TC_API_MD6_02
  Scenario: Guest views the public plant catalog with default page size sorted by name ascending
    Given at least 13 plants exist in the catalog
    When a Guest requests the public plant catalog with default parameters
    Then the API response status should be 200
    And the API response should have success true and message "Plants retrieved successfully"
    And the public catalog response should contain 12 plants sorted by name ascending on page 1 of size 12 with at least 13 total plants and at least 2 total pages
    And the public catalog response should contain no client-specific data
