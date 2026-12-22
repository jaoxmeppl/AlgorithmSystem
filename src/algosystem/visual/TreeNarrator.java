package algosystem.visual;

import algosystem.tree.AvlListener;
import algosystem.tree.AvlNode;
import algosystem.tree.RotationCase;

import java.io.PrintStream;

/** Turns tree events into explanations and before/after diagrams on the console. */
public final class TreeNarrator implements AvlListener {

    private final PrintStream out;
    private final Runnable pause; // called after every diagram (step mode)

    public TreeNarrator(PrintStream out, Runnable pause) {
        this.out = out;
        this.pause = pause;
    }

    @Override
    public void visited(AvlNode node, int key) {
        String result = key == node.key() ? "equal -> key found here"
                : key < node.key() ? "smaller -> go LEFT" : "larger -> go RIGHT";
        out.printf("  compare %d with %d: %s%n", key, node.key(), result);
    }

    @Override
    public void info(String message) {
        out.println("  " + message);
    }

    @Override
    public void balanceChecked(AvlNode node) {
        int leftHeight = node.left() == null ? 0 : node.left().height();
        int rightHeight = node.right() == null ? 0 : node.right().height();
        int balance = node.balanceFactor();
        out.printf("  balance factor of %d = %d - %d = %d -> %s%n", node.key(), leftHeight, rightHeight, balance,
                Math.abs(balance) <= 1 ? "ok" : "OUT OF BALANCE");
    }

    @Override
    public void imbalance(AvlNode subtree, RotationCase rotationCase) {
        out.printf("%n  >>> %s case (%s) at node %d%n", rotationCase, rotationCase.title(), subtree.key());
        out.println("      Why: " + rotationCase.reason());
        out.println("      Fix: " + rotationCase.fix());
        diagram("BEFORE", subtree);
    }

    @Override
    public void rotated(String description, AvlNode subtree) {
        diagram(description, subtree);
    }

    private void diagram(String title, AvlNode subtree) {
        out.printf("%n  %s (subtree):%n%n", title);
        out.println(TreeRenderer.render(subtree));
        pause.run();
    }
}
