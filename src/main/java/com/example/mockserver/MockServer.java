package com.example.mockserver;

import io.vertx.core.AbstractVerticle;
import io.vertx.core.Promise;
import io.vertx.core.http.HttpServer;
import io.vertx.core.http.HttpServerResponse;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.Router;
import io.vertx.ext.web.RoutingContext;
import io.vertx.ext.web.handler.BodyHandler;
import io.vertx.ext.web.handler.CorsHandler;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class MockServer extends AbstractVerticle {

    private final Map<Integer, HttpServer> servers = new ConcurrentHashMap<>();
    private final Map<Integer, List<RouteConfig>> routeConfigs = new ConcurrentHashMap<>();
    private Router apiRouter;

    @Override
    public void start(Promise<Void> startPromise) {
        apiRouter = Router.router(vertx);
        apiRouter.route().handler(BodyHandler.create());
        
        apiRouter.route().handler(CorsHandler.create("*")
                .allowedMethod(io.vertx.core.http.HttpMethod.GET)
                .allowedMethod(io.vertx.core.http.HttpMethod.POST)
                .allowedMethod(io.vertx.core.http.HttpMethod.PUT)
                .allowedMethod(io.vertx.core.http.HttpMethod.DELETE)
                .allowedHeader("Content-Type")
                .allowedHeader("Access-Control-Allow-Origin"));

        setupApiRoutes();

        vertx.createHttpServer()
                .requestHandler(apiRouter)
                .listen(8080, ar -> {
                    if (ar.succeeded()) {
                        System.out.println("API Server started on port 8080");
                        startPromise.complete();
                    } else {
                        startPromise.fail(ar.cause());
                    }
                });
    }

    private void setupApiRoutes() {
        apiRouter.get("/api/ports").handler(this::getAllPorts);
        apiRouter.post("/api/ports").handler(this::createPort);
        apiRouter.delete("/api/ports/:port").handler(this::deletePort);

        apiRouter.get("/api/ports/:port/routes").handler(this::getRoutes);
        apiRouter.post("/api/ports/:port/routes").handler(this::createRoute);
        apiRouter.put("/api/ports/:port/routes/:id").handler(this::updateRoute);
        apiRouter.delete("/api/ports/:port/routes/:id").handler(this::deleteRoute);

        apiRouter.post("/api/export").handler(this::exportConfig);
        apiRouter.post("/api/import").handler(this::importConfig);

        apiRouter.get("/").handler(this::serveIndex);
    }

    private void serveIndex(RoutingContext ctx) {
        ctx.response().sendFile("web/index.html");
    }

    private void getAllPorts(RoutingContext ctx) {
        JsonArray ports = new JsonArray();
        servers.keySet().forEach(port -> {
            JsonObject portObj = new JsonObject();
            portObj.put("port", port);
            portObj.put("routes", routeConfigs.getOrDefault(port, Collections.emptyList()).stream()
                    .map(RouteConfig::toJson)
                    .toList());
            ports.add(portObj);
        });
        ctx.response().putHeader("Content-Type", "application/json").end(ports.encode());
    }

    private void createPort(RoutingContext ctx) {
        JsonObject body = ctx.getBodyAsJson();
        int port = body.getInteger("port");
        
        if (servers.containsKey(port)) {
            ctx.response().setStatusCode(400).end("{\"error\":\"Port already exists\"}");
            return;
        }

        Router router = Router.router(vertx);
        
        router.route().handler(CorsHandler.create("*")
                .allowedMethod(io.vertx.core.http.HttpMethod.GET)
                .allowedMethod(io.vertx.core.http.HttpMethod.POST)
                .allowedMethod(io.vertx.core.http.HttpMethod.PUT)
                .allowedMethod(io.vertx.core.http.HttpMethod.DELETE)
                .allowedHeader("*"));

        router.route().handler(ctx1 -> {
            String path = ctx1.request().path();
            List<RouteConfig> routes = routeConfigs.getOrDefault(port, Collections.emptyList());
            
            Optional<RouteConfig> matchedRoute = routes.stream()
                    .filter(r -> r.getPath().equals(path))
                    .filter(r -> r.getMethod().equals(ctx1.request().method().name()))
                    .findFirst();

            if (matchedRoute.isPresent()) {
                RouteConfig route = matchedRoute.get();
                HttpServerResponse response = ctx1.response();
                response.setStatusCode(route.getStatusCode());
                
                if (route.getHeaders() != null) {
                    route.getHeaders().forEach(response::putHeader);
                }
                response.end(route.getResponseBody());
            } else {
                ctx1.response().setStatusCode(404).end("{\"error\":\"Route not found\"}");
            }
        });

        vertx.createHttpServer()
                .requestHandler(router)
                .listen(port, ar -> {
                    if (ar.succeeded()) {
                        servers.put(port, ar.result());
                        routeConfigs.put(port, new ArrayList<>());
                        ctx.response().setStatusCode(201).end("{\"port\":" + port + "}");
                        System.out.println("Server started on port " + port);
                    } else {
                        ctx.response().setStatusCode(500).end("{\"error\":\"Failed to start server\"}");
                    }
                });
    }

    private void deletePort(RoutingContext ctx) {
        int port = Integer.parseInt(ctx.pathParam("port"));
        HttpServer server = servers.get(port);
        
        if (server != null) {
            server.close(ar -> {
                servers.remove(port);
                routeConfigs.remove(port);
                ctx.response().setStatusCode(204).end();
                System.out.println("Server stopped on port " + port);
            });
        } else {
            ctx.response().setStatusCode(404).end("{\"error\":\"Port not found\"}");
        }
    }

    private void getRoutes(RoutingContext ctx) {
        int port = Integer.parseInt(ctx.pathParam("port"));
        List<RouteConfig> routes = routeConfigs.getOrDefault(port, Collections.emptyList());
        JsonArray result = new JsonArray();
        routes.forEach(r -> result.add(r.toJson()));
        ctx.response().putHeader("Content-Type", "application/json").end(result.encode());
    }

    private void createRoute(RoutingContext ctx) {
        int port = Integer.parseInt(ctx.pathParam("port"));
        JsonObject body = ctx.getBodyAsJson();
        
        if (!servers.containsKey(port)) {
            ctx.response().setStatusCode(404).end("{\"error\":\"Port not found\"}");
            return;
        }

        RouteConfig route = new RouteConfig();
        route.setId(UUID.randomUUID().toString());
        route.setPath(body.getString("path"));
        route.setMethod(body.getString("method", "GET"));
        route.setStatusCode(body.getInteger("statusCode", 200));
        route.setResponseBody(body.getString("responseBody", "{}"));
        
        JsonObject headers = body.getJsonObject("headers");
        if (headers != null) {
            Map<String, String> headerMap = new HashMap<>();
            headers.forEach(entry -> headerMap.put(entry.getKey(), entry.getValue().toString()));
            route.setHeaders(headerMap);
        }

        routeConfigs.get(port).add(route);
        ctx.response().setStatusCode(201).end(route.toJson().encode());
        System.out.println("Route added: " + route.getPath() + " on port " + port);
    }

    private void updateRoute(RoutingContext ctx) {
        int port = Integer.parseInt(ctx.pathParam("port"));
        String id = ctx.pathParam("id");
        JsonObject body = ctx.getBodyAsJson();
        
        if (!servers.containsKey(port)) {
            ctx.response().setStatusCode(404).end("{\"error\":\"Port not found\"}");
            return;
        }

        List<RouteConfig> routes = routeConfigs.get(port);
        Optional<RouteConfig> found = routes.stream().filter(r -> r.getId().equals(id)).findFirst();
        
        if (found.isPresent()) {
            RouteConfig route = found.get();
            if (body.containsKey("path")) route.setPath(body.getString("path"));
            if (body.containsKey("method")) route.setMethod(body.getString("method"));
            if (body.containsKey("statusCode")) route.setStatusCode(body.getInteger("statusCode"));
            if (body.containsKey("responseBody")) route.setResponseBody(body.getString("responseBody"));
            
            JsonObject headers = body.getJsonObject("headers");
            if (headers != null) {
                Map<String, String> headerMap = new HashMap<>();
                headers.forEach(entry -> headerMap.put(entry.getKey(), entry.getValue().toString()));
                route.setHeaders(headerMap);
            }
            
            ctx.response().end(route.toJson().encode());
            System.out.println("Route updated: " + route.getPath() + " on port " + port);
        } else {
            ctx.response().setStatusCode(404).end("{\"error\":\"Route not found\"}");
        }
    }

    private void deleteRoute(RoutingContext ctx) {
        int port = Integer.parseInt(ctx.pathParam("port"));
        String id = ctx.pathParam("id");
        
        if (!servers.containsKey(port)) {
            ctx.response().setStatusCode(404).end("{\"error\":\"Port not found\"}");
            return;
        }

        List<RouteConfig> routes = routeConfigs.get(port);
        boolean removed = routes.removeIf(r -> r.getId().equals(id));
        
        if (removed) {
            ctx.response().setStatusCode(204).end();
            System.out.println("Route deleted: " + id + " on port " + port);
        } else {
            ctx.response().setStatusCode(404).end("{\"error\":\"Route not found\"}");
        }
    }

    private void exportConfig(RoutingContext ctx) {
        JsonObject config = new JsonObject();
        JsonArray portsArray = new JsonArray();
        
        servers.keySet().forEach(port -> {
            JsonObject portObj = new JsonObject();
            portObj.put("port", port);
            
            JsonArray routesArray = new JsonArray();
            routeConfigs.getOrDefault(port, Collections.emptyList()).forEach(route -> {
                routesArray.add(route.toJson());
            });
            portObj.put("routes", routesArray);
            portsArray.add(portObj);
        });
        
        config.put("version", "1.0");
        config.put("exportTime", new Date().toString());
        config.put("ports", portsArray);
        
        ctx.response()
            .putHeader("Content-Type", "application/json")
            .putHeader("Content-Disposition", "attachment; filename=mock-server-config.json")
            .end(config.encodePrettily());
        
        System.out.println("Configuration exported");
    }

    private void importConfig(RoutingContext ctx) {
        try {
            JsonObject config = ctx.getBodyAsJson();
            
            if (config == null || !config.containsKey("ports")) {
                ctx.response().setStatusCode(400).end("{\"error\":\"Invalid configuration file\"}");
                return;
            }
            
            JsonArray portsArray = config.getJsonArray("ports");
            int importedPorts = 0;
            int importedRoutes = 0;
            
            for (int i = 0; i < portsArray.size(); i++) {
                JsonObject portObj = portsArray.getJsonObject(i);
                int port = portObj.getInteger("port");
                
                if (servers.containsKey(port)) {
                    continue;
                }
                
                List<RouteConfig> portRoutes = new ArrayList<>();
                
                JsonArray routesArray = portObj.getJsonArray("routes");
                if (routesArray != null) {
                    for (int j = 0; j < routesArray.size(); j++) {
                        JsonObject routeObj = routesArray.getJsonObject(j);
                        
                        RouteConfig route = new RouteConfig();
                        route.setId(UUID.randomUUID().toString());
                        route.setPath(routeObj.getString("path"));
                        route.setMethod(routeObj.getString("method", "GET"));
                        route.setStatusCode(routeObj.getInteger("statusCode", 200));
                        route.setResponseBody(routeObj.getString("responseBody", "{}"));
                        
                        JsonObject headers = routeObj.getJsonObject("headers");
                        if (headers != null) {
                            Map<String, String> headerMap = new HashMap<>();
                            headers.forEach(entry -> headerMap.put(entry.getKey(), entry.getValue().toString()));
                            route.setHeaders(headerMap);
                        }
                        
                        portRoutes.add(route);
                        importedRoutes++;
                    }
                }
                
                routeConfigs.put(port, portRoutes);
                
                Router router = Router.router(vertx);
                router.route().handler(CorsHandler.create("*")
                        .allowedMethod(io.vertx.core.http.HttpMethod.GET)
                        .allowedMethod(io.vertx.core.http.HttpMethod.POST)
                        .allowedMethod(io.vertx.core.http.HttpMethod.PUT)
                        .allowedMethod(io.vertx.core.http.HttpMethod.DELETE)
                        .allowedHeader("*"));

                router.route().handler(ctx1 -> {
                    String path = ctx1.request().path();
                    String method = ctx1.request().method().name();
                    List<RouteConfig> routes = routeConfigs.getOrDefault(port, Collections.emptyList());
                    
                    Optional<RouteConfig> matchedRoute = routes.stream()
                            .filter(r -> r.getPath().equals(path))
                            .filter(r -> r.getMethod().equals(method))
                            .findFirst();

                    if (matchedRoute.isPresent()) {
                        RouteConfig route = matchedRoute.get();
                        HttpServerResponse response = ctx1.response();
                        response.setStatusCode(route.getStatusCode());
                        
                        if (route.getHeaders() != null) {
                            route.getHeaders().forEach(response::putHeader);
                        }
                        response.end(route.getResponseBody());
                    } else {
                        ctx1.response().setStatusCode(404).end("{\"error\":\"Route not found\"}");
                    }
                });

                final int finalPort = port;
                vertx.createHttpServer()
                        .requestHandler(router)
                        .listen(port, ar -> {
                            if (ar.succeeded()) {
                                servers.put(finalPort, ar.result());
                                System.out.println("Imported server started on port " + finalPort);
                            }
                        });
                
                importedPorts++;
            }
            
            JsonObject result = new JsonObject();
            result.put("success", true);
            result.put("importedPorts", importedPorts);
            result.put("importedRoutes", importedRoutes);
            
            ctx.response()
                .putHeader("Content-Type", "application/json")
                .end(result.encode());
            
            System.out.println("Configuration imported: " + importedPorts + " ports, " + importedRoutes + " routes");
            
        } catch (Exception e) {
            ctx.response().setStatusCode(500).end("{\"error\":\"Import failed: " + e.getMessage() + "\"}");
        }
    }

    public static void main(String[] args) {
        io.vertx.core.Vertx.vertx().deployVerticle(new MockServer());
    }
}