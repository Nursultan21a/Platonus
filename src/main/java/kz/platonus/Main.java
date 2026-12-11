package kz.platonus;

import com.google.gson.Gson;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** IntelliJ-де осы файлды Run басып іске қосыңыз. */
public final class Main implements AutoCloseable {
    private final Gson json = new Gson();
    private final AcademicRegistry registry;
    private final HttpServer server;
    private final ExecutorService workers = Executors.newFixedThreadPool(4);

    Main(Path file, int port) throws IOException {
        registry = new AcademicRegistry(file);
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.createContext("/", this::handle);
        server.setExecutor(workers);
        server.start();
    }

    public static void main(String[] args) throws Exception {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8081"));
        Main app = new Main(Path.of(args.length == 0 ? "data/platonus.json" : args[0]), port);
        Runtime.getRuntime().addShutdownHook(new Thread(app::close));
        System.out.println("Platonus оқу жобасы: http://localhost:" + app.port());
    }
    int port() { return server.getAddress().getPort(); }

    private synchronized void handle(HttpExchange exchange) throws IOException {
        try {
            String host = exchange.getRequestHeaders().getFirst("Host");
            if (!("localhost:" + port()).equals(host) && !("127.0.0.1:" + port()).equals(host)) {
                respond(exchange, 403, Map.of("error", "Рұқсат жоқ")); return;
            }
            String path = exchange.getRequestURI().getPath();
            String method = exchange.getRequestMethod();
            if (!path.startsWith("/api/")) {
                if (method.equals("GET")) resource(exchange, path);
                else respond(exchange, 405, Map.of("error", "GET қажет"));
                return;
            }
            if (!method.equals("GET") && !validWrite(exchange)) {
                respond(exchange, 403, Map.of("error", "Сұраныс қабылданбады")); return;
            }
            if (method.equals("GET") && path.equals("/api/state")) {
                respond(exchange, 200, registry.snapshot()); return;
            }
            if (method.equals("GET") && path.equals("/api/transcript.csv")) {
                String id = parse(exchange.getRequestURI().getRawQuery()).get("studentId");
                byte[] bytes = registry.export(id);
                exchange.getResponseHeaders().set("Content-Disposition", "attachment; filename=transcript.csv");
                send(exchange, 200, "text/csv", bytes); return;
            }
            String section = path.substring("/api/".length());
            if (method.equals("POST")) {
                Map<String, String> fields = form(exchange);
                switch (section) {
                    case "students" -> registry.addStudent(fields);
                    case "teachers" -> registry.addTeacher(fields);
                    case "courses" -> registry.addCourse(fields);
                    case "grades" -> registry.putGrade(fields);
                    default -> { respond(exchange, 404, Map.of("error", "Бөлім табылмады")); return; }
                }
                respond(exchange, 200, Map.of("message", "Сәтті сақталды"));
            } else if (method.equals("DELETE")) {
                registry.delete(section, parse(exchange.getRequestURI().getRawQuery()).get("id"));
                respond(exchange, 200, Map.of("message", "Жазба өшірілді"));
            } else respond(exchange, 404, Map.of("error", "Бөлім табылмады"));
        } catch (IllegalArgumentException | GradeException e) {
            respond(exchange, 400, Map.of("error", e.getMessage() == null ? "Өрістерді тексеріңіз" : e.getMessage()));
        } catch (IOException e) {
            respond(exchange, 500, Map.of("error", "Файлға сақтау орындалмады. Дискідегі бос орынды тексеріңіз."));
        } finally { exchange.close(); }
    }

    private boolean validWrite(HttpExchange exchange) {
        String origin = exchange.getRequestHeaders().getFirst("Origin");
        boolean local = origin == null || origin.equals("http://localhost:" + port()) || origin.equals("http://127.0.0.1:" + port());
        return local && "1".equals(exchange.getRequestHeaders().getFirst("X-Platonus"));
    }
    private static Map<String, String> form(HttpExchange exchange) throws IOException {
        byte[] bytes = exchange.getRequestBody().readNBytes(32_769);
        if (bytes.length > 32_768) throw new IllegalArgumentException("Сұраныс тым үлкен");
        return parse(new String(bytes, StandardCharsets.UTF_8));
    }
    private static Map<String, String> parse(String value) {
        Map<String, String> fields = new HashMap<>();
        if (value != null && !value.isEmpty()) for (String pair : value.split("&")) {
            String[] parts = pair.split("=", 2);
            fields.put(URLDecoder.decode(parts[0], StandardCharsets.UTF_8), parts.length > 1 ? URLDecoder.decode(parts[1], StandardCharsets.UTF_8) : "");
        }
        return fields;
    }
    private void respond(HttpExchange exchange, int status, Object data) throws IOException {
        send(exchange, status, "application/json", json.toJson(data).getBytes(StandardCharsets.UTF_8));
    }
    private void resource(HttpExchange exchange, String path) throws IOException {
        String file = switch (path) {
            case "/" -> "index.html";
            case "/style.css" -> "style.css";
            case "/app.js" -> "app.js";
            case "/icons.svg" -> "icons.svg";
            default -> null;
        };
        if (file == null) { respond(exchange, 404, Map.of("error", "Бет табылмады")); return; }
        try (var input = Main.class.getResourceAsStream("/web/" + file)) {
            if (input == null) { respond(exchange, 500, Map.of("error", "Веб-файл жүктелмеді")); return; }
            String type = file.endsWith(".css") ? "text/css" : file.endsWith(".js") ? "text/javascript" : file.endsWith(".svg") ? "image/svg+xml" : "text/html";
            send(exchange, 200, type, input.readAllBytes());
        }
    }
    private static void send(HttpExchange exchange, int status, String type, byte[] bytes) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", type + "; charset=utf-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        exchange.getResponseHeaders().set("Content-Security-Policy", "default-src 'self'; img-src 'self' data:; script-src 'self'; style-src 'self'; frame-ancestors 'none'; form-action 'self'");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }
    @Override public void close() {
        server.stop(0); workers.shutdownNow();
    }
}
