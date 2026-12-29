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
