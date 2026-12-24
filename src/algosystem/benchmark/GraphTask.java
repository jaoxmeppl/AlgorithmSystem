package algosystem.benchmark;

import algosystem.graph.Graph;
import algosystem.graph.GraphAlgorithm;
import algosystem.graph.GraphRun;

/** One complete traversal of a generated graph. */
record GraphTask(GraphAlgorithm algorithm, Graph graph) implements BenchmarkTask {

    @Override
    public long run(StopSignal stop) {
        stop.check();
        GraphRun run = GraphRun.timing(graph, 0);
        algorithm.run(run);
        return run.visitedCount();
    }

    @Override
    public long countOperations(StopSignal stop) {
        stop.check();
        GraphRun run = GraphRun.counting(graph, 0);
        algorithm.run(run);
        return run.edgesChecked();
    }
}
