package algosystem.test;

import algosystem.benchmark.BenchmarkService;
import algosystem.web.JsonReader;
import algosystem.web.LabServer;
import algosystem.web.Texts;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.net.BindException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/** Starts the server on a free loopback port and sends real requests. */
final class WebTests {

    private static final String SEARCH = "/api/search/trace";
    private static final String VALID_SEARCH =
            "{\"algorithm\":\"binary\",\"array\":[3,7,11,15,19,23,27,31,35,39],\"target\":31}";
    private static final String SLOW_BENCHMARK = "{\"group\":\"search\",\"algorithms\":[\"linear\"],"
            + "\"sizes\":[200000],\"distribution\":\"random\",\"repetitions\":30,\"warmup\":20,"
            + "\"seed\":42,\"queries\":5000}";

    private final Checks checks;
    private final Texts texts;
    private final Path webFolder;
    private final HttpClient client = HttpClient.newBuilder().proxy(HttpClient.Builder.NO_PROXY).build();

    WebTests(Checks checks, Texts texts, Path webFolder) {
        this.checks = checks;
        this.texts = texts;
        this.webFolder = webFolder;
    }

    /** A test that needs a running server. */
    @FunctionalInterface
    private interface ServerTest {
        void run(LabServer server) throws Exception;
    }

    void addTo(Map<String, Checks.Body> tests) {
        tests.put("Web: valid requests for every demo endpoint", () -> with(this::validRequests));
        tests.put("Web: token, Host and Origin", () -> with(this::sources));
        tests.put("Web: wrong path, method, content type, size and JSON", () -> with(this::malformedRequests));
        tests.put("Web: invalid values are explained", () -> with(this::invalidValues));
        tests.put("Web: path traversal and static files", () -> with(this::staticFiles));
        tests.put("Web: benchmark start, second start, cancel", () -> with(this::benchmark));
        tests.put("Web: log contains no token and no content", this::log);
        tests.put("Web: shutdown and busy port", this::shutdown);
        tests.put("Web: listens on the loopback address only", () -> with(this::loopbackOnly));
    }

    private void with(ServerTest test) throws Exception {
        try (LabServer server = server(0, OutputStream.nullOutputStream())) {
            server.start();
            test.run(server);
        }
    }

    private LabServer server(int port, OutputStream log) throws IOException {
        return new LabServer(port, webFolder, texts, new BenchmarkService(60_000),
                new PrintStream(log, true, StandardCharsets.UTF_8));
    }

    private HttpRequest.Builder request(LabServer server, String path) {
        return HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + server.port() + path));
    }

    private HttpResponse<String> send(HttpRequest.Builder request) throws IOException, InterruptedException {
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private HttpResponse<String> get(LabServer server, String path) throws IOException, InterruptedException {
        return send(request(server, path).GET());
    }

    private HttpRequest.Builder authorised(LabServer server, String path, String body) {
        return request(server, path).header("X-Session-Token", server.token())
                .header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(body));
    }

    private HttpResponse<String> post(LabServer server, String path, String body)
            throws IOException, InterruptedException {
        return send(authorised(server, path, body));
    }

    private Map<?, ?> json(HttpResponse<String> response) throws Exception {
        return (Map<?, ?>) JsonReader.read(response.body(), 12);
    }

    private Map<?, ?> success(LabServer server, String path, String body) throws Exception {
        HttpResponse<String> response = post(server, path, body);
        checks.equal(200, response.statusCode(), path + " " + response.body().lines().findFirst().orElse(""));
        checks.equal("no-store", response.headers().firstValue("Cache-Control").orElse(""), "no caching");
        return json(response);
    }

    private void rejected(LabServer server, String path, String body, String field) throws Exception {
        HttpResponse<String> response = post(server, path, body);
        checks.equal(400, response.statusCode(), "status for " + body);
        checks.equal(field, json(response).get("field"), "field for " + body);
        checks.check(!response.body().contains("Exception") && !response.body().contains("algosystem"),
                "no stack trace");
    }

    private void validRequests(LabServer server) throws Exception {
        Map<?, ?> meta = json(get(server, "/api/meta"));
        checks.equal(23, ((List<?>) meta.get("algorithms")).size(), "algorithms");
        checks.equal(32L, ((Map<?, ?>) meta.get("limits")).get("array_size"), "limits");

        Map<?, ?> search = success(server, SEARCH, VALID_SEARCH);
        checks.equal(7L, search.get("found_index"), "index");
        checks.equal(3L, search.get("comparisons"), "comparisons");
        List<?> steps = (List<?>) search.get("steps");
        checks.equal(2, steps.size(), "steps");
        Map<?, ?> first = (Map<?, ?>) steps.get(0);
        checks.equal("Die Mitte ist 19 und kleiner als 31. Die linke Hälfte fällt weg.", first.get("explanation"),
                "explanation with umlauts");
        checks.check(((String) first.get("ascii")).contains("idx"), "diagram");

        Map<?, ?> sort = success(server, "/api/sort/trace", "{\"algorithm\":\"bubble\",\"array\":[29,10,14,37,13]}");
        checks.equal(List.of(10L, 13L, 14L, 29L, 37L), sort.get("sorted"), "sorted");

        Map<?, ?> avl = success(server, "/api/avl/operation",
                "{\"operation\":\"insert\",\"tree\":[],\"inserted\":[],\"values\":[30,10,20]}");
        checks.equal(List.of(20L, 10L, 30L), avl.get("tree"), "tree after LR");
        checks.equal("LR", ((Map<?, ?>) ((List<?>) avl.get("rotations")).get(0)).get("case"), "case");
        avl = success(server, "/api/avl/operation",
                "{\"operation\":\"delete\",\"tree\":[20,10,30],\"inserted\":[30,10,20],\"values\":[30]}");
        checks.equal(List.of(10L, 20L), avl.get("inserted"), "remaining sequence");
        success(server, "/api/avl/operation",
                "{\"operation\":\"search\",\"tree\":[20,10,30],\"inserted\":[30,10,20],\"values\":[5]}");

        Map<?, ?> heap = success(server, "/api/heap/operation",
                "{\"operation\":\"build\",\"heap\":[],\"values\":[9,4,7,1,2]}");
        checks.equal(List.of(1L, 2L, 7L, 4L, 9L), heap.get("heap"), "built heap");
        success(server, "/api/heap/operation", "{\"operation\":\"extract\",\"heap\":[]}");

        List<?> presets = (List<?>) JsonReader.read(get(server, "/api/graph/presets").body(), 12);
        checks.equal(7, presets.size(), "presets");
        Map<?, ?> graph = success(server, "/api/graph/trace", graph("dijkstra", 4));
        checks.equal(List.of("A", "B"), graph.get("path"), "path");
    }

    private static String graph(String algorithm, int weight) {
        return "{\"algorithm\":\"" + algorithm + "\",\"start\":\"A\",\"target\":\"B\",\"graph\":{\"directed\":false,"
                + "\"nodes\":[{\"label\":\"A\",\"x\":1,\"y\":1},{\"label\":\"B\",\"x\":5,\"y\":5}],"
                + "\"edges\":[{\"from\":\"A\",\"to\":\"B\",\"weight\":" + weight + "}]}}";
    }

    private void sources(LabServer server) throws Exception {
        HttpRequest.BodyPublisher body = HttpRequest.BodyPublishers.ofString(VALID_SEARCH);
        checks.equal(403, send(request(server, SEARCH).header("Content-Type", "application/json").POST(body))
                .statusCode(), "T24: no token");
        checks.equal(403, send(request(server, SEARCH).header("Content-Type", "application/json")
                .header("X-Session-Token", "0".repeat(64)).POST(body)).statusCode(), "wrong token");
        checks.equal(403, send(authorised(server, SEARCH, VALID_SEARCH).header("Origin", "http://example.org"))
                .statusCode(), "T26: foreign origin");
        checks.equal(403, send(authorised(server, SEARCH, VALID_SEARCH).header("Origin", "null"))
                .statusCode(), "origin null");
        checks.equal(200, send(authorised(server, SEARCH, VALID_SEARCH)
                .header("Origin", "http://127.0.0.1:" + server.port())).statusCode(), "own origin");
        for (String host : List.of("evil.example:" + server.port(), "127.0.0.1:1", "127.0.0.1", "0.0.0.0")) {
            checks.check(raw(server, "GET / HTTP/1.1\r\nHost: " + host + "\r\nConnection: close\r\n\r\n")
                    .startsWith("HTTP/1.1 403"), "T25: host " + host);
        }
        checks.check(raw(server, "GET / HTTP/1.1\r\nHost: localhost:" + server.port()
                + "\r\nConnection: close\r\n\r\n").startsWith("HTTP/1.1 200"), "localhost is allowed");
        HttpResponse<String> page = get(server, "/");
        checks.check(page.headers().firstValue("Access-Control-Allow-Origin").isEmpty(), "no CORS header");
        checks.check(page.headers().firstValue("Content-Security-Policy").orElse("").contains("default-src 'self'"),
                "content security policy");
        checks.equal("nosniff", page.headers().firstValue("X-Content-Type-Options").orElse(""), "nosniff");
        checks.equal("no-referrer", page.headers().firstValue("Referrer-Policy").orElse(""), "referrer");
    }

    /** Java's own client refuses unusual requests, so they are sent as plain text. */
    private static String raw(LabServer server, String request) throws IOException {
        try (Socket socket = new Socket(InetAddress.getLoopbackAddress(), server.port())) {
            socket.setSoTimeout(5_000);
            socket.getOutputStream().write(request.getBytes(StandardCharsets.UTF_8));
            socket.getOutputStream().flush();
            InputStream in = socket.getInputStream();
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private void malformedRequests(LabServer server) throws Exception {
        checks.equal(404, get(server, "/api/unknown").statusCode(), "unknown endpoint");
        checks.equal(404, get(server, "/api/benchmark/0123456789abcdef").statusCode(), "unknown job");
        checks.equal(405, get(server, SEARCH).statusCode(), "GET instead of POST");
        checks.equal(405, post(server, "/api/meta", "{}").statusCode(), "POST instead of GET");
        checks.equal(405, post(server, "/", "{}").statusCode(), "POST to a page");
        checks.equal(415, send(request(server, SEARCH).header("X-Session-Token", server.token())
                .header("Content-Type", "text/plain").POST(HttpRequest.BodyPublishers.ofString(VALID_SEARCH)))
                .statusCode(), "content type");
        checks.equal(413, post(server, SEARCH, "x".repeat(1024 * 1024)).statusCode(), "T28");
        for (String broken : List.of("", "{", "[1,", "{\"a\":1}}", "[".repeat(9) + "]".repeat(9))) {
            HttpResponse<String> response = post(server, SEARCH, broken);
            checks.equal(400, response.statusCode(), "T29: " + broken);
            checks.equal("INVALID_JSON", json(response).get("code"), "T29: code");
            checks.check(!response.body().contains("Exception"), "T29: no stack trace");
        }
    }

    private void invalidValues(LabServer server) throws Exception {
        rejected(server, SEARCH, "{\"algorithm\":\"binary\",\"array\":[],\"target\":1}", "array");
        rejected(server, SEARCH, "{\"algorithm\":\"binary\",\"array\":[1000],\"target\":1}", "array");
        rejected(server, SEARCH, "{\"algorithm\":\"binary\",\"array\":[1.5],\"target\":1}", "array");
        rejected(server, SEARCH, "{\"algorithm\":\"binary\",\"array\":[2,1],\"target\":1}", "array");
        rejected(server, SEARCH, "{\"algorithm\":\"linear\",\"array\":[" + "1,".repeat(32) + "1],\"target\":1}", "array");
        rejected(server, SEARCH, "{\"algorithm\":\"linear\",\"array\":[1,2],\"target\":null}", "target");
        rejected(server, SEARCH, "{\"algorithm\":\"none\",\"array\":[1,2],\"target\":1}", "algorithm");
        rejected(server, SEARCH, "{\"algorithm\":\"linear\",\"array\":[1],\"target\":1,\"extra\":1}", "body");
        rejected(server, SEARCH, "[]", "body");

        rejected(server, "/api/sort/trace", "{\"algorithm\":\"bubble\",\"array\":[1]}", "array");
        rejected(server, "/api/sort/trace", "{\"algorithm\":\"binary\",\"array\":[1,2]}", "algorithm");

        String avl = "/api/avl/operation";
        rejected(server, avl, "{\"operation\":\"insert\",\"tree\":[1,2,3],\"inserted\":[1,2,3],\"values\":[4]}", "tree");
        rejected(server, avl, "{\"operation\":\"insert\",\"tree\":[1],\"inserted\":[2],\"values\":[4]}", "tree");
        rejected(server, avl, "{\"operation\":\"fly\",\"tree\":[],\"inserted\":[],\"values\":[4]}", "operation");
        StringBuilder values = new StringBuilder("1");
        for (int i = 2; i <= 63; i++) {
            values.append(',').append(i);
        }
        Map<?, ?> full = success(server, avl,
                "{\"operation\":\"insert\",\"tree\":[],\"inserted\":[],\"values\":[" + values + "]}");
        String tree = full.get("tree").toString();
        rejected(server, avl, "{\"operation\":\"insert\",\"tree\":" + tree + ",\"inserted\":[" + values
                + "],\"values\":[64]}", "values");

        String heap = "/api/heap/operation";
        rejected(server, heap, "{\"operation\":\"peek\",\"heap\":[2,1]}", "heap");
        rejected(server, heap, "{\"operation\":\"insert\",\"heap\":[" + values + "],\"values\":[1]}", "values");

        String graph = "/api/graph/trace";
        rejected(server, graph, graph("dijkstra", -1), "weight");
        rejected(server, graph, graph("dijkstra", 1000), "weight");
        rejected(server, graph, graph("bfs", 1).replace("\"start\":\"A\"", "\"start\":\"Z\""), "start");
        rejected(server, graph, graph("bfs", 1).replace("\"label\":\"B\"", "\"label\":\"<script>\""), "label");
        rejected(server, graph, graph("bfs", 1).replace("\"label\":\"B\"", "\"label\":\"A\""), "label");
        rejected(server, graph, graph("bfs", 1).replace("\"x\":5", "\"x\":5000"), "x");
        String edge = "{\"from\":\"A\",\"to\":\"B\",\"weight\":1}";
        rejected(server, graph, graph("bfs", 1).replace(edge, edge + ",{\"from\":\"B\",\"to\":\"A\",\"weight\":2}"),
                "edge");
        rejected(server, graph, graph("bfs", 1).replace("\"to\":\"B\"", "\"to\":\"A\""), "edge");

        for (String[] change : new String[][]{{"\"sizes\":[200000]", "\"sizes\":[9]", "sizes"},
                {"\"sizes\":[200000]", "\"sizes\":[200001]", "sizes"},
                {"\"sizes\":[200000]", "\"sizes\":[50,50]", "sizes"},
                {"\"search\",\"algorithms\":[\"linear\"]", "\"sort\",\"algorithms\":[\"bubble\"]", "sizes"},
                {"[\"linear\"]", "[]", "algorithms"}, {"[\"linear\"]", "[\"bfs\"]", "algorithms"},
                {"\"search\"", "\"other\"", "group"}, {"\"random\"", "\"odd\"", "distribution"},
                {"\"repetitions\":30", "\"repetitions\":2", "repetitions"}, {"\"seed\":42", "\"seed\":\"x\"", "seed"}}) {
            rejected(server, "/api/benchmark", SLOW_BENCHMARK.replace(change[0], change[1]), change[2]);
        }
    }

    private void staticFiles(LabServer server) throws Exception {
        for (String path : List.of("/../README.md", "/%2e%2e/README.md", "/..%2fREADME.md", "/css/../../README.md",
                "/%2e%2e%5cREADME.md", "/css", "/css/", "/.git/config", "//etc/passwd", "/index.html%00")) {
            String answer = raw(server, "GET " + path + " HTTP/1.1\r\nHost: 127.0.0.1:" + server.port()
                    + "\r\nConnection: close\r\n\r\n");
            // The JDK itself already answers 400 if the path is not even a valid address
            checks.check(answer.startsWith("HTTP/1.1 404") || answer.startsWith("HTTP/1.1 400"), "T27: " + path + " -> "
                    + answer.lines().findFirst().orElse("no answer"));
            checks.check(!answer.contains("AlgorithmSystem"), "T27: foreign content for " + path);
        }
        HttpResponse<String> page = get(server, "/");
        checks.check(page.body().contains(server.token()) && !page.body().contains("SESSION_TOKEN"), "token in page");
        checks.equal("text/html; charset=utf-8", page.headers().firstValue("Content-Type").orElse(""), "type");
        checks.equal(200, get(server, "/lang/de.json").statusCode(), "language file");
    }

    private void benchmark(LabServer server) throws Exception {
        String id = (String) success(server, "/api/benchmark", SLOW_BENCHMARK).get("id");
        checks.equal(409, post(server, "/api/benchmark", SLOW_BENCHMARK).statusCode(), "T21");
        checks.equal(id, json(get(server, "/api/meta")).get("running_benchmark"), "running job is reported");
        checks.equal("running", json(get(server, "/api/benchmark/" + id)).get("status"), "status");
        checks.equal("cancelled", success(server, "/api/benchmark/" + id + "/cancel", "{}").get("status"), "cancel");
    }

    private void log() throws Exception {
        ByteArrayOutputStream log = new ByteArrayOutputStream();
        String token;
        try (LabServer server = server(0, log)) {
            server.start();
            token = server.token();
            post(server, SEARCH, VALID_SEARCH);
            get(server, "/");
        }
        String text = log.toString(StandardCharsets.UTF_8);
        checks.check(text.contains("POST /api/search/trace 200"), "log line, but was " + text);
        checks.check(!text.contains(token) && !text.contains("binary"), "private content in the log");
    }

    private void shutdown() throws Exception {
        LabServer server = server(0, OutputStream.nullOutputStream());
        server.start();
        checks.fails(BindException.class, () -> server(server.port(), OutputStream.nullOutputStream()),
                "busy port");
        checks.equal(403, send(request(server, "/api/shutdown").POST(HttpRequest.BodyPublishers.ofString("{}")))
                .statusCode(), "shutdown without token");
        success(server, "/api/shutdown", "{}");
        server.awaitQuit();
        server.close();
        checks.fails(IOException.class, () -> raw(server, "GET / HTTP/1.1\r\n\r\n"), "server is gone");
    }

    private void loopbackOnly(LabServer server) throws Exception {
        for (InetAddress address : InetAddress.getAllByName(InetAddress.getLocalHost().getHostName())) {
            if (!address.isLoopbackAddress() && address instanceof Inet4Address) {
                // The port is still free on the network address, so nothing of ours listens there
                new ServerSocket(server.port(), 1, address).close();
                checks.check(true, "free on " + address);
            }
        }
        String answer = raw(server, "GET / HTTP/1.1\r\nHost: 127.0.0.1:" + server.port()
                + "\r\nConnection: close\r\n\r\n");
        checks.check(answer.startsWith("HTTP/1.1 200"), "reachable on 127.0.0.1");
    }
}
