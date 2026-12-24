package algosystem.test;

import algosystem.core.Step;
import algosystem.core.StepType;
import algosystem.core.Translator;
import algosystem.sort.SortAlgorithm;
import algosystem.sort.SortRun;
import algosystem.sort.SortState;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;

final class SortTests {

    static final int[] REFERENCE = {29, 10, 14, 37, 13};

    private final Checks checks;
    private final Translator texts;

    SortTests(Checks checks, Translator texts) {
        this.checks = checks;
        this.texts = texts;
    }

    void addTo(Map<String, Checks.Body> tests) {
        tests.put("Sort: 1,000 random arrays per algorithm against Arrays.sort", this::random);
        tests.put("Sort: reference input with counts and every movement", this::reference);
        tests.put("Sort: large, sorted, reversed and equal data without steps", this::large);
    }

    static SortRun record(String id, int[] values) {
        SortRun run = SortRun.recording(values);
        SortAlgorithm.all().stream().filter(a -> a.info().id().equals(id)).findFirst().orElseThrow().sort(run);
        return run;
    }

    private void random() {
        long seed = 11;
        Random random = new Random(seed);
        for (int round = 0; round < 1_000; round++) {
            int[] values = random.ints(random.nextInt(33), -9, 10).toArray(); // few values, many duplicates
            for (SortAlgorithm algorithm : SortAlgorithm.all()) {
                verify(algorithm, values, "seed " + seed + ", " + algorithm.info().id() + Arrays.toString(values));
            }
        }
    }

    private void verify(SortAlgorithm algorithm, int[] values, String info) {
        int[] expected = values.clone();
        Arrays.sort(expected);
        SortRun run = SortRun.recording(values);
        algorithm.sort(run);
        checks.check(Arrays.equals(expected, run.result()), "V01: " + info);
        int[] plain = values.clone();
        algorithm.sort(SortRun.timing(plain, () -> { }));
        checks.check(Arrays.equals(expected, plain), "V01 without steps: " + info);

        for (Step<SortState> step : run.trace().steps()) {
            checks.check(isPermutation(step.state()), "V03: element lost or doubled, " + info);
            checks.check(!texts.text(step.explanation()).contains("{"), "unfilled text");
            checks.check(step.codeLine() < algorithm.info().codeLines(), "code line, " + info);
        }
        SortState end = run.trace().last().state();
        checks.equal(StepType.DONE, run.trace().last().type(), "last step");
        for (int i = 0; i < expected.length; i++) {
            checks.equal(expected[i], end.values()[end.row()[i]], "V03: last picture, " + info);
            boolean equalPair = i > 0 && expected[i] == expected[i - 1];
            if (algorithm.stable() && equalPair) {
                checks.check(end.row()[i - 1] < end.row()[i], "V04: " + info);
            }
        }
    }

    /** Every id must be in exactly one place. */
    private static boolean isPermutation(SortState state) {
        boolean[] seen = new boolean[state.values().length];
        int count = 0;
        for (int[] row : state.second() == null ? new int[][]{state.row()} : new int[][]{state.row(), state.second()}) {
            for (int id : row) {
                if (id >= 0) {
                    if (seen[id]) {
                        return false;
                    }
                    seen[id] = true;
                    count++;
                }
            }
        }
        return count == seen.length;
    }

    /** All different complete rows in the order in which they appear. */
    private static List<String> rows(SortRun run) {
        List<String> rows = new ArrayList<>();
        for (Step<SortState> step : run.trace().steps()) {
            SortState state = step.state();
            if (state.second() == null && state.lifted() < 0) {
                String row = Arrays.toString(Arrays.stream(state.row()).map(id -> state.values()[id]).toArray());
                if (rows.isEmpty() || !rows.get(rows.size() - 1).equals(row)) {
                    rows.add(row);
                }
            }
        }
        return rows;
    }

    private void movements(String id, long comparisons, String... expected) {
        SortRun run = record(id, REFERENCE);
        List<String> all = new ArrayList<>(List.of("[29, 10, 14, 37, 13]"));
        all.addAll(List.of(expected));
        checks.equal(all, rows(run), "V02: movements of " + id);
        if (comparisons >= 0) {
            checks.equal(comparisons, run.comparisons(), "V02: comparisons of " + id);
        }
    }

    private void reference() {
        movements("bubble", 10, "[10, 29, 14, 37, 13]", "[10, 14, 29, 37, 13]", "[10, 14, 29, 13, 37]",
                "[10, 14, 13, 29, 37]", "[10, 13, 14, 29, 37]");
        checks.equal(5L, record("bubble", REFERENCE).swaps(), "swaps of bubble sort");
        movements("selection", 10, "[10, 29, 14, 37, 13]", "[10, 13, 14, 37, 29]", "[10, 13, 14, 29, 37]");
        movements("insertion", 8, "[10, 29, 14, 37, 13]", "[10, 14, 29, 37, 13]", "[10, 13, 14, 29, 37]");
        checks.equal(5L, record("insertion", REFERENCE).moves(), "shifts of insertion sort");
        movements("merge", -1, "[10, 29, 14, 37, 13]", "[10, 14, 29, 37, 13]", "[10, 14, 29, 13, 37]",
                "[10, 13, 14, 29, 37]");
        Step<SortState> split = record("merge", REFERENCE).trace().steps().get(1);
        checks.equal(3, split.state().boundary(), "first split is 29, 10, 14 and 37, 13");
        movements("quick", -1, "[10, 29, 14, 37, 13]", "[10, 13, 14, 37, 29]", "[10, 13, 14, 29, 37]");
        checks.equal("[37, 29, 14, 10, 13]", rows(record("heapsort", REFERENCE)).get(2), "first max-heap");
        checks.equal(4L, record("bubble", new int[]{1, 2, 3, 4, 5}).comparisons(), "early stop");
    }

    private void large() {
        int size = 100_000;
        Random random = new Random(12);
        int[] sorted = new int[size];
        Arrays.setAll(sorted, i -> i);
        int[] reversed = new int[size];
        Arrays.setAll(reversed, i -> -i);
        for (int[] values : List.of(random.ints(size).toArray(), sorted, reversed, new int[3_000])) {
            int[] expected = values.clone();
            Arrays.sort(expected);
            for (SortAlgorithm algorithm : SortAlgorithm.all()) {
                if (!algorithm.quadratic()) {
                    int[] copy = values.clone();
                    algorithm.sort(SortRun.timing(copy, () -> { }));
                    checks.check(Arrays.equals(expected, copy), algorithm.info().id());
                }
            }
        }
    }
}
