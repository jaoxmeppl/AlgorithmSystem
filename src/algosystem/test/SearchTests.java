package algosystem.test;

import algosystem.core.Step;
import algosystem.core.StepType;
import algosystem.core.Translator;
import algosystem.search.SearchAlgorithm;
import algosystem.search.SearchState;
import algosystem.search.SearchTrace;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;

final class SearchTests {

    static final int[] REFERENCE = {3, 7, 11, 15, 19, 23, 27, 31, 35, 39};

    private final Checks checks;
    private final Translator texts;

    SearchTests(Checks checks, Translator texts) {
        this.checks = checks;
        this.texts = texts;
    }

    void addTo(Map<String, Checks.Body> tests) {
        tests.put("Search: 10,000 random arrays per algorithm against a linear reference", this::random);
        tests.put("Search: extreme int values", this::extremes);
        tests.put("Search: reference cases with comparison counts", this::referenceCases);
        tests.put("Search: empty, one element, equal and uneven values", this::edgeCases);
        tests.put("Search: one million values stay within the promised effort", this::effort);
    }

    static SearchAlgorithm byId(String id) {
        return SearchAlgorithm.all().stream().filter(a -> a.info().id().equals(id)).findFirst().orElseThrow();
    }

    private void random() {
        long seed = 20_240_601L;
        Random random = new Random(seed);
        for (int round = 0; round < 10_000; round++) {
            int[] data = random.ints(random.nextInt(40), -30, 30).toArray();
            int[] sorted = data.clone();
            Arrays.sort(sorted);
            int target = random.nextInt(70) - 35;
            for (SearchAlgorithm algorithm : SearchAlgorithm.all()) {
                verify(algorithm, algorithm.info().needsSorted() ? sorted : data, target, "seed " + seed);
            }
        }
    }

    private void extremes() {
        int[] data = {Integer.MIN_VALUE, -5, 0, 1, 2, 3, 1_000_000, Integer.MAX_VALUE};
        for (SearchAlgorithm algorithm : SearchAlgorithm.all()) {
            for (int target : new int[]{Integer.MIN_VALUE, -6, -5, 0, 3, 4, 1_000_000, Integer.MAX_VALUE}) {
                verify(algorithm, data, target, "extreme values");
            }
        }
    }

    private SearchTrace verify(SearchAlgorithm algorithm, int[] data, int target, String origin) {
        SearchTrace trace = SearchTrace.recording(data, target);
        int index = algorithm.search(data, target, trace);
        String info = algorithm.info().id() + " " + target + " in " + Arrays.toString(data) + " (" + origin + ")";
        boolean exists = Arrays.stream(data).anyMatch(value -> value == target);
        checks.check(exists ? index >= 0 && data[index] == target : index == -1, info + " -> " + index);

        List<Step<SearchState>> steps = trace.trace().steps();
        for (Step<SearchState> step : steps) {
            checks.check(!texts.text(step.explanation()).contains("{"), "unfilled text in " + info);
            checks.check(step.codeLine() >= 0 && step.codeLine() < algorithm.info().codeLines(), "code line " + info);
            SearchState state = step.state();
            if (exists && algorithm.info().needsSorted()) {
                checks.check(state.low() <= state.high() && data[state.low()] <= target
                        && data[state.high()] >= target, "target left the range: " + info);
            }
        }
        checks.equal(exists ? StepType.FOUND : StepType.NOT_FOUND, trace.trace().last().type(), "last step " + info);

        SearchTrace counter = SearchTrace.counting();
        checks.equal(index, algorithm.search(data, target, SearchTrace.timing()), "same result without steps");
        algorithm.search(data, target, counter);
        checks.equal(trace.comparisons(), counter.comparisons(), "same count without steps");
        return trace;
    }

    private void referenceCases() {
        reference("linear", 19, 4, 5);
        reference("binary", 31, 7, 3);
        reference("jump", 31, 7, 6);
        reference("interpolation", 31, 7, 3);
        reference("exponential", 31, 7, 8);
        reference("ternary", 31, 7, -1);
        reference("fibonacci", 31, 7, -1);
        checks.equal(List.of(4, 7), verify(byId("binary"), REFERENCE, 31, "path").trace().steps().stream()
                .map(step -> step.state().current()).toList(), "path of the binary search");
    }

    /** @param comparisons -1 = not fixed by the specification */
    private void reference(String id, int target, int index, long comparisons) {
        SearchTrace trace = verify(byId(id), REFERENCE, target, "reference");
        checks.equal(index, trace.trace().last().state().current(), id + " index");
        if (comparisons >= 0) {
            checks.equal(comparisons, trace.comparisons(), id + " comparisons");
        }
    }

    private void edgeCases() {
        for (SearchAlgorithm algorithm : SearchAlgorithm.all()) {
            SearchTrace empty = verify(algorithm, new int[0], 5, "T01");
            checks.equal(0L, empty.comparisons(), "empty array needs no comparison");
            checks.equal(0, algorithm.search(new int[]{5}, 5, SearchTrace.timing()), "T02");
            checks.equal(-1, algorithm.search(new int[]{6}, 5, SearchTrace.timing()), "T03");
            for (int size = 1; size <= 40; size++) {
                int[] data = new int[size];
                Arrays.setAll(data, i -> i * 2);
                for (int target = -1; target <= 2 * size; target++) {
                    verify(algorithm, data, target, "every position");
                }
            }
        }
        verify(byId("interpolation"), new int[]{4, 4, 4, 4, 4}, 4, "T04");
        checks.equal(2, verify(byId("interpolation"), REFERENCE, 1, "T06").trace().size(), "T06: range check, miss");
        checks.equal(3, byId("interpolation").search(new int[]{1, 2, 3, 4, 999}, 4, SearchTrace.timing()), "T07");
        verify(byId("interpolation"), new int[]{1, 2, 3, 4, 1_000_000}, 4, "uneven");
        checks.equal(1, byId("linear").search(new int[]{1, 8, 8}, 8, SearchTrace.timing()), "first duplicate");
    }

    private void effort() {
        int[] data = new int[1_000_000];
        Arrays.setAll(data, i -> i);
        Map<String, Integer> limits = Map.of("linear", 1_000_000, "binary", 40, "jump", 3_001,
                "interpolation", 3, "exponential", 62, "ternary", 56, "fibonacci", 62);
        for (SearchAlgorithm algorithm : SearchAlgorithm.all()) {
            SearchTrace trace = SearchTrace.counting();
            checks.equal(999_999, algorithm.search(data, 999_999, trace), algorithm.info().id());
            checks.check(trace.comparisons() <= limits.get(algorithm.info().id()),
                    algorithm.info().id() + " needed " + trace.comparisons());
        }
    }
}
