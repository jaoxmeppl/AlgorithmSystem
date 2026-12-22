package algosystem.app;

import algosystem.search.SearchAlgorithm;
import algosystem.search.SearchStep;
import algosystem.search.SearchTrace;
import algosystem.visual.ArrayRenderer;

import java.io.PrintStream;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/** Menu for all searching algorithms. */
final class SearchMenu {

    private static final int MAX_ELEMENTS = 100;
    private static final int BENCHMARK_SEARCHES = 200;

    private final Console console;
    private final PrintStream out;
    private final List<SearchAlgorithm> algorithms = SearchAlgorithm.all();
    private int[] array = {42, 7, 19, 3, 88, 25, 61, 14, 50, 33};

    SearchMenu(Console console) {
        this.console = console;
        this.out = console.out();
    }

    void run() {
        while (true) {
            console.title("SEARCHING ALGORITHMS");
            out.println("  Current array:");
            out.print(ArrayRenderer.render(array));
            out.print("""

                      1) Enter my own array
                      2) Create a random array
                      3) Run one algorithm step by step
                      4) Compare all algorithms on this array
                      5) Benchmark with large arrays
                      6) Explain the algorithms
                      0) Back""".indent(2));
            switch (console.readInt("  Choice: ", 0, 6)) {
                case 1 -> array = console.readInts("  Numbers (e.g. 5 12 7): ", MAX_ELEMENTS);
                case 2 -> array = randomArray(console.readInt("  How many elements (1-100)? ", 1, MAX_ELEMENTS));
                case 3 -> runStepByStep();
                case 4 -> compareAll();
                case 5 -> benchmark();
                case 6 -> explainAll();
                default -> {
                    return;
                }
            }
        }
    }

    private static int[] randomArray(int size) {
        return new Random().ints(size, 1, 100).toArray();
    }

    private void runStepByStep() {
        out.println();
        for (int i = 0; i < algorithms.size(); i++) {
            out.printf("  %d) %s%n", i + 1, algorithms.get(i).name());
        }
        SearchAlgorithm algorithm = algorithms.get(console.readInt("  Algorithm: ", 1, algorithms.size()) - 1);
        int target = console.readInt("  Search for which value? ");

        console.title(algorithm.name() + ": searching for " + target);
        out.println(algorithm.explanation().indent(2));
        int[] data = prepare(algorithm);

        SearchTrace trace = new SearchTrace(true);
        int index = algorithm.search(data, target, trace);
        out.println("  Legend: >x< and ^ = inspected element, === = range still being searched\n");
        int number = 1;
        for (SearchStep step : trace.steps()) {
            out.printf("  Step %d: %s%n", number++, step.note());
            out.print(ArrayRenderer.render(data, step));
            out.printf("  comparisons so far: %d%n%n", step.comparisonsSoFar());
            console.pause();
        }

        out.println(index >= 0
                ? "  RESULT: " + target + " found at index " + index
                : "  RESULT: " + target + " is not in the array");
        out.printf("  Comparisons: %d | Iterations: %d | Elements: %d%n",
                trace.comparisons(), trace.iterations(), data.length);
        out.printf("  Time complexity: best %s, average %s, worst %s%n",
                algorithm.bestCase(), algorithm.averageCase(), algorithm.worstCase());
    }

    /** Returns the array itself or, if needed, a sorted copy (the user's array is never changed). */
    private int[] prepare(SearchAlgorithm algorithm) {
        int[] data = array.clone();
        if (algorithm.requiresSortedArray()) {
            Arrays.sort(data);
            if (!Arrays.equals(data, array)) {
                out.println("  This algorithm needs sorted data. BEFORE sorting:");
                out.print(ArrayRenderer.render(array));
                out.println("  AFTER sorting (indexes below refer to this array):");
                out.println(ArrayRenderer.render(data));
            }
        }
        return data;
    }

    private void compareAll() {
        int target = console.readInt("  Search for which value? ");
        int[] sorted = array.clone();
        Arrays.sort(sorted);
        out.printf("%n  Searching %d in %d elements (linear: original order, others: sorted copy)%n%n",
                target, array.length);
        out.printf("  %-21s %7s %12s %11s  %-9s %-14s %s%n",
                "Algorithm", "Index", "Comparisons", "Iterations", "Best", "Average", "Worst");
        out.println("  " + "-".repeat(91));
        for (SearchAlgorithm algorithm : algorithms) {
            SearchTrace trace = new SearchTrace(false);
            int index = algorithm.search(algorithm.requiresSortedArray() ? sorted : array, target, trace);
            out.printf("  %-21s %7s %12d %11d  %-9s %-14s %s%n", algorithm.name(), index < 0 ? "-" : index,
                    trace.comparisons(), trace.iterations(),
                    algorithm.bestCase(), algorithm.averageCase(), algorithm.worstCase());
        }
        out.println("\n  * only for evenly distributed values; i = position of the target");
    }

    private void benchmark() {
        Random random = new Random(42);
        out.printf("%n  Average of %d successful searches in sorted random data%n", BENCHMARK_SEARCHES);
        out.println("  (times include counting and vary per computer; the comparisons do not)");
        for (int size : new int[]{1_000, 100_000, 1_000_000}) {
            int[] data = random.ints(size, 0, Integer.MAX_VALUE).sorted().toArray();
            int[] targets = random.ints(BENCHMARK_SEARCHES, 0, size).map(i -> data[i]).toArray();
            double[] averages = new double[algorithms.size()];

            out.printf("%n  n = %,d%n", size);
            out.printf("  %-21s %17s %15s%n", "Algorithm", "Avg comparisons", "Avg time (us)");
            for (int i = 0; i < averages.length; i++) {
                SearchAlgorithm algorithm = algorithms.get(i);
                measure(algorithm, data, targets); // warm-up for the JIT compiler
                long start = System.nanoTime();
                averages[i] = measure(algorithm, data, targets);
                double micros = (System.nanoTime() - start) / 1000.0 / targets.length;
                out.printf("  %-21s %,17.1f %,15.2f%n", algorithm.name(), averages[i], micros);
            }
            printBars(averages);
        }
    }

    private static double measure(SearchAlgorithm algorithm, int[] data, int[] targets) {
        long comparisons = 0;
        for (int target : targets) {
            SearchTrace trace = new SearchTrace(false);
            algorithm.search(data, target, trace);
            comparisons += trace.comparisons();
        }
        return (double) comparisons / targets.length;
    }

    /** Logarithmic bars: with a linear scale only linear search would be visible. */
    private void printBars(double[] averages) {
        out.println("\n  Comparisons, logarithmic scale (6 more # = 10 times as many):");
        for (int i = 0; i < averages.length; i++) {
            int length = (int) Math.max(1, Math.round(6 * Math.log10(averages[i])));
            out.printf("  %-21s |%s%n", algorithms.get(i).name(), "#".repeat(length));
        }
    }

    private void explainAll() {
        for (SearchAlgorithm algorithm : algorithms) {
            console.title(algorithm.name());
            out.print(algorithm.explanation().indent(2));
            out.printf("  Time: best %s, average %s, worst %s | Sorted array needed: %s%n",
                    algorithm.bestCase(), algorithm.averageCase(), algorithm.worstCase(),
                    algorithm.requiresSortedArray() ? "yes" : "no");
        }
        console.readLine("\n  [ENTER = back] ");
    }
}
