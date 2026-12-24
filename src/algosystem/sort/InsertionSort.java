package algosystem.sort;

import algosystem.core.AlgorithmInfo;
import algosystem.core.StepType;

/** Puts each element into its place in the sorted left part. */
public final class InsertionSort implements SortAlgorithm {

    @Override
    public AlgorithmInfo info() {
        return new AlgorithmInfo("insertion", "sort", "O(n)", "O(n^2)", "O(n^2)", "O(1)", false, 4);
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
        for (int next = 1; next < run.size(); next++) {
            run.checkStop();
            insert(run, next);
        }
        if (run.isRecording()) {
            run.finish(false);
        }
    }

    private static void insert(SortRun run, int next) {
        int key = run.values[next];
        if (run.isRecording()) {
            run.pass(next);
            run.range(0, next - 1);
            run.lift(next);
            run.step(StepType.MOVE, 1, "sort.takeKey", key);
        }
        int gap = next;
        while (gap > 0) {
            boolean larger = run.greaterThan(gap - 1, key);
            if (run.isRecording()) {
                run.mark("comparing", gap - 1).step(StepType.COMPARE, 2,
                        larger ? "sort.compare" : "sort.noShift", run.valueAt(gap - 1), key);
            }
            if (!larger) {
                break;
            }
            run.shiftRight(gap - 1);
            gap--;
            if (run.isRecording()) {
                run.range(0, next);
                run.mark("swapping", gap + 1).step(StepType.MOVE, 2, "sort.shift", run.valueAt(gap + 1));
            }
        }
        run.values[gap] = key;
        if (run.isRecording()) {
            run.range(0, next);
            run.lower();
            run.mark("comparing", gap).step(StepType.MOVE, 3, "sort.insert", key, gap);
        }
    }
}
