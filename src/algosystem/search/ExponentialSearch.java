package algosystem.search;

import algosystem.core.AlgorithmInfo;

/** Doubles an index until it passes the target, then searches the last range with binary search. */
public final class ExponentialSearch implements SearchAlgorithm {

    private static final int[] CODE_LINES = {3, 3, 3, 3};

    @Override
    public AlgorithmInfo info() {
        return new AlgorithmInfo("exponential", "search", "O(1)", "O(log i)", "O(log n)", "O(1)", true, 4);
    }

    @Override
    public int search(int[] array, int target, SearchTrace trace) {
        int last = array.length - 1;
        if (last < 0) {
            return trace.notFound(0);
        }
        if (trace.equal(array[0], target)) {
            return trace.found(0, last, 0, 0);
        }
        if (trace.isRecording()) {
            trace.step(0, last, 0, "current", 0, "search.exponential.first", array[0], target);
        }
        long bound = 1; // long, because doubling could overflow for huge arrays
        while (bound <= last && trace.less(array[(int) bound], target)) {
            if (trace.isRecording()) {
                trace.step((int) bound, last, (int) bound, "current", 2, "search.exponential.double",
                        bound, array[(int) bound], target);
            }
            bound *= 2;
        }
        int low = (int) (bound / 2);
        int high = (int) Math.min(bound, last);
        if (trace.isRecording()) {
            trace.step(low, high, bound <= last ? high : -1, "current", 3, "search.exponential.range", low, high);
        }
        return BinarySearch.searchRange(array, target, low, high, trace, CODE_LINES);
    }
}
