package com.godalgo.solver;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

public class Main {
    public static void main(String[] args) {
        String mode = "bridge";
        String facelets = null;
        String python = "pypy3";
        int port = 8080;

        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--mode" -> mode = args[++i];
                case "--facelets" -> facelets = args[++i];
                case "--python" -> python = args[++i];
                case "--port" -> port = Integer.parseInt(args[++i]);
                default -> {
                }
            }
        }

        if ("server".equalsIgnoreCase(mode)) {
            startGodApiServer(port, python);
            return;
        }

        if (facelets == null) {
            throw new IllegalArgumentException("--facelets is required.");
        }

        SolveResult result;
        if ("native".equalsIgnoreCase(mode)) {
            KorfOptimalSolver solver = new KorfOptimalSolver(
                    new NativeCoordinateCodec(),
                    new NativeMoveTables(),
                    new NativePatternDatabases(),
                    20
            );
            result = solver.solve(facelets);
        } else {
            RubikOptimalBridgeSolver bridge = new RubikOptimalBridgeSolver(python);
            result = bridge.solve(facelets);
        }

        System.out.println("Algorithm: " + result.algorithmName());
        System.out.println("Optimal: " + result.optimal());
        System.out.println("Move count: " + result.moveCount());
        System.out.println("Moves: " + (result.moves().isBlank() ? "(already solved)" : result.moves()));
        System.out.println("Time(ms): " + result.elapsedMs());
    }

    private static void startGodApiServer(int port, String pythonCmd) {
        try {
            RubikOptimalBridgeSolver bridge = new RubikOptimalBridgeSolver(pythonCmd);
            HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

            server.createContext("/health", exchange -> {
                if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                    writeCorsOk(exchange);
                    return;
                }
                writeJson(exchange, 200, "{\"status\":\"ok\",\"service\":\"java-god-api\"}");
            });

            server.createContext("/solve/god", exchange -> {
                if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                    writeCorsOk(exchange);
                    return;
                }
                if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                    writeJson(exchange, 405, "{\"error\":\"Method not allowed\"}");
                    return;
                }

                String body = readBody(exchange);
                String facelets = extractFacelets(body);
                if (facelets == null) {
                    writeJson(exchange, 400, "{\"error\":\"Missing facelets in JSON body\"}");
                    return;
                }

                try {
                    SolveResult result = bridge.solve(facelets);
                    String response = "{"
                            + "\"algorithm\":\"god\"," 
                            + "\"optimal\":" + result.optimal() + ","
                            + "\"moves\":\"" + escapeJson(result.moves()) + "\"," 
                            + "\"moveCount\":" + result.moveCount() + ","
                            + "\"elapsedMs\":" + result.elapsedMs()
                            + "}";
                    writeJson(exchange, 200, response);
                } catch (Exception ex) {
                    writeJson(exchange, 500, "{\"error\":\"" + escapeJson(ex.getMessage()) + "\"}");
                }
            });

            server.setExecutor(null);
            server.start();
            System.out.println("Java God API running on http://127.0.0.1:" + port);
            System.out.println("Endpoints: GET /health, POST /solve/god");
        } catch (IOException ioException) {
            throw new RuntimeException("Failed to start Java God API server", ioException);
        }
    }

    private static String readBody(HttpExchange exchange) throws IOException {
        InputStream in = exchange.getRequestBody();
        return new String(in.readAllBytes(), StandardCharsets.UTF_8);
    }

    private static String extractFacelets(String body) {
        if (body == null) {
            return null;
        }
        String marker = "\"facelets\"";
        int key = body.indexOf(marker);
        if (key < 0) {
            return null;
        }
        int firstQuote = body.indexOf('"', key + marker.length());
        if (firstQuote < 0) {
            return null;
        }
        int secondQuote = body.indexOf('"', firstQuote + 1);
        if (secondQuote < 0) {
            return null;
        }
        return body.substring(firstQuote + 1, secondQuote).trim().toUpperCase();
    }

    private static void writeCorsOk(HttpExchange exchange) throws IOException {
        exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().add("Access-Control-Allow-Methods", "POST, GET, OPTIONS");
        exchange.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type");
        exchange.sendResponseHeaders(204, -1);
        exchange.close();
    }

    private static void writeJson(HttpExchange exchange, int status, String body) throws IOException {
        byte[] out = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
        exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().add("Access-Control-Allow-Methods", "POST, GET, OPTIONS");
        exchange.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type");
        exchange.sendResponseHeaders(status, out.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(out);
        }
    }

    private static String escapeJson(String text) {
        if (text == null) {
            return "";
        }
        return text
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", " ")
                .replace("\r", " ");
    }
}
