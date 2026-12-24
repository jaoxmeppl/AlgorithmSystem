package algosystem.benchmark;

import algosystem.graph.Graph;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Creates reproducible input data from a seed. */
public final class DataGenerator {

    private static final int VALUES_PER_ELEMENT = 10; // leaves gaps, so searches can miss
    private static final int UNIQUE_VALUES = 10;
    private static final int CLUSTERS = 8;
    private static final int EDGES_PER_NODE = 4;
    private static final int MAX_WEIGHT = 100;

    private DataGenerator() {
    }

    public static int[] values(int size, Distribution distribution, int seed) {
        Random random = new Random(seed);
        int range = size * VALUES_PER_ELEMENT;
        int[] values = new int[size];
        switch (distribution) {
            case FEW_UNIQUE -> Arrays.setAll(values, i -> random.nextInt(UNIQUE_VALUES) * VALUES_PER_ELEMENT);
            case CLUSTERED -> {
                int distance = Integer.MAX_VALUE / CLUSTERS;
                int width = Math.min(range, distance / 2);
                Arrays.setAll(values, i -> random.nextInt(CLUSTERS) * distance + random.nextInt(width));
            }
            default -> Arrays.setAll(values, i -> random.nextInt(range));
        }
        if (distribution == Distribution.SORTED || distribution == Distribution.REVERSED) {
            Arrays.sort(values);
        }
        if (distribution == Distribution.REVERSED) {
            for (int i = 0; i < size / 2; i++) {
                int other = values[size - 1 - i];
                values[size - 1 - i] = values[i];
                values[i] = other;
            }
        }
        return values;
    }

    /** Search targets: every second one exists in the data, the others do not. */
    public static int[] queries(int[] values, int count, int seed) {
        Random random = new Random(~seed); // different from the sequence that created the data
        int[] sorted = values.clone();
        Arrays.sort(sorted);
        int smallest = sorted[0];
        long range = (long) sorted[sorted.length - 1] - smallest + VALUES_PER_ELEMENT;
        int[] queries = new int[count];
        for (int i = 0; i < count; i++) {
            if (i % 2 == 0) {
                queries[i] = values[random.nextInt(values.length)];
            } else {
                int candidate;
                do {
                    candidate = (int) (smallest + (long) (random.nextDouble() * range));
                } while (Arrays.binarySearch(sorted, candidate) >= 0);
                queries[i] = candidate;
            }
        }
        return queries;
    }

    /** Connected undirected graph with about four edges per node. */
    public static Graph graph(int size, int seed) {
        Random random = new Random(seed);
        String format = "%0" + Integer.toString(size).length() + "d"; // equal length keeps the order numeric
        List<Graph.Node> nodes = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            nodes.add(new Graph.Node(String.format(format, i), 0, 0));
        }
        List<Graph.Edge> edges = new ArrayList<>();
        Set<Long> used = new HashSet<>();
        for (int i = 1; i < size; i++) {
            addEdge(nodes, edges, used, random.nextInt(i), i, random); // connects every node to an earlier one
        }
        long possible = (long) size * (size - 1) / 2;
        long wanted = Math.min((long) size * EDGES_PER_NODE, possible / 2);
        while (edges.size() < wanted) {
            int first = random.nextInt(size);
            int second = random.nextInt(size);
            if (first != second) {
                addEdge(nodes, edges, used, Math.min(first, second), Math.max(first, second), random);
            }
        }
        return new Graph(false, nodes, edges);
    }

    private static void addEdge(List<Graph.Node> nodes, List<Graph.Edge> edges, Set<Long> used,
                                int first, int second, Random random) {
        if (used.add((long) first * nodes.size() + second)) {
            edges.add(new Graph.Edge(nodes.get(first).label(), nodes.get(second).label(),
                    1 + random.nextInt(MAX_WEIGHT)));
        }
    }
}
