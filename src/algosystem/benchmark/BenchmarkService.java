package algosystem.benchmark;

import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Runs at most one measurement at a time and remembers only the latest one. */
public final class BenchmarkService implements AutoCloseable {

    private static final int ID_BYTES = 8;

    private final long limitMillis;
    private final SecureRandom random = new SecureRandom();
    private final ExecutorService worker = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "benchmark");
        thread.setDaemon(true);
        return thread;
    });
    private BenchmarkJob latest;

    public BenchmarkService(long limitMillis) {
        this.limitMillis = limitMillis;
    }

    /** @return the new job, or empty if another one is still running */
    public synchronized Optional<BenchmarkJob> start(BenchmarkSettings settings) {
        if (latest != null && latest.isRunning()) {
            return Optional.empty();
        }
        byte[] id = new byte[ID_BYTES];
        random.nextBytes(id);
        latest = new BenchmarkJob(HexFormat.of().formatHex(id), settings, limitMillis);
        worker.execute(latest);
        return Optional.of(latest);
    }

    public synchronized Optional<BenchmarkJob> find(String id) {
        return Optional.ofNullable(latest).filter(job -> job.id().equals(id));
    }

    /** @return id of the running job if there is one */
    public synchronized Optional<String> runningId() {
        return Optional.ofNullable(latest).filter(BenchmarkJob::isRunning).map(BenchmarkJob::id);
    }

    public BenchmarkJob.Snapshot cancel(BenchmarkJob job) {
        try {
            return job.cancel();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return job.snapshot();
        }
    }

    @Override
    public void close() {
        BenchmarkJob job;
        synchronized (this) {
            job = latest;
        }
        if (job != null) {
            cancel(job);
        }
        worker.shutdownNow();
    }
}
