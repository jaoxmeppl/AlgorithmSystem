package algosystem.web;

import algosystem.core.Limits;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/** Finds the endpoint for a path and a method. */
final class Router {

    static final String SHUTDOWN = "/api/shutdown";

    private static final Pattern JOB = Pattern.compile("/api/benchmark/([0-9a-f]{16})(/cancel)?");

    /** One endpoint; the body is null for GET. */
    @FunctionalInterface
    interface Endpoint {
        Object answer(Object body);
    }

    record Route(String method, Endpoint endpoint) {
    }

    private final Map<String, Route> routes = new HashMap<>();
    private final BenchmarkApi benchmark;

    Router(DemoApi demos, BenchmarkApi benchmark) {
        this.benchmark = benchmark;
        routes.put("/api/meta", new Route("GET", body -> {
            Map<String, Object> meta = new LinkedHashMap<>();
            meta.put("limits", Limits.asMap());
            meta.put("algorithms", demos.algorithms());
            meta.put("benchmark_groups", benchmark.groups());
            meta.put("running_benchmark", benchmark.runningId());
            return meta;
        }));
        routes.put("/api/search/trace", new Route("POST", demos::search));
        routes.put("/api/sort/trace", new Route("POST", demos::sort));
        routes.put("/api/avl/operation", new Route("POST", demos::avl));
        routes.put("/api/heap/operation", new Route("POST", demos::heap));
        routes.put("/api/graph/presets", new Route("GET", body -> demos.presets()));
        routes.put("/api/graph/trace", new Route("POST", demos::graph));
        routes.put("/api/benchmark", new Route("POST", benchmark::start));
        routes.put(SHUTDOWN, new Route("POST", body -> {
            new RequestFields(body, "body", Set.of());
            return Map.of("status", "stopping");
        }));
    }

    /** @throws HttpProblem 404 for an unknown path, 405 for a wrong method */
    Endpoint find(String path, String method) {
        Route route = routes.get(path);
        var job = JOB.matcher(path);
        if (route == null && job.matches()) {
            String id = job.group(1);
            route = job.group(2) == null
                    ? new Route("GET", body -> benchmark.status(id))
                    : new Route("POST", body -> benchmark.cancel(id));
        }
        if (route == null) {
            throw new HttpProblem(404, "NOT_FOUND", "error.notFound");
        }
        if (!route.method().equals(method)) {
            throw new HttpProblem(405, "WRONG_METHOD", "error.method");
        }
        return route.endpoint();
    }
}
