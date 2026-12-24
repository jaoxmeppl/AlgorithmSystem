package algosystem.test;

import algosystem.benchmark.BenchmarkCatalog;
import algosystem.benchmark.BenchmarkJob;
import algosystem.benchmark.BenchmarkRow;
import algosystem.benchmark.BenchmarkService;
import algosystem.benchmark.BenchmarkSettings;
import algosystem.benchmark.DataGenerator;
import algosystem.benchmark.Distribution;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

final class BenchmarkTests {

    private final Checks checks;

    BenchmarkTests(Checks checks) {
        this.checks = checks;
    }

    void addTo(Map<String, Checks.Body> tests) {
        tests.put("Benchmark: data is reproducible and has the promised shape", this::data);
        tests.put("Benchmark: same seed gives the same comparison counts", this::sameSeed);
        tests.put("Benchmark: cancel stops within one second", this::cancel);
        tests.put("Benchmark: time limit gives a partial result", this::timeLimit);
    }

    static BenchmarkSettings settings(String group, List<String> algorithms, int size, int repetitions) {
        return new BenchmarkSettings(group, algorithms, List.of(size), Distribution.RANDOM, repetitions, 1, 42, 1000);
    }

    private void data() {
        for (Distribution distribution : Distribution.values()) {
            for (int size : new int[]{10, 1000}) {
                int[] values = DataGenerator.values(size, distribution, 42);
                checks.check(Arrays.equals(values, DataGenerator.values(size, distribution, 42)), "same seed");
                checks.check(!Arrays.equals(values, DataGenerator.values(size, distribution, 43)), "other seed");
                int[] queries = DataGenerator.queries(values, 100, 42);
                long hits = Arrays.stream(queries).filter(q -> Arrays.stream(values).anyMatch(v -> v == q)).count();
                checks.equal(50L, hits, "half of the targets exist, " + distribution);
            }
        }
        int[] sorted = DataGenerator.values(500, Distribution.SORTED, 1);
        int[] reversed = DataGenerator.values(500, Distribution.REVERSED, 1);
        for (int i = 1; i < 500; i++) {
            checks.check(sorted[i - 1] <= sorted[i] && reversed[i - 1] >= reversed[i], "order");
            checks.equal(sorted[i], reversed[499 - i], "reversed is the mirror image");
        }
        checks.check(Arrays.stream(DataGenerator.values(500, Distribution.FEW_UNIQUE, 1)).distinct().count() <= 10,
                "few unique values");
        checks.equal(4000, DataGenerator.graph(1000, 7).edges().size(), "edges");
    }

    private List<BenchmarkRow> complete(BenchmarkSettings settings) throws InterruptedException {
        try (BenchmarkService service = new BenchmarkService(60_000)) {
            BenchmarkJob job = service.start(settings).orElseThrow();
            BenchmarkJob.Snapshot snapshot = waitFor(job);
            checks.equal(BenchmarkJob.Status.DONE, snapshot.status(), "status");
            checks.equal(100, snapshot.percent(), "progress");
            checks.equal(settings.algorithms().size(), snapshot.rows().size(), "one row per algorithm");
            for (BenchmarkRow row : snapshot.rows()) {
                checks.check(0 < row.minimum() && row.minimum() <= row.median() && row.median() <= row.maximum(),
                        "times " + row);
                checks.equal(settings.repetitions(), row.repetitions(), "repetitions");
            }
            return snapshot.rows();
        }
    }

    private static BenchmarkJob.Snapshot waitFor(BenchmarkJob job) throws InterruptedException {
        while (job.snapshot().status() == BenchmarkJob.Status.RUNNING) {
            Thread.sleep(5);
        }
        return job.snapshot();
    }

    private void sameSeed() throws InterruptedException {
        for (Map.Entry<String, List<String>> group : BenchmarkCatalog.groups().entrySet()) {
            BenchmarkSettings settings = settings(group.getKey(), group.getValue(), 500, 3);
            checks.equal(complete(settings).stream().map(BenchmarkRow::operations).toList(),
                    complete(settings).stream().map(BenchmarkRow::operations).toList(), "T23 " + group.getKey());
        }
    }

    private void cancel() throws InterruptedException {
        try (BenchmarkService service = new BenchmarkService(60_000)) {
            BenchmarkSettings slow = new BenchmarkSettings("search", List.of("linear"), List.of(200_000),
                    Distribution.RANDOM, 30, 20, 42, 5_000);
            BenchmarkJob job = service.start(slow).orElseThrow();
            checks.check(service.start(slow).isEmpty(), "only one job at a time");
            Thread.sleep(300);
            long begin = System.nanoTime();
            checks.equal(BenchmarkJob.Status.CANCELLED, service.cancel(job).status(), "T22");
            checks.check(System.nanoTime() - begin < 1_000_000_000L, "T22: within one second");
            checks.check(service.runningId().isEmpty(), "nothing runs any more");
        }
    }

    private void timeLimit() throws InterruptedException {
        try (BenchmarkService service = new BenchmarkService(700)) {
            BenchmarkJob job = service.start(new BenchmarkSettings("search", List.of("linear"),
                    List.of(1_000, 200_000), Distribution.RANDOM, 30, 1, 42, 5_000)).orElseThrow();
            BenchmarkJob.Snapshot snapshot = waitFor(job);
            checks.equal(BenchmarkJob.Status.TIME_LIMIT, snapshot.status(), "status");
            checks.check(!snapshot.rows().isEmpty(), "the finished part is kept");
            checks.check(snapshot.percent() < 100, "marked as incomplete");
        }
    }
}
