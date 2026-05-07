package com.example.mockserver;

import io.vertx.core.json.JsonObject;

import java.util.HashMap;
import java.util.Map;

public class RouteConfig {
    private String id;
    private String path;
    private String method;
    private int statusCode;
    private String responseBody;
    private Map<String, String> headers;

    public RouteConfig() {
        this.method = "GET";
        this.statusCode = 200;
        this.responseBody = "{}";
        this.headers = new HashMap<>();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public int getStatusCode() {
        return statusCode;
    }

    public void setStatusCode(int statusCode) {
        this.statusCode = statusCode;
    }

    public String getResponseBody() {
        return responseBody;
    }

    public void setResponseBody(String responseBody) {
        this.responseBody = responseBody;
    }

    public Map<String, String> getHeaders() {
        return headers;
    }

    public void setHeaders(Map<String, String> headers) {
        this.headers = headers;
    }

    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        json.put("id", id);
        json.put("path", path);
        json.put("method", method);
        json.put("statusCode", statusCode);
        json.put("responseBody", responseBody);
        
        if (headers != null && !headers.isEmpty()) {
            JsonObject headersJson = new JsonObject();
            headers.forEach(headersJson::put);
            json.put("headers", headersJson);
        }
        return json;
    }
}