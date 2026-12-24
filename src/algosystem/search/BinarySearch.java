package algosystem.search;

import algosystem.core.AlgorithmInfo;

/** Checks the middle and drops the half that cannot contain the target. */
public final class BinarySearch implements SearchAlgorithm {

    private static final int[] CODE_LINES = {3, 4, 5, 6};

    @Override
    public AlgorithmInfo info() {
        return new AlgorithmInfo("binary", "search", "O(1)", "O(log n)", "O(log n)", "O(1)", true, 7);
    }

    @Override
    public int search(int[] array, int target, SearchTrace trace) {
        return searchRange(array, target, 0, array.length - 1, trace, CODE_LINES);
    }

    /** Also used by {@link ExponentialSearch}; lines are the pseudocode lines for hit, less, greater and miss. */
    static int searchRange(int[] array, int target, int from, int to, SearchTrace trace, int[] lines) {
        int low = from;
        int high = to;
        while (low <= high) {
            int mid = low + (high - low) / 2; // avoids the overflow of (low + high) / 2
            if (trace.equal(array[mid], target)) {
                return trace.found(low, high, mid, lines[0]);
            }
            if (trace.less(array[mid], target)) {
                if (trace.isRecording()) {
                    trace.step(low, high, mid, "middle", lines[1], "search.binary.less", array[mid], target);
                }
                low = mid + 1;
            } else {
                if (trace.isRecording()) {
                    trace.step(low, high, mid, "middle", lines[2], "search.binary.greater", array[mid], target);
                }
                high = mid - 1;
            }
        }
        return trace.notFound(lines[3]);
    }
}
