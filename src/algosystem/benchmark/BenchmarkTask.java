package algosystem.benchmark;

/** One algorithm together with its input data. */
interface BenchmarkTask {

    /** Not measured: creates what one run consumes. */
    default void prepare() {
    }

    /** The measured work. The result is used, so the JIT compiler cannot remove the work. */
    long run(StopSignal stop);

    /** Runs the same work once more and counts comparisons (graphs: inspected edges). */
    long countOperations(StopSignal stop);

    /** True if the data was sorted first because the algorithm needs it. Sorting is not measured. */
    default boolean sortedFirst() {
        return false;
    }
}
