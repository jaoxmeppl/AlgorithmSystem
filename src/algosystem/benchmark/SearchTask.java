package algosystem.benchmark;

import algosystem.search.SearchAlgorithm;
import algosystem.search.SearchTrace;

import java.util.Arrays;

/** Many searches in one run, because a single search is too short to be timed. */
final class SearchTask implements BenchmarkTask {

    private static final int CHECK_EVERY = 16;

    private final SearchAlgorithm algorithm;
    private final int[] values;
    private final int[] queries;
    private final boolean sortedFirst;

    SearchTask(SearchAlgorithm algorithm, int[] data, int[] queries, Distribution distribution) {
        this.algorithm = algorithm;
        this.values = data.clone();
        this.queries = queries;
        this.sortedFirst = algorithm.info().needsSorted() && distribution != Distribution.SORTED;
        if (sortedFirst) {
            Arrays.sort(values);
        }
    }

    @Override
    public long run(StopSignal stop) {
        SearchTrace trace = SearchTrace.timing();
        long sum = 0;
        for (int i = 0; i < queries.length; i++) {
            if (i % CHECK_EVERY == 0) {
                stop.check();
            }
            sum += algorithm.search(values, queries[i], trace);
        }
        return sum;
    }

    @Override
    public long countOperations(StopSignal stop) {
        SearchTrace trace = SearchTrace.counting();
        for (int query : queries) {
            stop.check();
            algorithm.search(values, query, trace);
        }
        return trace.comparisons();
    }

    @Override
    public boolean sortedFirst() {
        return sortedFirst;
    }
}
