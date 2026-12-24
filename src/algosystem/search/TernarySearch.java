package algosystem.search;

import algosystem.core.AlgorithmInfo;

/** Splits the range into three parts with two test positions and keeps one part. */
public final class TernarySearch implements SearchAlgorithm {

    @Override
    public AlgorithmInfo info() {
        return new AlgorithmInfo("ternary", "search", "O(1)", "O(log n)", "O(log n)", "O(1)", true, 8);
    }

    @Override
    public int search(int[] array, int target, SearchTrace trace) {
        int low = 0;
        int high = array.length - 1;
        while (low <= high) {
            int third = (high - low) / 3;
            int first = low + third;
            int second = high - third;
            if (trace.equal(array[first], target)) {
                markOther(trace, second, first);
                return trace.found(low, high, first, 2);
            }
            if (trace.equal(array[second], target)) {
                markOther(trace, first, second);
                return trace.found(low, high, second, 3);
            }
            if (trace.less(target, array[first])) {
                if (trace.isRecording()) {
                    markOther(trace, second, first);
                    trace.step(low, high, first, "middle", 4, "search.ternary.left", target, array[first]);
                }
                high = first - 1;
            } else if (trace.less(array[second], target)) {
                if (trace.isRecording()) {
                    markOther(trace, first, second);
                    trace.step(low, high, second, "middle", 5, "search.ternary.right", target, array[second]);
                }
                low = second + 1;
            } else {
                if (trace.isRecording()) {
                    markOther(trace, second, first);
                    trace.step(low, high, first, "middle", 6, "search.ternary.middle",
                            target, array[first], array[second]);
                }
                low = first + 1;
                high = second - 1;
            }
        }
        return trace.notFound(7);
    }

    /** Both test positions stay visible, even if only one of them decided. */
    private static void markOther(SearchTrace trace, int other, int current) {
        if (trace.isRecording() && other != current) {
            trace.alsoMark(other, "middle");
        }
    }
}
