package algosystem.test;

import algosystem.core.Step;
import algosystem.core.Translator;
import algosystem.graph.Graph;
import algosystem.graph.GraphAlgorithm;
import algosystem.graph.GraphPresets;
import algosystem.graph.GraphRun;
import algosystem.graph.GraphState;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

final class GraphTests {

    private final Checks checks;
    private final Translator texts;

    GraphTests(Checks checks, Translator texts) {
        this.checks = checks;
        this.texts = texts;
    }

    void addTo(Map<String, Checks.Body> tests) {
        tests.put("Graph: results of the reference graph", this::reference);
        tests.put("Graph: Dijkstra against Bellman-Ford, BFS against a level search", this::random);
        tests.put("Graph: single node, unreachable, weight 0, directed edges, presets", this::edgeCases);
    }

    static GraphRun run(String id, Graph graph, String start, String target) {
        GraphRun run = GraphRun.recording(graph, graph.indexOf(start), target == null ? -1 : graph.indexOf(target));
        GraphAlgorithm.all().stream().filter(a -> a.info().id().equals(id)).findFirst().orElseThrow().run(run);
        return run;
    }

    private void reference() {
        Graph graph = GraphPresets.reference();
        List<String> order = List.of("A", "B", "C", "D", "E", "F");
        GraphRun bfs = run("bfs", graph, "A", "F");
        checks.equal(order, bfs.visitOrder(), "BFS order");
        checks.equal(List.of("A", "B", "D", "F"), bfs.pathLabels(), "BFS path");
        GraphRun dfs = run("dfs", graph, "A", "F");
        checks.equal(order, dfs.visitOrder(), "DFS order");
        checks.equal(order, dfs.pathLabels(), "DFS tree is a chain");
        GraphRun dijkstra = run("dijkstra", graph, "A", "F");
        Map<String, Long> expected = Map.of("A", 0L, "B", 3L, "C", 2L, "D", 8L, "E", 10L, "F", 13L);
        expected.forEach((label, distance) ->
                checks.equal(distance, dijkstra.distanceTo(label), "distance to " + label));
        checks.equal(List.of("A", "C", "B", "D", "E", "F"), dijkstra.pathLabels(), "Dijkstra path");
        checks.equal(List.of(2, 1, 5, 2, 3), dijkstra.pathWeights(), "single costs");
    }

    private void random() {
        long seed = 6;
        Random random = new Random(seed);
        for (int round = 0; round < 1_000; round++) {
            Graph graph = randomGraph(random);
            String info = "seed " + seed + ", round " + round;
            GraphRun dijkstra = run("dijkstra", graph, graph.label(0), null);
            GraphRun bfs = run("bfs", graph, graph.label(0), null);
            GraphRun dfs = run("dfs", graph, graph.label(0), null);
            Map<String, Long> costs = shortest(graph, false);
            Map<String, Long> levels = shortest(graph, true);
            for (Graph.Node node : graph.nodes()) {
                checks.equal(costs.get(node.label()), dijkstra.distanceTo(node.label()), "cost, " + info);
                checks.equal(levels.get(node.label()), bfs.distanceTo(node.label()), "level, " + info);
                checks.equal(levels.containsKey(node.label()), dfs.visitOrder().contains(node.label()),
                        "DFS reaches the same nodes, " + info);
            }
            for (GraphRun run : List.of(dijkstra, bfs, dfs)) {
                for (Step<GraphState> step : run.trace().steps()) {
                    checks.check(!texts.text(step.explanation()).contains("{"), "unfilled text");
                }
            }
        }
    }

    private static Graph randomGraph(Random random) {
        int size = 1 + random.nextInt(9);
        boolean directed = random.nextBoolean();
        List<Graph.Node> nodes = new ArrayList<>();
        List<Graph.Edge> edges = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            nodes.add(new Graph.Node(String.valueOf((char) ('A' + i)), 0, 0));
            for (int j = 0; j < i; j++) {
                if (random.nextInt(3) == 0) {
                    boolean forward = random.nextBoolean();
                    edges.add(new Graph.Edge(nodes.get(forward ? i : j).label(), nodes.get(forward ? j : i).label(),
                            random.nextInt(10)));
                }
            }
        }
        return new Graph(directed, nodes, edges);
    }

    /** Bellman-Ford: slow but very simple. With unit costs it gives the BFS levels. */
    private static Map<String, Long> shortest(Graph graph, boolean unitCosts) {
        Map<String, Long> distance = new HashMap<>();
        distance.put(graph.label(0), 0L);
        for (int round = 0; round < graph.size(); round++) {
            for (Graph.Edge edge : graph.edges()) {
                long cost = unitCosts ? 1 : edge.weight();
                relax(distance, edge.from(), edge.to(), cost);
                if (!graph.directed()) {
                    relax(distance, edge.to(), edge.from(), cost);
                }
            }
        }
        return distance;
    }

    private static void relax(Map<String, Long> distance, String from, String to, long cost) {
        if (distance.containsKey(from)) {
            distance.merge(to, distance.get(from) + cost, Math::min);
        }
    }

    private static Graph graph(boolean directed, String nodes, Graph.Edge... edges) {
        return new Graph(directed, Arrays.stream(nodes.split(","))
                .map(label -> new Graph.Node(label, 0, 0)).toList(), List.of(edges));
    }

    private void edgeCases() {
        for (GraphAlgorithm algorithm : GraphAlgorithm.all()) {
            GraphRun single = run(algorithm.info().id(), graph(false, "A"), "A", "A");
            checks.equal(List.of("A"), single.visitOrder(), "T15");
            checks.equal(List.of("A"), single.pathLabels(), "way to itself");
            GraphRun split = run(algorithm.info().id(), graph(false, "A,B"), "A", "B");
            checks.check(split.distanceTo("B") == null && split.pathLabels().isEmpty(), "T16");
            checks.equal("graph.unreachable", split.trace().last().explanation().key(), "T16: message");
            GraphRun oneWay = run(algorithm.info().id(), graph(true, "A,B", new Graph.Edge("A", "B", 1)), "B", null);
            checks.equal(List.of("B"), oneWay.visitOrder(), "T18");
        }
        Graph zero = graph(false, "A,B,C", new Graph.Edge("A", "B", 0), new Graph.Edge("B", "C", 0),
                new Graph.Edge("A", "C", 1));
        checks.equal(0L, run("dijkstra", zero, "A", "C").distanceTo("C"), "T17");
        for (Graph.Edge wrong : List.of(new Graph.Edge("A", "A", 1), new Graph.Edge("A", "X", 1),
                new Graph.Edge("A", "B", -1))) {
            checks.fails(IllegalArgumentException.class, () -> graph(false, "A,B", wrong), "edge " + wrong);
        }
        checks.fails(IllegalArgumentException.class, () -> graph(false, "A,B", new Graph.Edge("A", "B", 1),
                new Graph.Edge("B", "A", 1)), "the same edge twice");
        for (GraphPresets.Preset preset : GraphPresets.all()) {
            boolean reached = !run("dijkstra", preset.graph(), preset.start(), preset.target()).pathLabels().isEmpty();
            checks.equal(!preset.id().equals("disconnected"), reached, "preset " + preset.id());
        }
    }
}
