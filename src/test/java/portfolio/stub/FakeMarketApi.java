package portfolio.stub;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A tiny stand-in for the marketplace API so the tests can run on any machine.
 * Keeps everything in memory and uses only the JDK.
 */
public class FakeMarketApi {

    private final Map<String, Integer> stock = new HashMap<>(Map.of("sku-101", 20, "sku-202", 3));
    private final BigDecimal price = new BigDecimal("19.90");

    public static HttpServer start(int port) throws IOException {
        FakeMarketApi api = new FakeMarketApi();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.createContext("/", api::handle);
        server.start();
        return server;
    }

    public static void main(String[] args) throws IOException {
        start(8089);
        System.out.println("Fake API is running on http://localhost:8089 (Ctrl+C to stop)");
    }

    private void handle(HttpExchange exchange) throws IOException {
        String route = exchange.getRequestMethod() + " " + exchange.getRequestURI().getPath();
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);

        switch (route) {
            case "GET /api/products" -> {
                boolean found = "query=wireless".equals(exchange.getRequestURI().getQuery());
                send(exchange, 200, found
                        ? "{\"items\":[{\"sku\":\"sku-101\",\"title\":\"Wireless mouse\"}]}"
                        : "{\"items\":[]}");
            }
            case "PATCH /api/cart/items/sku-101" -> {
                int quantity = number(body, "quantity").intValue();
                if (quantity < 1 || quantity > stock.get("sku-101")) {
                    error(exchange, 422, "INVALID_QUANTITY", "Quantity is out of range");
                    return;
                }
                BigDecimal subtotal = price.multiply(BigDecimal.valueOf(quantity));
                send(exchange, 200, "{\"itemCount\":" + quantity + ",\"currency\":\"EUR\","
                        + "\"unitPrice\":" + price + ",\"subtotal\":" + subtotal + "}");
            }
            case "POST /api/checkout/apply-promo" -> {
                if (field(body, "code").equals("EXPIRED-DEMO")) {
                    error(exchange, 422, "PROMO_EXPIRED", "This code has expired");
                } else {
                    error(exchange, 422, "PROMO_UNKNOWN", "This code does not exist");
                }
            }
            case "POST /api/orders" -> order(exchange, body);
            default -> error(exchange, 404, "NOT_FOUND", "No such endpoint");
        }
    }

    private void order(HttpExchange exchange, String body) throws IOException {
        String sku = field(body, "sku");
        int quantity = number(body, "quantity").intValue();

        if (!stock.containsKey(sku) || quantity < 1) {
            error(exchange, 400, "INVALID_REQUEST", "Known SKU and positive quantity are required");
        } else if (quantity > stock.get(sku)) {
            error(exchange, 409, "OUT_OF_STOCK", "Not enough items in stock");
        } else {
            stock.merge(sku, -quantity, Integer::sum);
            send(exchange, 201, "{\"orderId\":\"" + UUID.randomUUID() + "\",\"status\":\"CREATED\"}");
        }
    }

    private static String field(String body, String name) {
        Matcher m = Pattern.compile("\"" + name + "\"\\s*:\\s*(?:\"([^\"]*)\"|(-?[0-9.]+))").matcher(body);
        if (!m.find()) {
            return "";
        }
        return m.group(1) != null ? m.group(1) : m.group(2);
    }

    private static BigDecimal number(String body, String name) {
        String value = field(body, name);
        return value.isEmpty() ? BigDecimal.ZERO : new BigDecimal(value);
    }

    private static void error(HttpExchange exchange, int status, String code, String message) throws IOException {
        send(exchange, status, "{\"code\":\"" + code + "\",\"message\":\"" + message + "\"}");
    }

    private static void send(HttpExchange exchange, int status, String json) throws IOException {
        respond(exchange, status, "application/json", json);
    }

    private static void respond(HttpExchange exchange, int status, String type, String text) throws IOException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", type);
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }
}
