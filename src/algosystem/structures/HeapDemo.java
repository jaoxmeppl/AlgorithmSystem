package algosystem.structures;

import algosystem.core.AlgorithmInfo;
import algosystem.core.Highlight;
import algosystem.core.Message;
import algosystem.core.StepType;
import algosystem.core.Trace;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Runs heap operations and records every comparison and swap as its own step. */
public final class HeapDemo {

    private final MinHeap<HeapState.Item> heap = new MinHeap<>(Comparator.comparingInt(HeapState.Item::value));
    private final Trace<HeapState> trace = new Trace<>();
    private int nextId;
    private long comparisons;
    private long swaps;
    private Integer taken;
    private Lines lines = new Lines(1, 1, 2);

    /** Pseudocode lines of the running operation. */
    private record Lines(int siblings, int compare, int swap) {
    }

    /** @throws IllegalArgumentException if the values are not in heap order */
    public HeapDemo(List<Integer> values) {
        heap.load(items(values));
        if (!heap.isHeap()) {
            throw new IllegalArgumentException("not a heap");
        }
        heap.setListener(new Recorder());
    }

    public static List<AlgorithmInfo> infos() {
        return List.of(
                new AlgorithmInfo("heap-insert", "heap", "O(1)", "O(1)", "O(log n)", "O(1)", false, 3),
                new AlgorithmInfo("heap-peek", "heap", "O(1)", "O(1)", "O(1)", "O(1)", false, 1),
                new AlgorithmInfo("heap-extract", "heap", "O(1)", "O(log n)", "O(log n)", "O(1)", false, 4),
                new AlgorithmInfo("heap-build", "heap", "O(n)", "O(n)", "O(n)", "O(1)", false, 3));
    }

    private List<HeapState.Item> items(List<Integer> values) {
        List<HeapState.Item> items = new ArrayList<>();
        for (int value : values) {
            items.add(new HeapState.Item(nextId++, value));
        }
        return items;
    }

    public void insert(int value) {
        lines = new Lines(1, 1, 2);
        heap.insert(new HeapState.Item(nextId++, value));
        add(StepType.DONE, -1, List.of(), "heap.insertDone", value, heap.peek().value());
    }

    public void peek() {
        if (reportEmpty()) {
            return;
        }
        taken = heap.peek().value();
        add(StepType.FOUND, 0, List.of(Highlight.of(0, "found")), "heap.peek", taken);
    }

    public void extractMin() {
        if (reportEmpty()) {
            return;
        }
        int minimum = heap.peek().value();
        add(StepType.VISIT, 0, List.of(Highlight.of(0, "found")), "heap.takeTop", minimum);
        taken = minimum;
        lines = new Lines(2, 3, 3);
        heap.extractMin();
        add(StepType.DONE, -1, List.of(), "heap.extractDone", minimum);
    }

    public void build(List<Integer> values) {
        List<HeapState.Item> items = items(values);
        lines = new Lines(1, 1, 2);
        heap.load(items);
        add(StepType.UPDATE, 0, List.of(), "heap.buildStart", values.size());
        heap.build(items);
        add(StepType.DONE, -1, List.of(), "heap.buildDone", heap.peek().value());
    }

    private boolean reportEmpty() {
        if (heap.isEmpty()) {
            add(StepType.NOT_FOUND, -1, List.of(), "heap.empty");
        }
        return heap.isEmpty();
    }

    private void add(StepType type, int codeLine, List<Highlight> highlights, String text, Object... values) {
        trace.add(type, highlights, new HeapState(heap.items(), taken),
                Map.of("comparisons", comparisons, "swaps", swaps), Message.of(text, values), codeLine);
    }

    private static List<Highlight> pair(int current, int compared) {
        return List.of(Highlight.of(current, "current"), Highlight.of(compared, "compared"));
    }

    public Trace<HeapState> trace() {
        return trace;
    }

    public List<Integer> values() {
        return heap.items().stream().map(HeapState.Item::value).toList();
    }

    private int valueAt(int index) {
        return heap.items().get(index).value();
    }

    private final class Recorder implements HeapListener {

        @Override
        public void appended(int index) {
            add(StepType.UPDATE, 0, List.of(Highlight.of(index, "current")), "heap.appended", valueAt(index), index);
        }

        @Override
        public void lastMovedToTop() {
            if (heap.isEmpty()) {
                add(StepType.MOVE, 1, List.of(), "heap.nowEmpty");
            } else {
                add(StepType.MOVE, 1, List.of(Highlight.of(0, "current")), "heap.lastToTop", valueAt(0));
            }
        }

        @Override
        public void compared(int first, int second, boolean firstIsSmaller) {
            comparisons++;
            boolean siblings = MinHeap.parent(first) == MinHeap.parent(second) && second != 0;
            String text = siblings
                    ? (firstIsSmaller ? "heap.rightSmaller" : "heap.leftSmaller")
                    : (firstIsSmaller ? "heap.childSmaller" : "heap.childNotSmaller");
            add(StepType.COMPARE, siblings ? lines.siblings() : lines.compare(), pair(first, second), text,
                    valueAt(first), valueAt(second));
        }

        @Override
        public void swapped(int parent, int child) {
            swaps++;
            add(StepType.SWAP, lines.swap(), pair(parent, child), "heap.swapped", valueAt(parent), valueAt(child));
        }
    }
}
