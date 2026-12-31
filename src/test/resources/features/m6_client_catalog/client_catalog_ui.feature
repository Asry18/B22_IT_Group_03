@m6 @ui
Feature: M6 Client Plant Catalog, Details, Buy Plant, and My Purchases UI

  @smoke @TC_UI_MD6_01
  Scenario: Catalog displays 12 plants per page sorted by Name ascending with card details and paginates to page 2
    Given at least 13 plants exist in the catalog
    When a Guest opens the Plant Catalog page
    Then the catalog page 1 should display 12 plant cards sorted by Name ascending with icon, details link, category path, two-decimal price, stock badge, and Buy button
    And the catalog summary should show page 1 of 12 plants
    When the Guest clicks page 2 in the catalog pagination
    Then the catalog page 2 should display the remaining plants with a matching summary

  @TC_UI_MD6_02
  Scenario: Plant with stock 4 displays orange Only 4 left badge and enabled Buy button in the catalog
    Given a catalog test plant exists with prefix "AAA Aloe" price 12.50 and stock quantity 4
    When a Guest opens the Plant Catalog page
    Then the catalog test plant should show an orange "Only 4 left" stock badge and an enabled Buy button

  @TC_UI_MD6_03
  Scenario: Filtering catalog by a main category lists all its sub-category plants and hides other categories
    Given two temporary main categories with sub-categories and plants exist for catalog filtering
    When a Guest opens the Plant Catalog page
    Then the catalog category dropdown should start with "All categories" and group the first main category with its sub-categories
    When the Guest filters the catalog by the first main category
    Then plants from all sub-categories of the first main category should be visible and the other main category plant should be hidden

  @TC_UI_MD6_04
  Scenario: Guest sorts the catalog by Price descending with two-decimal prices
    Given three catalog plants exist with prices 9985.00, 9990.50, and 9995.00
    When a Guest opens the Plant Catalog page
    And the Guest sorts the catalog by "Price (high to low)"
    Then the catalog plants should be ordered from highest to lowest price with two decimal places

  @TC_UI_MD6_05
  Scenario: Plant Details page displays plant info and Back to Catalog preserves catalog state
    Given a catalog test plant exists with prefix "AAA Fern" price 15.00 and stock quantity 10
    When a Guest opens the Plant Catalog page and searches for the catalog test plant
    And the Guest clicks the catalog test plant name to open Plant Details
    Then the Plant Details page should display the plant name, category path, price "15.00", green "In Stock" badge, enabled Buy button, and matching tab title
    When the Guest clicks Back to Catalog on Plant Details
    Then the browser should return to the Plant Catalog preserving the previous search query

  @TC_UI_MD6_06
  Scenario: Plant Details page shows Plant not found when plant ID does not exist
    When a Guest navigates directly to Plant Details for unknown plant ID 99999
    Then the Plant Details page should display "Plant not found"

  @TC_UI_MD6_07
  Scenario: Guest clicking Buy is redirected to Client login and returned to Buy Plant page after login
    Given a catalog test plant exists with prefix "AAA AloeBuy" price 12.50 and stock quantity 5
    When a Guest opens the Plant Catalog page and clicks Buy on the catalog test plant
    Then the Guest should be redirected to the Client login page with a returnTo parameter for that plant's Buy page
    When the Guest logs in with valid Client credentials on the redirected login page
    Then the Client should be returned to the Buy Plant page for the catalog test plant

  @TC_UI_MD6_08 @known-bug @BUG_M6_006
  Scenario: Buy Plant page defaults Quantity to 1 and recalculates Total Price automatically
    Given a Client is logged into the Client App
    And a catalog test plant exists with prefix "Aloe Calc" price 12.50 and stock quantity 10
    When the Client opens the Buy Plant page for the catalog test plant
    Then the Buy Plant page should show the plant name, unit price "12.50", available stock "10", default quantity "1", and total price "12.50"
    When the Client changes the Buy Plant quantity to "3"
    Then the Buy Plant total price should automatically update to "37.50"
    When the Client changes the Buy Plant quantity to "10"
    Then the Buy Plant total price should automatically update to "125.00"

  @TC_UI_MD6_09 @known-bug @BUG_M6_001
  Scenario: Client completes a purchase, redirects to My Purchases, reduces stock, and records Admin sale
    Given a Client is logged into the Client App
    And a catalog test plant exists with prefix "Aloe Order" price 12.50 and stock quantity 10
    When the Client opens the Buy Plant page for the catalog test plant
    And the Client enters quantity "2" and clicks Confirm Purchase
    Then the Client should be redirected to My Purchases with success message "Purchase completed successfully."
    And My Purchases should list the catalog test plant with quantity "2", unit price "12.50", and total price "25.00"
    And the catalog test plant stock should be reduced to 8 and Admin Sales should list the sale for customer "user"

  @TC_UI_MD6_10
  Scenario: Quantity above available stock is rejected on Buy Plant page and leaves stock unchanged
    Given a Client is logged into the Client App
    And a catalog test plant exists with prefix "Aloe MaxQty" price 12.50 and stock quantity 2
    When the Client opens the Buy Plant page for the catalog test plant
    And the Client enters quantity "3" and clicks Confirm Purchase
    Then the Buy Plant page should display quantity error "Only 2 items available in stock"
    And the Client should remain on the Buy Plant page with stock unchanged at 2 and no sale created

  @TC_UI_MD6_11 @known-bug @BUG_M6_004
  Scenario: Quantity 0 displays red validation message on Buy Plant page without creating a purchase
    Given a Client is logged into the Client App
    And a catalog test plant exists with prefix "Aloe Zero" price 12.50 and stock quantity 5
    When the Client opens the Buy Plant page for the catalog test plant
    And the Client enters quantity "0" and clicks Confirm Purchase
    Then the Buy Plant page should display red quantity error "Quantity must be greater than 0"
    And the Client should remain on the Buy Plant page with stock unchanged at 5 and no sale created

  @TC_UI_MD6_12
  Scenario: Buy Plant page for an out-of-stock plant shows yellow banner and disables Confirm Purchase
    Given a Client is logged into the Client App
    And a catalog test plant exists with prefix "Cactus OOS" price 10.00 and stock quantity 0
    When the Client opens the Buy Plant page for the catalog test plant
    Then the Buy Plant page should display yellow banner "This plant is out of stock" and disable Confirm Purchase

  @TC_UI_MD6_13
  Scenario: Buy Plant page shows Plant not found and Back to Catalog button when plant ID does not exist
    Given a Client is logged into the Client App
    When the Client navigates directly to the Buy Plant page for unknown plant ID 99999
    Then the Buy Plant page should display "Plant not found" instead of the buy card with a "Back to Catalog" button

  @TC_UI_MD6_14 @known-bug @BUG_M6_002 @BUG_M6_003
  Scenario: My Purchases lists only the logged-in Client's purchases newest first without Edit or Cancel actions
    Given Client A has 3 purchases and Client B has 1 purchase, and Client A is logged into the Client App
    When the Client opens the My Purchases page
    Then My Purchases should list only Client A's purchases newest first in Sri Lanka time with valid columns, header highlight, no Edit or Cancel actions, and valid summary

  @TC_UI_MD6_15 @known-bug @BUG_M6_002
  Scenario: My Purchases shows empty state message and Browse plants button for a Client with no purchases
    Given a fresh Client with no purchases is logged into the Client App
    When the Client opens the My Purchases page
    Then My Purchases should display "You have not made any purchases yet." and a Browse plants button that opens the Plant Catalog

  @TC_UI_MD6_16 @known-bug @BUG_M6_005
  Scenario: Out-of-stock plant displays red Out of Stock badge and disabled Buy button in the catalog
    Given a catalog test plant exists with prefix "AAA OOS" price 10.00 and stock quantity 0
    When a Guest opens the Plant Catalog page
    Then the catalog test plant should show a red "Out of Stock" stock badge and a disabled Buy button
