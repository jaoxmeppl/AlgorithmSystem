package algosystem.search;

import algosystem.core.AlgorithmInfo;

/** Skips whole blocks and scans only the block that can contain the target. */
public final class JumpSearch implements SearchAlgorithm {

    @Override
    public AlgorithmInfo info() {
        return new AlgorithmInfo("jump", "search", "O(1)", "O(sqrt n)", "O(sqrt n)", "O(1)", true, 5);
    }

    @Override
    public int search(int[] array, int target, SearchTrace trace) {
        int length = array.length;
        int block = Math.max(1, (int) Math.sqrt(length));
        int start = 0;
        while (start < length) {
            int end = Math.min(length - start, block) + start - 1;
            trace.block(start, end, block);
            if (!trace.less(array[end], target)) {
                if (trace.isRecording()) {
                    trace.step(start, length - 1, end, "current", 1, "search.jump.fits", array[end], target);
                }
                return scan(array, target, start, end, trace);
            }
            if (trace.isRecording()) {
                trace.step(start, length - 1, end, "current", 1, "search.jump.skip", array[end], target);
            }
            start = end + 1;
        }
        return trace.notFound(2);
    }

    private static int scan(int[] array, int target, int start, int end, SearchTrace trace) {
        for (int i = start; i <= end; i++) {
            if (trace.equal(array[i], target)) {
                return trace.found(i, end, i, 3);
            }
            if (trace.less(target, array[i])) {
                if (trace.isRecording()) {
                    trace.step(i, end, i, "current", 4, "search.jump.tooLarge", array[i], target);
                }
                return trace.notFound(4);
            }
            if (trace.isRecording()) {
                trace.step(i, end, i, "current", 3, "search.jump.scan", array[i], target);
            }
        }
        return trace.notFound(4);
    }
}
