package algosystem.ascii;

import algosystem.core.Highlight;
import algosystem.core.Step;
import algosystem.core.Translator;
import algosystem.structures.HeapState;
import algosystem.structures.MinHeap;

import java.util.Arrays;
import java.util.List;

/** Draws one heap step as text: the tree and the array below it. */
public final class HeapDiagram {

    private final Translator texts;

    public HeapDiagram(Translator texts) {
        this.texts = texts;
    }

    public String draw(Step<HeapState> step, int stepCount) {
        List<HeapState.Item> items = step.state().items();
        String[] values = items.stream().map(item -> Integer.toString(item.value())).toArray(String[]::new);
        String[] frames = new String[values.length];
        String[] markers = new String[values.length];
        Arrays.fill(frames, "");
        Arrays.fill(markers, "");
        for (Highlight highlight : step.highlights()) {
            int index = Integer.parseInt(highlight.target());
            frames[index] = "*";
            markers[index] = "^";
        }
        String tree = values.length == 0 ? texts.text("ascii.emptyHeap") + "\n"
                : TreeDrawing.draw(new Shape(values, frames), 0, texts.text("ascii.sideways"));
        return texts.text("ascii.step", step.index() + 1, stepCount) + "\n\n" + tree + "\n"
                + ArrayDiagram.table(texts, values, frames, markers)
                + "\n" + texts.text("ascii.legendHeap") + "\n";
    }

    private record Shape(String[] values, String[] frames) implements TreeDrawing.Shape {

        @Override
        public String label(int node) {
            // One space keeps neighbouring leaves apart
            return " " + frames[node] + values[node] + frames[node] + " ";
        }

        @Override
        public int left(int node) {
            return existing(MinHeap.left(node));
        }

        @Override
        public int right(int node) {
            return existing(MinHeap.right(node));
        }

        private int existing(int node) {
            return node < values.length ? node : -1;
        }
    }
}
