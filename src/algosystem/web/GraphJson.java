package algosystem.web;

import algosystem.core.Limits;
import algosystem.core.ValidationException;
import algosystem.graph.Graph;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/** Reads and writes graphs as JSON and checks every rule with its own message. */
final class GraphJson {

    private static final Pattern LABEL = Pattern.compile("[\\p{L}0-9]{1,3}");

    private GraphJson() {
    }

    static Graph read(Object json) {
        RequestFields fields = new RequestFields(json, "graph", Set.of("directed", "nodes", "edges"));
        boolean directed = fields.flag("directed");
        List<Graph.Node> nodes = new ArrayList<>();
        Set<String> labels = new HashSet<>();
        for (Object item : fields.list("nodes", 1, Limits.GRAPH_NODES, "error.nodeCount", Limits.GRAPH_NODES)) {
            RequestFields node = new RequestFields(item, "nodes", Set.of("label", "x", "y"));
            String label = node.text("label", "error.label");
            if (!LABEL.matcher(label).matches() || !labels.add(label)) {
                throw new ValidationException("label", "error.label");
            }
            nodes.add(new Graph.Node(label,
                    node.number("x", 0, Limits.GRAPH_WIDTH, "error.position", Limits.GRAPH_WIDTH, Limits.GRAPH_HEIGHT),
                    node.number("y", 0, Limits.GRAPH_HEIGHT, "error.position",
                            Limits.GRAPH_WIDTH, Limits.GRAPH_HEIGHT)));
        }
        List<Graph.Edge> edges = new ArrayList<>();
        Set<String> used = new HashSet<>();
        for (Object item : fields.list("edges", 0, Limits.GRAPH_EDGES, "error.edgeCount", Limits.GRAPH_EDGES)) {
            Graph.Edge edge = edge(item, labels);
            boolean repeated = !used.add(edge.id())
                    || !directed && used.contains(edge.to() + "-" + edge.from());
            if (repeated) {
                throw new ValidationException("edge", "error.duplicateEdge", edge.id());
            }
            edges.add(edge);
        }
        return new Graph(directed, nodes, edges);
    }

    private static Graph.Edge edge(Object item, Set<String> labels) {
        RequestFields fields = new RequestFields(item, "edges", Set.of("from", "to", "weight"));
        String from = fields.text("from", "error.edgeEnds");
        String to = fields.text("to", "error.edgeEnds");
        if (from.equals(to) || !labels.contains(from) || !labels.contains(to)) {
            throw new ValidationException("edge", "error.edgeEnds");
        }
        int weight = fields.number("weight", Integer.MIN_VALUE, Limits.GRAPH_WEIGHT_MAX, "error.weight",
                Limits.GRAPH_WEIGHT_MIN, Limits.GRAPH_WEIGHT_MAX);
        if (weight < Limits.GRAPH_WEIGHT_MIN) {
            throw new ValidationException("weight", "error.negativeWeight");
        }
        return new Graph.Edge(from, to, weight);
    }

    static Map<String, Object> write(Graph graph) {
        List<Object> nodes = new ArrayList<>();
        for (Graph.Node node : graph.nodes()) {
            Map<String, Object> view = new LinkedHashMap<>();
            view.put("label", node.label());
            view.put("x", node.x());
            view.put("y", node.y());
            nodes.add(view);
        }
        List<Object> edges = new ArrayList<>();
        for (Graph.Edge edge : graph.edges()) {
            Map<String, Object> view = new LinkedHashMap<>();
            view.put("from", edge.from());
            view.put("to", edge.to());
            view.put("weight", edge.weight());
            edges.add(view);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("directed", graph.directed());
        result.put("nodes", nodes);
        result.put("edges", edges);
        return result;
    }
}
