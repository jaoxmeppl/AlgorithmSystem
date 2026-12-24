package algosystem.graph;

import java.util.List;

/**
 * Immutable picture of a running graph algorithm.
 *
 * @param waiting content of the queue, stack or priority queue, next one first
 */
public record GraphState(List<NodeState> nodes, List<String> waiting, List<String> order) {

    /**
     * @param status   new, waiting, current or done
     * @param distance level (BFS), depth (DFS) or cost (Dijkstra), null = not reached
     * @param parent   label of the predecessor or null
     * @param discovery DFS number of the first visit, 0 = none
     * @param finish    DFS number of the way back, 0 = none
     */
    public record NodeState(String label, String status, Long distance, String parent, int discovery, int finish) {
    }
}
