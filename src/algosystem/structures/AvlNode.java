package algosystem.structures;

/** Tree node. Only {@link AvlTree} may change it; everyone else has read access. */
public final class AvlNode {

    int key;
    int height = 1;
    AvlNode left;
    AvlNode right;

    AvlNode(int key) {
        this.key = key;
    }

    public int key() {
        return key;
    }

    public int height() {
        return height;
    }

    public AvlNode left() {
        return left;
    }

    public AvlNode right() {
        return right;
    }

    /** height(left) - height(right): positive = left-heavy, negative = right-heavy. */
    public int balanceFactor() {
        return heightOf(left) - heightOf(right);
    }

    static int heightOf(AvlNode node) {
        return node == null ? 0 : node.height;
    }

    void updateHeight() {
        height = 1 + Math.max(heightOf(left), heightOf(right));
    }
}
