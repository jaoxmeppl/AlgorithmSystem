package algosystem.ascii;

import algosystem.core.Highlight;
import algosystem.core.Step;
import algosystem.core.Translator;
import algosystem.sort.SortState;

import java.util.Arrays;

/** Draws one step of a sorting algorithm as text bars, with the second row of merge sort below. */
public final class SortDiagram {

    private final Translator texts;

    public SortDiagram(Translator texts) {
        this.texts = texts;
    }

    public String draw(Step<SortState> step, int stepCount) {
        SortState state = step.state();
        StringBuilder out = new StringBuilder(texts.text("ascii.step", step.index() + 1, stepCount)).append("\n\n");
        out.append(row(step, state.row()));
        if (state.second() != null) {
            out.append('\n').append(texts.text("ascii.secondRow")).append('\n').append(row(step, state.second()));
        }
        return out.append('\n').append(texts.text("ascii.legendSort")).append('\n').toString();
    }

    private String row(Step<SortState> step, int[] ids) {
        SortState state = step.state();
        Integer[] values = Arrays.stream(ids).mapToObj(id -> id < 0 ? null : Integer.valueOf(state.values()[id]))
                .toArray(Integer[]::new);
        BarDiagram diagram = new BarDiagram(texts, values, state.values());
        for (int position = 0; position < ids.length; position++) {
            for (Highlight highlight : step.highlights()) {
                if (highlight.target().equals(Integer.toString(ids[position]))) {
                    mark(diagram, position, highlight.role());
                }
            }
        }
        return diagram.draw();
    }

    private static void mark(BarDiagram diagram, int position, String role) {
        switch (role) {
            case "comparing" -> diagram.sign(position, "^");
            case "swapping" -> diagram.sign(position, "<>");
            case "sorted" -> diagram.sign(position, "*");
            case "pivot" -> diagram.letter(position, "P");
            case "minimum" -> diagram.letter(position, "M");
            default -> diagram.letter(position, "K");
        }
    }
}
