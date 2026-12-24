package algosystem.benchmark;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** One measurement. It is executed by a single background thread and may be read by others. */
public final class BenchmarkJob implements Runnable {

    /** Life cycle of a job. */
    public enum Status {
        RUNNING, DONE, CANCELLED, TIME_LIMIT, FAILED
    }

    /** Immutable view for the browser. Rows are filled when the job has ended. */
    public record Snapshot(Status status, int percent, String algorithm, int size, List<BenchmarkRow> rows) {
    }

    private final String id;
    private final BenchmarkSettings settings;
    private final StopSignal stop;
    private final int totalRuns;
    private final CountDownLatch ended = new CountDownLatch(1);
    private final List<BenchmarkRow> rows = new ArrayList<>();
    private int finishedRuns;
    private volatile Snapshot snapshot = new Snapshot(Status.RUNNING, 0, "", 0, List.of());
    private volatile long sink; // results are written here so that no work can be optimised away

    BenchmarkJob(String id, BenchmarkSettings settings, long limitMillis) {
        this.id = id;
        this.settings = settings;
        this.stop = new StopSignal(limitMillis);
        this.totalRuns = settings.sizes().size() * settings.algorithms().size()
                * (1 + settings.warmup() + settings.repetitions());
    }

    public String id() {
        return id;
    }

    public BenchmarkSettings settings() {
        return settings;
    }

    public Snapshot snapshot() {
        return snapshot;
    }

    @Override
    public void run() {
        Status status = Status.FAILED;
        try {
            for (int size : settings.sizes()) {
                measure(size);
            }
            status = Status.DONE;
        } catch (StopSignal.Stopped e) {
            status = stop.isCancelled() ? Status.CANCELLED : Status.TIME_LIMIT;
        } finally {
            snapshot = new Snapshot(status, 100 * finishedRuns / totalRuns, "", 0, List.copyOf(rows));
            ended.countDown();
        }
    }

    private void measure(int size) {
        stop.check();
        List<String> names = settings.algorithms();
        progress(names.get(0), size);
        List<BenchmarkTask> tasks = BenchmarkCatalog.tasks(settings, size);
        int count = tasks.size();
        long[] operations = new long[count];
        for (int i = 0; i < count; i++) {
            stop.check();
            progress(names.get(i), size);
            operations[i] = tasks.get(i).countOperations(stop); // separate run: counting must not distort times
            finishedRuns++;
        }
        for (int round = 0; round < settings.warmup(); round++) {
            for (int i = 0; i < count; i++) {
                timedRun(tasks.get(i), names.get(i), size);
            }
        }
        long[][] samples = new long[count][settings.repetitions()];
        int[] measured = new int[count];
        try {
            for (int round = 0; round < settings.repetitions(); round++) {
                for (int i = 0; i < count; i++) {
                    int turn = (i + round) % count; // rotating the order treats all algorithms alike
                    samples[turn][round] = timedRun(tasks.get(turn), names.get(turn), size);
                    measured[turn]++;
                }
            }
        } finally { // also keeps the partial result of a stopped measurement
            for (int i = 0; i < count; i++) {
                if (measured[i] > 0) {
                    rows.add(BenchmarkRow.of(names.get(i), size, Arrays.copyOf(samples[i], measured[i]),
                            operations[i], tasks.get(i).sortedFirst()));
                }
            }
        }
    }

    private long timedRun(BenchmarkTask task, String name, int size) {
        stop.check();
        progress(name, size);
        task.prepare();
        long begin = System.nanoTime();
        long result = task.run(stop);
        long duration = System.nanoTime() - begin;
        sink = sink ^ result;
        finishedRuns++;
        return duration;
    }

    private void progress(String algorithm, int size) {
        snapshot = new Snapshot(Status.RUNNING, 100 * finishedRuns / totalRuns, algorithm, size, List.of());
    }

    /** Asks the job to stop and waits a moment for the partial result. */
    Snapshot cancel() throws InterruptedException {
        stop.cancel();
        ended.await(1, TimeUnit.SECONDS);
        return snapshot;
    }

    boolean isRunning() {
        return snapshot.status() == Status.RUNNING;
    }
}
