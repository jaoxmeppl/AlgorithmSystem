package algosystem.search;

import algosystem.core.Highlight;
import algosystem.core.Message;
import algosystem.core.StepType;
import algosystem.core.Trace;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Watches a running search. All element comparisons go through this class, so the counters are
 * always honest. One final class with a mode is used instead of an interface: the benchmark then
 * runs exactly the same algorithm code without paying for virtual calls or counting.
 */
public final class SearchTrace {

    private final boolean counting;
    private final Trace<SearchState> trace;
    private final int[] values;
    private final int target;
    private long comparisons;
    private final List<Highlight> extra = new ArrayList<>(); // only for the next step
    private int blockFrom = -1;
    private int blockTo = -1;
    private int blockSize;

    private SearchTrace(boolean counting, Trace<SearchState> trace, int[] values, int target) {
        this.counting = counting;
        this.trace = trace;
        this.values = values;
        this.target = target;
    }

    /** Neither counts nor records. */
    public static SearchTrace timing() {
        return new SearchTrace(false, null, null, 0);
    }

    /** Only counts comparisons. */
    public static SearchTrace counting() {
        return new SearchTrace(true, null, null, 0);
    }

    /** Counts and keeps every step for display. */
    public static SearchTrace recording(int[] values, int target) {
        return new SearchTrace(true, new Trace<>(), values.clone(), target);
    }

    /** Counted "a == b". */
    boolean equal(int a, int b) {
        if (counting) {
            comparisons++;
        }
        return a == b;
    }

    /** Counted "a &lt; b". */
    boolean less(int a, int b) {
        if (counting) {
            comparisons++;
        }
        return a < b;
    }

    /** Ask this before calling a step method, so that the benchmark never builds step texts. */
    boolean isRecording() {
        return trace != null;
    }

    /** Marks another element in the next step. */
    void alsoMark(int index, String role) {
        extra.add(Highlight.of(index, role));
    }

    /** Shows the block that is being tested in the next step. */
    void block(int from, int to, int size) {
        blockFrom = from;
        blockTo = to;
        blockSize = size;
    }

    /** Records a normal step; role is the marker of the inspected element, e.g. current or middle. */
    void step(int low, int high, int current, String role, int codeLine, String key, Object... args) {
        add(StepType.COMPARE, low, high, current, role, codeLine, Message.of(key, args));
    }

    /** Records the hit if steps are wanted and returns the index. */
    int found(int low, int high, int index, int codeLine) {
        if (isRecording()) {
            add(StepType.FOUND, low, high, index, "found", codeLine,
                    Message.of("search.found", index, values[index]));
        }
        return index;
    }

    /** Records the miss if steps are wanted and returns -1. */
    int notFound(int codeLine) {
        if (isRecording()) {
            add(StepType.NOT_FOUND, values.length, -1, -1, "current", codeLine,
                    Message.of("search.notFound", target));
        }
        return -1;
    }

    private void add(StepType type, int low, int high, int current, String role, int codeLine, Message text) {
        List<Highlight> highlights = new ArrayList<>(extra);
        extra.clear();
        for (int i = 0; i < values.length; i++) {
            if (i < low || i > high) {
                highlights.add(Highlight.of(i, "excluded"));
            }
        }
        if (low <= high) {
            highlights.add(Highlight.of(low, "low"));
            highlights.add(Highlight.of(high, "high"));
        }
        if (current >= 0) {
            highlights.add(Highlight.of(current, role));
        }
        trace.add(type, highlights, new SearchState(values, target, low, high, current,
                        blockFrom, blockTo, blockSize),
                Map.of("comparisons", comparisons), text, codeLine);
        block(-1, -1, 0);
    }

    public Trace<SearchState> trace() {
        return trace;
    }

    public long comparisons() {
        return comparisons;
    }
}
