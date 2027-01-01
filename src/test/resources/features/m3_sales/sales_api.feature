@m3 @api
Feature: M3 Admin Sales Management API

  Background:
    Given I am authenticated as Admin via API

  @smoke @TC_API_MD3_01
  Scenario: Create a sale, reduce stock and calculate total price from unit price
    Given a sales plant "Aloe Vera" with price 12.50 and stock 10
    When I POST a sale of quantity 3 for the sales plant
    Then the API response status should be 201
    And the sale response should show customer "Admin" unit price 12.50 quantity 3 and total 37.50
    And the sales plant stock should be 7
    And the new sale should appear in the sales list

  @TC_API_MD3_02
  Scenario: Reject a sale quantity above the available stock
    Given a sales plant "Aloe Vera" with price 12.50 and stock 7
    When I POST a sale of quantity 8 for the sales plant
    Then the API response status should be 400
    And the API response should have success false and message "Validation failed"
    And the API response field error for "quantity" should be "Only 7 items available in stock"
    And no sale should be created and the sales plant stock should be unchanged

  @TC_API_MD3_03
  Scenario: Reject a sale of an out-of-stock plant
    Given a sales plant "Cactus" with price 5.00 and stock 0
    When I POST a sale of quantity 1 for the sales plant
    Then the API response status should be 409
    And the API response should have success false and message "This plant is out of stock"
    And no sale should be created and the sales plant stock should be unchanged

  @TC_API_MD3_04
  Scenario: Reject a sale quantity of 0
    Given a sales plant "Aloe Vera" with price 12.50 and stock 10
    When I POST a sale of quantity 0 for the sales plant
    Then the API response status should be 400
    And the API response should have success false and message "Validation failed"
    And the API response field error for "quantity" should be "Quantity must be greater than 0"
    And no sale should be created and the sales plant stock should be unchanged

  @TC_API_MD3_05
  Scenario: Reject a decimal sale quantity
    Given a sales plant "Aloe Vera" with price 12.50 and stock 10
    When I POST a sale of quantity 1.5 for the sales plant
    Then the API response status should be 400
    And the API response should have success false and message "Validation failed"
    And the API response field error for "quantity" should be "Quantity must be a whole number"
    And no sale should be created and the sales plant stock should be unchanged

  @TC_API_MD3_06
  Scenario: Reject a sale request without plantId
    When I POST a sale of quantity 1 without a plantId
    Then the API response status should be 400
    And the API response should have success false and message "Validation failed"
    And the API response field error for "plantId" should be "Plant is required"
    And the total number of sales should be unchanged

  @TC_API_MD3_07 @known-bug @BUG_M3_001
  Scenario: Reject a sale for a plant ID that does not exist
    When I POST a sale of quantity 1 for plant ID 99999
    Then the API response status should be 404
    And the API response should have success false and message "Plant not found"
    And the total number of sales should be unchanged

  @TC_API_MD3_08
  Scenario: Sales list defaults to 10 records per page, newest sold date first, in UTC
    Given at least 11 sales exist
    When I GET the sales list with query ""
    Then the API response status should be 200
    And page 1 and page 2 of the sales list should be continuous, newest first and in UTC

  @TC_API_MD3_09
  Scenario: Searching "admin" returns only sales created by Admin
    Given an Admin sale and a Client purchase exist for a sales plant
    Then searching sales for "admin" should return only "ADMIN" sales including the seeded one

  @TC_API_MD3_10
  Scenario: Filtering by customer type Client returns only Client purchases
    Given an Admin sale and a Client purchase exist for a sales plant
    Then filtering sales by customer type "CLIENT" should return only "CLIENT" sales including the seeded one

  @TC_API_MD3_11
  Scenario: Reject a sold date range where soldFrom is after soldTo
    When I GET the sales list with query "soldFrom=2026-11-20&soldTo=2026-11-10"
    Then the API response status should be 400
    And the API response should have success false and message "soldFrom must be on or before soldTo"

  @TC_API_MD3_12
  Scenario: Deleting a sale returns the sold quantity to stock
    Given a sales plant "Aloe Vera" with price 12.50 and stock 10
    And an Admin sale of quantity 3 exists for the sales plant
    When I DELETE the seeded sale
    Then the API response status should be 200
    And the API response should have success true and message "Sale deleted successfully"
    And the deleted sale should be absent and the response should omit data
    And the sales plant stock should be 10

  @TC_API_MD3_13
  Scenario: Deleting a sale that does not exist returns Sale not found
    When I DELETE sale ID 99999
    Then the API response status should be 404
    And the API response should have success false and message "Sale not found"

  @TC_API_MD3_14
  Scenario: An existing sale keeps its unit price after the plant price changes
    Given a sales plant "Aloe Vera" with price 12.50 and stock 10
    And an Admin sale of quantity 3 exists for the sales plant
    When I PUT the sales plant price to 20.00
    Then the API response status should be 200
    And the API response should have success true and message "Plant updated successfully"
    And the updated plant price should be 20.00
    And the seeded sale should still show unit price 12.50 and total 37.50

  @TC_API_MD3_15
  Scenario: Admin sales API returns 403 for a Client token
    Given I am authenticated as a Client user via API
    And a sales plant "Aloe Vera" with price 12.50 and stock 10
    When I POST a sale of quantity 1 for the sales plant using the Client token
    Then the API response status should be 403
    And the API response should have success false and message "You do not have permission to access this resource"
    And no sale should be created and the sales plant stock should be unchanged

  @TC_API_MD3_16
  Scenario: In-stock plant list excludes zero stock and is sorted by name
    Given sales plants "Bonsai" stock 5, "Cactus" stock 0, "Aloe Vera" stock 10 and "Fern" stock 1
    When I GET the in-stock plants
    Then the API response status should be 200
    And only in-stock plants should be listed in name order with quantities unchanged

  # SRS v2.2 section 4.9. Needs database access (see SalesDbSeeder), otherwise skipped.
  @db @TC_API_MD3_17
  Scenario: Sold date filter uses Sri Lanka calendar days
    Given a sale of the sales plant was made at "2026-11-25T19:00:00Z"
    Then filtering sales from "2026-11-26" to "2026-11-26" should include that sale with a UTC sold date
    And filtering sales from "2026-11-25" to "2026-11-25" should not include that sale
