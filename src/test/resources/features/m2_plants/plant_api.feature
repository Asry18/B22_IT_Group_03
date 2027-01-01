@m2 @api
Feature: M2 Admin Plant Management API

  Background:
    Given I am authenticated as Admin via API

  @smoke @TC_API_MD2_01
  Scenario: Create a valid plant with 1-decimal price and verify persistence
    When I POST a new plant with name prefix "QA Aloe" price 12.5 and quantity 10 in a valid sub-category
    Then the API response status should be 201
    And the API response should have success true and message "Plant created successfully"
    And the created plant should have price 12.50 quantity 10 and lowStock false
    And searching plants by the created name should return it with price 12.50 and quantity 10

  @TC_API_MD2_02
  Scenario: Create a plant with maximum boundary price 10000.00 and quantity 0
    When I POST a new plant with name prefix "QA Gold" price 10000.00 and quantity 0 in a valid sub-category
    Then the API response status should be 201
    And the API response should have success true and message "Plant created successfully"
    And the created plant should have price 10000.00 quantity 0 and lowStock true
    And searching plants by the created name should return it with price 10000.00 and quantity 0

  @TC_API_MD2_03
  Scenario: Reject POST plant with price above maximum boundary 10000.01
    When I POST a new plant with name prefix "QA Rich" price 10000.01 and quantity 1 in a valid sub-category
    Then the API response status should be 400
    And the API response should have success false and message "Validation failed"
    And the API response field error for "price" should be "Price cannot exceed 10000.00"
    And searching plants by the created name should return no results

  @TC_API_MD2_04 @known-bug @BUG_M2_001
  Scenario: Reject POST plant with zero price 0
    When I POST a new plant with name prefix "QA Free" price 0 and quantity 1 in a valid sub-category
    Then the API response status should be 400
    And the API response should have success false and message "Validation failed"
    And the API response field error for "price" should be "Price must be greater than 0"

  @TC_API_MD2_05
  Scenario: Reject POST plant with 3 decimal places in price 12.555
    When I POST a new plant with name prefix "QA ThreeDec" price 12.555 and quantity 1 in a valid sub-category
    Then the API response status should be 400
    And the API response should have success false and message "Validation failed"
    And the API response field error for "price" should be "Price can have at most 2 decimal places"

  @TC_API_MD2_06
  Scenario: Reject POST plant with negative quantity -1
    When I POST a new plant with name prefix "QA Neg" price 5 and quantity -1 in a valid sub-category
    Then the API response status should be 400
    And the API response should have success false and message "Validation failed"
    And the API response field error for "quantity" should be "Quantity cannot be negative"

  @TC_API_MD2_07
  Scenario: Reject POST plant with case-insensitive duplicate plant name
    Given a plant already exists with name prefix "QA Dup" price 12.5 and quantity 10
    When I POST a duplicate plant with the same name in uppercase price 5 and quantity 1
    Then the API response status should be 409
    And the API response should have success false and message "Validation failed"
    And the API response field error for "name" should be "Plant name already exists"

  @TC_API_MD2_08
  Scenario: Reject POST plant assigned to a main category instead of a sub-category
    When I POST a new plant with name prefix "QA MainCat" price 5 and quantity 1 in a main category
    Then the API response status should be 400
    And the API response should have success false and message "Validation failed"
    And the API response field error for "categoryId" should be "Category must be a sub-category"

  @TC_API_MD2_09
  Scenario: Reject POST plant with empty JSON body
    When I POST a new plant with an empty JSON body
    Then the API response status should be 400
    And the API response should have success false and message "Validation failed"
    And the API response field error for "name" should be "Plant name is required"
    And the API response field error for "price" should be "Price is required"
    And the API response field error for "quantity" should be "Quantity is required"
    And the API response field error for "categoryId" should be "Category is required"

  @TC_API_MD2_10
  Scenario: Filter GET plants by main category ID returns plants from all its sub-categories sorted by name ascending
    Given plants exist across two sub-categories of a main category and one plant under another main category
    When I GET plants filtered by the first main category ID
    Then the API response status should be 200
    And the API response should have success true and message "Plants retrieved successfully"
    And the paginated plant list should include both first-category plants in ascending name order and exclude the other-category plant

  @TC_API_MD2_11
  Scenario: Reject GET admin plants when called with a Client JWT token
    Given I am authenticated as a Client user via API
    When I GET admin plants using the Client token
    Then the API response status should be 403
    And the API response should have success false and message "You do not have permission to access this resource"

  @TC_API_MD2_12
  Scenario: Return 404 Not Found for GET plant with non-existent ID 99999
    When I GET plant by ID 99999
    Then the API response status should be 404
    And the API response should have success false and message "Plant not found"

  @TC_API_MD2_13
  Scenario: Update existing plant via PUT to price 15.75 and quantity 3 with lowStock true
    Given a plant already exists with name prefix "QA Edit" price 12.5 and quantity 10
    When I PUT an update to the created plant with price 15.75 and quantity 3
    Then the API response status should be 200
    And the API response should have success true and message "Plant updated successfully"
    And the created plant should have price 15.75 quantity 3 and lowStock true
    And getting the created plant by ID should return price 15.75 quantity 3 and lowStock true

  @TC_API_MD2_14
  Scenario: Delete an unused plant via DELETE and verify 404 on follow-up GET
    Given a plant already exists with name prefix "QA Temp" price 9.5 and quantity 5
    When I DELETE the created plant
    Then the API response status should be 200
    And the API response should have success true and message "Plant deleted successfully"
    And getting the created plant by ID should return 404 with message "Plant not found"

  @TC_API_MD2_15
  Scenario: Refuse DELETE plant when sales records exist and keep the plant intact
    Given a plant already exists with name prefix "QA Sold" price 12.5 and quantity 10
    And a sale of quantity 1 exists for the created plant
    When I DELETE the created plant
    Then the API response status should be 409
    And the API response should have success false and message "Plant cannot be deleted because it has sales records."
    And getting the created plant by ID should still return 200 with the created plant name

  @TC_API_MD2_16 @known-bug @BUG_M2_003
  Scenario: Pagination page 2 should return remaining plants without skipping the first record of page 2
    Given 3 plants exist under an isolated sub-category for pagination testing
    When I GET page 2 with size 2 for the pagination sub-category
    Then the API response status should be 200
    And the paginated response should contain 1 plant on page 2 out of 3 total elements

  @TC_API_MD2_17 @known-bug @BUG_M2_001
  Scenario: Reject PUT plant update with zero price 0
    Given a plant already exists with name prefix "QA PutZero" price 12.5 and quantity 5
    When I PUT an update to the created plant with price 0 and quantity 5
    Then the API response status should be 400
    And the API response should have success false and message "Validation failed"
    And the API response field error for "price" should be "Price must be greater than 0"
