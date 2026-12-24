package algosystem.ascii;

import algosystem.core.Highlight;
import algosystem.core.Step;
import algosystem.core.Translator;
import algosystem.structures.TreeSnapshot;

import java.util.HashSet;
import java.util.Set;

/** Draws one AVL step as text, every node as key(balance). */
public final class AvlDiagram {

    private final Translator texts;

    public AvlDiagram(Translator texts) {
        this.texts = texts;
    }

    public String draw(Step<TreeSnapshot> step, int stepCount) {
        TreeSnapshot tree = step.state();
        Set<String> marked = new HashSet<>();
        for (Highlight highlight : step.highlights()) {
            if (!highlight.role().equals("path")) {
                marked.add(highlight.target());
            }
        }
        String drawing = tree.root() < 0 ? texts.text("ascii.emptyTree") + "\n"
                : TreeDrawing.draw(new Shape(tree, marked), tree.root(), texts.text("ascii.sideways"));
        return texts.text("ascii.step", step.index() + 1, stepCount) + "\n\n" + drawing
                + "\n" + texts.text("ascii.legendAvl") + "\n";
    }

    private record Shape(TreeSnapshot tree, Set<String> marked) implements TreeDrawing.Shape {

        @Override
        public String label(int node) {
            TreeSnapshot.Node data = tree.nodes().get(node);
            String key = Integer.toString(data.key());
            String balance = (data.balance() > 0 ? "+" : "") + data.balance();
            return (marked.contains(key) ? "*" + key + "*" : key) + "(" + balance + ")";
        }

        @Override
        public int left(int node) {
            return tree.nodes().get(node).left();
        }

        @Override
        public int right(int node) {
            return tree.nodes().get(node).right();
        }
    }
}
