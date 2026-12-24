package algosystem.core;

import java.util.LinkedHashMap;
import java.util.Map;

/** All limits of the program in one place. The browser receives them through /api/meta. */
public final class Limits {

    public static final int ARRAY_SIZE_MIN = 2;
    public static final int ARRAY_SIZE = 32;
    public static final int VALUE_MIN = -999;
    public static final int VALUE_MAX = 999;

    public static final int BENCHMARK_SIZE_MIN = 10;
    public static final int BENCHMARK_SIZE_MAX = 200_000;
    public static final int BENCHMARK_QUADRATIC_SORT_SIZE_MAX = 20_000;
    public static final int BENCHMARK_GRAPH_NODES_MAX = 20_000;
    public static final int BENCHMARK_SIZES = 6;
    public static final int BENCHMARK_REPETITIONS_MIN = 3;
    public static final int BENCHMARK_REPETITIONS_MAX = 30;
    public static final int BENCHMARK_WARMUP_MAX = 20;
    public static final int BENCHMARK_QUERIES_MIN = 10;
    public static final int BENCHMARK_QUERIES_MAX = 5_000;
    public static final int BENCHMARK_SECONDS = 60;

    public static final int AVL_NODES = 63;
    public static final int HEAP_ELEMENTS = 63;

    public static final int GRAPH_NODES = 15;
    public static final int GRAPH_EDGES = 60;
    public static final int GRAPH_WEIGHT_MIN = 0;
    public static final int GRAPH_WEIGHT_MAX = 999;
    public static final int GRAPH_WIDTH = 1000;
    public static final int GRAPH_HEIGHT = 600;

    public static final int REQUEST_BODY_BYTES = 65_536;
    public static final int JSON_DEPTH = 8;
    public static final int TRACE_STEPS = 5_000;

    private Limits() {
    }

    public static Map<String, Object> asMap() {
        Map<String, Object> limits = new LinkedHashMap<>();
        limits.put("array_size_min", ARRAY_SIZE_MIN);
        limits.put("array_size", ARRAY_SIZE);
        limits.put("value_min", VALUE_MIN);
        limits.put("value_max", VALUE_MAX);
        limits.put("benchmark_size_min", BENCHMARK_SIZE_MIN);
        limits.put("benchmark_size_max", BENCHMARK_SIZE_MAX);
        limits.put("benchmark_quadratic_sort_size_max", BENCHMARK_QUADRATIC_SORT_SIZE_MAX);
        limits.put("benchmark_graph_nodes_max", BENCHMARK_GRAPH_NODES_MAX);
        limits.put("benchmark_sizes", BENCHMARK_SIZES);
        limits.put("benchmark_repetitions_min", BENCHMARK_REPETITIONS_MIN);
        limits.put("benchmark_repetitions_max", BENCHMARK_REPETITIONS_MAX);
        limits.put("benchmark_warmup_max", BENCHMARK_WARMUP_MAX);
        limits.put("benchmark_queries_min", BENCHMARK_QUERIES_MIN);
        limits.put("benchmark_queries_max", BENCHMARK_QUERIES_MAX);
        limits.put("benchmark_seconds", BENCHMARK_SECONDS);
        limits.put("avl_nodes", AVL_NODES);
        limits.put("heap_elements", HEAP_ELEMENTS);
        limits.put("graph_nodes", GRAPH_NODES);
        limits.put("graph_edges", GRAPH_EDGES);
        limits.put("graph_weight_min", GRAPH_WEIGHT_MIN);
        limits.put("graph_weight_max", GRAPH_WEIGHT_MAX);
        limits.put("graph_width", GRAPH_WIDTH);
        limits.put("graph_height", GRAPH_HEIGHT);
        limits.put("request_body_bytes", REQUEST_BODY_BYTES);
        limits.put("trace_steps", TRACE_STEPS);
        return limits;
    }
}
