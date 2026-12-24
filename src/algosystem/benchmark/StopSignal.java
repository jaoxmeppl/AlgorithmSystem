package algosystem.benchmark;

/** Lets a measurement stop early, either because the user cancelled it or because time is up. */
public final class StopSignal {

    /** Thrown inside a measurement to leave it quickly. */
    static final class Stopped extends RuntimeException {
        private static final long serialVersionUID = 1L;

        Stopped() {
            super("measurement stopped", null, false, false);
        }
    }

    private final long deadlineNanos;
    private volatile boolean cancelled;

    StopSignal(long limitMillis) {
        deadlineNanos = System.nanoTime() + limitMillis * 1_000_000;
    }

    void cancel() {
        cancelled = true;
    }

    boolean isCancelled() {
        return cancelled;
    }

    void check() {
        if (cancelled || System.nanoTime() - deadlineNanos >= 0) {
            throw new Stopped();
        }
    }
}
