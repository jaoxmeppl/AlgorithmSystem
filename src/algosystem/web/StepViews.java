package algosystem.web;

import algosystem.core.AlgorithmInfo;
import algosystem.core.Step;
import algosystem.core.Trace;
import algosystem.core.Translator;
import algosystem.graph.GraphState;
import algosystem.search.SearchState;
import algosystem.sort.SortState;
import algosystem.structures.HeapState;
import algosystem.structures.TreeSnapshot;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;

/** Converts results of the algorithms into JSON structures. */
final class StepViews {

    private final Translator texts;

    StepViews(Translator texts) {
        this.texts = texts;
    }

    <S> List<Object> steps(Trace<S> trace, Function<S, Map<String, Object>> state,
                           BiFunction<Step<S>, Integer, String> ascii) {
        List<Object> views = new ArrayList<>();
        for (Step<S> step : trace.steps()) {
            Map<String, Object> view = new LinkedHashMap<>();
            view.put("index", step.index());
            view.put("type", step.type().name());
            view.put("highlights", step.highlights().stream()
                    .map(highlight -> Map.of("target", highlight.target(), "role", highlight.role())).toList());
            view.put("state", state.apply(step.state()));
            view.put("counters", step.counters());
            view.put("explanation", texts.text(step.explanation()));
            view.put("ascii", ascii.apply(step, trace.size()));
            view.put("code_line", step.codeLine());
            views.add(view);
        }
        return views;
    }

    static Map<String, Object> search(SearchState state) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("values", state.values());
        view.put("target", state.target());
        view.put("low", state.low());
        view.put("high", state.high());
        view.put("current", state.current());
        view.put("block_from", state.blockFrom());
        view.put("block_to", state.blockTo());
        view.put("block_size", state.blockSize());
        return view;
    }

    static Map<String, Object> sort(SortState state) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("values", state.values());
        view.put("row", state.row());
        view.put("second", state.second());
        view.put("lifted", state.lifted());
        view.put("low", state.low());
        view.put("high", state.high());
        view.put("boundary", state.boundary());
        view.put("heap_size", state.heapSize());
        view.put("pass", state.pass());
        view.put("depth", state.depth());
        return view;
    }

    static Map<String, Object> tree(TreeSnapshot tree) {
        List<Object> nodes = new ArrayList<>();
        for (TreeSnapshot.Node node : tree.nodes()) {
            Map<String, Object> view = new LinkedHashMap<>();
            view.put("key", node.key());
            view.put("height", node.height());
            view.put("balance", node.balance());
            view.put("left", node.left());
            view.put("right", node.right());
            view.put("depth", node.depth());
            nodes.add(view);
        }
        return Map.of("root", tree.root(), "nodes", nodes);
    }

    static Map<String, Object> heap(HeapState state) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("items", state.items().stream()
                .map(item -> Map.of("id", item.id(), "value", item.value())).toList());
        view.put("taken", state.taken());
        return view;
    }

    static Map<String, Object> graph(GraphState state) {
        List<Object> nodes = new ArrayList<>();
        for (GraphState.NodeState node : state.nodes()) {
            Map<String, Object> view = new LinkedHashMap<>();
            view.put("label", node.label());
            view.put("status", node.status());
            view.put("distance", node.distance());
            view.put("parent", node.parent());
            view.put("discovery", node.discovery());
            view.put("finish", node.finish());
            nodes.add(view);
        }
        return Map.of("nodes", nodes, "waiting", state.waiting(), "order", state.order());
    }

    Map<String, Object> algorithm(AlgorithmInfo info) {
        String prefix = "algo." + info.id();
        List<String> code = new ArrayList<>();
        for (int line = 0; line < info.codeLines(); line++) {
            code.add(texts.text(prefix + ".code" + line));
        }
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("id", info.id());
        view.put("category", info.category());
        view.put("name", texts.text(prefix + ".name"));
        view.put("idea", texts.text(prefix + ".idea"));
        view.put("picture", texts.text(prefix + ".picture"));
        view.put("invariant", texts.text(prefix + ".invariant"));
        view.put("requirement", texts.text(prefix + ".requirement"));
        view.put("code", code);
        view.put("best", info.best());
        view.put("average", info.average());
        view.put("worst", info.worst());
        view.put("space", info.space());
        view.put("needs_sorted", info.needsSorted());
        view.put("route", "#/" + info.category());
        return view;
    }
}
