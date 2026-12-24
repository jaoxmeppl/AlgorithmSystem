package algosystem.structures;

import java.util.ArrayList;
import java.util.List;

/**
 * Self-balancing binary search tree for unique int keys. Insert, delete and search are O(log n).
 * It works with an explicit path instead of recursion, so every link is already correct
 * whenever a listener looks at the tree.
 */
public final class AvlTree {

    private AvlNode root;
    private int size;
    private AvlListener listener; // null = nobody watches, e.g. in a benchmark
    private final List<AvlNode> path = new ArrayList<>();

    public void setListener(AvlListener listener) {
        this.listener = listener;
    }

    // ---------------------------------------------------------------- operations

    /** @return false if the key already exists */
    public boolean insert(int key) {
        if (descendTo(key) != null) {
            return false;
        }
        AvlNode leaf = new AvlNode(key);
        replaceChild(parentAt(path.size()), null, leaf, key);
        size++;
        if (listener != null) {
            listener.inserted(leaf);
        }
        rebalancePath();
        return true;
    }

    /** @return false if the key does not exist */
    public boolean delete(int key) {
        AvlNode node = descendTo(key);
        if (node == null) {
            return false;
        }
        AvlNode removed = node;
        if (node.left != null && node.right != null) {
            // The smallest key of the right subtree keeps the search order intact.
            path.add(node);
            removed = node.right;
            while (removed.left != null) {
                path.add(removed);
                removed = removed.left;
            }
            if (listener != null) {
                listener.successorChosen(node, removed);
            }
        }
        AvlNode child = removed.left != null ? removed.left : removed.right;
        replaceChild(parentAt(path.size()), removed, child, removed.key);
        node.key = removed.key;
        size--;
        if (listener != null) {
            listener.removed(key);
        }
        rebalancePath();
        return true;
    }

    public boolean contains(int key) {
        return descendTo(key) != null;
    }

    /** Walks down to the key. Afterwards path holds all nodes above the place where it is or belongs. */
    private AvlNode descendTo(int key) {
        path.clear();
        AvlNode node = root;
        while (node != null) {
            if (listener != null) {
                listener.visited(node, key);
            }
            if (key == node.key) {
                return node;
            }
            path.add(node);
            node = key < node.key ? node.left : node.right;
        }
        return null;
    }

    // ---------------------------------------------------------------- balancing

    private void rebalancePath() {
        for (int i = path.size() - 1; i >= 0; i--) {
            AvlNode node = path.get(i);
            node.updateHeight();
            if (listener != null) {
                listener.balanceChecked(node);
            }
            if (Math.abs(node.balanceFactor()) > 1) {
                repair(node, parentAt(i));
            }
        }
    }

    private void repair(AvlNode node, AvlNode parent) {
        boolean leftHeavy = node.balanceFactor() > 1;
        AvlNode child = leftHeavy ? node.left : node.right;
        boolean zigzag = leftHeavy ? child.balanceFactor() < 0 : child.balanceFactor() > 0;
        if (listener != null) {
            listener.imbalance(node, leftHeavy
                    ? (zigzag ? RotationCase.LR : RotationCase.LL)
                    : (zigzag ? RotationCase.RL : RotationCase.RR));
        }
        if (zigzag) {
            rotate(child, node, !leftHeavy);
        }
        rotate(node, parent, leftHeavy);
    }

    /*
     * Right rotation at y, the left rotation is the mirror image:
     *
     *       y            x
     *      / \          / \
     *     x   C  --->  A   y
     *    / \              / \
     *   A   B            B   C
     */
    private void rotate(AvlNode lowered, AvlNode parent, boolean toTheRight) {
        AvlNode top;
        if (toTheRight) {
            top = lowered.left;
            lowered.left = top.right;
            top.right = lowered;
        } else {
            top = lowered.right;
            lowered.right = top.left;
            top.left = lowered;
        }
        lowered.updateHeight(); // now below top, so it has to be updated first
        top.updateHeight();
        replaceChild(parent, lowered, top, lowered.key);
        if (listener != null) {
            listener.rotated(lowered, top, toTheRight);
        }
    }

    private AvlNode parentAt(int depth) {
        return depth == 0 ? null : path.get(depth - 1);
    }

    /** Links replacement where previous was; key decides the side if previous is null. */
    private void replaceChild(AvlNode parent, AvlNode previous, AvlNode replacement, int key) {
        if (parent == null) {
            root = replacement;
        } else if (previous == null ? key < parent.key : parent.left == previous) {
            parent.left = replacement;
        } else {
            parent.right = replacement;
        }
    }

    // ---------------------------------------------------------------- information

    public AvlNode root() {
        return root;
    }

    public int size() {
        return size;
    }

    public int height() {
        return AvlNode.heightOf(root);
    }

    /** All keys in ascending order. */
    public List<Integer> inOrder() {
        List<Integer> keys = new ArrayList<>();
        collect(root, keys, false);
        return keys;
    }

    /** Every node before its children. Together with the key order this describes the tree completely. */
    public List<Integer> preOrder() {
        List<Integer> keys = new ArrayList<>();
        collect(root, keys, true);
        return keys;
    }

    private static void collect(AvlNode node, List<Integer> keys, boolean parentFirst) {
        if (node == null) {
            return;
        }
        if (parentFirst) {
            keys.add(node.key);
        }
        collect(node.left, keys, parentFirst);
        if (!parentFirst) {
            keys.add(node.key);
        }
        collect(node.right, keys, parentFirst);
    }

    /**
     * Rebuilds a tree from {@link #preOrder()}.
     *
     * @throws IllegalArgumentException if the keys do not describe a valid AVL tree
     */
    public static AvlTree fromPreOrder(List<Integer> keys) {
        AvlTree tree = new AvlTree();
        int[] next = {0};
        tree.root = build(keys, next, Long.MIN_VALUE, Long.MAX_VALUE);
        if (next[0] != keys.size()) {
            throw new IllegalArgumentException("not a search tree");
        }
        tree.size = keys.size();
        return tree;
    }

    private static AvlNode build(List<Integer> keys, int[] next, long min, long max) {
        if (next[0] == keys.size() || keys.get(next[0]) <= min || keys.get(next[0]) >= max) {
            return null;
        }
        AvlNode node = new AvlNode(keys.get(next[0]++));
        node.left = build(keys, next, min, node.key);
        node.right = build(keys, next, node.key, max);
        node.updateHeight();
        if (Math.abs(node.balanceFactor()) > 1) {
            throw new IllegalArgumentException("not balanced");
        }
        return node;
    }
}
