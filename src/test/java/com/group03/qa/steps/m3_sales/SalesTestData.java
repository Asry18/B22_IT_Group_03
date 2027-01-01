package com.group03.qa.steps.m3_sales;

import com.fasterxml.jackson.databind.JsonNode;
import com.group03.qa.api.AuthClient;
import com.group03.qa.api.ClientCatalogApiClient;
import com.group03.qa.api.PlantApiClient;
import com.group03.qa.api.SalesApiClient;
import com.group03.qa.config.ConfigManager;
import com.group03.qa.context.TestContext;
import com.microsoft.playwright.APIResponse;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Per-scenario M3 test data, shared by the sales API and UI steps through PicoContainer.
 * Every plant it creates is removed, together with its sales, after the scenario.
 */
public class SalesTestData {

    private final TestContext ctx;

    Plant plant;
    long saleId;
    String soldDate;
    final List<Long> seededSaleIds = new ArrayList<>();
    final List<Plant> plants = new ArrayList<>();
    private Long totalSalesBefore;

    record Plant(long id, long categoryId, String name, int stock) {
    }

    public SalesTestData(TestContext ctx) {
        this.ctx = ctx;
    }

    SalesApiClient sales() {
        return new SalesApiClient(ctx.api);
    }

    PlantApiClient plantApi() {
        return new PlantApiClient(ctx.api);
    }

    String adminToken() {
        if (ctx.adminToken == null) {
            ctx.adminToken = new AuthClient(ctx.api)
                    .loginAdmin(ConfigManager.adminUser(), ConfigManager.adminPass());
        }
        return ctx.adminToken;
    }

    Plant createPlant(String prefix, BigDecimal price, int stock) {
        // Plant names are limited to 25 characters and must be unique
        String name = prefix + " " + ThreadLocalRandom.current().nextInt(100000, 1000000);
        long categoryId = plantApi().getFirstSubCategoryId(adminToken());
        APIResponse response = plantApi().createPlant(
                Map.of("name", name, "price", price, "quantity", stock, "categoryId", categoryId),
                adminToken());
        assertEquals(201, response.status(), "Failed to seed plant: " + response.text());

        plant = new Plant(data(response).path("id").asLong(), categoryId, name, stock);
        plants.add(plant);
        Plant created = plant;
        ctx.addCleanup(() -> remove(created));
        if (totalSalesBefore == null) {
            totalSalesBefore = totalSales();
        }
        return plant;
    }

    private void remove(Plant target) {
        for (JsonNode sale : salesFor(target)) {
            sales().deleteSale(sale.path("id").asLong(), adminToken());
        }
        plantApi().deletePlant(target.id(), adminToken());
    }

    long adminSale(int quantity) {
        APIResponse response = sales().createSale(
                Map.of("plantId", plant.id(), "quantity", quantity), adminToken());
        assertEquals(201, response.status(), "Failed to seed sale: " + response.text());
        return remember(data(response).path("id").asLong(), data(response).path("soldDate").asText());
    }

    long clientPurchase(int quantity) {
        ctx.clientToken = new AuthClient(ctx.api)
                .loginClient(ConfigManager.clientUser(), ConfigManager.clientPass());
        APIResponse response = new ClientCatalogApiClient(ctx.api)
                .createPurchase(plant.id(), quantity, ctx.clientToken);
        assertEquals(201, response.status(), "Failed to seed purchase: " + response.text());
        return remember(data(response).path("id").asLong(), data(response).path("purchaseDate").asText());
    }

    private long remember(long id, String date) {
        saleId = id;
        soldDate = date;
        seededSaleIds.add(id);
        return id;
    }

    List<JsonNode> salesFor(Plant target) {
        APIResponse response = sales().searchSales(target.name(), adminToken());
        assertEquals(200, response.status(), "Sales search failed: " + response.text());
        List<JsonNode> result = new ArrayList<>();
        data(response).path("content").forEach(result::add);
        return result;
    }

    int stockOf(Plant target) {
        APIResponse response = plantApi().getPlant(target.id(), adminToken());
        assertEquals(200, response.status(), "Failed to read plant: " + response.text());
        return data(response).path("quantity").asInt();
    }

    long totalSales() {
        APIResponse response = sales().listSales("size=1", adminToken());
        assertEquals(200, response.status(), "Failed to list sales: " + response.text());
        return data(response).path("totalElements").asLong();
    }

    void rememberTotalSales() {
        totalSalesBefore = totalSales();
    }

    long totalSalesBefore() {
        return totalSalesBefore;
    }

    static JsonNode data(APIResponse response) {
        return PlantApiClient.parseJson(response).path("data");
    }
}
