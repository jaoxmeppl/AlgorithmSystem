package algosystem.sort;

import algosystem.core.AlgorithmInfo;
import algosystem.core.StepType;

/** Builds a max-heap and moves the maximum to the end again and again. */
public final class HeapSort implements SortAlgorithm {

    @Override
    public AlgorithmInfo info() {
        return new AlgorithmInfo("heapsort", "sort", "O(n log n)", "O(n log n)", "O(n log n)", "O(1)", false, 5);
    }

    @Override
    public boolean stable() {
        return false;
    }

    @Override
    public boolean quadratic() {
        return false;
    }

    @Override
    public void sort(SortRun run) {
        int size = run.size();
        if (run.isRecording()) {
            run.heapSize(size);
            run.begin();
        }
        for (int i = size / 2 - 1; i >= 0; i--) {
            run.checkStop();
            siftDown(run, i, size);
        }
        if (run.isRecording() && size > 0) {
            run.step(StepType.UPDATE, 0, "sort.heapBuilt", run.valueAt(0));
        }
        for (int last = size - 1; last > 0; last--) {
            run.checkStop();
            run.swap(0, last);
            if (run.isRecording()) {
                run.heapSize(last);
                run.done(last);
                run.mark("swapping", 0, last).step(StepType.SWAP, 2, "sort.heapTake", run.valueAt(last));
            }
            siftDown(run, 0, last);
        }
        if (run.isRecording()) {
            run.finish(true);
        }
    }

    private static void siftDown(SortRun run, int start, int size) {
        int node = start;
        while (2 * node + 1 < size) {
            int child = largerChild(run, node, size);
            boolean larger = run.greater(child, node);
            if (run.isRecording()) {
                run.mark("comparing", child, node).step(StepType.COMPARE, 4,
                        larger ? "sort.heapChildLarger" : "sort.heapOk", run.valueAt(child), run.valueAt(node));
            }
            if (!larger) {
                return;
            }
            run.swap(node, child);
            if (run.isRecording()) {
                run.mark("swapping", node, child).step(StepType.SWAP, 4, "sort.heapUp",
                        run.valueAt(node), run.valueAt(child));
            }
            node = child;
        }
    }

    private static int largerChild(SortRun run, int node, int size) {
        int left = 2 * node + 1;
        int right = left + 1;
        if (right >= size) {
            return left;
        }
        boolean rightLarger = run.greater(right, left);
        if (run.isRecording()) {
            run.mark("comparing", left, right).step(StepType.COMPARE, 4, "sort.heapChildren",
                    run.valueAt(left), run.valueAt(right), run.valueAt(rightLarger ? right : left));
        }
        return rightLarger ? right : left;
    }
}
