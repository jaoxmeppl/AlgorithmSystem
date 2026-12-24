package algosystem.web;

import algosystem.core.Limits;
import algosystem.core.Message;
import algosystem.core.ValidationException;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Entry for every request: security checks first, then pages or API, then one place for all errors. */
final class RequestHandler implements HttpHandler {

    private static final String JSON = "application/json";
    private static final int MAX_DISCARDED_BYTES = 4 * 1024 * 1024;

    private final SecurityGuard guard;
    private final StaticFiles files;
    private final Router router;
    private final Texts texts;
    private final PrintStream log;
    private final Runnable shutdown;

    RequestHandler(SecurityGuard guard, StaticFiles files, Router router, Texts texts,
                   PrintStream log, Runnable shutdown) {
        this.guard = guard;
        this.files = files;
        this.router = router;
        this.texts = texts;
        this.log = log;
        this.shutdown = shutdown;
    }

    private record Answer(int status, String type, byte[] body) {
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        long begin = System.nanoTime();
        String path = exchange.getRequestURI().getRawPath();
        Answer answer;
        try (exchange) {
            answer = answer(exchange, path);
            SecurityGuard.addHeaders(exchange.getResponseHeaders());
            exchange.getResponseHeaders().set("Content-Type", answer.type());
            exchange.getResponseHeaders().set("Cache-Control", isApi(path) ? "no-store" : "no-cache");
            exchange.sendResponseHeaders(answer.status(), answer.body().length);
            exchange.getResponseBody().write(answer.body());
        }
        log.println(exchange.getRequestMethod() + " " + path + " " + answer.status() + " "
                + (System.nanoTime() - begin) / 1_000_000 + " ms");
        if (path.equals(Router.SHUTDOWN) && answer.status() == 200) {
            shutdown.run();
        }
    }

    private static boolean isApi(String path) {
        return path != null && path.startsWith("/api");
    }

    private Answer answer(HttpExchange exchange, String path) {
        try {
            guard.checkSource(exchange);
            if (isApi(path)) {
                return json(200, api(exchange, path));
            }
            StaticFiles.Content file = files.find(path);
            if (file == null) {
                throw new HttpProblem(404, "NOT_FOUND", "error.notFound");
            }
            if (!exchange.getRequestMethod().equals("GET")) {
                throw new HttpProblem(405, "WRONG_METHOD", "error.method");
            }
            return new Answer(200, file.type(), file.bytes());
        } catch (ValidationException e) {
            return error(400, "INVALID_INPUT", e.field(), e.details());
        } catch (HttpProblem e) {
            return error(e.status(), e.code(), null, e.details());
        } catch (IOException | RuntimeException e) {
            String id = UUID.randomUUID().toString().substring(0, 8);
            log.println("error " + id);
            e.printStackTrace(log);
            return error(500, "INTERNAL_ERROR", null, Message.of("error.internal", id));
        }
    }

    private Object api(HttpExchange exchange, String path) throws IOException {
        String method = exchange.getRequestMethod();
        Router.Endpoint endpoint = router.find(path, method);
        if (method.equals("GET")) {
            return endpoint.answer(null);
        }
        guard.checkToken(exchange);
        String type = exchange.getRequestHeaders().getFirst("Content-Type");
        if (type == null || !type.split(";")[0].strip().equalsIgnoreCase(JSON)) {
            throw new HttpProblem(415, "WRONG_CONTENT_TYPE", "error.contentType");
        }
        String body = body(exchange);
        try {
            return endpoint.answer(JsonReader.read(body, Limits.JSON_DEPTH));
        } catch (JsonException e) {
            throw new HttpProblem(400, "INVALID_JSON", "error.json");
        }
    }

    private static String body(HttpExchange exchange) throws IOException {
        InputStream in = exchange.getRequestBody();
        byte[] bytes = in.readNBytes(Limits.REQUEST_BODY_BYTES + 1);
        if (bytes.length > Limits.REQUEST_BODY_BYTES) {
            // Throwing the rest away lets the browser finish sending and read our answer.
            byte[] buffer = new byte[8192];
            int discarded = 0;
            for (int count = in.read(buffer); count >= 0 && discarded < MAX_DISCARDED_BYTES; count = in.read(buffer)) {
                discarded += count;
            }
            throw new HttpProblem(413, "BODY_TOO_LARGE", "error.bodyTooLarge");
        }
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private Answer error(int status, String code, String field, Message message) {
        Map<String, Object> error = new LinkedHashMap<>();
        error.put("code", code);
        error.put("field", field);
        error.put("message", texts.text(message));
        return json(status, error);
    }

    private static Answer json(int status, Object content) {
        return new Answer(status, JSON + "; charset=utf-8",
                JsonWriter.write(content).getBytes(StandardCharsets.UTF_8));
    }
}
