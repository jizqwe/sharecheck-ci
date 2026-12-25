package dev.sharecheck;

import com.google.gson.Gson;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;

public final class App {
    private static final Gson JSON = new Gson();

    static HttpServer create(int port) throws IOException {
        var server = HttpServer.create(new InetSocketAddress(port), 32);
        server.createContext("/", App::handle);
        return server;
    }

    private static void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            String path = exchange.getRequestURI().getPath();
            if (!"GET".equals(exchange.getRequestMethod())) {
                exchange.getResponseHeaders().set("Allow", "GET");
                reply(exchange, 405, Map.of("error", "GET required"));
            } else if ("/health".equals(path)) {
                reply(exchange, 200, Map.of("status", "ok"));
            } else if (path.startsWith("/split/")) {
                String[] parts = path.split("/", -1);
                try {
                    if (parts.length != 4) throw new IllegalArgumentException();
                    reply(exchange, 200, Bill.split(Long.parseLong(parts[2]), Integer.parseInt(parts[3])));
                } catch (IllegalArgumentException ex) {
                    reply(exchange, 400, Map.of("error", "Expected /split/{positive cents}/{1..100}"));
                }
            } else {
                reply(exchange, 404, Map.of("error", "Unknown route"));
            }
        }
    }

    private static void reply(HttpExchange exchange, int code, Object data) throws IOException {
        byte[] body = JSON.toJson(data).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(code, body.length);
        exchange.getResponseBody().write(body);
    }

    public static void main(String[] args) throws IOException {
        create(8080).start();
    }
}
