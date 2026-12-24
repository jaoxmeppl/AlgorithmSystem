package algosystem.structures;

import algosystem.core.AlgorithmInfo;
import algosystem.core.Highlight;
import algosystem.core.Message;
import algosystem.core.StepType;
import algosystem.core.Trace;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Runs AVL operations and records every event as a step. */
public final class AvlDemo {

    /** One finished rotation case with the tree before and after it. */
    public record Rotation(RotationCase rotationCase, int stepIndex, TreeSnapshot before, TreeSnapshot after) {
    }

    private final AvlTree tree;
    private final Trace<TreeSnapshot> trace = new Trace<>();
    private final Recorder recorder = new Recorder();

    public AvlDemo(AvlTree tree) {
        this.tree = tree;
        tree.setListener(recorder);
    }

    public static List<AlgorithmInfo> infos() {
        return List.of(
                new AlgorithmInfo("avl-insert", "avl", "O(log n)", "O(log n)", "O(log n)", "O(log n)", false, 5),
                new AlgorithmInfo("avl-delete", "avl", "O(log n)", "O(log n)", "O(log n)", "O(log n)", false, 5),
                new AlgorithmInfo("avl-search", "avl", "O(1)", "O(log n)", "O(log n)", "O(1)", false, 4));
    }

    public void insert(int key) {
        recorder.start();
        if (tree.insert(key)) {
            recorder.add(StepType.DONE, key, "current", -1, "avl.insertDone", key, tree.height());
        } else {
            recorder.add(StepType.DONE, key, "found", 0, "avl.duplicate", key);
        }
    }

    /** @return false if the key was not in the tree */
    public boolean delete(int key) {
        if (tree.size() == 0) {
            recorder.add(StepType.NOT_FOUND, null, "", -1, "avl.empty");
            return false;
        }
        recorder.start();
        if (tree.delete(key)) {
            recorder.start();
            recorder.add(StepType.DONE, null, "", -1, "avl.deleteDone", key);
            return true;
        }
        recorder.add(StepType.NOT_FOUND, null, "", -1, "avl.notFound", key);
        return false;
    }

    public void search(int key) {
        if (tree.size() == 0) {
            recorder.add(StepType.NOT_FOUND, null, "", -1, "avl.empty");
            return;
        }
        recorder.start();
        recorder.searching = true;
        if (tree.contains(key)) {
            recorder.add(StepType.FOUND, key, "found", 1, "avl.found", key, recorder.comparisons);
        } else {
            recorder.add(StepType.NOT_FOUND, null, "", 3, "avl.notFound", key);
        }
    }

    public Trace<TreeSnapshot> trace() {
        return trace;
    }

    public List<Rotation> rotations() {
        return List.copyOf(recorder.finished);
    }

    /** Smallest possible height of a binary tree with this number of nodes. */
    public static int minimalHeight(int nodes) {
        return Integer.SIZE - Integer.numberOfLeadingZeros(nodes);
    }

    /** Height of a plain search tree without balancing, built by inserting the keys in this order. */
    public static int unbalancedHeight(List<Integer> insertSequence) {
        AvlNode root = null;
        int height = 0;
        for (int key : insertSequence) {
            AvlNode parent = null;
            AvlNode node = root;
            int depth = 1;
            while (node != null) {
                parent = node;
                node = key < node.key ? node.left : node.right;
                depth++;
            }
            AvlNode leaf = new AvlNode(key);
            if (parent == null) {
                root = leaf;
            } else if (key < parent.key) {
                parent.left = leaf;
            } else {
                parent.right = leaf;
            }
            height = Math.max(height, depth);
        }
        return height;
    }

    /** Translates tree events into steps. */
    private final class Recorder implements AvlListener {

        private final List<Integer> visited = new ArrayList<>();
        private final List<Rotation> finished = new ArrayList<>();
        private long comparisons;
        private long rotations;
        private boolean searching;
        private RotationCase pendingCase;
        private boolean firstOfTwo;
        private TreeSnapshot before;

        private void start() {
            visited.clear();
        }

        private void add(StepType type, Integer key, String role, int codeLine, String text, Object... values) {
            List<Highlight> highlights = new ArrayList<>();
            for (int seen : visited) {
                if (key == null || seen != key) {
                    highlights.add(Highlight.of(seen, "path"));
                }
            }
            if (key != null) {
                highlights.add(Highlight.of(key, role));
            }
            trace.add(type, highlights, TreeSnapshot.of(tree.root()),
                    Map.of("comparisons", comparisons, "rotations", rotations), Message.of(text, values), codeLine);
        }

        @Override
        public void visited(AvlNode node, int key) {
            comparisons++;
            visited.add(node.key);
            if (key < node.key) {
                add(StepType.COMPARE, node.key, "current", searching ? 2 : 0, "avl.goLeft", key, node.key);
            } else if (key > node.key) {
                add(StepType.COMPARE, node.key, "current", searching ? 2 : 0, "avl.goRight", key, node.key);
            } else if (!searching) {
                add(StepType.COMPARE, node.key, "current", 0, "avl.equal", key);
            }
        }

        @Override
        public void inserted(AvlNode leaf) {
            add(StepType.UPDATE, leaf.key, "current", 1, "avl.inserted", leaf.key);
        }

        @Override
        public void successorChosen(AvlNode node, AvlNode successor) {
            add(StepType.UPDATE, successor.key, "current", 1, "avl.successor", node.key, successor.key);
        }

        @Override
        public void removed(int key) {
            visited.remove(Integer.valueOf(key));
            add(StepType.UPDATE, null, "", 1, "avl.removed", key);
        }

        @Override
        public void balanceChecked(AvlNode node) {
            int left = AvlNode.heightOf(node.left);
            int right = AvlNode.heightOf(node.right);
            String text = Math.abs(left - right) <= 1 ? "avl.balanceOk" : "avl.balanceBad";
            add(StepType.UPDATE, node.key, "current", 2, text, node.key, left, right, left - right);
        }

        @Override
        public void imbalance(AvlNode node, RotationCase rotationCase) {
            pendingCase = rotationCase;
            firstOfTwo = rotationCase == RotationCase.LR || rotationCase == RotationCase.RL;
            before = TreeSnapshot.of(tree.root());
            AvlNode child = rotationCase == RotationCase.LL || rotationCase == RotationCase.LR ? node.left : node.right;
            AvlNode top = !firstOfTwo ? child : rotationCase == RotationCase.LR ? child.right : child.left;
            add(StepType.UPDATE, node.key, "rotated", 3, "avl.case" + rotationCase, top.key);
        }

        @Override
        public void rotated(AvlNode lowered, AvlNode top, boolean toTheRight) {
            rotations++;
            add(StepType.ROTATE, top.key, "rotated", 4, toTheRight ? "avl.rotatedRight" : "avl.rotatedLeft",
                    lowered.key, top.key);
            if (firstOfTwo) {
                firstOfTwo = false;
            } else {
                finished.add(new Rotation(pendingCase, trace.size() - 1, before, TreeSnapshot.of(tree.root())));
            }
        }
    }
}
