@m6 @api
Feature: M6 Client Plant Catalog and Purchase API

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

  @TC_API_MD6_03
  Scenario: Public catalog shows only In Stock status without revealing exact quantity when stock is 5
    Given a seeded M6 plant exists with prefix "Aloe Stock" price 12.50 and stock quantity 5
    When a Guest searches the public plant catalog for the seeded M6 plant
    Then the API response status should be 200
    And the API response should have success true and message "Plants retrieved successfully"
    And the searched plant should show stockStatus "IN_STOCK", stockLabel "In Stock", canBuy true, and hidden availableQuantity

  @TC_API_MD6_04
  Scenario: Public catalog ignores an invalid bearer token and handles the request as a Guest
    Given at least 1 plants exist in the catalog
    When a request is sent to the public plant catalog with invalid token "invalid.token.value"
    Then the API response status should be 200
    And the API response should have success true and message "Plants retrieved successfully"
    And the public catalog response should return normal catalog data

  @TC_API_MD6_05
  Scenario: Guest views details of an existing plant with category path, 2-decimal price, and stock status
    Given a seeded M6 plant exists with prefix "Boston Fern" price 15.00 and stock quantity 10
    When a Guest requests public plant details for the seeded M6 plant
    Then the API response status should be 200
    And the API response should have success true and message "Plant retrieved successfully"
    And the plant details response should match the seeded M6 plant with price 15.00, stockStatus "IN_STOCK", stockLabel "In Stock", hidden availableQuantity, and canBuy true

  @TC_API_MD6_06
  Scenario: Public plant details API returns 404 when the plant ID does not exist
    When a Guest requests public plant details for unknown plant ID 99999
    Then the API response status should be 404
    And the API response should have success false and message "Plant not found"

  @TC_API_MD6_07
  Scenario: Logged-in Client retrieves Buy Plant page data with unit price and exact available stock
    Given I am authenticated as Client via API
    And a seeded M6 plant exists with prefix "Aloe BuyInfo" price 12.50 and stock quantity 10
    When the Client requests buy-info for the seeded M6 plant
    Then the API response status should be 200
    And the API response should have success true and message "Purchase details retrieved successfully"
    And the buy-info response should match the seeded M6 plant with unitPrice 12.50, availableStock 10, and outOfStock false

  @TC_API_MD6_08 @known-bug @BUG_M6_001
  Scenario: Client purchases a plant via API, total price is calculated, and stock is reduced
    Given I am authenticated as Client via API
    And a seeded M6 plant exists with prefix "Aloe Buy" price 12.50 and stock quantity 4
    When the Client purchases quantity 2 of the seeded M6 plant via API
    Then the API response status should be 201
    And the API response should have success true and message "Purchase completed successfully."
    And the purchase response should have quantity 2, unitPrice 12.50, totalPrice 25.00, and a UTC ISO 8601 purchaseDate
    And the public plant details for the seeded M6 plant should now show stockStatus "LOW_STOCK", stockLabel "Only 2 left", availableQuantity 2, and canBuy true

  @TC_API_MD6_09
  Scenario: Purchase API rejects a quantity above available stock with 400 and leaves stock unchanged
    Given I am authenticated as Client via API
    And a seeded M6 plant exists with prefix "Aloe Over" price 12.50 and stock quantity 2
    When the Client purchases quantity 3 of the seeded M6 plant via API
    Then the API response status should be 400
    And the API response should have success false and message "Validation failed"
    And the M6 API validation error for field "quantity" should be "Only 2 items available in stock"
    And the buy-info API for the seeded M6 plant should still report availableStock 2

  @TC_API_MD6_10
  Scenario: Purchase API rejects an out-of-stock plant with 409 Conflict
    Given I am authenticated as Client via API
    And a seeded M6 plant exists with prefix "Cactus Zero" price 9.50 and stock quantity 0
    When the Client purchases quantity 1 of the seeded M6 plant via API
    Then the API response status should be 409
    And the API response should have success false and message "This plant is out of stock"

  @TC_API_MD6_11
  Scenario: Purchase API rejects quantity 0 with 400 validation error
    Given I am authenticated as Client via API
    And a seeded M6 plant exists with prefix "Aloe ZeroQty" price 12.50 and stock quantity 5
    When the Client purchases quantity 0 of the seeded M6 plant via API
    Then the API response status should be 400
    And the API response should have success false and message "Validation failed"
    And the M6 API validation error for field "quantity" should be "Quantity must be greater than 0"

  @TC_API_MD6_12
  Scenario: Purchase API rejects an unknown plant ID with Plant not found validation error
    Given I am authenticated as Client via API
    When the Client purchases quantity 1 of unknown plant ID 99999 via API
    Then the API response status should be 400
    And the API response should have success false and message "Validation failed"
    And the M6 API validation error for field "plantId" should be "Plant not found"

  @TC_API_MD6_13
  Scenario: Purchase API returns 401 Unauthorized when called without a token
    Given a seeded M6 plant exists with prefix "Aloe NoAuth" price 12.50 and stock quantity 5
    When an unauthenticated user purchases quantity 1 of the seeded M6 plant via API
    Then the API response status should be 401
    And the API response should have success false and message "Authentication required"

  @TC_API_MD6_14
  Scenario: Purchase API returns 403 Forbidden when called with an Admin token
    Given a seeded M6 plant exists with prefix "Aloe AdminTry" price 12.50 and stock quantity 5
    When an Admin attempts to purchase quantity 1 of the seeded M6 plant via the Client purchase API
    Then the API response status should be 403
    And the API response should have success false and message "You do not have permission to access this resource"

  @TC_API_MD6_15 @known-bug @BUG_M6_002
  Scenario: My Purchases API returns only the logged-in Client's own purchases sorted newest first
    Given Client A has 2 completed purchases and Client B has 1 completed purchase via API
    When Client A requests their My Purchases list with default parameters
    Then the API response status should be 200
    And the API response should have success true and message "Purchases retrieved successfully"
    And the My Purchases API response should contain only Client A's purchases sorted newest first with valid fields

  @TC_API_MD6_16
  Scenario: Public catalog shows Out of Stock status with canBuy false and hidden quantity when stock is 0
    Given a seeded M6 plant exists with prefix "Cactus OOS" price 10.00 and stock quantity 0
    When a Guest searches the public plant catalog for the seeded M6 plant
    Then the API response status should be 200
    And the API response should have success true and message "Plants retrieved successfully"
    And the searched plant should show stockStatus "OUT_OF_STOCK", stockLabel "Out of Stock", canBuy false, and hidden availableQuantity

  @TC_API_MD6_17
  Scenario: Purchase API rejects a decimal quantity with 400 and leaves stock unchanged
    Given I am authenticated as Client via API
    And a seeded M6 plant exists with prefix "Aloe DecQty" price 12.50 and stock quantity 5
    When the Client purchases decimal quantity 1.5 of the seeded M6 plant via API
    Then the API response status should be 400
    And the API response should have success false and message "Validation failed"
    And the M6 API validation error for field "quantity" should be "Quantity must be a whole number"
    And the buy-info API for the seeded M6 plant should still report availableStock 5
