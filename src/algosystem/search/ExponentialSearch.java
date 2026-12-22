package algosystem.search;

public final class ExponentialSearch implements SearchAlgorithm {

    @Override public String name() { return "Exponential Search"; }
    @Override public String bestCase() { return "O(1)"; }
    @Override public String averageCase() { return "O(log i)"; }
    @Override public String worstCase() { return "O(log n)"; }
    @Override public boolean requiresSortedArray() { return true; }

    @Override
    public String explanation() {
        return """
                Checks the indexes 1, 2, 4, 8, ... until the value there is not smaller than the target,
                then runs a binary search in the last range.
                + Great if the target is near the beginning (i = position of the target).
                - The array must be sorted.""";
    }

    @Override
    public int search(int[] array, int target, SearchTrace trace) {
        int n = array.length;
        if (n == 0) {
            return -1;
        }
        trace.nextIteration();
        if (trace.equal(array[0], target)) {
            trace.step(0, n - 1, 0, "a[0] = %d matches the target -> FOUND", array[0]);
            return 0;
        }
        trace.step(0, n - 1, 0, "a[0] = %d is not %d -> start doubling the index", array[0], target);

        int bound = 1;
        while (bound < n) {
            trace.nextIteration();
            if (!trace.less(array[bound], target)) {
                trace.step(bound / 2, bound, bound, "a[%d] = %d >= %d -> binary search in [%d..%d]",
                        bound, array[bound], target, bound / 2, bound);
                break;
            }
            trace.step(bound, n - 1, bound, "a[%d] = %d < %d -> double the index", bound, array[bound], target);
            bound *= 2;
        }
        return BinarySearch.searchRange(array, target, bound / 2, Math.min(bound, n - 1), trace);
    }
}
