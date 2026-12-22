package algosystem.search;

public final class BinarySearch implements SearchAlgorithm {

    @Override public String name() { return "Binary Search"; }
    @Override public String bestCase() { return "O(1)"; }
    @Override public String averageCase() { return "O(log n)"; }
    @Override public String worstCase() { return "O(log n)"; }
    @Override public boolean requiresSortedArray() { return true; }

    @Override
    public String explanation() {
        return """
                Inspects the middle of the range and throws away the half that cannot contain the target.
                + Very fast: 1,000,000 elements need at most 20 passes.
                - The array must be sorted.""";
    }

    @Override
    public int search(int[] array, int target, SearchTrace trace) {
        return searchRange(array, target, 0, array.length - 1, trace);
    }

    /** Binary search inside [low..high]; also used by {@link ExponentialSearch}. */
    static int searchRange(int[] array, int target, int low, int high, SearchTrace trace) {
        while (low <= high) {
            trace.nextIteration();
            int mid = low + (high - low) / 2; // avoids the overflow of (low + high) / 2
            if (trace.equal(array[mid], target)) {
                trace.step(low, high, mid, "middle a[%d] = %d matches the target -> FOUND", mid, array[mid]);
                return mid;
            }
            if (trace.less(array[mid], target)) {
                trace.step(low, high, mid, "middle a[%d] = %d < %d -> drop the left half", mid, array[mid], target);
                low = mid + 1;
            } else {
                trace.step(low, high, mid, "middle a[%d] = %d > %d -> drop the right half", mid, array[mid], target);
                high = mid - 1;
            }
        }
        return -1;
    }
}
