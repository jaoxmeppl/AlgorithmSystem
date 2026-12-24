package algosystem.graph;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Immutable graph. Nodes are numbered in alphabetical order of their labels and neighbours are
 * stored in that order too, so every run on the same graph gives the same result.
 */
public final class Graph {

    /** A node with its place on the drawing area. */
    public record Node(String label, int x, int y) {
    }

    /** For undirected graphs the direction has no meaning. */
    public record Edge(String from, String to, int weight) {

        public String id() {
            return from + "-" + to;
        }
    }

    private final boolean directed;
    private final List<Node> nodes;
    private final List<Edge> edges;
    private final Map<String, Integer> indexByLabel = new HashMap<>();
    private final int[][] neighbours;
    private final int[][] weights;
    private final Map<Long, String> edgeIds = new HashMap<>();

    /** @throws IllegalArgumentException for unknown or repeated labels, self loops, duplicate edges, negative weights */
    public Graph(boolean directed, List<Node> nodes, List<Edge> edges) {
        this.directed = directed;
        this.nodes = nodes.stream().sorted(Comparator.comparing(Node::label)).toList();
        this.edges = List.copyOf(edges);
        for (int i = 0; i < this.nodes.size(); i++) {
            if (indexByLabel.put(this.nodes.get(i).label(), i) != null) {
                throw new IllegalArgumentException("repeated label");
            }
        }
        List<List<int[]>> links = new ArrayList<>();
        for (int i = 0; i < nodes.size(); i++) {
            links.add(new ArrayList<>());
        }
        for (Edge edge : edges) {
            int from = indexOf(edge.from());
            int to = indexOf(edge.to());
            if (from < 0 || to < 0 || from == to || edge.weight() < 0 || edgeIds.containsKey(pair(from, to))) {
                throw new IllegalArgumentException("invalid edge " + edge.id());
            }
            links.get(from).add(new int[]{to, edge.weight()});
            edgeIds.put(pair(from, to), edge.id());
            if (!directed) {
                links.get(to).add(new int[]{from, edge.weight()});
                edgeIds.put(pair(to, from), edge.id());
            }
        }
        neighbours = new int[nodes.size()][];
        weights = new int[nodes.size()][];
        for (int i = 0; i < nodes.size(); i++) {
            List<int[]> sorted = links.get(i);
            sorted.sort(Comparator.comparingInt(link -> link[0]));
            neighbours[i] = sorted.stream().mapToInt(link -> link[0]).toArray();
            weights[i] = sorted.stream().mapToInt(link -> link[1]).toArray();
        }
    }

    private static long pair(int from, int to) {
        return ((long) from << Integer.SIZE) | to;
    }

    public boolean directed() {
        return directed;
    }

    /** Nodes in alphabetical order. */
    public List<Node> nodes() {
        return nodes;
    }

    public List<Edge> edges() {
        return edges;
    }

    public int size() {
        return nodes.size();
    }

    public String label(int node) {
        return nodes.get(node).label();
    }

    /** @return the number of the node or -1 */
    public int indexOf(String label) {
        return indexByLabel.getOrDefault(label, -1);
    }

    int[] neighboursOf(int node) {
        return neighbours[node];
    }

    int[] weightsOf(int node) {
        return weights[node];
    }

    /** Id of the edge as it was entered, no matter in which direction it is used. */
    String edgeId(int from, int to) {
        return edgeIds.get(pair(from, to));
    }

    int weight(int from, int to) {
        return weights[from][Arrays.binarySearch(neighbours[from], to)];
    }
}
