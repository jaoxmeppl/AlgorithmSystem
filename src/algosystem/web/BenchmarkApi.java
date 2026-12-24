package algosystem.web;

import algosystem.benchmark.BenchmarkCatalog;
import algosystem.benchmark.BenchmarkJob;
import algosystem.benchmark.BenchmarkRow;
import algosystem.benchmark.BenchmarkService;
import algosystem.benchmark.BenchmarkSettings;
import algosystem.benchmark.Distribution;
import algosystem.core.Limits;
import algosystem.core.ValidationException;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Checks benchmark settings and reports progress and results. */
final class BenchmarkApi {

    private final BenchmarkService service;
    private final Texts texts;

    BenchmarkApi(BenchmarkService service, Texts texts) {
        this.service = service;
        this.texts = texts;
    }

    Map<String, Object> groups() {
        Map<String, Object> groups = new LinkedHashMap<>();
        BenchmarkCatalog.groups().forEach((group, ids) -> {
            List<Object> algorithms = new ArrayList<>();
            for (String id : ids) {
                algorithms.add(Map.of("id", id, "name", texts.text("bench." + id)));
            }
            groups.put(group, Map.of("name", texts.text("benchGroup." + group),
                    "max_size", BenchmarkCatalog.maxSize(group, List.of()), "algorithms", algorithms));
        });
        return groups;
    }

    String runningId() {
        return service.runningId().orElse(null);
    }

    Map<String, Object> start(Object body) {
        BenchmarkSettings settings = settings(body);
        BenchmarkJob job = service.start(settings)
                .orElseThrow(() -> new HttpProblem(409, "BENCHMARK_RUNNING", "error.benchmarkRunning"));
        return Map.of("id", job.id());
    }

    Map<String, Object> status(String id) {
        BenchmarkJob job = job(id);
        return view(job, job.snapshot());
    }

    Map<String, Object> cancel(String id) {
        BenchmarkJob job = job(id);
        return view(job, service.cancel(job));
    }

    private BenchmarkJob job(String id) {
        return service.find(id).orElseThrow(() -> new HttpProblem(404, "UNKNOWN_JOB", "error.job"));
    }

    private static BenchmarkSettings settings(Object body) {
        RequestFields fields = new RequestFields(body, "body", Set.of("group", "algorithms", "sizes",
                "distribution", "repetitions", "warmup", "seed", "queries"));
        String group = fields.text("group", "error.group");
        List<String> known = BenchmarkCatalog.groups().get(group);
        if (known == null) {
            throw new ValidationException("group", "error.group");
        }
        List<String> algorithms = new ArrayList<>();
        for (Object item : fields.list("algorithms", 1, known.size(), "error.noAlgorithm")) {
            if (!(item instanceof String id) || !known.contains(id) || algorithms.contains(id)) {
                throw new ValidationException("algorithms", "error.algorithm");
            }
            algorithms.add(id);
        }
        int maxSize = BenchmarkCatalog.maxSize(group, algorithms);
        List<Integer> sizes = fields.numbers("sizes", 1, Limits.BENCHMARK_SIZES, Limits.BENCHMARK_SIZE_MIN, maxSize,
                "error.sizes", Limits.BENCHMARK_SIZES, Limits.BENCHMARK_SIZE_MIN, maxSize);
        if (new HashSet<>(sizes).size() < sizes.size()) {
            throw new ValidationException("sizes", "error.repeatedSize");
        }
        Distribution distribution = Distribution.byId(fields.text("distribution", "error.distribution"));
        if (distribution == null) {
            throw new ValidationException("distribution", "error.distribution");
        }
        return new BenchmarkSettings(group, List.copyOf(algorithms), sizes.stream().sorted().toList(), distribution,
                fields.number("repetitions", Limits.BENCHMARK_REPETITIONS_MIN, Limits.BENCHMARK_REPETITIONS_MAX,
                        "error.repetitions", Limits.BENCHMARK_REPETITIONS_MIN, Limits.BENCHMARK_REPETITIONS_MAX),
                fields.number("warmup", 0, Limits.BENCHMARK_WARMUP_MAX, "error.warmup", Limits.BENCHMARK_WARMUP_MAX),
                fields.number("seed", Integer.MIN_VALUE, Integer.MAX_VALUE, "error.seed"),
                fields.number("queries", Limits.BENCHMARK_QUERIES_MIN, Limits.BENCHMARK_QUERIES_MAX, "error.queries",
                        Limits.BENCHMARK_QUERIES_MIN, Limits.BENCHMARK_QUERIES_MAX));
    }

    private Map<String, Object> view(BenchmarkJob job, BenchmarkJob.Snapshot snapshot) {
        BenchmarkSettings settings = job.settings();
        Map<String, Object> settingsView = new LinkedHashMap<>();
        settingsView.put("group", settings.group());
        settingsView.put("algorithms", settings.algorithms());
        settingsView.put("sizes", settings.sizes());
        settingsView.put("distribution", settings.distribution().id());
        settingsView.put("repetitions", settings.repetitions());
        settingsView.put("warmup", settings.warmup());
        settingsView.put("seed", settings.seed());
        settingsView.put("queries", settings.queries());

        List<Object> rows = new ArrayList<>();
        for (BenchmarkRow row : snapshot.rows()) {
            Map<String, Object> view = new LinkedHashMap<>();
            view.put("algorithm", row.algorithm());
            view.put("name", texts.text("bench." + row.algorithm()));
            view.put("size", row.size());
            view.put("median_ns", row.median());
            view.put("min_ns", row.minimum());
            view.put("max_ns", row.maximum());
            view.put("deviation_ns", row.deviation());
            view.put("operations", row.operations());
            view.put("repetitions", row.repetitions());
            view.put("sorted_first", row.sortedFirst());
            rows.add(view);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", job.id());
        result.put("status", snapshot.status().name().toLowerCase(Locale.ROOT));
        result.put("percent", snapshot.percent());
        result.put("algorithm", snapshot.algorithm().isEmpty() ? "" : texts.text("bench." + snapshot.algorithm()));
        result.put("size", snapshot.size());
        result.put("settings", settingsView);
        result.put("rows", rows);
        return result;
    }
}
