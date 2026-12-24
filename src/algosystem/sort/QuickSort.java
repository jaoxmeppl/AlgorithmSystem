package algosystem.sort;

import algosystem.core.AlgorithmInfo;
import algosystem.core.StepType;

/** Moves smaller values left of a pivot and larger ones right, then sorts both sides. */
public final class QuickSort implements SortAlgorithm {

    @Override
    public AlgorithmInfo info() {
        return new AlgorithmInfo("quick", "sort", "O(n log n)", "O(n log n)", "O(n^2)", "O(log n)", false, 5);
    }

    @Override
    public boolean stable() {
        return false;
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
        sort(run, 0, run.size() - 1, 1);
        if (run.isRecording()) {
            run.finish(true);
        }
    }

    private static void sort(SortRun run, int from, int to, int depth) {
        int low = from;
        int high = to;
        while (low < high) {
            run.checkStop();
            if (run.isRecording()) {
                run.depth(depth);
            } else {
                medianToEnd(run, low, high);
            }
            int middle = partition(run, low, high);
            // The smaller side is done by recursion, so the stack stays small even in bad cases.
            // The demo always goes left first because that is easier to follow.
            if (run.isRecording() || middle - low < high - middle) {
                sort(run, low, middle - 1, depth + 1);
                low = middle + 1;
            } else {
                sort(run, middle + 1, high, depth + 1);
                high = middle - 1;
            }
        }
        if (run.isRecording() && low == high) {
            run.range(low, high);
            run.done(low);
            run.step(StepType.UPDATE, 0, "sort.fixed", run.valueAt(low));
        }
    }

    /** Large inputs use the median of three values, otherwise sorted data would be the worst case. */
    private static void medianToEnd(SortRun run, int low, int high) {
        int middle = low + (high - low) / 2;
        if (run.greater(low, middle)) {
            run.swap(low, middle);
        }
        if (run.greater(low, high)) {
            run.swap(low, high);
        }
        if (run.greater(high, middle)) {
            run.swap(middle, high);
        }
    }

    private static int partition(SortRun run, int low, int high) {
        int pivot = run.values[high];
        int boundary = low;
        if (run.isRecording()) {
            run.range(low, high);
            run.boundary(boundary);
            run.pivot(high);
            run.step(StepType.VISIT, 1, "sort.pivot", pivot);
        }
        for (int i = low; i < high; i++) {
            boolean smaller = run.smallerThan(i, pivot);
            if (run.isRecording()) {
                run.mark("comparing", i, high).step(StepType.COMPARE, 2,
                        smaller ? "sort.quick.smaller" : "sort.quick.larger", run.valueAt(i), pivot);
            }
            if (smaller) {
                run.swap(boundary, i);
                boundary++;
                if (run.isRecording()) {
                    recordMove(run, boundary, i);
                }
            }
        }
        run.swap(boundary, high);
        if (run.isRecording()) {
            run.done(boundary);
            run.mark("swapping", boundary, high);
            run.step(StepType.SWAP, 3, "sort.pivotPlace", pivot);
            run.clearPivot();
            run.boundary(-1);
        }
        return boundary;
    }

    private static void recordMove(SortRun run, int boundary, int from) {
        run.boundary(boundary);
        if (from == boundary - 1) {
            run.step(StepType.UPDATE, 2, "sort.quick.stay", run.valueAt(from));
        } else {
            run.mark("swapping", boundary - 1, from).step(StepType.SWAP, 2, "sort.quick.swap",
                    run.valueAt(boundary - 1), run.valueAt(from));
        }
    }
}
