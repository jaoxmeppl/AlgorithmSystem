package algosystem.app;

import algosystem.tree.AvlListener;
import algosystem.tree.AvlNode;
import algosystem.tree.AvlTree;
import algosystem.tree.RotationCase;
import algosystem.visual.TreeNarrator;
import algosystem.visual.TreeRenderer;

import java.io.PrintStream;

/** Menu for the AVL tree. */
final class AvlMenu {

    private static final int MAX_VALUES_PER_INPUT = 50;

    private final Console console;
    private final PrintStream out;
    private final AvlTree tree = new AvlTree();
    private final TreeNarrator narrator;

    AvlMenu(Console console) {
        this.console = console;
        this.out = console.out();
        this.narrator = new TreeNarrator(out, console::pause);
    }

    void run() {
        while (true) {
            console.title("AVL TREE");
            show(tree);
            out.print("""
                      1) Insert values
                      2) Delete a value
                      3) Search a value
                      4) Demo: LL, RR, LR and RL rotation
                      5) Explain AVL trees
                      6) Clear the tree
                      0) Back""".indent(2));
            switch (console.readInt("  Choice: ", 0, 6)) {
                case 1 -> {
                    for (int key : console.readInts("  Values (e.g. 30 20 10): ", MAX_VALUES_PER_INPUT)) {
                        insert(tree, key);
                    }
                }
                case 2 -> delete(console.readInt("  Delete which value? "));
                case 3 -> search(console.readInt("  Search which value? "));
                case 4 -> demo();
                case 5 -> explain();
                case 6 -> tree.clear();
                default -> {
                    return;
                }
            }
        }
    }

    private void show(AvlTree shown) {
        out.println("  Nodes are shown as key(balance factor)\n");
        out.println(TreeRenderer.render(shown.root()));
        out.printf("  Nodes: %d | Height: %d | Rotations: %d | Comparisons: %d%n",
                shown.size(), shown.height(), shown.rotations(), shown.comparisons());
        out.println("  Sorted (in-order): " + shown.inOrder() + "\n");
    }

    private void insert(AvlTree target, int key) {
        out.printf("%n--- INSERT %d ---%n", key);
        target.setListener(narrator);
        if (target.insert(key)) {
            out.printf("%n  Tree after inserting %d:%n%n", key);
            out.println(TreeRenderer.render(target.root()));
        } else {
            out.printf("  %d is already in the tree -> nothing changes%n", key);
        }
        console.pause();
    }

    private void delete(int key) {
        out.printf("%n--- DELETE %d ---%n%n  BEFORE:%n%n", key);
        out.println(TreeRenderer.render(tree.root()));
        tree.setListener(narrator);
        if (tree.delete(key)) {
            out.printf("%n  AFTER deleting %d:%n%n", key);
            out.println(TreeRenderer.render(tree.root()));
        } else {
            out.printf("  %d is not in the tree -> nothing changes%n", key);
        }
        console.pause();
    }

    /** Shows the whole tree at every step with the inspected node marked as *key*. */
    private void search(int key) {
        out.printf("%n--- SEARCH %d --- (*x* = inspected node)%n", key);
        long before = tree.comparisons();
        tree.setListener(new AvlListener() {
            @Override
            public void visited(AvlNode node, int searched) {
                out.println();
                narrator.visited(node, searched);
                out.println();
                out.println(TreeRenderer.render(tree.root(), node));
                console.pause();
            }
        });
        boolean found = tree.contains(key);
        out.printf("  RESULT: %d %s | Comparisons: %d of %d nodes%n", key,
                found ? "found" : "is not in the tree", tree.comparisons() - before, tree.size());
        console.pause();
    }

    /** Uses separate trees, so the user's own tree stays untouched. */
    private void demo() {
        int[][] examples = {{30, 20, 10}, {10, 20, 30}, {30, 10, 20}, {10, 30, 20}};
        for (int i = 0; i < examples.length; i++) {
            RotationCase rotationCase = RotationCase.values()[i];
            console.title("DEMO " + rotationCase + " (" + rotationCase.title() + ")");
            AvlTree example = new AvlTree();
            for (int key : examples[i]) {
                insert(example, key);
            }
        }
    }

    private void explain() {
        out.println("""

                  An AVL tree is a binary search tree that keeps itself balanced.
                  - Smaller keys are on the left, larger keys on the right.
                  - Balance factor = height(left subtree) - height(right subtree).
                  - Allowed are only -1, 0 and +1. After every insert or delete, all nodes
                    on the way back to the root are checked. At +2 or -2 a rotation follows.
                  - A rotation changes only a few links, so it costs O(1) and keeps the order.
                  - Result: search, insert and delete always take O(log n). Without balancing,
                    sorted input would create a chain with O(n).

                  Basic right rotation (left rotation is the mirror image):

                          y                 x
                         / \\               / \\
                        x   C    --->     A   y
                       / \\                   / \\
                      A   B                 B   C
                """);
        for (RotationCase rotationCase : RotationCase.values()) {
            out.printf("  %s: %s%n      %s%n", rotationCase, rotationCase.reason(), rotationCase.fix());
        }
        console.readLine("\n  [ENTER = back] ");
    }
}
