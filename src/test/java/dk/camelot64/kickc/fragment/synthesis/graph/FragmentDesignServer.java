package dk.camelot64.kickc.fragment.synthesis.graph;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import javax.json.Json;
import javax.json.JsonException;
import javax.json.JsonObject;
import javax.json.JsonString;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Optional local mode for the design guide. Only the generated page and trace API are exposed. */
public final class FragmentDesignServer {
    private static final String HOST = "127.0.0.1";
    private static final int MAX_REQUEST_BYTES = 8192;
    private static final Path GUIDE = Path.of("design", "fragment-generator.html");

    public static void main(String[] args) throws IOException {
        if (args.length > 1) throw new IllegalArgumentException("Usage: FragmentDesignServer [port]");
        var server = start(args.length == 0 ? 8765 : Integer.parseInt(args[0]));
        System.out.println("Open http://" + HOST + ":" + server.getAddress().getPort() + "/#walkthrough");
    }

    static HttpServer start(int port) throws IOException {
        if (!Files.isRegularFile(GUIDE)) throw new IOException("Run from the repository root with " + GUIDE + " present");
        var server = HttpServer.create(new InetSocketAddress(HOST, port), 0);
        server.createContext("/", FragmentDesignServer::handle);
        server.start();
        return server;
    }

    private static void handle(HttpExchange exchange) throws IOException {
        try {
            int port = exchange.getLocalAddress().getPort();
            String host = port == 80 ? HOST : HOST + ":" + port;
            var headers = exchange.getRequestHeaders();
            String origin = headers.getFirst("Origin");
            if (!host.equals(headers.getFirst("Host")) || (origin != null && !origin.equals("http://" + host))) {
                error(exchange, 403, "Use the local guide URL printed by the server.");
                return;
            }
            switch (exchange.getRequestURI().getRawPath()) {
                case "/", "/fragment-generator.html" -> {
                    if (requireMethod(exchange, "GET"))
                        send(exchange, 200, "text/html", Files.readAllBytes(GUIDE));
                }
                case "/solve" -> {
                    if (requireMethod(exchange, "POST")) solve(exchange);
                }
                default -> error(exchange, 404, "Unknown guide path.");
            }
        } finally {
            exchange.close();
        }
    }

    private static boolean requireMethod(HttpExchange exchange, String method) throws IOException {
        if (method.equals(exchange.getRequestMethod())) return true;
        exchange.getResponseHeaders().set("Allow", method);
        error(exchange, 405, "Use " + method + " for this path.");
        return false;
    }

    private static void solve(HttpExchange exchange) throws IOException {
        String type = exchange.getRequestHeaders().getFirst("Content-Type");
        if (type == null || !type.split(";", 2)[0].strip().equalsIgnoreCase("application/json")) {
            error(exchange, 415, "Send the request as application/json.");
            return;
        }
        byte[] body = exchange.getRequestBody().readNBytes(MAX_REQUEST_BYTES + 1);
        if (body.length > MAX_REQUEST_BYTES) {
            error(exchange, 413, "Request exceeds " + MAX_REQUEST_BYTES + " bytes.");
            return;
        }
        JsonObject request;
        try (var reader = Json.createReader(new ByteArrayInputStream(body))) {
            request = reader.readObject();
        } catch (JsonException | ClassCastException e) {
            error(exchange, 400, "Expected a JSON object.");
            return;
        }
        try {
            var trace = FragmentWalkthrough.solve(field(request, "signature", null),
                    field(request, "cpu", "MOS6502"), field(request, "objective", "SIZE"));
            send(exchange, 200, "application/json", trace.toString().getBytes(StandardCharsets.UTF_8));
        } catch (IllegalArgumentException e) {
            error(exchange, 400, e.getMessage() == null ? "Invalid solver request." : e.getMessage());
        } catch (RuntimeException e) {
            error(exchange, 500, "The generator failed to produce a trace.");
        }
    }

    private static String field(JsonObject request, String name, String fallback) {
        if (fallback != null && !request.containsKey(name)) return fallback;
        if (request.get(name) instanceof JsonString value && !value.getString().isBlank()) return value.getString().strip();
        throw new IllegalArgumentException("Expected a non-empty string for " + name + ".");
    }

    private static void error(HttpExchange exchange, int status, String message) throws IOException {
        String body = Json.createObjectBuilder().add("error", message).build().toString();
        send(exchange, status, "application/json", body.getBytes(StandardCharsets.UTF_8));
    }

    private static void send(HttpExchange exchange, int status, String type, byte[] bytes) throws IOException {
        var headers = exchange.getResponseHeaders();
        headers.set("Content-Type", type + "; charset=utf-8");
        headers.set("Cache-Control", "no-store");
        headers.set("X-Content-Type-Options", "nosniff");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }
}
