package algosystem.search;

import algosystem.core.AlgorithmInfo;

/** Chooses the test positions with Fibonacci numbers, so it needs only addition and subtraction. */
public final class FibonacciSearch implements SearchAlgorithm {

    @Override
    public AlgorithmInfo info() {
        return new AlgorithmInfo("fibonacci", "search", "O(1)", "O(log n)", "O(log n)", "O(1)", true, 7);
    }

    @Override
    public int search(int[] array, int target, SearchTrace trace) {
        // long, because the next Fibonacci number can be larger than the largest int
        long smaller = 0;
        long middle = 1;
        long larger = 1;
        while (larger < array.length) {
            smaller = middle;
            middle = larger;
            larger = smaller + middle;
        }
        int low = 0;
        int high = array.length - 1;
        while (larger > 1 && low <= high) {
            int position = (int) Math.min(low - 1 + smaller, high);
            trace.block(low, position, (int) smaller);
            if (trace.equal(array[position], target)) {
                return trace.found(low, high, position, 3);
            }
            if (trace.less(array[position], target)) {
                if (trace.isRecording()) {
                    trace.step(low, high, position, "current", 4, "search.fibonacci.less",
                            smaller, array[position], target);
                }
                low = position + 1;
                larger = middle;
                middle = smaller;
                smaller = larger - middle;
            } else {
                if (trace.isRecording()) {
                    trace.step(low, high, position, "current", 5, "search.fibonacci.greater",
                            smaller, array[position], target);
                }
                high = position - 1;
                larger = smaller;
                middle = middle - smaller;
                smaller = larger - middle;
            }
        }
        if (low <= high) { // exactly one element is left
            if (trace.equal(array[low], target)) {
                return trace.found(low, high, low, 6);
            }
            if (trace.isRecording()) {
                trace.step(low, high, low, "current", 6, "search.fibonacci.last", array[low], target);
            }
        }
        return trace.notFound(6);
    }
}
