package algosystem.tree;

import java.util.ArrayList;
import java.util.List;

/** Self-balancing binary search tree for unique int keys. Insert, delete and search are O(log n). */
public final class AvlTree {

    private AvlNode root;
    private int size;
    private long comparisons;
    private long rotations;
    private boolean changed; // did the running insert/delete modify the tree?
    private AvlListener listener = new AvlListener() { };

    public void setListener(AvlListener listener) {
        this.listener = listener;
    }

    // ---------------------------------------------------------------- public operations

    /** @return false if the key already exists */
    public boolean insert(int key) {
        changed = false;
        root = insert(root, key);
        if (changed) {
            size++;
        }
        return changed;
    }

    /** @return false if the key does not exist */
    public boolean delete(int key) {
        changed = false;
        root = delete(root, key);
        if (changed) {
            size--;
        }
        return changed;
    }

    public boolean contains(int key) {
        AvlNode node = root;
        while (node != null) {
            visit(node, key);
            if (key == node.key) {
                return true;
            }
            node = key < node.key ? node.left : node.right;
        }
        return false;
    }

    public void clear() {
        root = null;
        size = 0;
        comparisons = 0;
        rotations = 0;
    }

    // ---------------------------------------------------------------- recursion

    private AvlNode insert(AvlNode node, int key) {
        if (node == null) {
            changed = true;
            listener.info("Free place found -> insert " + key + " as a new leaf");
            return new AvlNode(key);
        }
        visit(node, key);
        if (key < node.key) {
            node.left = insert(node.left, key);
        } else if (key > node.key) {
            node.right = insert(node.right, key);
        }
        return changed ? rebalance(node) : node; // unchanged = duplicate key
    }

    private AvlNode delete(AvlNode node, int key) {
        if (node == null) {
            return null; // key not found
        }
        visit(node, key);
        if (key < node.key) {
            node.left = delete(node.left, key);
        } else if (key > node.key) {
            node.right = delete(node.right, key);
        } else {
            changed = true;
            if (node.left == null || node.right == null) {
                AvlNode child = node.left != null ? node.left : node.right;
                listener.info(child == null
                        ? "Node " + key + " is a leaf -> remove it"
                        : "Node " + key + " has one child -> " + child.key + " takes its place");
                return child;
            }
            // Two children: the smallest key of the right subtree keeps the search order intact.
            int successor = smallest(node.right).key;
            listener.info("Node " + key + " has two children -> replace it with its in-order successor "
                    + successor + ", then remove the old " + successor + " from the right subtree");
            node.key = successor;
            node.right = delete(node.right, successor);
        }
        return changed ? rebalance(node) : node;
    }

    private static AvlNode smallest(AvlNode node) {
        while (node.left != null) {
            node = node.left;
        }
        return node;
    }

    private void visit(AvlNode node, int key) {
        comparisons++;
        listener.visited(node, key);
    }

    // ---------------------------------------------------------------- balancing

    /** Updates the height and repairs the node if its balance factor is outside -1..+1. */
    private AvlNode rebalance(AvlNode node) {
        node.updateHeight();
        listener.balanceChecked(node);
        int balance = node.balanceFactor();
        if (balance > 1) {
            return node.left.balanceFactor() >= 0 ? fixLL(node) : fixLR(node);
        }
        if (balance < -1) {
            return node.right.balanceFactor() <= 0 ? fixRR(node) : fixRL(node);
        }
        return node;
    }

    private AvlNode fixLL(AvlNode node) {
        listener.imbalance(node, RotationCase.LL);
        AvlNode top = rotateRight(node);
        listener.rotated("AFTER right rotation at " + node.key, top);
        return top;
    }

    private AvlNode fixRR(AvlNode node) {
        listener.imbalance(node, RotationCase.RR);
        AvlNode top = rotateLeft(node);
        listener.rotated("AFTER left rotation at " + node.key, top);
        return top;
    }

    private AvlNode fixLR(AvlNode node) {
        listener.imbalance(node, RotationCase.LR);
        int child = node.left.key;
        node.left = rotateLeft(node.left);
        listener.rotated("STEP 1 of 2: left rotation at " + child, node);
        AvlNode top = rotateRight(node);
        listener.rotated("STEP 2 of 2 (AFTER): right rotation at " + node.key, top);
        return top;
    }

    private AvlNode fixRL(AvlNode node) {
        listener.imbalance(node, RotationCase.RL);
        int child = node.right.key;
        node.right = rotateRight(node.right);
        listener.rotated("STEP 1 of 2: right rotation at " + child, node);
        AvlNode top = rotateLeft(node);
        listener.rotated("STEP 2 of 2 (AFTER): left rotation at " + node.key, top);
        return top;
    }

    /*
     *       y            x
     *      / \          / \
     *     x   C  --->  A   y
     *    / \              / \
     *   A   B            B   C
     */
    private AvlNode rotateRight(AvlNode y) {
        AvlNode x = y.left;
        y.left = x.right;
        x.right = y;
        y.updateHeight(); // y is now below x, so it has to be updated first
        x.updateHeight();
        rotations++;
        return x;
    }

    /** Mirror image of {@link #rotateRight}. */
    private AvlNode rotateLeft(AvlNode x) {
        AvlNode y = x.right;
        x.right = y.left;
        y.left = x;
        x.updateHeight();
        y.updateHeight();
        rotations++;
        return y;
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

    /** Visited nodes since creation or the last {@link #clear()}. */
    public long comparisons() {
        return comparisons;
    }

    /** Single rotations (an LR or RL case counts as two). */
    public long rotations() {
        return rotations;
    }

    /** All keys in ascending order. */
    public List<Integer> inOrder() {
        List<Integer> keys = new ArrayList<>();
        collect(root, keys);
        return keys;
    }

    private static void collect(AvlNode node, List<Integer> keys) {
        if (node != null) {
            collect(node.left, keys);
            keys.add(node.key);
            collect(node.right, keys);
        }
    }
}
