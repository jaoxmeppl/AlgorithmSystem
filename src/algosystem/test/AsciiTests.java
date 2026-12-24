package algosystem.test;

import algosystem.ascii.ArrayDiagram;
import algosystem.ascii.AvlDiagram;
import algosystem.ascii.GraphTable;
import algosystem.ascii.HeapDiagram;
import algosystem.core.Step;
import algosystem.core.Trace;
import algosystem.core.Translator;
import algosystem.graph.GraphPresets;
import algosystem.graph.GraphRun;
import algosystem.search.SearchAlgorithm;
import algosystem.search.SearchTrace;
import algosystem.structures.AvlDemo;
import algosystem.structures.AvlTree;
import algosystem.structures.HeapDemo;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.stream.IntStream;

final class AsciiTests {

    private final Checks checks;
    private final Translator texts;

    AsciiTests(Checks checks, Translator texts) {
        this.checks = checks;
        this.texts = texts;
    }

    void addTo(Map<String, Checks.Body> tests) {
        tests.put("ASCII: stored pictures", this::storedPictures);
        tests.put("ASCII: only ASCII, no tabs, at most 100 columns", this::formatRules);
    }

    private <S> String picture(Trace<S> trace, int step, BiFunction<Step<S>, Integer, String> diagram) {
        return diagram.apply(trace.steps().get(step), trace.size());
    }

    private String search(String algorithm, int[] values, int target, int step) {
        SearchTrace trace = SearchTrace.recording(values, target);
        SearchTests.byId(algorithm).search(values, target, trace);
        return picture(trace.trace(), step, new ArrayDiagram(texts)::draw);
    }

    private void contains(String picture, String expected) {
        checks.check(picture.contains(expected), "expected\n" + expected + "\nbut was\n" + picture);
    }

    private void storedPictures() {
        contains(search("binary", SearchTests.REFERENCE, 31, 0), """
                Schritt 1 von 2   gesucht = 31

                idx    0   1   2   3   4   5   6   7   8   9
                val    3   7  11  15  19  23  27  31  35  39
                       L               M                   H
                """);
        contains(search("binary", SearchTests.REFERENCE, 31, 1), """
                idx    0   1   2   3   4   5   6   7   8   9
                val   .3. .7..11..15..19. 23  27 *31* 35  39
                                           L               H
                """);
        contains(search("linear", new int[]{-5, 5, 5}, 5, 1), """
                idx    0   1   2
                val  .-5. *5*  5
                           L   H
                """);
        contains(search("binary", new int[]{8}, 9, 0), "idx   0\nval   8\n    LMH\n");

        AvlTree tree = new AvlTree();
        AvlDemo avl = new AvlDemo(tree);
        List.of(20, 10, 30).forEach(avl::insert);
        contains(picture(avl.trace(), avl.trace().size() - 1, new AvlDiagram(texts)::draw), """
                   __20(0)___
                  /          \\
                10(0)     *30*(0)
                """);
        HeapDemo heap = new HeapDemo(List.of(1, 3, 8, 5));
        heap.peek();
        contains(picture(heap.trace(), 0, new HeapDiagram(texts)::draw), """
                     _ *1* _
                    /       \\
                  _ 3       8
                 /
                 5

                idx   0  1  2  3
                val  *1* 3  8  5
                      ^
                """);
        GraphRun run = GraphTests.run("dijkstra", GraphPresets.reference(), "A", "F");
        contains(picture(run.trace(), run.trace().size() - 1, (step, count) ->
                new GraphTable(texts).draw(step, count, "dijkstra")), """
                  Knoten | Status | Entfernung | Vorgaenger
                ---------+--------+------------+-----------
                * A      | fertig | 0          | -
                * B      | fertig | 3          | C
                * C      | fertig | 2          | A
                * D      | fertig | 8          | B
                * E      | fertig | 10         | D
                * F      | fertig | 13         | E

                Prioritaetswarteschlange: -
                Reihenfolge: A, C, B, D, E, F
                """);
    }

    private void formatRules() {
        int[] widest = new int[32];
        Arrays.setAll(widest, i -> -999 + i);
        int[] equal = new int[32];
        for (SearchAlgorithm algorithm : SearchAlgorithm.all()) {
            for (int[] values : List.of(widest, equal, new int[]{7})) {
                SearchTrace trace = SearchTrace.recording(values, -970);
                algorithm.search(values, -970, trace);
                verify(trace.trace(), new ArrayDiagram(texts)::draw);
            }
        }
        contains(search("linear", widest, -999, 0), "Index 0 bis 14\n");
        List<Integer> many = IntStream.range(0, 63).mapToObj(i -> -999 + i).toList();
        AvlDemo avl = new AvlDemo(new AvlTree());
        many.forEach(avl::insert);
        verify(avl.trace(), new AvlDiagram(texts)::draw);
        HeapDemo heap = new HeapDemo(List.of());
        heap.build(many);
        verify(heap.trace(), new HeapDiagram(texts)::draw);
        for (GraphPresets.Preset preset : GraphPresets.all()) {
            for (String id : List.of("bfs", "dfs", "dijkstra")) {
                GraphRun run = GraphTests.run(id, preset.graph(), preset.start(), preset.target());
                verify(run.trace(), (step, count) -> new GraphTable(texts).draw(step, count, id));
            }
        }
    }

    private <S> void verify(Trace<S> trace, BiFunction<Step<S>, Integer, String> diagram) {
        for (Step<S> step : trace.steps()) {
            String picture = diagram.apply(step, trace.size());
            checks.check(picture.chars().allMatch(c -> c == '\n' || c >= ' ' && c < 127), "not ASCII:\n" + picture);
            checks.check(picture.lines().allMatch(line -> line.length() <= 100), "too wide:\n" + picture);
        }
    }
}
