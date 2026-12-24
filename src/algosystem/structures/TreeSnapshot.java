package algosystem.structures;

import java.util.ArrayList;
import java.util.List;

/**
 * Immutable picture of an AVL tree. Nodes are in key order, so the index of a node is also its
 * horizontal position and two nodes can never overlap.
 *
 * @param root index of the root or -1
 */
public record TreeSnapshot(int root, List<Node> nodes) {

    /** left and right are indices into the node list or -1. */
    public record Node(int key, int height, int balance, int left, int right, int depth) {
    }

    public static TreeSnapshot of(AvlNode root) {
        List<Node> nodes = new ArrayList<>();
        int rootIndex = add(root, 0, nodes);
        return new TreeSnapshot(rootIndex, List.copyOf(nodes));
    }

    private static int add(AvlNode node, int depth, List<Node> nodes) {
        if (node == null) {
            return -1;
        }
        int left = add(node.left, depth + 1, nodes);
        int index = nodes.size();
        nodes.add(null); // reserves the place in key order until the right side is known
        int right = add(node.right, depth + 1, nodes);
        nodes.set(index, new Node(node.key, node.height, node.balanceFactor(), left, right, depth));
        return index;
    }
}
