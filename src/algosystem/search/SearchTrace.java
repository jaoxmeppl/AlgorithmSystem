package algosystem.search;

import java.util.ArrayList;
import java.util.List;

/**
 * Collects statistics while an algorithm runs, and (optionally) every step.
 * All element comparisons go through this class, so the counters are always honest.
 */
public final class SearchTrace {

    private final boolean recording;
    private final List<SearchStep> steps = new ArrayList<>();
    private long comparisons;
    private long iterations;

    /** @param recording true = keep every step for display, false = only count (benchmark) */
    public SearchTrace(boolean recording) {
        this.recording = recording;
    }

    /** Call once at the start of every loop pass. */
    public void nextIteration() {
        iterations++;
    }

    /** Counted "a == b". */
    public boolean equal(int a, int b) {
        comparisons++;
        return a == b;
    }

    /** Counted "a < b". */
    public boolean less(int a, int b) {
        comparisons++;
        return a < b;
    }

    /**
     * Records one step.
     *
     * @param low     first index that can still contain the target
     * @param high    last index that can still contain the target
     * @param current inspected index, or -1 if no single element is inspected
     */
    public void step(int low, int high, int current, String format, Object... args) {
        if (recording) {
            steps.add(new SearchStep(low, high, current, String.format(format, args), comparisons));
        }
    }

    public List<SearchStep> steps() {
        return List.copyOf(steps);
    }

    public long comparisons() {
        return comparisons;
    }

    public long iterations() {
        return iterations;
    }
}
