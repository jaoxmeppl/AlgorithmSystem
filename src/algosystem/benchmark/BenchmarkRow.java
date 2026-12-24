package algosystem.benchmark;

import java.util.Arrays;

/**
 * Measured result of one algorithm and one size. Times are nanoseconds per run.
 *
 * @param operations  comparisons, for graphs inspected edges
 * @param repetitions number of runs that were really measured
 */
public record BenchmarkRow(String algorithm, int size, long median, long minimum, long maximum, long deviation,
                           long operations, int repetitions, boolean sortedFirst) {

    static BenchmarkRow of(String algorithm, int size, long[] samples, long operations, boolean sortedFirst) {
        long[] sorted = samples.clone();
        Arrays.sort(sorted);
        int count = sorted.length;
        long median = count % 2 == 1 ? sorted[count / 2] : (sorted[count / 2 - 1] + sorted[count / 2]) / 2;
        double mean = Arrays.stream(sorted).average().orElseThrow();
        double squares = Arrays.stream(sorted).mapToDouble(sample -> (sample - mean) * (sample - mean)).sum();
        long deviation = count < 2 ? 0 : Math.round(Math.sqrt(squares / (count - 1)));
        return new BenchmarkRow(algorithm, size, median, sorted[0], sorted[count - 1], deviation,
                operations, count, sortedFirst);
    }
}
