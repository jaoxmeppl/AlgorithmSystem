package algosystem.benchmark;

import algosystem.core.Limits;
import algosystem.graph.Graph;
import algosystem.graph.GraphAlgorithm;
import algosystem.search.SearchAlgorithm;
import algosystem.sort.SortAlgorithm;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Everything that can be measured, sorted by group. */
public final class BenchmarkCatalog {

    private BenchmarkCatalog() {
    }

    /** Group id to algorithm ids. */
    public static Map<String, List<String>> groups() {
        Map<String, List<String>> groups = new LinkedHashMap<>();
        groups.put("search", SearchAlgorithm.all().stream().map(algorithm -> algorithm.info().id()).toList());
        groups.put("sort", SortAlgorithm.all().stream().map(algorithm -> algorithm.info().id()).toList());
        groups.put("structures", StructureTasks.ids());
        groups.put("graph", GraphAlgorithm.all().stream().map(algorithm -> algorithm.info().id()).toList());
        return groups;
    }

    /** Largest size for these algorithms; slow sorting algorithms get a smaller limit. */
    public static int maxSize(String group, List<String> algorithms) {
        boolean slow = group.equals("sort") && SortAlgorithm.all().stream()
                .anyMatch(algorithm -> algorithm.quadratic() && algorithms.contains(algorithm.info().id()));
        return slow ? Limits.BENCHMARK_QUADRATIC_SORT_SIZE_MAX : group.equals("graph") ? Limits.BENCHMARK_GRAPH_NODES_MAX : Limits.BENCHMARK_SIZE_MAX;
    }

    /** Creates the data once and gives every algorithm an identical copy. */
    static List<BenchmarkTask> tasks(BenchmarkSettings settings, int size) {
        List<BenchmarkTask> tasks = new ArrayList<>();
        if (settings.group().equals("graph")) {
            Graph graph = DataGenerator.graph(size, settings.seed()); // immutable, so it can be shared
            for (String id : settings.algorithms()) {
                tasks.add(new GraphTask(graphAlgorithm(id), graph));
            }
            return tasks;
        }
        int[] data = DataGenerator.values(size, settings.distribution(), settings.seed());
        int[] queries = DataGenerator.queries(data, settings.queries(), settings.seed());
        for (String id : settings.algorithms()) {
            tasks.add(switch (settings.group()) {
                case "search" -> new SearchTask(searchAlgorithm(id), data, queries, settings.distribution());
                case "sort" -> new SortTask(sortAlgorithm(id), data.clone());
                default -> StructureTasks.create(id, data.clone(), queries);
            });
        }
        return tasks;
    }

    private static SearchAlgorithm searchAlgorithm(String id) {
        return SearchAlgorithm.all().stream().filter(a -> a.info().id().equals(id)).findFirst().orElseThrow();
    }

    private static SortAlgorithm sortAlgorithm(String id) {
        return SortAlgorithm.all().stream().filter(a -> a.info().id().equals(id)).findFirst().orElseThrow();
    }

    private static GraphAlgorithm graphAlgorithm(String id) {
        return GraphAlgorithm.all().stream().filter(a -> a.info().id().equals(id)).findFirst().orElseThrow();
    }
}
