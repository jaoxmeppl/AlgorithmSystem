package algosystem.ascii;

import algosystem.core.Highlight;
import algosystem.core.Step;
import algosystem.core.Translator;
import algosystem.search.SearchState;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.IntFunction;

/** Draws one search step as text bars. The heap diagram also uses its compact table. */
public final class ArrayDiagram {

    private static final String LABEL_INDEX = "idx ";
    private static final String LABEL_VALUE = "val ";

    private final Translator texts;

    public ArrayDiagram(Translator texts) {
        this.texts = texts;
    }

    public String draw(Step<SearchState> step, int stepCount) {
        SearchState state = step.state();
        BarDiagram diagram = new BarDiagram(texts, Arrays.stream(state.values()).boxed().toArray(Integer[]::new),
                state.values());
        for (String role : List.of("low", "middle", "current", "estimate", "found", "excluded", "high")) {
            for (Highlight highlight : step.highlights()) { // fixed order gives LM, MH, LMH
                if (highlight.role().equals(role)) {
                    mark(diagram, Integer.parseInt(highlight.target()), role);
                }
            }
        }
        return texts.text("ascii.stepTarget", step.index() + 1, stepCount, state.target()) + "\n\n"
                + diagram.draw() + "\n" + texts.text("ascii.legendArray") + "\n";
    }

    private static void mark(BarDiagram diagram, int index, String role) {
        switch (role) {
            case "low" -> diagram.letter(index, "L");
            case "high" -> diagram.letter(index, "H");
            case "middle" -> {
                diagram.sign(index, "^");
                diagram.letter(index, "M");
            }
            case "found" -> diagram.sign(index, "*");
            case "excluded" -> diagram.sign(index, ".");
            default -> diagram.sign(index, "^");
        }
    }

    /**
     * Index row, value row and marker row. Long arrays are split into blocks.
     *
     * @param frames character to print on both sides of a value or ""
     */
    static String table(Translator texts, String[] values, String[] frames, String[] markers) {
        if (values.length == 0) {
            return texts.text("ascii.emptyArray") + "\n";
        }
        int widest = Integer.toString(values.length - 1).length();
        for (String value : values) {
            widest = Math.max(widest, value.length());
        }
        int cell = widest + 2; // room for a frame on both sides
        int perBlock = (AsciiText.MAX_WIDTH - LABEL_INDEX.length() - 1) / cell;
        List<String> blocks = new ArrayList<>();
        for (int from = 0; from < values.length; from += perBlock) {
            int to = Math.min(from + perBlock, values.length);
            StringBuilder block = new StringBuilder();
            if (values.length > perBlock) {
                block.append(texts.text("ascii.block", from, to - 1)).append('\n');
            }
            block.append(row(LABEL_INDEX, from, to, cell, i -> Integer.toString(i), i -> ""));
            block.append(row(LABEL_VALUE, from, to, cell, i -> values[i], i -> frames[i]));
            block.append(row(" ".repeat(LABEL_INDEX.length()), from, to, cell, i -> markers[i], i -> ""));
            blocks.add(block.toString());
        }
        return String.join("\n", blocks);
    }

    private static String row(String label, int from, int to, int cell,
                              IntFunction<String> content,
                              IntFunction<String> frame) {
        StringBuilder line = new StringBuilder(label + " ".repeat((to - from) * cell + 1));
        for (int i = from; i < to; i++) {
            int end = label.length() + (i - from + 1) * cell;
            String text = content.apply(i);
            line.replace(end - text.length(), end, text);
            if (!frame.apply(i).isEmpty()) {
                line.replace(end - text.length() - 1, end - text.length(), frame.apply(i));
                line.replace(end, end + 1, frame.apply(i));
            }
        }
        return AsciiText.trimRight(line.toString()) + "\n";
    }
}
