package algosystem.benchmark;

import algosystem.sort.SortAlgorithm;
import algosystem.sort.SortRun;

/** Sorts a fresh copy of the data in every run. */
final class SortTask implements BenchmarkTask {

    private final SortAlgorithm algorithm;
    private final int[] data;
    private int[] copy;

    SortTask(SortAlgorithm algorithm, int[] data) {
        this.algorithm = algorithm;
        this.data = data;
    }

    @Override
    public void prepare() {
        copy = data.clone();
    }

    @Override
    public long run(StopSignal stop) {
        algorithm.sort(SortRun.timing(copy, stop::check));
        return copy[copy.length / 2];
    }

    @Override
    public long countOperations(StopSignal stop) {
        SortRun run = SortRun.counting(data.clone(), stop::check);
        algorithm.sort(run);
        return run.comparisons();
    }
}
