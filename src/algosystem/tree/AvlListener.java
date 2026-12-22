package algosystem.tree;

/**
 * Receives events while the tree works. This keeps the tree free of any console output.
 * Nodes are live objects: a listener must read them immediately and not store them.
 */
public interface AvlListener {

    /** A node on the search path was compared with the key. */
    default void visited(AvlNode node, int key) { }

    /** Something worth explaining happened (inserted, replaced by successor, ...). */
    default void info(String message) { }

    /** The balance factor of a node was recalculated after a change. */
    default void balanceChecked(AvlNode node) { }

    /** The subtree is out of balance; called before any rotation. */
    default void imbalance(AvlNode subtree, RotationCase rotationCase) { }

    /** One single rotation is done; subtree is the state right after it. */
    default void rotated(String description, AvlNode subtree) { }
}
