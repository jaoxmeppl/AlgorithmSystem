package algosystem.graph;

import algosystem.core.AlgorithmInfo;
import algosystem.core.StepType;

import java.util.ArrayDeque;
import java.util.Deque;

/** Follows one path as far as possible, then goes back. Uses an own stack instead of recursion. */
public final class DepthFirstSearch implements GraphAlgorithm {

    @Override
    public AlgorithmInfo info() {
        return new AlgorithmInfo("dfs", "graph", "O(1)", "O(V + E)", "O(V + E)", "O(V)", false, 5);
    }

    @Override
    public void run(GraphRun run) {
        Deque<Integer> stack = new ArrayDeque<>();
        run.showWaiting(() -> stack.stream().map(run::label).toList());
        int[] nextEdge = new int[run.graph.size()]; // neighbours before this position are already checked
        int clock = 1;
        discover(run, run.start, -1, clock++);
        stack.push(run.start);
        if (run.isRecording()) {
            run.step(StepType.DISCOVER, run.start, -1, 0, "graph.dfs.start", run.label(run.start));
        }
        while (!stack.isEmpty()) {
            int node = stack.element();
            int neighbour = nextUnvisited(run, node, nextEdge);
            if (neighbour >= 0) {
                discover(run, neighbour, node, clock++);
                stack.push(neighbour);
                if (run.isRecording()) {
                    run.step(StepType.DISCOVER, node, neighbour, 3, "graph.dfs.deeper",
                            run.label(node), run.label(neighbour));
                }
            } else {
                stack.pop();
                run.done[node] = true;
                run.finish[node] = clock++;
                if (run.isRecording()) {
                    run.step(StepType.UPDATE, node, -1, 4,
                            stack.isEmpty() ? "graph.dfs.end" : "graph.dfs.back", run.label(node));
                }
            }
        }
        if (run.isRecording()) {
            run.finish("graph.dfs.path");
        }
    }

    private static void discover(GraphRun run, int node, int parent, int clock) {
        run.found[node] = true;
        run.parent[node] = parent;
        run.distance[node] = parent < 0 ? 0 : run.distance[parent] + 1;
        run.discovery[node] = clock;
        run.visited(node);
    }

    private static int nextUnvisited(GraphRun run, int node, int[] nextEdge) {
        int[] neighbours = run.graph.neighboursOf(node);
        while (nextEdge[node] < neighbours.length) {
            run.edgeChecked();
            int neighbour = neighbours[nextEdge[node]++];
            if (!run.found[neighbour]) {
                return neighbour;
            }
        }
        return -1;
    }
}
