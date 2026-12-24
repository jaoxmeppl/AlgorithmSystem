package algosystem.ascii;

import java.util.ArrayList;
import java.util.List;

/** Draws a binary tree as text. Trees wider than the limit are drawn sideways instead. */
final class TreeDrawing {

    /** Read access to any tree whose nodes have numbers; -1 means no node. */
    interface Shape {

        String label(int node);

        int left(int node);

        int right(int node);
    }

    /** A drawn subtree: equally long lines plus the column of its root. */
    private record Block(List<String> lines, int width, int center) {
    }

    private static final Block NOTHING = new Block(List.of(), 0, 0);

    private final Shape tree;

    private TreeDrawing(Shape tree) {
        this.tree = tree;
    }

    static String draw(Shape tree, int root, String sidewaysHint) {
        TreeDrawing drawing = new TreeDrawing(tree);
        Block block = drawing.build(root);
        StringBuilder out = new StringBuilder();
        if (block.width > AsciiText.MAX_WIDTH) {
            out.append(sidewaysHint).append('\n');
            drawing.sideways(out, root, "", "", "", "");
        } else {
            for (String line : block.lines) {
                out.append(AsciiText.trimRight(line)).append('\n');
            }
        }
        return out.toString();
    }

    /**
     * Places left block, label and right block side by side, so columns never overlap:
     * <pre>
     *      ___30___
     *     /        \
     *    20        40
     * </pre>
     */
    private Block build(int node) {
        String label = tree.label(node);
        Block left = tree.left(node) < 0 ? NOTHING : build(tree.left(node));
        Block right = tree.right(node) < 0 ? NOTHING : build(tree.right(node));

        String top = "";
        String branches = "";
        if (left != NOTHING) {
            top += " ".repeat(left.center + 1) + "_".repeat(left.width - left.center - 1);
            branches += " ".repeat(left.center) + "/" + " ".repeat(left.width - left.center - 1);
        }
        top += label;
        branches += " ".repeat(label.length());
        if (right != NOTHING) {
            top += "_".repeat(right.center) + " ".repeat(right.width - right.center);
            branches += " ".repeat(right.center) + "\\" + " ".repeat(right.width - right.center - 1);
        }
        List<String> lines = new ArrayList<>();
        lines.add(top);
        if (left != NOTHING || right != NOTHING) {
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

    private void sideways(StringBuilder out, int node, String prefix, String connector, String above, String below) {
        if (tree.right(node) >= 0) {
            sideways(out, tree.right(node), prefix + above, "/-- ", "    ", "|   ");
        }
        out.append(prefix).append(connector).append(tree.label(node)).append('\n');
        if (tree.left(node) >= 0) {
            sideways(out, tree.left(node), prefix + below, "\\-- ", "|   ", "    ");
        }
    }
}
