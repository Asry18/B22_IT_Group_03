@m3 @ui
Feature: M3 Admin Sales Management UI

  # Written against SRS v2.2. The qa-training-app.jar used so far contains APIs only, so
  # /admin pages return 404; selectors must be verified against a release with the UI.

  Background:
    Given Admin is logged into the Admin App

  @smoke @TC_UI_MD3_01
  Scenario: Sales list shows the required columns, formats and actions, newest first
    Given three sales with different totals exist
    And a Client purchase of quantity 1 exists for the sales plant
    When Admin opens the Sales list page
    Then the sales table should display exactly the columns "Plant, Quantity, Total price, Sold date, Customer, Actions"
    And the seeded sales should be listed newest first, each with a Delete action
    And the sold dates should be shown in Sri Lanka time
    And Admin sales should show an "Admin" badge and the Client purchase the username
    And the Sell Plant button should be visible

  @TC_UI_MD3_02
  Scenario: "No sales found" is displayed when no sale matches the search
    Given three sales with different totals exist
    When Admin opens the Sales list page
    And Admin searches sales for "zzzzz"
    Then the sales page should show the text "No sales found"

  @TC_UI_MD3_03
  Scenario: Search sales by partial, case-insensitive plant name
    Given an Admin sale and a Client purchase exist for a sales plant
    When Admin opens the Sales list page
    And Admin searches sales for "ALOE"
    Then every listed sale should match "aloe" and include the seeded plant

  @TC_UI_MD3_04
  Scenario: Searching "admin" lists the sales created in the Admin App
    Given an Admin sale and a Client purchase exist for a sales plant
    When Admin opens the Sales list page
    And Admin searches sales for "admin"
    Then every listed sale should have an Admin customer

  @TC_UI_MD3_05
  Scenario: Customer type filter works for All, Admin and Client
    Given an Admin sale and a Client purchase exist for a sales plant
    When Admin opens the Sales list page
    Then the customer type filter should default to "All"
    When Admin selects customer type "Admin"
    Then every listed sale should have an Admin customer
    When Admin selects customer type "Client"
    Then every listed sale should have a Client customer

  # Needs database access (see SalesDbSeeder), otherwise skipped.
  @db @TC_UI_MD3_06
  Scenario: Sold date filter includes both dates, using Sri Lanka calendar days
    Given sales of one plant were made at:
      | 2026-11-09T06:00:00Z | excluded |
      | 2026-11-10T06:00:00Z | included |
      | 2026-11-10T19:00:00Z | included |
      | 2026-11-11T06:00:00Z | included |
      | 2026-11-12T06:00:00Z | excluded |
    When Admin opens the Sales list page
    And Admin searches sales for the sales plant
    And Admin filters sales from "2026-11-10" to "2026-11-11"
    Then only the included sales should be listed, with Sri Lanka sold dates

  @TC_UI_MD3_07
  Scenario: A message is shown when the From date is after the To date
    Given three sales with different totals exist
    When Admin opens the Sales list page
    And Admin enters a reversed date range from "2026-11-20" to "2026-11-10"
    Then the Sold to field should show the error
      """
      "Sold to" must be on or after "Sold from"
      """
    And the sales results should be unchanged

  @TC_UI_MD3_08
  Scenario: Sort sales by Total price in both directions
    Given three sales with different totals exist
    When Admin opens the Sales list page
    And Admin sorts sales by Total price
    Then the total prices should be in ascending order
    When Admin sorts sales by Total price
    Then the total prices should be in descending order

  @TC_UI_MD3_09
  Scenario: Sell Plant dropdown lists only in-stock plants as "Name (Stock: X)"
    Given sales plants "Bonsai" stock 2, "Cactus" stock 0 and "Aloe Vera" stock 10
    When Admin opens the Sell Plant page
    Then the plant dropdown should list only in-stock plants sorted by name with their stock

  @TC_UI_MD3_10
  Scenario: Sell a plant, reduce stock and record the sale with customer Admin
    Given a sales plant "Aloe Vera" with price 12.50 and stock 10
    When Admin opens the Sell Plant page
    And Admin enters quantity "3" for the sales plant
    Then the sale summary should read "Unit price 12.50 × 3 = Total 37.50"
    When Admin clicks Sell
    Then Admin should be redirected to the sales list with "Sale completed successfully"
    And the listed sale for the sales plant should show quantity 3, total "37.50" and customer "Admin"
    And the Plant Management page should show stock 7 for the sales plant

  @TC_UI_MD3_11
  Scenario: A quantity above the available stock is rejected
    Given a sales plant "Bonsai" with price 8.00 and stock 2
    When Admin opens the Sell Plant page
    And Admin sells quantity "3" of the sales plant
    Then the sales page should show the text "Only 2 items available in stock"
    And Admin should remain on the Sell Plant page
    And no sale should be created and the sales plant stock should be unchanged

  @TC_UI_MD3_12
  Scenario: Quantity messages for an empty value and for 0
    Given a sales plant "Aloe Vera" with price 12.50 and stock 10
    When Admin opens the Sell Plant page
    And Admin sells quantity "" of the sales plant
    Then the sale quantity error should be "Quantity is required"
    When Admin sells quantity "0" of the sales plant
    Then the sale quantity error should be "Quantity must be greater than 0"
    And no sale should be created and the sales plant stock should be unchanged

  @TC_UI_MD3_13
  Scenario: Plant is required and Cancel returns to the sales list
    When Admin opens the Sell Plant page
    And Admin submits quantity "1" without selecting a plant
    Then the sale plant error should be "Plant is required"
    And the total number of sales should be unchanged
    When Admin clicks Cancel on the Sell Plant page
    Then Admin should be on the sales list page

  @TC_UI_MD3_14
  Scenario: Deleting a sale asks for confirmation and restores stock
    Given a sales plant "Aloe Vera" with price 12.50 and stock 10
    And an Admin sale of quantity 3 exists for the sales plant
    When Admin opens the Sales list page
    And Admin clicks Delete on the sale of the sales plant
    Then the confirmation dialog should ask to return 3 of the sales plant sold to "Admin"
    When Admin confirms the deletion
    Then the sales page should show the text "Sale deleted successfully"
    And the sales plant should not be listed in the sales table
    And the Plant Management page should show stock 10 for the sales plant

  @TC_UI_MD3_15 @known-bug
  Scenario: Deleting a Client sale removes it from the Client's My Purchases
    Given a sales plant "Aloe Vera" with price 12.50 and stock 10
    And a Client purchase of quantity 2 exists for the sales plant
    And the Client sees the sales plant in My Purchases
    When Admin opens the Sales list page
    And Admin deletes the sale of the sales plant and confirms
    Then the Client's My Purchases page should not list the sales plant
    And the Plant Management page should show stock 10 for the sales plant
