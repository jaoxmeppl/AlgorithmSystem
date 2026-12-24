package algosystem.test;

import algosystem.core.Step;
import algosystem.core.Translator;
import algosystem.structures.AvlDemo;
import algosystem.structures.AvlNode;
import algosystem.structures.AvlTree;
import algosystem.structures.RotationCase;
import algosystem.structures.TreeSnapshot;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeSet;
import java.util.stream.IntStream;

final class AvlTests {

    private final Checks checks;
    private final Translator texts;

    AvlTests(Checks checks, Translator texts) {
        this.checks = checks;
        this.texts = texts;
    }

    void addTo(Map<String, Checks.Body> tests) {
        tests.put("AVL: LL, RR, LR and RL on insert and on delete", this::rotationCases);
        tests.put("AVL: 20,000 random operations against TreeSet", this::random);
        tests.put("AVL: recorded steps always show a complete tree", this::steps);
        tests.put("AVL: empty tree, duplicate, deleting the root, 63 values", this::edgeCases);
        tests.put("AVL: rebuilding from the stored state", this::rebuilding);
    }

    private void rotationCases() {
        rotation(RotationCase.LL, List.of(30, 20, 10), null);
        rotation(RotationCase.RR, List.of(10, 20, 30), null);
        rotation(RotationCase.LR, List.of(30, 10, 20), null);
        rotation(RotationCase.RL, List.of(10, 30, 20), null);
        rotation(RotationCase.LL, List.of(30, 20, 40, 10), 40);
        rotation(RotationCase.RR, List.of(20, 10, 30, 40), 10);
        rotation(RotationCase.LR, List.of(30, 10, 40, 20), 40);
        rotation(RotationCase.RL, List.of(20, 10, 40, 30), 10);
    }

    private void rotation(RotationCase expected, List<Integer> inserts, Integer deleted) {
        AvlTree tree = new AvlTree();
        AvlDemo demo = new AvlDemo(tree);
        inserts.forEach(demo::insert);
        if (deleted != null) {
            checks.equal(List.of(), demo.rotations(), "no rotation before the delete");
            checks.check(demo.delete(deleted), "delete " + deleted);
        }
        checks.equal(1, demo.rotations().size(), "one case");
        AvlDemo.Rotation rotation = demo.rotations().get(0);
        checks.equal(expected, rotation.rotationCase(), "case");
        checks.equal(tree.inOrder().get(1), tree.root().key(), "the middle key is the root");
        checks.equal(3, rotation.before().nodes().get(rotation.before().root()).height(), "height before");
        checks.equal(2, rotation.after().nodes().get(rotation.after().root()).height(), "height after");
        validate(tree, "rotation " + expected);
    }

    private void random() {
        long seed = 2;
        Random random = new Random(seed);
        AvlTree tree = new AvlTree();
        TreeSet<Integer> reference = new TreeSet<>();
        for (int i = 0; i < 20_000; i++) {
            int key = random.nextInt(300);
            String info = "seed " + seed + ", operation " + i + ", key " + key;
            switch (random.nextInt(3)) {
                case 0 -> checks.equal(reference.add(key), tree.insert(key), "insert, " + info);
                case 1 -> checks.equal(reference.remove(key), tree.delete(key), "delete, " + info);
                default -> checks.equal(reference.contains(key), tree.contains(key), "search, " + info);
            }
            checks.equal(new ArrayList<>(reference), tree.inOrder(), "content, " + info);
            validate(tree, info);
        }
        for (int key : new ArrayList<>(reference)) {
            checks.check(tree.delete(key), "emptying the tree");
        }
        checks.check(tree.root() == null && tree.size() == 0, "the tree must be empty");
    }

    private void steps() {
        long seed = 3;
        Random random = new Random(seed);
        AvlTree tree = new AvlTree();
        for (int i = 0; i < 2_000; i++) {
            AvlDemo demo = new AvlDemo(tree);
            int key = random.nextInt(40);
            int before = tree.size();
            if (random.nextBoolean()) {
                demo.insert(key);
            } else {
                demo.delete(key);
            }
            for (Step<TreeSnapshot> step : demo.trace().steps()) {
                int shown = step.state().nodes().size();
                checks.check(shown == before || shown == tree.size(), "lost nodes in a step, seed " + seed);
                checks.equal(shown, reachable(step.state(), step.state().root()), "all nodes are connected");
                checks.check(!texts.text(step.explanation()).contains("{"), "unfilled text");
            }
        }
    }

    private static int reachable(TreeSnapshot tree, int node) {
        return node < 0 ? 0 : 1 + reachable(tree, tree.nodes().get(node).left())
                + reachable(tree, tree.nodes().get(node).right());
    }

    private void edgeCases() {
        AvlTree empty = new AvlTree();
        checks.check(!new AvlDemo(empty).delete(5), "T08");
        checks.equal(0, empty.size(), "T08: still empty");
        AvlTree single = new AvlTree();
        new AvlDemo(single).insert(30);
        new AvlDemo(single).insert(30);
        checks.equal(1, single.size(), "T09");
        AvlTree root = new AvlTree();
        List.of(50, 30, 70, 60, 80).forEach(root::insert);
        root.delete(50);
        checks.equal(60, root.root().key(), "T10: in-order successor");
        validate(root, "T10");
        AvlTree full = new AvlTree();
        IntStream.rangeClosed(1, 63).forEach(full::insert);
        checks.equal(6, full.height(), "T11");
        checks.equal(6, AvlDemo.minimalHeight(63), "minimal height of 63 nodes");
        checks.equal(3, AvlDemo.minimalHeight(4), "minimal height of 4 nodes");
        checks.equal(0, AvlDemo.minimalHeight(0), "minimal height of an empty tree");
        checks.equal(63, AvlDemo.unbalancedHeight(full.inOrder()), "a plain tree becomes a chain");
        AvlTree large = new AvlTree();
        IntStream.range(0, 100_000).forEach(large::insert);
        checks.equal(17, large.height(), "100,000 sorted inserts stay flat");
        validate(large, "large tree");
    }

    private void rebuilding() {
        Random random = new Random(4);
        for (int i = 0; i < 500; i++) {
            AvlTree tree = new AvlTree();
            random.ints(random.nextInt(60), -50, 50).forEach(tree::insert);
            AvlTree copy = AvlTree.fromPreOrder(tree.preOrder());
            checks.equal(TreeSnapshot.of(tree.root()), TreeSnapshot.of(copy.root()), "same tree");
            checks.equal(tree.size(), copy.size(), "same size");
        }
        for (List<Integer> wrong : List.of(List.of(1, 2, 3), List.of(2, 3, 1), List.of(5, 5))) {
            checks.fails(IllegalArgumentException.class, () -> AvlTree.fromPreOrder(wrong), "not an AVL tree " + wrong);
        }
    }

    private void validate(AvlTree tree, String info) {
        checks.equal(tree.size(), count(tree.root()), "size, " + info);
        validate(tree.root(), Long.MIN_VALUE, Long.MAX_VALUE, info);
    }

    private static int count(AvlNode node) {
        return node == null ? 0 : 1 + count(node.left()) + count(node.right());
    }

    /** Recalculates heights independently and checks order and balance. */
    private int validate(AvlNode node, long min, long max, String info) {
        if (node == null) {
            return 0;
        }
        checks.check(node.key() > min && node.key() < max, "search order at " + node.key() + ", " + info);
        int left = validate(node.left(), min, node.key(), info);
        int right = validate(node.right(), node.key(), max, info);
        checks.check(Math.abs(left - right) <= 1, "balance at " + node.key() + ", " + info);
        checks.check(node.height() == 1 + Math.max(left, right), "height at " + node.key() + ", " + info);
        checks.check(node.balanceFactor() == left - right, "balance factor at " + node.key() + ", " + info);
        return node.height();
    }
}
