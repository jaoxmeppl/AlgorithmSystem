package algosystem.benchmark;

import algosystem.structures.AvlListener;
import algosystem.structures.AvlNode;
import algosystem.structures.AvlTree;
import algosystem.structures.MinHeap;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import java.util.TreeSet;

/** Own AVL tree and heap compared with TreeSet and PriorityQueue from the JDK. */
final class StructureTasks {

    private static final int CHECK_EVERY = 1024;
    private static final Comparator<Integer> NATURAL = Integer::compare;

    private StructureTasks() {
    }

    /** Hides the difference between the own classes and the JDK classes. */
    private interface Container {

        void add(int value);

        int size();

        /** Search for sets, extract the minimum for heaps (argument unused). */
        long use(int value);
    }

    private record AvlContainer(AvlTree tree) implements Container {

        @Override
        public int size() {
            return tree.size();
        }

        static AvlContainer create(long[] counter) {
            AvlTree tree = new AvlTree();
            if (counter != null) {
                tree.setListener(new AvlListener() {
                    @Override
                    public void visited(AvlNode node, int key) {
                        counter[0]++;
                    }
                });
            }
            return new AvlContainer(tree);
        }

        @Override
        public void add(int value) {
            tree.insert(value);
        }

        @Override
        public long use(int value) {
            return tree.contains(value) ? 1 : 0;
        }
    }

    private record TreeSetContainer(TreeSet<Integer> set) implements Container {

        @Override
        public int size() {
            return set.size();
        }

        @Override
        public void add(int value) {
            set.add(value);
        }

        @Override
        public long use(int value) {
            return set.contains(value) ? 1 : 0;
        }
    }

    private record HeapContainer(MinHeap<Integer> heap) implements Container {

        @Override
        public int size() {
            return heap.size();
        }

        @Override
        public void add(int value) {
            heap.insert(value);
        }

        @Override
        public long use(int value) {
            return heap.extractMin();
        }
    }

    private record QueueContainer(PriorityQueue<Integer> queue) implements Container {

        @Override
        public int size() {
            return queue.size();
        }

        @Override
        public void add(int value) {
            queue.add(value);
        }

        @Override
        public long use(int value) {
            return queue.remove();
        }
    }

    private static Container container(String structure, long[] counter) {
        Comparator<Integer> order = counter == null ? NATURAL : (a, b) -> {
            counter[0]++;
            return Integer.compare(a, b);
        };
        return switch (structure) {
            case "avl" -> AvlContainer.create(counter);
            case "treeset" -> new TreeSetContainer(new TreeSet<>(order));
            case "heap" -> new HeapContainer(new MinHeap<>(order));
            default -> new QueueContainer(new PriorityQueue<>(order));
        };
    }

    static List<String> ids() {
        List<String> ids = new ArrayList<>();
        for (String operation : List.of("insert", "search", "extract")) {
            for (String structure : List.of("avl", "treeset", "heap", "pq")) {
                boolean isSet = structure.equals("avl") || structure.equals("treeset");
                if (operation.equals("insert") || isSet == operation.equals("search")) {
                    ids.add(structure + "-" + operation);
                }
            }
        }
        return ids;
    }

    static BenchmarkTask create(String id, int[] data, int[] queries) {
        String[] parts = id.split("-");
        if (parts[1].equals("insert")) {
            return new InsertTask(parts[0], data);
        }
        // A heap is emptied completely, a set is searched
        return new UseTask(parts[0], data, parts[1].equals("extract") ? data : queries);
    }

    private static void fill(Container container, int[] data, StopSignal stop) {
        for (int i = 0; i < data.length; i++) {
            if (stop != null && i % CHECK_EVERY == 0) {
                stop.check();
            }
            container.add(data[i]);
        }
    }

    private static long useAll(Container container, int[] arguments, StopSignal stop) {
        long sum = 0;
        for (int i = 0; i < arguments.length; i++) {
            if (stop != null && i % CHECK_EVERY == 0) {
                stop.check();
            }
            sum += container.use(arguments[i]);
        }
        return sum;
    }

    private record InsertTask(String structure, int[] data) implements BenchmarkTask {

        @Override
        public long run(StopSignal stop) {
            Container container = container(structure, null);
            fill(container, data, stop);
            return container.size();
        }

        @Override
        public long countOperations(StopSignal stop) {
            long[] counter = {0};
            fill(container(structure, counter), data, stop);
            return counter[0];
        }
    }

    private static final class UseTask implements BenchmarkTask {

        private final String structure;
        private final int[] data;
        private final int[] arguments;
        private Container prepared;

        UseTask(String structure, int[] data, int[] arguments) {
            this.structure = structure;
            this.data = data;
            this.arguments = arguments;
        }

        @Override
        public void prepare() {
            if (prepared == null || arguments == data) { // a heap is empty after a run, a set can be reused
                prepared = container(structure, null);
                fill(prepared, data, null);
            }
        }

        @Override
        public long run(StopSignal stop) {
            return useAll(prepared, arguments, stop);
        }

        @Override
        public long countOperations(StopSignal stop) {
            long[] counter = {0};
            Container container = container(structure, counter);
            fill(container, data, stop);
            counter[0] = 0; // building is not part of the operation
            useAll(container, arguments, stop);
            return counter[0];
        }
    }
}
