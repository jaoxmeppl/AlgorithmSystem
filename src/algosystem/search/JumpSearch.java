package algosystem.search;

public final class JumpSearch implements SearchAlgorithm {

    @Override public String name() { return "Jump Search"; }
    @Override public String bestCase() { return "O(1)"; }
    @Override public String averageCase() { return "O(sqrt n)"; }
    @Override public String worstCase() { return "O(sqrt n)"; }
    @Override public boolean requiresSortedArray() { return true; }

    @Override
    public String explanation() {
        return """
                Jumps ahead in blocks of size sqrt(n) by checking only the last element of each block.
                Once a block could contain the target, it is scanned linearly.
                + Fewer checks than linear search, only one short backward move.
                - Needs a sorted array and is slower than binary search.""";
    }

    @Override
    public int search(int[] array, int target, SearchTrace trace) {
        int n = array.length;
        if (n == 0) {
            return -1;
        }
        int blockSize = Math.max(1, (int) Math.sqrt(n));
        int start = 0;
        int end = Math.min(blockSize, n) - 1;

        // Phase 1: skip blocks whose last element is still too small.
        while (true) {
            trace.nextIteration();
            if (!trace.less(array[end], target)) {
                trace.step(start, end, end, "block end a[%d] = %d >= %d -> scan block [%d..%d]",
                        end, array[end], target, start, end);
                break;
            }
            trace.step(start, n - 1, end, "block end a[%d] = %d < %d -> jump over block [%d..%d]",
                    end, array[end], target, start, end);
            start = end + 1;
            if (start >= n) {
                return -1;
            }
            end = Math.min(start + blockSize, n) - 1;
        }

        // Phase 2: linear scan inside the block.
        for (int i = start; i <= end; i++) {
            trace.nextIteration();
            if (trace.equal(array[i], target)) {
                trace.step(i, end, i, "a[%d] = %d matches the target -> FOUND", i, array[i]);
                return i;
            }
            if (trace.less(target, array[i])) {
                trace.step(i, end, i, "a[%d] = %d is already larger than %d -> stop", i, array[i], target);
                return -1;
            }
            trace.step(i, end, i, "a[%d] = %d < %d -> next element in the block", i, array[i], target);
        }
        return -1;
    }
}
