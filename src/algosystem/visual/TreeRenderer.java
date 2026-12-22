package algosystem.visual;

import algosystem.tree.AvlNode;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws a binary tree in ASCII. Every node is shown as key(balance factor).
 * Trees that are too wide for the console are drawn sideways instead.
 */
public final class TreeRenderer {

    private static final int MAX_WIDTH = 110;

    private TreeRenderer() {
    }

    public static String render(AvlNode root) {
        return render(root, null);
    }

    /** @param highlighted node to be drawn as *key*, or null */
    public static String render(AvlNode root, AvlNode highlighted) {
        if (root == null) {
            return "    (empty tree)\n";
        }
        Block block = build(root, highlighted);
        if (block.width > MAX_WIDTH) {
            StringBuilder out = new StringBuilder("    (wide tree, drawn sideways: right subtree on top)\n");
            sideways(out, root, highlighted, "    ", "", "", "");
            return out.toString();
        }
        StringBuilder out = new StringBuilder();
        for (String line : block.lines) {
            out.append("    ").append(line.stripTrailing()).append('\n');
        }
        return out.toString();
    }

    private static String label(AvlNode node, AvlNode highlighted) {
        int balance = node.balanceFactor();
        String key = node == highlighted ? "*" + node.key() + "*" : String.valueOf(node.key());
        return key + "(" + (balance > 0 ? "+" : "") + balance + ")";
    }

    // ---------------------------------------------------------------- top-down drawing

    /** A drawn subtree: equally long lines plus the column of its root. */
    private record Block(List<String> lines, int width, int center) {
    }

    /**
     * Places left block, label and right block side by side, so columns never overlap:
     * <pre>
     *      ___30(0)___
     *     /           \
     *   20(0)        40(0)
     * </pre>
     */
    private static Block build(AvlNode node, AvlNode highlighted) {
        String label = label(node, highlighted);
        Block left = node.left() == null ? new Block(List.of(), 0, 0) : build(node.left(), highlighted);
        Block right = node.right() == null ? new Block(List.of(), 0, 0) : build(node.right(), highlighted);

        String top = "";
        String branches = "";
        if (node.left() != null) {
            top += " ".repeat(left.center + 1) + "_".repeat(left.width - left.center - 1);
            branches += " ".repeat(left.center) + "/" + " ".repeat(left.width - left.center - 1);
        }
        top += label;
        branches += " ".repeat(label.length());
        if (node.right() != null) {
            top += "_".repeat(right.center) + " ".repeat(right.width - right.center);
            branches += " ".repeat(right.center) + "\\" + " ".repeat(right.width - right.center - 1);
        }

        List<String> lines = new ArrayList<>();
        lines.add(top);
        if (node.left() != null || node.right() != null) {
            lines.add(branches);
        }
        for (int i = 0; i < Math.max(left.lines.size(), right.lines.size()); i++) {
            lines.add(lineOrBlank(left, i) + " ".repeat(label.length()) + lineOrBlank(right, i));
        }
        return new Block(lines, left.width + label.length() + right.width, left.width + label.length() / 2);
    }

    private static String lineOrBlank(Block block, int index) {
        return index < block.lines.size() ? block.lines.get(index) : " ".repeat(block.width);
    }

    // ---------------------------------------------------------------- sideways drawing

    private static void sideways(StringBuilder out, AvlNode node, AvlNode highlighted,
                                 String prefix, String connector, String above, String below) {
        if (node.right() != null) {
            sideways(out, node.right(), highlighted, prefix + above, "/-- ", "    ", "|   ");
        }
        out.append(prefix).append(connector).append(label(node, highlighted)).append('\n');
        if (node.left() != null) {
            sideways(out, node.left(), highlighted, prefix + below, "\\-- ", "|   ", "    ");
        }
    }
}
