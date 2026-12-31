@m6 @ui
Feature: M6 Client Plant Catalog UI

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
