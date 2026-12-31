package com.group03.qa.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.microsoft.playwright.APIRequestContext;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.options.RequestOptions;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/** HTTP calls for the Admin Category APIs. No assertions here. */
public class CategoryApiClient {

    private static final String PATH = "/api/admin/categories";
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private final APIRequestContext api;

    public CategoryApiClient(APIRequestContext api) {
        this.api = api;
    }

    // POST /api/admin/categories
    public APIResponse create(String name, Long parentId, String token) {
        // HashMap, because Map.of() does not allow a null parentId
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("parentId", parentId);
        return api.post(PATH, auth(token).setData(body));
    }

    // GET /api/admin/categories?search=...
    public APIResponse search(String name, String token) {
        return api.get(PATH, auth(token)
                .setQueryParam("search", name)
                .setQueryParam("size", 100));
    }

    // DELETE /api/admin/categories/{id}
    public APIResponse delete(long id, String token) {
        return api.delete(PATH + "/" + id, auth(token));
    }

    // GET /{id}
    public APIResponse get(long id, String token) {
        return api.get(PATH + "/" + id, auth(token));
    }

    // PUT /{id}
    public APIResponse update(long id, String name, Long parentId, String token) {
        return api.put(PATH + "/" + id, auth(token).setData(body(name, parentId)));
    }


    // GET ?page=&size=
    public APIResponse list(int page, int size, String token) {
        return api.get(PATH, auth(token)
                .setQueryParam("page", page)
                .setQueryParam("size", size));
    }

    // GET ?parentId=
    public APIResponse listChildren(long parentId, String token) {
        return api.get(PATH, auth(token)
                .setQueryParam("parentId", String.valueOf(parentId))
                .setQueryParam("size", 100));
    }

    public static JsonNode json(APIResponse response) {
        try {
            return MAPPER.readTree(response.text());
        } catch (IOException e) {
            throw new IllegalStateException("Response is not JSON: " + response.text(), e);
        }
    }

    private RequestOptions auth(String token) {
        RequestOptions options = RequestOptions.create();
        if (token != null) {
            options.setHeader("Authorization", "Bearer " + token);
        }
        return options;
    }

    private Map<String, Object> body(String name, Long parentId) {
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("parentId", parentId);
        return body;
    }
}