package algosystem.graph;

import algosystem.core.AlgorithmInfo;
import algosystem.core.StepType;
import algosystem.structures.MinHeap;

import java.util.Comparator;

/** Always settles the unfinished node with the smallest known distance. Weights must not be negative. */
public final class Dijkstra implements GraphAlgorithm {

    private static final Comparator<Entry> NEAREST_FIRST =
            Comparator.comparingLong(Entry::distance).thenComparingInt(Entry::node);

    private record Entry(long distance, int node) {
    }

    @Override
    public AlgorithmInfo info() {
        return new AlgorithmInfo("dijkstra", "graph", "O(1)", "O((V + E) log V)", "O((V + E) log V)",
                "O(V + E)", false, 5);
    }

    @Override
    public void run(GraphRun run) {
        MinHeap<Entry> queue = new MinHeap<>(NEAREST_FIRST);
        run.showWaiting(() -> queue.items().stream().sorted(NEAREST_FIRST)
                .map(entry -> run.label(entry.node()) + " (" + entry.distance() + ")").toList());
        run.distance[run.start] = 0;
        run.found[run.start] = true;
        queue.insert(new Entry(0, run.start));
        if (run.isRecording()) {
            run.step(StepType.DISCOVER, -1, -1, 0, "graph.dijkstra.start", run.label(run.start));
        }
        while (!queue.isEmpty()) {
            Entry entry = queue.extractMin();
            int node = entry.node();
            if (run.done[node]) {
                if (run.isRecording()) {
                    run.step(StepType.VISIT, -1, -1, 2, "graph.dijkstra.outdated",
                            run.label(node), entry.distance(), run.distance[node]);
                }
                continue;
            }
            run.done[node] = true;
            run.visited(node);
            if (run.isRecording()) {
                run.step(StepType.VISIT, node, -1, 2, "graph.dijkstra.settle", run.label(node), entry.distance());
            }
            relaxNeighbours(run, node, queue);
        }
        if (run.isRecording()) {
            run.finish("graph.dijkstra.path");
        }
    }

    private static void relaxNeighbours(GraphRun run, int node, MinHeap<Entry> queue) {
        int[] neighbours = run.graph.neighboursOf(node);
        int[] weights = run.graph.weightsOf(node);
        for (int i = 0; i < neighbours.length; i++) {
            run.edgeChecked();
            int neighbour = neighbours[i];
            long known = run.distance[neighbour];
            long candidate = run.distance[node] + weights[i];
            boolean better = known == GraphRun.UNREACHED || candidate < known;
            if (better) {
                run.distance[neighbour] = candidate;
                run.parent[neighbour] = node;
                run.found[neighbour] = true;
                queue.insert(new Entry(candidate, neighbour));
            }
            if (run.isRecording()) {
                String text = !better ? "graph.dijkstra.notBetter"
                        : known == GraphRun.UNREACHED ? "graph.dijkstra.first" : "graph.dijkstra.better";
                run.step(better ? StepType.UPDATE : StepType.COMPARE, node, neighbour, better ? 4 : 3, text,
                        run.label(neighbour), run.label(node), run.distance[node], weights[i], candidate, known);
            }
        }
    }
}
