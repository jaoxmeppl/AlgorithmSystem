package algosystem.search;

public final class InterpolationSearch implements SearchAlgorithm {

    @Override public String name() { return "Interpolation Search"; }
    @Override public String bestCase() { return "O(1)"; }
    @Override public String averageCase() { return "O(log log n)*"; }
    @Override public String worstCase() { return "O(n)"; }
    @Override public boolean requiresSortedArray() { return true; }

    @Override
    public String explanation() {
        return """
                Estimates the position from the value, like opening a phone book near the right letter:
                  pos = low + (target - a[low]) * (high - low) / (a[high] - a[low])
                + Extremely fast on evenly distributed values (* average holds only for those).
                - Degrades to O(n) on very uneven values; the array must be sorted.""";
    }

    @Override
    public int search(int[] array, int target, SearchTrace trace) {
        int low = 0;
        int high = array.length - 1;
        while (low <= high) {
            trace.nextIteration();
            if (trace.less(target, array[low]) || trace.less(array[high], target)) {
                trace.step(low, high, -1, "%d lies outside the values %d..%d -> stop",
                        target, array[low], array[high]);
                return -1;
            }
            int pos = estimate(array, target, low, high);
            if (trace.equal(array[pos], target)) {
                trace.step(low, high, pos, "estimated a[%d] = %d matches the target -> FOUND", pos, array[pos]);
                return pos;
            }
            if (trace.less(array[pos], target)) {
                trace.step(low, high, pos, "estimated a[%d] = %d < %d -> continue to the right",
                        pos, array[pos], target);
                low = pos + 1;
            } else {
                trace.step(low, high, pos, "estimated a[%d] = %d > %d -> continue to the left",
                        pos, array[pos], target);
                high = pos - 1;
            }
        }
        return -1;
    }

    private static int estimate(int[] array, int target, int low, int high) {
        long valueRange = (long) array[high] - array[low];
        if (valueRange == 0) {
            return low; // all values equal: avoid division by zero
        }
        long offset = ((long) target - array[low]) * (high - low) / valueRange;
        return low + (int) offset;
    }
}
