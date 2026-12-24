package algosystem.test;

import java.util.Objects;

/** Counts checks and stops a test at the first wrong result. */
final class Checks {

    /** Code that may throw anything. */
    @FunctionalInterface
    interface Body {
        void run() throws Exception;
    }

    private long count;

    void check(boolean condition, String message) {
        count++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    void equal(Object expected, Object actual, String message) {
        count++;
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError(message + ": expected <" + expected + "> but was <" + actual + ">");
        }
    }

    void fails(Class<? extends Exception> expected, Body body, String message) {
        count++;
        try {
            body.run();
        } catch (Exception e) {
            if (expected.isInstance(e)) {
                return;
            }
            throw new AssertionError(message + ": wrong exception", e);
        }
        throw new AssertionError(message + ": no exception");
    }

    long count() {
        return count;
    }
}
