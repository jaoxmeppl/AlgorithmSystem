package algosystem.test;

import algosystem.app.Console;
import algosystem.app.Main;
import algosystem.search.SearchAlgorithm;
import algosystem.search.SearchStep;
import algosystem.search.SearchTrace;
import algosystem.tree.AvlListener;
import algosystem.tree.AvlNode;
import algosystem.tree.AvlTree;
import algosystem.tree.RotationCase;
import algosystem.visual.ArrayRenderer;
import algosystem.visual.TreeRenderer;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.TreeSet;

/** Tests without any library. Exit code 1 if something fails. */
public final class SelfTest {

    private static int checks;

    private SelfTest() {
    }

    public static void main(String[] args) {
        test("Search: random arrays against a simple reference", SelfTest::searchRandom);
        test("Search: extreme int values", SelfTest::searchExtremes);
        test("Search: comparison counts", SelfTest::searchCounts);
        test("AVL: LL, RR, LR, RL on insert", SelfTest::rotationsOnInsert);
        test("AVL: LL, RR, LR, RL on delete", SelfTest::rotationsOnDelete);
        test("AVL: 20,000 random operations against TreeSet", SelfTest::avlRandom);
        test("AVL: 100,000 sorted inserts stay flat", SelfTest::avlSorted);
        test("Drawing: arrays and trees", SelfTest::drawing);
        test("Program: complete run through all menus", SelfTest::fullProgram);
        System.out.println("\nALL TESTS PASSED (" + checks + " checks)");
    }

    private static void test(String name, Runnable body) {
        try {
            body.run();
            System.out.println("[ OK ] " + name);
        } catch (Throwable e) {
            System.out.println("[FAIL] " + name);
            e.printStackTrace(System.out);
            System.exit(1);
        }
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    // ---------------------------------------------------------------- searching

    private static void searchRandom() {
        Random random = new Random(1);
        for (int round = 0; round < 3000; round++) {
            int[] data = random.ints(random.nextInt(40), -30, 30).toArray(); // includes empty + duplicates
            int[] sorted = data.clone();
            Arrays.sort(sorted);
            int target = random.nextInt(70) - 35;
            for (SearchAlgorithm algorithm : SearchAlgorithm.all()) {
                checkSearch(algorithm, algorithm.requiresSortedArray() ? sorted : data, target);
            }
        }
    }

    private static void searchExtremes() {
        int[] data = {Integer.MIN_VALUE, -5, 0, 1, 2, 3, 1_000_000, Integer.MAX_VALUE};
        for (SearchAlgorithm algorithm : SearchAlgorithm.all()) {
            for (int target : new int[]{Integer.MIN_VALUE, -6, -5, 0, 3, 4, 1_000_000, Integer.MAX_VALUE}) {
                checkSearch(algorithm, data, target);
            }
        }
    }

    private static void checkSearch(SearchAlgorithm algorithm, int[] data, int target) {
        SearchTrace trace = new SearchTrace(true);
        int index = algorithm.search(data, target, trace);
        boolean exists = Arrays.stream(data).anyMatch(v -> v == target);
        String info = algorithm.name() + " " + target + " in " + Arrays.toString(data) + " -> " + index;
        check(exists ? index >= 0 && data[index] == target : index == -1, info);
        check(trace.steps().size() == trace.iterations(), "one step per iteration: " + info);
        for (SearchStep step : trace.steps()) {
            check(step.low() >= 0 && step.high() < data.length && step.current() < data.length, "range: " + info);
            ArrayRenderer.render(data, step); // must never throw
        }
    }

    private static void searchCounts() {
        int[] data = new int[1_000_000];
        Arrays.setAll(data, i -> i);
        for (SearchAlgorithm algorithm : SearchAlgorithm.all()) {
            SearchTrace trace = new SearchTrace(false);
            check(algorithm.search(data, 999_999, trace) == 999_999, algorithm.name());
            long limit = switch (algorithm.name()) {
                case "Linear Search" -> 1_000_000;
                case "Binary Search" -> 20;
                case "Jump Search" -> 2_000;
                case "Interpolation Search" -> 1;
                default -> 41;
            };
            check(trace.iterations() <= limit, algorithm.name() + " iterations: " + trace.iterations());
        }
    }

    // ---------------------------------------------------------------- AVL tree

    private static void rotationsOnInsert() {
        checkCase(RotationCase.LL, new int[]{30, 20, 10}, null);
        checkCase(RotationCase.RR, new int[]{10, 20, 30}, null);
        checkCase(RotationCase.LR, new int[]{30, 10, 20}, null);
        checkCase(RotationCase.RL, new int[]{10, 30, 20}, null);
    }

    private static void rotationsOnDelete() {
        checkCase(RotationCase.LL, new int[]{30, 20, 40, 10}, 40);
        checkCase(RotationCase.RR, new int[]{20, 10, 30, 40}, 10);
        checkCase(RotationCase.LR, new int[]{30, 10, 40, 20}, 40);
        checkCase(RotationCase.RL, new int[]{20, 10, 40, 30}, 10);
    }

    private static void checkCase(RotationCase expected, int[] inserts, Integer delete) {
        AvlTree tree = new AvlTree();
        List<RotationCase> seen = new ArrayList<>();
        tree.setListener(new AvlListener() {
            @Override
            public void imbalance(AvlNode subtree, RotationCase rotationCase) {
                seen.add(rotationCase);
            }
        });
        for (int key : inserts) {
            tree.insert(key);
        }
        if (delete != null) {
            check(seen.isEmpty(), "no rotation before the delete");
            check(tree.delete(delete), "delete " + delete);
        }
        check(seen.equals(List.of(expected)), expected + " expected, but was " + seen);
        check(tree.root().key() == tree.inOrder().get(1), "middle key must be the root");
        check(tree.height() == 2 && tree.root().balanceFactor() == 0, "tree must be balanced");
        validate(tree.root(), Long.MIN_VALUE, Long.MAX_VALUE);
    }

    private static void avlRandom() {
        Random random = new Random(2);
        AvlTree tree = new AvlTree();
        TreeSet<Integer> reference = new TreeSet<>();
        for (int i = 0; i < 20_000; i++) {
            int key = random.nextInt(300);
            switch (random.nextInt(3)) {
                case 0 -> check(tree.insert(key) == reference.add(key), "insert " + key);
                case 1 -> check(tree.delete(key) == reference.remove(key), "delete " + key);
                default -> check(tree.contains(key) == reference.contains(key), "contains " + key);
            }
            check(tree.size() == reference.size(), "size");
            validate(tree.root(), Long.MIN_VALUE, Long.MAX_VALUE);
            check(tree.inOrder().equals(new ArrayList<>(reference)), "order");
        }
        for (int key : new ArrayList<>(reference)) {
            check(tree.delete(key), "empty the tree");
        }
        check(tree.root() == null && tree.size() == 0, "tree must be empty");
    }

    private static void avlSorted() {
        AvlTree tree = new AvlTree();
        for (int i = 0; i < 100_000; i++) {
            tree.insert(i);
        }
        check(tree.height() == 17, "height was " + tree.height());
        validate(tree.root(), Long.MIN_VALUE, Long.MAX_VALUE);
    }

    /** Independently recalculates heights and checks order and balance. */
    private static int validate(AvlNode node, long min, long max) {
        if (node == null) {
            return 0;
        }
        check(node.key() > min && node.key() < max, "search order at " + node.key());
        int left = validate(node.left(), min, node.key());
        int right = validate(node.right(), node.key(), max);
        check(Math.abs(left - right) <= 1, "balance at " + node.key());
        check(node.height() == 1 + Math.max(left, right), "height at " + node.key());
        check(node.balanceFactor() == left - right, "balance factor at " + node.key());
        return node.height();
    }

    // ---------------------------------------------------------------- output and program

    private static void drawing() {
        String array = ArrayRenderer.render(new int[]{3, 7}, new SearchStep(0, 1, 1, "", 0));
        check(array.contains(">7<") && array.contains("^"), "highlighted element:\n" + array);

        AvlTree tree = new AvlTree();
        for (int key : new int[]{20, 10, 30}) {
            tree.insert(key);
        }
        String expected = """
                       __20(0)__
                      /         \\
                    10(0)     30(0)
                """;
        check(TreeRenderer.render(tree.root()).equals(expected), "tree:\n" + TreeRenderer.render(tree.root()));

        for (int key = 100; key < 160; key++) {
            tree.insert(key);
            String drawn = TreeRenderer.render(tree.root());
            check(drawn.lines().allMatch(line -> line.length() <= 118), "too wide");
            check(drawn.contains(String.valueOf(key)), "missing " + key);
        }
    }

    private static void fullProgram() {
        String input = String.join("\n",
                "abc", "9", "3",                                  // invalid input, step mode off
                "1", "1", "x", "", "9 4,7;1", "3", "1", "7",      // own array, linear
                "3", "2", "4", "3", "3", "9", "3", "4", "100", "3", "5", "1", // the other algorithms
                "4", "7", "2", "12", "5", "6", "", "0",           // compare, random, benchmark, explain
                "2", "2", "5", "3", "5",                          // delete/search in the empty tree
                "1", "50 30 70 20 40 60 80 30", "2", "50", "3", "60", "3", "99", "4", "5", "", "6", "0", "0");
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        Main.run(new Console(new ByteArrayInputStream(input.getBytes()), new PrintStream(bytes, true)));
        String output = bytes.toString();
        for (String expected : new String[]{"not a valid whole number", "number from 0 to 3", "Only whole numbers",
                "7 found at index 2", "4 found at index 1", "9 found at index 3", "100 is not in the array",
                "1 found at index 0", "n = 1,000,000", "30 is already in the tree", "in-order successor 60",
                "60 found", "99 is not in the tree", "RL case", "Goodbye!"}) {
            check(output.replace('.', ',').contains(expected.replace('.', ',')), "output is missing: " + expected);
        }
        check(!output.contains("Input ended"), "the script must reach the Exit menu item");
        check(output.chars().allMatch(c -> c < 128), "output must be pure ASCII");
    }
}
