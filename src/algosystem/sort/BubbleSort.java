package algosystem.sort;

import algosystem.core.AlgorithmInfo;
import algosystem.core.StepType;

/** Swaps neighbours until the largest values have moved to the end. */
public final class BubbleSort implements SortAlgorithm {

    @Override
    public AlgorithmInfo info() {
        return new AlgorithmInfo("bubble", "sort", "O(n)", "O(n^2)", "O(n^2)", "O(1)", false, 5);
    }

    @Override
    public boolean stable() {
        return true;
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
        boolean swapped = true;
        for (int end = run.size() - 1; end > 0 && swapped; end--) {
            run.checkStop();
            run.pass(run.size() - end);
            run.range(0, end);
            swapped = false;
            for (int i = 0; i < end; i++) {
                boolean larger = run.greater(i, i + 1);
                if (run.isRecording()) {
                    run.mark("comparing", i, i + 1).step(StepType.COMPARE, 1,
                            larger ? "sort.compare" : "sort.noSwap", run.valueAt(i), run.valueAt(i + 1));
                }
                if (larger) {
                    run.swap(i, i + 1);
                    swapped = true;
                    if (run.isRecording()) {
                        run.mark("swapping", i, i + 1).step(StepType.SWAP, 2, "sort.swap",
                                run.valueAt(i + 1), run.valueAt(i));
                    }
                }
            }
            if (run.isRecording()) {
                run.done(end);
                run.step(StepType.UPDATE, swapped ? 3 : 4, swapped ? "sort.fixed" : "sort.earlyStop",
                        run.valueAt(end));
            }
        }
        if (run.isRecording()) {
            run.finish(true);
        }
    }
}
