package algosystem.search;

import algosystem.core.AlgorithmInfo;

/** Looks at one element after the other. */
public final class LinearSearch implements SearchAlgorithm {

    @Override
    public AlgorithmInfo info() {
        return new AlgorithmInfo("linear", "search", "O(1)", "O(n)", "O(n)", "O(1)", false, 3);
    }

    @Override
    public int search(int[] array, int target, SearchTrace trace) {
        int last = array.length - 1;
        for (int i = 0; i <= last; i++) {
            if (trace.equal(array[i], target)) {
                return trace.found(i, last, i, 1);
            }
            if (trace.isRecording()) {
                trace.step(i, last, i, "current", 1, "search.linear.next", i, array[i], target);
            }
        }
        return trace.notFound(2);
    }
}
