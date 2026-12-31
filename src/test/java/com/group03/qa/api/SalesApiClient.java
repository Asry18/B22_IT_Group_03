package com.group03.qa.api;

import com.microsoft.playwright.APIRequestContext;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.options.RequestOptions;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Playwright APIRequestContext client for Module M3 (Admin Sales Management).
 */
public class SalesApiClient {

    private final APIRequestContext api;

    public SalesApiClient(APIRequestContext api) {
        this.api = api;
    }

    public APIResponse createSale(Map<String, Object> payload, String token) {
        return api.post("/api/admin/sales", authOptions(token).setData(payload));
    }

    public APIResponse listSales(String queryString, String token) {
        String path = (queryString == null || queryString.isBlank())
                ? "/api/admin/sales"
                : "/api/admin/sales?" + queryString;
        return api.get(path, authOptions(token));
    }

    public APIResponse searchSales(String term, String token) {
        return listSales("size=100&search=" + URLEncoder.encode(term, StandardCharsets.UTF_8), token);
    }

    public APIResponse deleteSale(long saleId, String token) {
        return api.delete("/api/admin/sales/" + saleId, authOptions(token));
    }

    public APIResponse listInStockPlants(String token) {
        return api.get("/api/admin/plants/in-stock", authOptions(token));
    }

    private RequestOptions authOptions(String token) {
        return RequestOptions.create().setHeader("Authorization", "Bearer " + token);
    }
}
