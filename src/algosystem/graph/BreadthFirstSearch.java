package algosystem.graph;

import algosystem.core.AlgorithmInfo;
import algosystem.core.StepType;

import java.util.ArrayDeque;
import java.util.Deque;

/** Visits all neighbours first, then their neighbours. */
public final class BreadthFirstSearch implements GraphAlgorithm {

    @Override
    public AlgorithmInfo info() {
        return new AlgorithmInfo("bfs", "graph", "O(1)", "O(V + E)", "O(V + E)", "O(V)", false, 4);
    }

    @Override
    public void run(GraphRun run) {
        Deque<Integer> queue = new ArrayDeque<>();
        run.showWaiting(() -> queue.stream().map(run::label).toList());
        run.found[run.start] = true;
        run.distance[run.start] = 0;
        queue.add(run.start);
        if (run.isRecording()) {
            run.step(StepType.DISCOVER, -1, -1, 0, "graph.bfs.start", run.label(run.start));
        }
        while (!queue.isEmpty()) {
            int node = queue.remove();
            run.visited(node);
            if (run.isRecording()) {
                run.step(StepType.VISIT, node, -1, 2, "graph.bfs.take", run.label(node));
            }
            for (int neighbour : run.graph.neighboursOf(node)) {
                run.edgeChecked();
                boolean isNew = !run.found[neighbour];
                if (isNew) {
                    run.found[neighbour] = true;
                    run.parent[neighbour] = node;
                    run.distance[neighbour] = run.distance[node] + 1;
                    queue.add(neighbour);
                }
                if (run.isRecording()) {
                    run.step(isNew ? StepType.DISCOVER : StepType.COMPARE, node, neighbour, 3,
                            isNew ? "graph.bfs.discover" : "graph.bfs.known",
                            run.label(neighbour), run.distance[neighbour]);
                }
            }
            run.done[node] = true;
        }
        if (run.isRecording()) {
            run.finish("graph.bfs.path");
        }
    }
}
