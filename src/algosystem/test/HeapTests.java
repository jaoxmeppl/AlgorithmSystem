package algosystem.test;

import algosystem.core.Step;
import algosystem.core.StepType;
import algosystem.core.Translator;
import algosystem.structures.HeapDemo;
import algosystem.structures.HeapState;
import algosystem.structures.MinHeap;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Random;

final class HeapTests {

    private final Checks checks;
    private final Translator texts;

    HeapTests(Checks checks, Translator texts) {
        this.checks = checks;
        this.texts = texts;
    }

    void addTo(Map<String, Checks.Body> tests) {
        tests.put("Heap: 20,000 random operations against PriorityQueue", this::random);
        tests.put("Heap: reference cases", this::referenceCases);
        tests.put("Heap: empty heap, equal and descending values", this::edgeCases);
    }

    private void random() {
        long seed = 5;
        Random random = new Random(seed);
        MinHeap<Integer> heap = new MinHeap<>(Comparator.naturalOrder());
        PriorityQueue<Integer> reference = new PriorityQueue<>();
        for (int i = 0; i < 20_000; i++) {
            String info = "seed " + seed + ", operation " + i;
            int choice = random.nextInt(200);
            if (choice == 0) {
                List<Integer> values = random.ints(random.nextInt(60), -99, 99).boxed().toList();
                heap.build(values);
                reference.clear();
                reference.addAll(values);
            } else if (choice < 110 || reference.isEmpty()) {
                int value = random.nextInt(100);
                heap.insert(value);
                reference.add(value);
            } else {
                checks.equal(reference.peek(), heap.peek(), "peek, " + info);
                checks.equal(reference.remove(), heap.extractMin(), "extract, " + info);
            }
            checks.check(heap.isHeap(), "heap order, " + info);
            checks.equal(reference.size(), heap.size(), "size, " + info);
        }
    }

    private void referenceCases() {
        HeapDemo demo = new HeapDemo(List.of());
        List.of(5, 3, 8, 1).forEach(demo::insert);
        checks.equal(List.of(1, 3, 8, 5), demo.values(), "insert 5, 3, 8, 1");
        demo.extractMin();
        checks.equal(1, demo.trace().last().state().taken(), "minimum");
        checks.equal(List.of(3, 5, 8), demo.values(), "after extracting");
        HeapDemo built = new HeapDemo(List.of());
        built.build(List.of(9, 4, 7, 1, 2));
        checks.equal(List.of(1, 2, 7, 4, 9), built.values(), "build from 9, 4, 7, 1, 2");
        for (Step<HeapState> step : built.trace().steps()) {
            checks.equal(5, step.state().items().size(), "no element is lost");
            checks.check(!texts.text(step.explanation()).contains("{"), "unfilled text");
        }
    }

    private void edgeCases() {
        HeapDemo empty = new HeapDemo(List.of());
        empty.extractMin();
        empty.peek();
        checks.equal(StepType.NOT_FOUND, empty.trace().last().type(), "T12");
        HeapDemo equal = new HeapDemo(List.of(2, 2, 2));
        for (int i = 0; i < 3; i++) {
            equal.extractMin();
            checks.equal(2, equal.trace().last().state().taken(), "T13");
        }
        checks.equal(List.of(), equal.values(), "T13: empty at the end");
        HeapDemo descending = new HeapDemo(List.of());
        for (int value = 50; value > 0; value--) {
            descending.insert(value);
            checks.equal(value, descending.values().get(0), "T14");
        }
        checks.fails(IllegalArgumentException.class, () -> new HeapDemo(List.of(3, 1)), "not in heap order");
    }
}
