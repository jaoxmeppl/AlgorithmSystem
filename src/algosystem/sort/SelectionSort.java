package algosystem.sort;

import algosystem.core.AlgorithmInfo;
import algosystem.core.StepType;

/** Finds the smallest remaining value and puts it in front. */
public final class SelectionSort implements SortAlgorithm {

    @Override
    public AlgorithmInfo info() {
        return new AlgorithmInfo("selection", "sort", "O(n^2)", "O(n^2)", "O(n^2)", "O(1)", false, 4);
    }

    @Override
    public boolean stable() {
        return false;
    }

    @Override
    public boolean quadratic() {
        return true;
    }

    @Override
    public void sort(SortRun run) {
        if (run.isRecording()) {
            run.begin();
        }
        int last = run.size() - 1;
        for (int front = 0; front < last; front++) {
            run.checkStop();
            run.pass(front + 1);
            run.range(front, last);
            int minimum = front;
            if (run.isRecording()) {
                run.mark("minimum", front).step(StepType.VISIT, 0, "sort.selection.first", run.valueAt(front));
            }
            for (int i = front + 1; i <= last; i++) {
                boolean smaller = run.greater(minimum, i);
                if (run.isRecording()) {
                    run.mark("minimum", minimum).mark("comparing", i, minimum).step(StepType.COMPARE, 1,
                            smaller ? "sort.compare" : "sort.selection.keep", run.valueAt(i), run.valueAt(minimum));
                }
                if (smaller) {
                    minimum = i;
                    if (run.isRecording()) {
                        run.mark("minimum", i).step(StepType.UPDATE, 1, "sort.newMinimum", run.valueAt(i));
                    }
                }
            }
            run.swap(front, minimum);
            if (run.isRecording()) {
                if (minimum != front) {
                    run.mark("swapping", front, minimum).step(StepType.SWAP, 2, "sort.selection.swap",
                            run.valueAt(front), run.valueAt(minimum));
                }
                run.done(front);
                run.step(StepType.UPDATE, 3, "sort.fixed", run.valueAt(front));
            }
        }
        if (run.isRecording()) {
            run.finish(true);
        }
    }
}
