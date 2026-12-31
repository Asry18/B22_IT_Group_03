package com.group03.qa.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.microsoft.playwright.APIRequestContext;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.options.RequestOptions;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class CategoryApiClient {

    private static final String BASE = "/api/admin/categories";
    private final APIRequestContext api;

    public CategoryApiClient(APIRequestContext api) {
        this.api = api;
    }

    public APIResponse create(String name, Long parentId, String token) {
        return api.post(BASE, auth(token).setData(body(name, parentId)));
    }

    public APIResponse update(long id, String name, Long parentId, String token) {
        return api.put(BASE + "/" + id, auth(token).setData(body(name, parentId)));
    }

    public APIResponse get(long id, String token) {
        return api.get(BASE + "/" + id, auth(token));
    }
    private static RequestOptions auth(String token) {
        RequestOptions options = RequestOptions.create();
        if (token != null) {
            options.setHeader("Authorization", "Bearer " + token);
        }
        return options;
    }
}