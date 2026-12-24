package algosystem.graph;

import algosystem.core.AlgorithmInfo;

import java.util.List;

/** Common interface of all graph algorithms. */
public interface GraphAlgorithm {

    AlgorithmInfo info();

    void run(GraphRun run);

    static List<GraphAlgorithm> all() {
        return List.of(new BreadthFirstSearch(), new DepthFirstSearch(), new Dijkstra());
    }
}
