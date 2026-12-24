package algosystem.sort;

import algosystem.core.Highlight;
import algosystem.core.Message;
import algosystem.core.StepType;
import algosystem.core.Trace;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * The array while it is being sorted. Every comparison and movement goes through this class. It
 * counts and records them if wanted, so demo and benchmark run exactly the same algorithm code.
 */
public final class SortRun {

    private static final int NONE = -1;

    final int[] values;

    private final boolean counting;
    private final Runnable stopCheck;
    private long comparisons;
    private long swaps;
    private long moves;

    // Only used while recording
    private final Trace<SortState> trace;
    private final int[] original;
    private final int[] row;
    private int[] second;
    private final boolean[] done;
    private final List<Highlight> marks = new ArrayList<>();
    private int lifted = NONE;
    private int pivot = NONE;
    private int low = NONE;
    private int high = NONE;
    private int boundary = NONE;
    private int heapSize = NONE;
    private int pass;
    private int depth;

    private SortRun(int[] values, boolean counting, boolean recording, Runnable stopCheck) {
        this.values = values;
        this.counting = counting;
        this.stopCheck = stopCheck;
        trace = recording ? new Trace<>() : null;
        original = recording ? values.clone() : null;
        row = recording ? new int[values.length] : null;
        done = recording ? new boolean[values.length] : null;
        if (recording) {
            Arrays.setAll(row, i -> i);
        }
    }

    /** Sorts the given array itself; stopCheck may throw an exception to stop a long run. */
    public static SortRun timing(int[] values, Runnable stopCheck) {
        return new SortRun(values, false, false, stopCheck);
    }

    /** Like timing, but counts comparisons and movements. */
    public static SortRun counting(int[] values, Runnable stopCheck) {
        return new SortRun(values, true, false, stopCheck);
    }

    /** Works on a copy and keeps every step for display. */
    public static SortRun recording(int[] values) {
        return new SortRun(values.clone(), true, true, () -> { });
    }

    // ---------------------------------------------------------------- comparing and moving

    int size() {
        return values.length;
    }

    /** Called once per outer round, often enough to stop within a second. */
    void checkStop() {
        stopCheck.run();
    }

    boolean greater(int first, int second) {
        return greaterThan(first, values[second]);
    }

    boolean greaterThan(int position, int value) {
        if (counting) {
            comparisons++;
        }
        return values[position] > value;
    }

    boolean smallerThan(int position, int value) {
        if (counting) {
            comparisons++;
        }
        return values[position] < value;
    }

    void swap(int first, int second) {
        if (first == second) {
            return;
        }
        if (counting) {
            swaps++;
        }
        int value = values[first];
        values[first] = values[second];
        values[second] = value;
        if (isRecording()) {
            swapIds(first, second);
        }
    }

    private void swapIds(int first, int second) {
        int id = row[first];
        row[first] = row[second];
        row[second] = id;
    }

    /** Moves a value one place to the right into the gap. The gap itself moves to the left. */
    void shiftRight(int position) {
        if (counting) {
            moves++;
        }
        values[position + 1] = values[position];
        if (isRecording()) {
            swapIds(position, position + 1); // the lifted key hovers above the gap
        }
    }

    /** Copies a value into the second row. */
    void take(int from, int to, int[] buffer) {
        if (counting) {
            moves++;
        }
        buffer[to] = values[from];
        if (isRecording()) {
            if (second == null) {
                second = new int[row.length];
                Arrays.fill(second, NONE);
            }
            second[to] = row[from];
            row[from] = NONE;
        }
    }

    /** Copies the second row back. */
    void putBack(int from, int to, int[] buffer) {
        System.arraycopy(buffer, from, values, from, to - from + 1);
        if (isRecording()) {
            System.arraycopy(second, from, row, from, to - from + 1);
            second = null;
        }
    }

    // ---------------------------------------------------------------- recording

    /** Ask this before calling one of the methods below, so that the benchmark never does this work. */
    boolean isRecording() {
        return trace != null;
    }

    int valueAt(int position) {
        return original[row[position]];
    }

    /** Marks elements for the next step only. */
    SortRun mark(String role, int... positions) {
        for (int position : positions) {
            marks.add(Highlight.of(row[position], role));
        }
        return this;
    }

    SortRun markSecond(String role, int position) {
        marks.add(Highlight.of(second[position], role));
        return this;
    }

    void range(int from, int to) {
        low = from;
        high = to;
    }

    void boundary(int position) {
        boundary = position;
    }

    void heapSize(int size) {
        heapSize = size;
    }

    void pass(int number) {
        pass = number;
    }

    void depth(int number) {
        depth = number;
    }

    /** Keeps the pivot marked until it is cleared. */
    void pivot(int position) {
        pivot = row[position];
    }

    void clearPivot() {
        pivot = NONE;
    }

    void lift(int position) {
        lifted = row[position];
    }

    void lower() {
        lifted = NONE;
    }

    /** The element at this position never moves again. */
    void done(int position) {
        done[row[position]] = true;
    }

    void step(StepType type, int codeLine, String text, Object... textValues) {
        List<Highlight> highlights = new ArrayList<>(marks);
        marks.clear();
        if (pivot != NONE) {
            highlights.add(Highlight.of(pivot, "pivot"));
        }
        if (lifted != NONE) {
            highlights.add(Highlight.of(lifted, "key"));
        }
        for (int id = 0; id < done.length; id++) {
            if (done[id]) {
                highlights.add(Highlight.of(id, "sorted"));
            }
        }
        trace.add(type, highlights, new SortState(original, row.clone(), second == null ? null : second.clone(),
                        lifted, low, high, boundary, heapSize, pass, depth),
                Map.of("comparisons", comparisons, "swaps", swaps, "moves", moves),
                Message.of(text, textValues), codeLine);
    }

    /** First picture before anything happens. */
    void begin() {
        step(StepType.UPDATE, NONE, "sort.begin");
    }

    /** Last picture: everything is sorted. */
    void finish(boolean swapping) {
        range(NONE, NONE);
        boundary(NONE);
        heapSize(NONE);
        pass(0);
        depth(0);
        clearPivot();
        Arrays.fill(done, true);
        step(StepType.DONE, NONE, swapping ? "sort.done" : "sort.doneMoves", comparisons, swapping ? swaps : moves);
    }

    // ---------------------------------------------------------------- results

    public Trace<SortState> trace() {
        return trace;
    }

    public int[] result() {
        return values.clone();
    }

    public long comparisons() {
        return comparisons;
    }

    public long swaps() {
        return swaps;
    }

    /** Shifted or copied elements. */
    public long moves() {
        return moves;
    }
}
