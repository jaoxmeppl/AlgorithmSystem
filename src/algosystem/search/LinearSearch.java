package algosystem.search;

public final class LinearSearch implements SearchAlgorithm {

    @Override public String name() { return "Linear Search"; }
    @Override public String bestCase() { return "O(1)"; }
    @Override public String averageCase() { return "O(n)"; }
    @Override public String worstCase() { return "O(n)"; }
    @Override public boolean requiresSortedArray() { return false; }

    @Override
    public String explanation() {
        return """
                Looks at every element from left to right until the target is found.
                + Works on unsorted arrays, very simple.
                - Slow for large arrays: every element may have to be checked.""";
    }

    @Override
    public int search(int[] array, int target, SearchTrace trace) {
        int last = array.length - 1;
        for (int i = 0; i <= last; i++) {
            trace.nextIteration();
            if (trace.equal(array[i], target)) {
                trace.step(i, last, i, "a[%d] = %d matches the target -> FOUND", i, array[i]);
                return i;
            }
            trace.step(i, last, i, "a[%d] = %d is not %d -> go to the next element", i, array[i], target);
        }
        return -1;
    }
}
