package algosystem.sort;

import algosystem.core.AlgorithmInfo;
import algosystem.core.StepType;

/** Splits in halves and merges the sorted halves. */
public final class MergeSort implements SortAlgorithm {

    @Override
    public AlgorithmInfo info() {
        return new AlgorithmInfo("merge", "sort", "O(n log n)", "O(n log n)", "O(n log n)", "O(n)", false, 5);
    }

    @Override
    public boolean stable() {
        return true;
    }

    @Override
    public boolean quadratic() {
        return false;
    }

    @Override
    public void sort(SortRun run) {
        if (run.isRecording()) {
            run.begin();
        }
        sort(run, 0, run.size() - 1, new int[run.size()], 1);
        if (run.isRecording()) {
            run.finish(false);
        }
    }

    private static void sort(SortRun run, int low, int high, int[] buffer, int depth) {
        if (low >= high) {
            return;
        }
        run.checkStop();
        int middle = low + (high - low) / 2;
        if (run.isRecording()) {
            describe(run, low, middle, high, depth);
            run.step(StepType.VISIT, 1, "sort.split", middle - low + 1, high - middle);
        }
        sort(run, low, middle, buffer, depth + 1);
        sort(run, middle + 1, high, buffer, depth + 1);
        if (run.isRecording()) {
            describe(run, low, middle, high, depth);
        }
        merge(run, low, middle, high, buffer);
    }

    private static void describe(SortRun run, int low, int middle, int high, int depth) {
        run.range(low, high);
        run.boundary(middle + 1);
        run.depth(depth);
    }

    private static void merge(SortRun run, int low, int middle, int high, int[] buffer) {
        int left = low;
        int right = middle + 1;
        for (int target = low; target <= high; target++) {
            boolean takeRight;
            String text = "sort.mergeRest";
            if (left <= middle && right <= high) {
                takeRight = run.greater(left, right); // equal values: the left one first keeps the order
                text = takeRight || run.values[left] < run.values[right] ? "sort.merge" : "sort.mergeEqual";
                if (run.isRecording()) {
                    run.mark("comparing", left, right).step(StepType.COMPARE, 2, "sort.compare",
                            run.valueAt(left), run.valueAt(right));
                }
            } else {
                takeRight = left > middle;
            }
            run.take(takeRight ? right++ : left++, target, buffer);
            if (run.isRecording()) {
                run.markSecond("swapping", target).step(StepType.MOVE, 3, text, buffer[target]);
            }
        }
        run.putBack(low, high, buffer);
        if (run.isRecording()) {
            run.boundary(-1);
            run.step(StepType.MOVE, 4, "sort.putBack", low, high);
        }
    }
}
