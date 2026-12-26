import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.Strictness;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;

final class CalculatorServer {
    private static final Gson JSON = new GsonBuilder().setStrictness(Strictness.STRICT).create();
    private static final int BODY_LIMIT = 1024;

    private record Calculation(Double a, String operation, Double b) {}

    public static void main(String[] args) throws IOException {
        if (args.length == 0 || (args.length == 1 && args[0].equals("--cli"))) {
            Calculator.main(args);
            return;
        }
        if (args.length != 1 || !args[0].equals("--server")) {
            throw new IllegalArgumentException("Используйте --server или --cli.");
        }
        var server = HttpServer.create(new InetSocketAddress(8080), 0);
        server.createContext("/", CalculatorServer::handle);
        server.start();
    }

    private static void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            String path = exchange.getRequestURI().getPath();
            if (!path.equals("/health") && !path.equals("/calculate")) {
                send(exchange, 404, Map.of("error", "Неизвестный путь."));
                return;
            }
            String method = path.equals("/health") ? "GET" : "POST";
            if (!method.equals(exchange.getRequestMethod())) {
                exchange.getResponseHeaders().set("Allow", method);
                send(exchange, 405, Map.of("error", "Метод не поддерживается."));
                return;
            }
            if (path.equals("/health")) {
                send(exchange, 200, Map.of("status", "ok"));
                return;
            }
            byte[] body = exchange.getRequestBody().readNBytes(BODY_LIMIT + 1);
            if (body.length > BODY_LIMIT) {
                send(exchange, 413, Map.of("error", "Запрос слишком большой."));
                return;
            }
            try {
                double result = evaluate(new String(body, StandardCharsets.UTF_8));
                send(exchange, 200, Map.of("result", result));
            } catch (IllegalArgumentException error) {
                send(exchange, 400, Map.of("error", error.getMessage()));
            }
        }
    }

    static double evaluate(String body) {
        Calculation input;
        try {
            input = JSON.fromJson(body, Calculation.class);
        } catch (JsonParseException error) {
            throw new IllegalArgumentException("Проверьте формат JSON.", error);
        }
        if (input == null || input.a() == null || input.b() == null || input.operation() == null) {
            throw new IllegalArgumentException("Укажите a, operation и b.");
        }
        return Calculator.calculate(input.a(), input.operation(), input.b());
    }

    private static void send(HttpExchange exchange, int status, Map<String, ?> response) throws IOException {
        byte[] bytes = JSON.toJson(response).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }
}
