package algosystem.web;

import algosystem.ascii.ArrayDiagram;
import algosystem.ascii.AvlDiagram;
import algosystem.ascii.GraphDiagram;
import algosystem.ascii.HeapDiagram;
import algosystem.ascii.SortDiagram;
import algosystem.core.AlgorithmInfo;
import algosystem.core.Limits;
import algosystem.core.ValidationException;
import algosystem.graph.GraphAlgorithm;
import algosystem.graph.GraphPresets;
import algosystem.graph.GraphRun;
import algosystem.graph.Graph;
import algosystem.search.SearchAlgorithm;
import algosystem.search.SearchTrace;
import algosystem.sort.SortAlgorithm;
import algosystem.sort.SortRun;
import algosystem.structures.AvlDemo;
import algosystem.structures.AvlTree;
import algosystem.structures.HeapDemo;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Checks demo requests, runs the algorithm and returns all steps. Keeps no state between requests. */
final class DemoApi {

    private final Texts texts;
    private final StepViews views;

    DemoApi(Texts texts) {
        this.texts = texts;
        this.views = new StepViews(texts);
    }

    /** Every algorithm and operation of the program. */
    List<Object> algorithms() {
        List<AlgorithmInfo> infos = new ArrayList<>();
        SearchAlgorithm.all().forEach(algorithm -> infos.add(algorithm.info()));
        SortAlgorithm.all().forEach(algorithm -> infos.add(algorithm.info()));
        infos.addAll(AvlDemo.infos());
        infos.addAll(HeapDemo.infos());
        GraphAlgorithm.all().forEach(algorithm -> infos.add(algorithm.info()));
        List<Object> result = new ArrayList<>(infos.stream().map(views::algorithm).toList());
        for (SortAlgorithm algorithm : SortAlgorithm.all()) {
            Map<String, Object> view = views.algorithm(algorithm.info());
            view.put("stable", algorithm.stable());
            result.set(infos.indexOf(algorithm.info()), view);
        }
        return result;
    }

    // ---------------------------------------------------------------- search

    Map<String, Object> search(Object body) {
        RequestFields fields = new RequestFields(body, "body", Set.of("algorithm", "array", "target"));
        String id = fields.text("algorithm", "error.algorithm");
        SearchAlgorithm algorithm = SearchAlgorithm.all().stream().filter(a -> a.info().id().equals(id))
                .findFirst().orElseThrow(() -> new ValidationException("algorithm", "error.algorithm"));
        int[] values = array(fields);
        int target = fields.number("target", Limits.VALUE_MIN, Limits.VALUE_MAX,
                "error.target", Limits.VALUE_MIN, Limits.VALUE_MAX);
        if (algorithm.info().needsSorted() && !isSorted(values)) {
            throw new ValidationException("array", "error.unsorted");
        }
        SearchTrace trace = SearchTrace.recording(values, target);
        int index = algorithm.search(values, target, trace);
        ArrayDiagram diagram = new ArrayDiagram(texts);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("algorithm", id);
        result.put("found_index", index);
        result.put("comparisons", trace.comparisons());
        result.put("steps", views.steps(trace.trace(), StepViews::search, diagram::draw));
        return result;
    }

    private static int[] array(RequestFields fields) {
        return fields.numbers("array", Limits.ARRAY_SIZE_MIN, Limits.ARRAY_SIZE, Limits.VALUE_MIN, Limits.VALUE_MAX,
                "error.array", Limits.ARRAY_SIZE_MIN, Limits.ARRAY_SIZE, Limits.VALUE_MIN, Limits.VALUE_MAX)
                .stream().mapToInt(Integer::intValue).toArray();
    }

    private static boolean isSorted(int[] values) {
        for (int i = 1; i < values.length; i++) {
            if (values[i - 1] > values[i]) {
                return false;
            }
        }
        return true;
    }

    // ---------------------------------------------------------------- sorting

    Map<String, Object> sort(Object body) {
        RequestFields fields = new RequestFields(body, "body", Set.of("algorithm", "array"));
        String id = fields.text("algorithm", "error.algorithm");
        SortAlgorithm algorithm = SortAlgorithm.all().stream().filter(a -> a.info().id().equals(id))
                .findFirst().orElseThrow(() -> new ValidationException("algorithm", "error.algorithm"));
        SortRun run = SortRun.recording(array(fields));
        algorithm.sort(run);
        SortDiagram diagram = new SortDiagram(texts);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("algorithm", id);
        result.put("sorted", run.result());
        result.put("steps", views.steps(run.trace(), StepViews::sort, diagram::draw));
        return result;
    }

    // ---------------------------------------------------------------- AVL tree

    Map<String, Object> avl(Object body) {
        RequestFields fields = new RequestFields(body, "body", Set.of("operation", "tree", "inserted", "values"));
        List<Integer> inserted = demoNumbers(fields, "inserted", 0, Limits.AVL_NODES);
        AvlTree tree = tree(demoNumbers(fields, "tree", 0, Limits.AVL_NODES), inserted);
        String operation = fields.text("operation", "error.operation");
        AvlDemo demo = new AvlDemo(tree);
        switch (operation) {
            case "insert" -> insert(demo, tree, inserted, demoNumbers(fields, "values", 1, Limits.AVL_NODES));
            case "delete" -> {
                Integer value = demoNumbers(fields, "values", 1, 1).get(0);
                if (demo.delete(value)) {
                    inserted.remove(value);
                }
            }
            case "search" -> demo.search(demoNumbers(fields, "values", 1, 1).get(0));
            default -> throw new ValidationException("operation", "error.operation");
        }
        AvlDiagram diagram = new AvlDiagram(texts);
        List<Object> rotations = new ArrayList<>();
        for (AvlDemo.Rotation rotation : demo.rotations()) {
            Map<String, Object> view = new LinkedHashMap<>();
            view.put("case", rotation.rotationCase().name());
            view.put("step", rotation.stepIndex());
            view.put("before", StepViews.tree(rotation.before()));
            view.put("after", StepViews.tree(rotation.after()));
            rotations.add(view);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("tree", tree.preOrder());
        result.put("inserted", inserted);
        result.put("statistics", Map.of("nodes", tree.size(), "height", tree.height(),
                "minimal_height", AvlDemo.minimalHeight(tree.size()),
                "unbalanced_height", AvlDemo.unbalancedHeight(inserted)));
        result.put("rotations", rotations);
        result.put("steps", views.steps(demo.trace(), StepViews::tree, diagram::draw));
        return result;
    }

    private static void insert(AvlDemo demo, AvlTree tree, List<Integer> inserted, List<Integer> values) {
        Set<Integer> all = new HashSet<>(inserted);
        all.addAll(values);
        if (all.size() > Limits.AVL_NODES) {
            throw new ValidationException("values", "error.treeFull", Limits.AVL_NODES);
        }
        for (Integer value : values) {
            int before = tree.size();
            demo.insert(value);
            if (tree.size() > before) {
                inserted.add(value);
            }
        }
    }

    private static AvlTree tree(List<Integer> preOrder, List<Integer> inserted) {
        try {
            AvlTree tree = AvlTree.fromPreOrder(preOrder);
            if (inserted.size() == tree.size() && new HashSet<>(inserted).equals(new HashSet<>(preOrder))) {
                return tree;
            }
        } catch (IllegalArgumentException e) {
            throw new ValidationException("tree", "error.treeState");
        }
        throw new ValidationException("tree", "error.treeState");
    }

    private static List<Integer> demoNumbers(RequestFields fields, String name, int minCount, int maxCount) {
        return fields.numbers(name, minCount, maxCount, Limits.VALUE_MIN, Limits.VALUE_MAX,
                maxCount == 1 ? "error.oneValue" : "error.values", maxCount, Limits.VALUE_MIN, Limits.VALUE_MAX);
    }

    // ---------------------------------------------------------------- min-heap

    Map<String, Object> heap(Object body) {
        RequestFields fields = new RequestFields(body, "body", Set.of("operation", "heap", "values"));
        List<Integer> current = demoNumbers(fields, "heap", 0, Limits.HEAP_ELEMENTS);
        HeapDemo demo;
        try {
            demo = new HeapDemo(current);
        } catch (IllegalArgumentException e) {
            throw new ValidationException("heap", "error.heapState");
        }
        switch (fields.text("operation", "error.operation")) {
            case "insert" -> {
                List<Integer> values = demoNumbers(fields, "values", 1, Limits.HEAP_ELEMENTS);
                if (current.size() + values.size() > Limits.HEAP_ELEMENTS) {
                    throw new ValidationException("values", "error.heapFull", Limits.HEAP_ELEMENTS);
                }
                values.forEach(demo::insert);
            }
            case "build" -> demo.build(demoNumbers(fields, "values", 1, Limits.HEAP_ELEMENTS));
            case "peek" -> demo.peek();
            case "extract" -> demo.extractMin();
            default -> throw new ValidationException("operation", "error.operation");
        }
        HeapDiagram diagram = new HeapDiagram(texts);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("heap", demo.values());
        result.put("steps", views.steps(demo.trace(), StepViews::heap, diagram::draw));
        return result;
    }

    // ---------------------------------------------------------------- graphs

    Map<String, Object> graph(Object body) {
        RequestFields fields = new RequestFields(body, "body", Set.of("graph", "algorithm", "start", "target"));
        Graph graph = GraphJson.read(fields.object("graph"));
        String id = fields.text("algorithm", "error.algorithm");
        GraphAlgorithm algorithm = GraphAlgorithm.all().stream().filter(a -> a.info().id().equals(id))
                .findFirst().orElseThrow(() -> new ValidationException("algorithm", "error.algorithm"));
        int start = node(graph, fields, "start", "error.start");
        int target = fields.has("target") ? node(graph, fields, "target", "error.targetNode") : -1;
        GraphRun run = GraphRun.recording(graph, start, target);
        algorithm.run(run);

        Map<String, Object> distances = new LinkedHashMap<>();
        graph.nodes().forEach(node -> distances.put(node.label(), run.distanceTo(node.label())));
        GraphDiagram diagram = new GraphDiagram(texts, graph);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("algorithm", id);
        result.put("visit_order", run.visitOrder());
        result.put("distances", distances);
        result.put("path", run.pathLabels());
        result.put("path_weights", run.pathWeights());
        result.put("steps", views.steps(run.trace(), StepViews::graph,
                (step, count) -> diagram.draw(step, count, id)));
        return result;
    }

    private static int node(Graph graph, RequestFields fields, String name, String errorKey) {
        int node = graph.indexOf(fields.text(name, errorKey));
        if (node < 0) {
            throw new ValidationException(name, errorKey);
        }
        return node;
    }

    List<Object> presets() {
        List<Object> presets = new ArrayList<>();
        for (GraphPresets.Preset preset : GraphPresets.all()) {
            Map<String, Object> view = new LinkedHashMap<>();
            view.put("id", preset.id());
            view.put("name", texts.text("preset." + preset.id()));
            view.put("start", preset.start());
            view.put("target", preset.target());
            view.put("graph", GraphJson.write(preset.graph()));
            presets.add(view);
        }
        return presets;
    }
}
