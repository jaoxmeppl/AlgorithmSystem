package algosystem.search;

import algosystem.core.AlgorithmInfo;

/** Estimates the position from the value, like opening a phone book near the right letter. */
public final class InterpolationSearch implements SearchAlgorithm {

    @Override
    public AlgorithmInfo info() {
        return new AlgorithmInfo("interpolation", "search", "O(1)", "O(log log n)", "O(n)", "O(1)", true, 5);
    }

    @Override
    public int search(int[] array, int target, SearchTrace trace) {
        int low = 0;
        int high = array.length - 1;
        while (low <= high) {
            if (trace.less(target, array[low]) || trace.less(array[high], target)) {
                if (trace.isRecording()) {
                    trace.step(low, high, -1, "current", 0, "search.interpolation.outside",
                            target, array[low], array[high]);
                }
                return trace.notFound(4);
            }
            int position = estimate(array, target, low, high);
            if (trace.isRecording()) {
                trace.step(low, high, position, "estimate", 1,
                        array[low] == array[high] ? "search.interpolation.equal" : "search.interpolation.inside",
                        target, array[low], array[high], low, high, position);
            }
            if (trace.equal(array[position], target)) {
                return trace.found(low, high, position, 2);
            }
            if (trace.less(array[position], target)) {
                if (trace.isRecording()) {
                    trace.step(low, high, position, "current", 3, "search.interpolation.less",
                            target, position, array[position]);
                }
                low = position + 1;
            } else {
                if (trace.isRecording()) {
                    trace.step(low, high, position, "current", 3, "search.interpolation.greater",
                            target, position, array[position]);
                }
                high = position - 1;
            }
        }
        return trace.notFound(4);
    }

    private static int estimate(int[] array, int target, int low, int high) {
        long valueRange = (long) array[high] - array[low];
        if (valueRange == 0) {
            return low; // all values equal: avoid division by zero
        }
        // Cannot overflow: both factors are below 2^32 and 2^31.
        return low + (int) (((long) target - array[low]) * (high - low) / valueRange);
    }
}
