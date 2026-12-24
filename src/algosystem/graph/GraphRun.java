package algosystem.graph;

import algosystem.core.Highlight;
import algosystem.core.Message;
import algosystem.core.StepType;
import algosystem.core.Trace;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Working memory of one run, shared by all graph algorithms. Depending on the mode it also counts
 * looked-at edges or records steps, the algorithm code is the same in every case.
 */
public final class GraphRun {

    static final long UNREACHED = -1;

    final Graph graph;
    final int start;
    final int target; // -1 = none
    final long[] distance;
    final int[] parent;
    final boolean[] found;
    final boolean[] done;
    final int[] discovery;
    final int[] finish;

    private final int[] order;
    private int orderSize;
    private final boolean counting;
    private final Trace<GraphState> trace;
    private Supplier<List<String>> waiting = List::of;
    private long edgesChecked;

    private GraphRun(Graph graph, int start, int target, boolean counting, Trace<GraphState> trace) {
        this.graph = graph;
        this.start = start;
        this.target = target;
        this.counting = counting;
        this.trace = trace;
        int size = graph.size();
        distance = new long[size];
        parent = new int[size];
        found = new boolean[size];
        done = new boolean[size];
        discovery = new int[size];
        finish = new int[size];
        order = new int[size];
        Arrays.fill(distance, UNREACHED);
        Arrays.fill(parent, -1);
    }

    public static GraphRun timing(Graph graph, int start) {
        return new GraphRun(graph, start, -1, false, null);
    }

    public static GraphRun counting(Graph graph, int start) {
        return new GraphRun(graph, start, -1, true, null);
    }

    public static GraphRun recording(Graph graph, int start, int target) {
        return new GraphRun(graph, start, target, true, new Trace<>());
    }

    // ---------------------------------------------------------------- used by the algorithms

    boolean isRecording() {
        return trace != null;
    }

    /** Tells the recorder how to read the queue, stack or priority queue. */
    void showWaiting(Supplier<List<String>> content) {
        waiting = content;
    }

    void visited(int node) {
        order[orderSize++] = node;
    }

    void edgeChecked() {
        if (counting) {
            edgesChecked++;
        }
    }

    String label(int node) {
        return graph.label(node);
    }

    /** @param neighbour other end of the inspected edge or -1 */
    void step(StepType type, int current, int neighbour, int codeLine, String text, Object... values) {
        List<Highlight> highlights = new ArrayList<>();
        for (int node = 0; node < graph.size(); node++) {
            if (parent[node] >= 0) {
                highlights.add(new Highlight(graph.edgeId(parent[node], node), "tree"));
            }
        }
        if (current >= 0) {
            highlights.add(new Highlight(label(current), "current"));
        }
        if (neighbour >= 0) {
            highlights.add(new Highlight(label(neighbour), "neighbour"));
            highlights.add(new Highlight(graph.edgeId(current, neighbour), "current"));
        }
        add(type, highlights, current, codeLine, Message.of(text, values));
    }

    /** Last step: shows the path if there is a target. */
    void finish(String pathText) {
        List<Integer> path = path();
        List<Highlight> highlights = new ArrayList<>();
        for (int i = 0; i < path.size(); i++) {
            highlights.add(new Highlight(label(path.get(i)), "path"));
            if (i > 0) {
                highlights.add(new Highlight(graph.edgeId(path.get(i - 1), path.get(i)), "path"));
            }
        }
        Message text;
        if (target < 0) {
            text = Message.of("graph.done", String.join(", ", visitOrder()));
        } else if (path.isEmpty()) {
            text = Message.of("graph.unreachable", label(target), label(start));
        } else {
            text = Message.of(pathText, String.join(", ", pathLabels()), distance[target]);
        }
        add(StepType.DONE, highlights, -1, -1, text);
    }

    private void add(StepType type, List<Highlight> highlights, int current, int codeLine, Message text) {
        List<GraphState.NodeState> states = new ArrayList<>();
        for (int node = 0; node < graph.size(); node++) {
            String status = node == current ? "current" : done[node] ? "done" : found[node] ? "waiting" : "new";
            states.add(new GraphState.NodeState(label(node), status,
                    distance[node] == UNREACHED ? null : distance[node],
                    parent[node] < 0 ? null : label(parent[node]), discovery[node], finish[node]));
        }
        trace.add(type, highlights, new GraphState(List.copyOf(states), List.copyOf(waiting.get()), visitOrder()),
                Map.of("visited", (long) orderSize, "edges", edgesChecked), text, codeLine);
    }

    // ---------------------------------------------------------------- results

    public Trace<GraphState> trace() {
        return trace;
    }

    public Graph graph() {
        return graph;
    }

    public long edgesChecked() {
        return edgesChecked;
    }

    public int visitedCount() {
        return orderSize;
    }

    public List<String> visitOrder() {
        List<String> labels = new ArrayList<>();
        for (int i = 0; i < orderSize; i++) {
            labels.add(label(order[i]));
        }
        return List.copyOf(labels);
    }

    /** @return level or cost, or null if the node was not reached */
    public Long distanceTo(String label) {
        long value = distance[graph.indexOf(label)];
        return value == UNREACHED ? null : value;
    }

    private List<Integer> path() {
        LinkedList<Integer> path = new LinkedList<>();
        if (target >= 0 && distance[target] != UNREACHED) {
            for (int node = target; node >= 0; node = parent[node]) {
                path.addFirst(node);
            }
        }
        return path;
    }

    /** Way from start to target, empty if there is none. */
    public List<String> pathLabels() {
        return path().stream().map(this::label).toList();
    }

    /** Weights of the edges on the path. */
    public List<Integer> pathWeights() {
        List<Integer> path = path();
        List<Integer> costs = new ArrayList<>();
        for (int i = 1; i < path.size(); i++) {
            costs.add(graph.weight(path.get(i - 1), path.get(i)));
        }
        return costs;
    }
}
