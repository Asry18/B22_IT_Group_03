package com.group03.qa.steps.m3_sales;

import com.group03.qa.config.ConfigManager;
import com.group03.qa.context.TestContext;
import com.group03.qa.pages.m2_plants.PlantListPage;
import com.group03.qa.pages.m3_sales.SalesListPage;
import com.group03.qa.pages.m3_sales.SellPlantPage;
import com.group03.qa.pages.m6_client_catalog.ClientLoginPage;
import com.group03.qa.pages.m6_client_catalog.MyPurchasesPage;
import com.microsoft.playwright.Locator;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Cucumber Step Definitions for Module M3 Admin Sales Management UI tests.
 */
public class SalesUiSteps {

    /** Page date format from SRS v2.2 section 2.5, e.g. "01 Jan 2027, 09:42". */
    private static final DateTimeFormatter PAGE_DATE = DateTimeFormatter
            .ofPattern("dd MMM yyyy, HH:mm", Locale.ENGLISH)
            .withZone(ZoneId.of("Asia/Colombo"));

    private final List<String> includedDates = new ArrayList<>();
    private List<String> rowsBefore;

    private final TestContext ctx;
    private final SalesTestData data;

    public SalesUiSteps(TestContext ctx, SalesTestData data) {
        this.ctx = ctx;
        this.data = data;
    }

    private SalesListPage salesList() {
        return new SalesListPage(ctx.page);
    }

    private SellPlantPage sellPlant() {
        return new SellPlantPage(ctx.page);
    }

    // ---------- Test data ----------

    @Given("three sales with different totals exist")
    public void seedThreeSales() {
        for (String price : List.of("10.00", "30.00", "20.00")) {
            data.createPlant("Sale Test", new BigDecimal(price), 5);
            data.adminSale(1);
        }
    }

    @Given("sales plants {string} stock {int}, {string} stock {int} and {string} stock {int}")
    public void seedThreePlants(String n1, int s1, String n2, int s2, String n3, int s3) {
        BigDecimal price = new BigDecimal("5.00");
        data.createPlant(n1, price, s1);
        data.createPlant(n2, price, s2);
        data.createPlant(n3, price, s3);
    }

    // ---------- Actions ----------

    @When("Admin opens the Sales list page")
    public void openSalesList() {
        salesList().open();
    }

    @When("Admin opens the Sell Plant page")
    public void openSellPlant() {
        data.rememberTotalSales();
        sellPlant().open();
    }

    @When("Admin searches sales for {string}")
    public void search(String term) {
        salesList().search(term);
    }

    @When("Admin selects customer type {string}")
    public void selectCustomerType(String label) {
        salesList().selectCustomerType(label);
    }

    @When("Admin filters sales from {string} to {string}")
    public void filterByDate(String from, String to) {
        salesList().filterByDate(from, to);
    }

    @Given("sales of one plant were made at:")
    public void seedBackDatedSales(DataTable table) {
        SalesDbSeeder.requireDatabaseAccess();
        data.createPlant("Aloe Vera", new BigDecimal("12.50"), table.height());
        for (List<String> row : table.asLists()) {
            Instant soldAt = Instant.parse(row.get(0));
            SalesDbSeeder.setSoldAt(data.adminSale(1), soldAt);
            if ("included".equals(row.get(1))) {
                includedDates.add(PAGE_DATE.format(soldAt));
            }
        }
    }

    @When("Admin searches sales for the sales plant")
    public void searchSeededPlant() {
        salesList().search(data.plant.name());
    }

    @When("Admin enters a reversed date range from {string} to {string}")
    public void enterReversedRange(String from, String to) {
        rowsBefore = salesList().getRowTexts();
        salesList().enterReversedDateRange(from, to);
    }

    @When("Admin sorts sales by Total price")
    public void sortByTotal() {
        salesList().sortByTotalPrice();
    }

    @When("Admin sells quantity {string} of the sales plant")
    public void sell(String quantity) {
        sellPlant().selectPlant(label(data.plant.name(), data.plant.stock()));
        sellPlant().fillQuantity(quantity);
        sellPlant().submit();
    }

    @When("Admin submits quantity {string} without selecting a plant")
    public void sellWithoutPlant(String quantity) {
        // Nothing has been seeded here, so the total sales count was taken when the page opened
        sellPlant().fillQuantity(quantity);
        sellPlant().submit();
    }

    @When("Admin clicks Cancel on the Sell Plant page")
    public void cancelSale() {
        sellPlant().cancel();
    }

    @When("Admin deletes the sale of the sales plant and confirms")
    public void deleteSale() {
        salesList().clickDelete(data.plant.name());
        salesList().confirmDelete();
    }

    @When("Admin clicks Delete on the sale of the sales plant")
    public void clickDelete() {
        salesList().clickDelete(data.plant.name());
    }

    @When("Admin confirms the deletion")
    public void confirmDeletion() {
        salesList().confirmDelete();
    }

    @When("Admin enters quantity {string} for the sales plant")
    public void enterQuantity(String quantity) {
        sellPlant().selectPlant(label(data.plant.name(), data.plant.stock()));
        sellPlant().fillQuantity(quantity);
    }

    @When("Admin clicks Sell")
    public void clickSell() {
        sellPlant().submit();
    }

    // ---------- Assertions ----------

    @Then("the sale summary should read {string}")
    public void verifySummary(String text) {
        assertThat(sellPlant().summaryLine()).hasText(text);
    }

    @Then("the sales table should display exactly the columns {string}")
    public void verifyColumns(String expected) {
        // Sortable headers may carry an arrow, so only letters and spaces are compared
        List<String> headers = salesList().getColumnHeaders().stream()
                .map(h -> h.replaceAll("[^A-Za-z ]", "").trim())
                .toList();
        assertEquals(List.of(expected.split(", ")), headers);
    }

    @Then("the sold dates should be shown in Sri Lanka time")
    public void verifySoldDateFormat() {
        List<String> dates = salesList().getSoldDates();
        assertTrue(dates.stream().allMatch(d -> d.matches("\\d{1,2} [A-Z][a-z]{2} \\d{4}, \\d{2}:\\d{2}")),
                "Unexpected sold date format: " + dates);
        assertTrue(dates.contains(PAGE_DATE.format(Instant.parse(data.soldDate))),
                "Sold date of the latest sale is not shown in Sri Lanka time: " + dates);
    }

    @Then("Admin sales should show an {string} badge and the Client purchase the username")
    public void verifyCustomers(String badge) {
        // The first seeded plants have Admin sales only; the last one also has the Client purchase
        assertThat(salesList().adminBadge(data.plants.get(0).name())).hasText(badge);
        assertTrue(salesList().getCustomers().contains(ConfigManager.clientUser()),
                "Client username not listed: " + salesList().getCustomers());
    }

    @Then("the seeded sales should be listed newest first, each with a Delete action")
    public void verifyNewestFirst() {
        List<String> listed = salesList().getPlantNames();
        int previous = -1;
        for (int i = data.plants.size() - 1; i >= 0; i--) {
            String name = data.plants.get(i).name();
            int index = listed.indexOf(name);
            assertTrue(index > previous, "Sales are not listed newest first: " + listed);
            assertTrue(salesList().hasDeleteAction(name), "No Delete action for " + name);
            previous = index;
        }
    }

    @Then("the Sell Plant button should be visible")
    public void verifySellButton() {
        assertTrue(salesList().isSellPlantButtonVisible());
    }

    @Then("the sales page should show the text {string}")
    public void verifyText(String text) {
        assertThat(ctx.page.getByText(text).first()).isVisible();
    }

    @Then("every listed sale should match {string} and include the seeded plant")
    public void verifyMatches(String term) {
        List<String> names = salesList().getPlantNames();
        List<String> customers = salesList().getCustomers();
        assertTrue(names.contains(data.plant.name()), "Seeded plant not listed: " + names);
        for (int i = 0; i < names.size(); i++) {
            assertTrue((names.get(i) + " " + customers.get(i)).toLowerCase().contains(term),
                    "Row does not match '" + term + "': " + names.get(i) + " / " + customers.get(i));
        }
    }

    @Then("every listed sale should have an Admin customer")
    public void verifyAdminCustomers() {
        List<String> customers = salesList().getCustomers();
        assertFalse(customers.isEmpty(), "No sales listed");
        assertTrue(customers.stream().allMatch("Admin"::equals), "Non-Admin sale listed: " + customers);
    }

    @Then("every listed sale should have a Client customer")
    public void verifyClientCustomers() {
        List<String> customers = salesList().getCustomers();
        assertFalse(customers.isEmpty(), "No sales listed");
        assertTrue(customers.stream().noneMatch("Admin"::equals), "Admin sale listed: " + customers);
    }

    @Then("the customer type filter should default to {string}")
    public void verifyDefaultFilter(String label) {
        assertEquals(label, salesList().getSelectedCustomerType());
    }

    @Then("only the included sales should be listed, with Sri Lanka sold dates")
    public void verifyDateRange() {
        List<String> expected = includedDates.stream().sorted().toList();
        assertEquals(expected, salesList().getSoldDates().stream().sorted().toList());
    }

    @Then("the Sold to field should show the error")
    public void verifySoldToError(String message) {
        assertThat(salesList().soldToError()).hasText(message.trim());
    }

    @Then("the sales results should be unchanged")
    public void verifyResultsKept() {
        assertEquals(rowsBefore, salesList().getRowTexts());
    }

    @Then("the total prices should be in ascending order")
    public void verifyAscending() {
        List<BigDecimal> totals = totals();
        assertEquals(totals.stream().sorted().toList(), totals);
    }

    @Then("the total prices should be in descending order")
    public void verifyDescending() {
        List<BigDecimal> totals = totals();
        assertEquals(totals.stream().sorted(Comparator.reverseOrder()).toList(), totals);
    }

    @Then("the plant dropdown should list only in-stock plants sorted by name with their stock")
    public void verifyDropdown() {
        List<String> options = sellPlant().getPlantOptions();
        for (SalesTestData.Plant plant : data.plants) {
            assertEquals(plant.stock() > 0, options.contains(label(plant.name(), plant.stock())),
                    "Wrong dropdown listing for " + plant.name() + ": " + options);
        }
        assertTrue(options.stream().allMatch(o -> o.matches(".+ \\(Stock: [1-9]\\d*\\)")),
                "Unexpected option format or zero stock: " + options);
        List<String> names = options.stream().map(o -> o.substring(0, o.lastIndexOf(" (Stock:"))).toList();
        assertEquals(names.stream().sorted(String.CASE_INSENSITIVE_ORDER).toList(), names);
    }

    @Then("Admin should be redirected to the sales list with {string}")
    public void verifyRedirect(String message) {
        verifyOnSalesList();
        verifyText(message);
        salesList().waitForTableLoaded();
    }

    @Then("Admin should be on the sales list page")
    public void verifyOnSalesList() {
        ctx.page.waitForURL(url -> url.endsWith("/admin/sales") || url.contains("/admin/sales?"));
    }

    @Then("the listed sale for the sales plant should show quantity {int}, total {string} and customer {string}")
    public void verifyRow(int quantity, String total, String customer) {
        assertEquals(String.valueOf(quantity), salesList().getRowQuantity(data.plant.name()));
        assertEquals(total, salesList().getRowTotal(data.plant.name()));
        assertEquals(customer, salesList().getRowCustomer(data.plant.name()));
    }

    @Then("the sales plant should not be listed in the sales table")
    public void verifyRowGone() {
        assertThat(salesList().rowForPlant(data.plant.name())).hasCount(0);
    }

    @Then("the Plant Management page should show stock {int} for the sales plant")
    public void verifyStockOnPlantPage(int stock) {
        PlantListPage plants = new PlantListPage(ctx.page);
        plants.open();
        plants.search(data.plant.name());
        assertEquals(String.valueOf(stock), plants.getQuantityForPlant(data.plant.name()));
    }

    @Then("Admin should remain on the Sell Plant page")
    public void verifyStillOnSellPlant() {
        assertTrue(ctx.page.url().endsWith("/admin/sales/new"), "Unexpected URL: " + ctx.page.url());
    }

    @Then("the sale quantity error should be {string}")
    public void verifyQuantityError(String message) {
        Locator error = sellPlant().quantityError();
        assertThat(error).hasText(message);
    }

    @Then("the sale plant error should be {string}")
    public void verifyPlantError(String message) {
        assertThat(sellPlant().plantError()).hasText(message);
    }

    @Then("the confirmation dialog should ask to return {int} of the sales plant sold to {string}")
    public void verifyDialog(int quantity, String customer) {
        assertThat(salesList().confirmMessage()).hasText(
                "Are you sure you want to delete the sale of " + quantity + " × \"" + data.plant.name()
                        + "\" to " + customer + "? The quantity will be returned to stock.");
        assertThat(salesList().confirmCancelButton()).hasText("Cancel");
        assertThat(salesList().confirmDeleteButton()).hasText("Delete");
    }

    @Given("the Client sees the sales plant in My Purchases")
    public void verifyInMyPurchases() {
        new ClientLoginPage(ctx.page).loginAsDefaultClient();
        MyPurchasesPage purchases = new MyPurchasesPage(ctx.page);
        purchases.open();
        assertThat(purchases.rowForPlant(data.plant.name())).hasCount(1);
    }

    @Then("the Client's My Purchases page should not list the sales plant")
    public void verifyNotInMyPurchases() {
        MyPurchasesPage purchases = new MyPurchasesPage(ctx.page);
        purchases.open();
        assertEquals(0, purchases.rowForPlant(data.plant.name()).count(),
                "Deleted sale is still listed in My Purchases");
    }

    private List<BigDecimal> totals() {
        return salesList().getTotalTexts().stream()
                .map(t -> new BigDecimal(t.replaceAll("[^0-9.]", "")))
                .toList();
    }

    private static String label(String name, int stock) {
        return name + " (Stock: " + stock + ")";
    }
}
