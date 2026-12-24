package algosystem.structures;

/**
 * Receives events while the tree works. The tree is complete at every event, so a listener may
 * draw it. Nodes are live objects: read them immediately and do not store them.
 */
public interface AvlListener {

    /** A node on the search path was compared with the key (one three-way comparison). */
    default void visited(AvlNode node, int key) { }

    /** A new leaf was linked. */
    default void inserted(AvlNode leaf) { }

    /** A node with two children will be replaced by its in-order successor. */
    default void successorChosen(AvlNode node, AvlNode successor) { }

    /** The key is gone. The links are already updated, heights further up are not. */
    default void removed(int key) { }

    /** The height of a node was recalculated after a change. */
    default void balanceChecked(AvlNode node) { }

    /** The node is out of balance; called before any rotation. */
    default void imbalance(AvlNode node, RotationCase rotationCase) { }

    /** One single rotation is done: lowered moved down, top took its place. */
    default void rotated(AvlNode lowered, AvlNode top, boolean toTheRight) { }
}
