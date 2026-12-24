package algosystem.ascii;

import algosystem.core.Highlight;
import algosystem.core.Step;
import algosystem.core.Translator;
import algosystem.graph.GraphState;

import java.util.ArrayList;
import java.util.List;

/** Shows one step of a graph algorithm as a table. */
public final class GraphTable {

    private final Translator texts;

    public GraphTable(Translator texts) {
        this.texts = texts;
    }

    public String draw(Step<GraphState> step, int stepCount, String algorithm) {
        boolean depthFirst = algorithm.equals("dfs");
        List<List<String>> rows = new ArrayList<>();
        List<String> header = new ArrayList<>(List.of(texts.text("ascii.node"), texts.text("ascii.status"),
                texts.text("ascii.distance." + algorithm), texts.text("ascii.parent")));
        if (depthFirst) {
            header.add(texts.text("ascii.discovery"));
            header.add(texts.text("ascii.finish"));
        }
        rows.add(header);
        for (GraphState.NodeState node : step.state().nodes()) {
            List<String> row = new ArrayList<>(List.of(marker(step, node.label()) + node.label(),
                    texts.text("ascii.status." + node.status()),
                    node.distance() == null ? "-" : node.distance().toString(),
                    node.parent() == null ? "-" : node.parent()));
            if (depthFirst) {
                row.add(node.discovery() == 0 ? "-" : Integer.toString(node.discovery()));
                row.add(node.finish() == 0 ? "-" : Integer.toString(node.finish()));
            }
            rows.add(row);
        }
        return texts.text("ascii.step", step.index() + 1, stepCount) + "\n\n" + table(rows) + "\n"
                + list(texts.text("ascii.waiting." + algorithm), step.state().waiting())
                + list(texts.text("ascii.order"), step.state().order())
                + "\n" + texts.text("ascii.legendGraph") + "\n";
    }

    private static String marker(Step<GraphState> step, String label) {
        for (Highlight highlight : step.highlights()) {
            if (highlight.target().equals(label)) {
                return switch (highlight.role()) {
                    case "current" -> "> ";
                    case "neighbour" -> "? ";
                    default -> "* ";
                };
            }
        }
        return "  ";
    }

    private static String table(List<List<String>> rows) {
        StringBuilder out = new StringBuilder();
        for (int r = 0; r < rows.size(); r++) {
            StringBuilder line = new StringBuilder();
            StringBuilder ruler = new StringBuilder();
            for (int c = 0; c < rows.get(r).size(); c++) {
                int column = c;
                int width = rows.stream().mapToInt(row -> row.get(column).length()).max().orElse(0);
                line.append(c == 0 ? "" : " | ").append(AsciiText.padRight(rows.get(r).get(c), width));
                ruler.append(c == 0 ? "" : "-+-").append("-".repeat(width));
            }
            out.append(AsciiText.trimRight(line.toString())).append('\n');
            if (r == 0) {
                out.append(ruler).append('\n');
            }
        }
        return out.toString();
    }

    /** Label and entries, wrapped before the line gets too long. */
    private static String list(String label, List<String> entries) {
        StringBuilder out = new StringBuilder();
        StringBuilder line = new StringBuilder(label);
        for (int i = 0; i < entries.size(); i++) {
            String entry = " " + entries.get(i) + (i + 1 < entries.size() ? "," : "");
            if (line.length() + entry.length() > AsciiText.MAX_WIDTH) {
                out.append(line).append('\n');
                line = new StringBuilder(" ".repeat(label.length()));
            }
            line.append(entry);
        }
        return out.append(entries.isEmpty() ? line + " -" : line).append('\n').toString();
    }
}
