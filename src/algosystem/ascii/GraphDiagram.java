package algosystem.ascii;

import algosystem.core.Step;
import algosystem.core.Translator;
import algosystem.graph.Graph;
import algosystem.graph.GraphState;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Draws a graph on a grid of characters. The places come from the drawing in the browser. The
 * lines are the same for every step of a run, only the brackets of the nodes change.
 */
public final class GraphDiagram {

    private static final int COLUMNS = 84;
    private static final int ROWS = 22;
    private static final int MARGIN = 3; // room for half a node label
    private static final char EMPTY = ' ';
    private static final char CROSSING = '+';
    private static final int NODE = -1;

    private record Cell(int row, int column) {
    }

    private final Translator texts;
    private final Graph graph;
    private final Map<String, Cell> places = new HashMap<>();
    private final char[][] canvas;
    private final int[][] owner; // number of the edge + 1, 0 = free, NODE = a node
    private boolean unclear;

    public GraphDiagram(Translator texts, Graph graph) {
        this.texts = texts;
        this.graph = graph;
        canvas = new char[ROWS][COLUMNS + 2 * MARGIN + 1];
        owner = new int[ROWS][canvas[0].length];
        for (char[] line : canvas) {
            Arrays.fill(line, EMPTY);
        }
        placeNodes();
        List<List<Cell>> lines = new ArrayList<>();
        for (int i = 0; i < graph.edges().size(); i++) {
            lines.add(drawLine(graph.edges().get(i), i + 1));
        }
        for (int i = 0; i < graph.edges().size(); i++) {
            finishEdge(graph.edges().get(i), i + 1, lines.get(i));
        }
    }

    public String draw(Step<GraphState> step, int stepCount, String algorithm) {
        StringBuilder out = new StringBuilder(texts.text("ascii.step", step.index() + 1, stepCount)).append("\n\n");
        out.append(picture(step.state())).append('\n');
        if (unclear) {
            out.append(texts.text("ascii.unclear")).append('\n').append(GraphTable.list(
                    texts.text("ascii.edges"), graph.edges().stream().map(this::describe).toList())).append('\n');
        }
        return out.append(new GraphTable(texts).draw(step, algorithm))
                .append('\n').append(texts.text("ascii.legendGraph")).append('\n').toString();
    }

    private String describe(Graph.Edge edge) {
        return edge.from() + (graph.directed() ? "->" : "-") + edge.to() + " (" + edge.weight() + ")";
    }

    private String picture(GraphState state) {
        char[][] copy = new char[canvas.length][];
        for (int row = 0; row < copy.length; row++) {
            copy[row] = canvas[row].clone();
        }
        for (GraphState.NodeState node : state.nodes()) {
            String frame = switch (node.status()) {
                case "current" -> ">" + node.label() + "<";
                case "done" -> "(" + node.label() + ")";
                default -> "[" + node.label() + "]";
            };
            Cell place = places.get(node.label());
            int start = place.column() - frame.length() / 2;
            for (int i = 0; i < frame.length(); i++) {
                char c = frame.charAt(i);
                copy[place.row()][start + i] = c < 127 ? c : '?'; // diagrams are pure ASCII
            }
        }
        StringBuilder out = new StringBuilder();
        boolean started = false;
        int blank = 0;
        for (char[] line : copy) {
            String text = AsciiText.trimRight(new String(line));
            if (text.isEmpty()) {
                blank++;
            } else {
                out.append("\n".repeat(started ? blank : 0)).append(text).append('\n');
                started = true;
                blank = 0;
            }
        }
        return out.toString();
    }

    // ---------------------------------------------------------------- layout, done once

    private void placeNodes() {
        int minX = graph.nodes().stream().mapToInt(Graph.Node::x).min().orElse(0);
        int maxX = graph.nodes().stream().mapToInt(Graph.Node::x).max().orElse(0);
        int minY = graph.nodes().stream().mapToInt(Graph.Node::y).min().orElse(0);
        int maxY = graph.nodes().stream().mapToInt(Graph.Node::y).max().orElse(0);
        for (Graph.Node node : graph.nodes()) {
            Cell wanted = new Cell(scale(node.y(), minY, maxY, ROWS - 1),
                    MARGIN + scale(node.x(), minX, maxX, COLUMNS));
            Cell place = nearestFree(wanted, node.label().length());
            unclear |= !place.equals(wanted);
            places.put(node.label(), place);
            for (int i = -1 - node.label().length() / 2; i <= 1 + node.label().length() / 2; i++) {
                owner[place.row()][place.column() + i] = NODE;
            }
        }
    }

    private static int scale(int value, int min, int max, int size) {
        return max == min ? size / 2 : Math.round((float) (value - min) * size / (max - min));
    }

    /** Nodes that are too close together are moved apart. There is always room for 15 nodes. */
    private Cell nearestFree(Cell wanted, int labelLength) {
        Cell best = wanted;
        int bestDistance = Integer.MAX_VALUE;
        for (int row = 0; row < ROWS; row++) {
            for (int column = MARGIN; column <= MARGIN + COLUMNS; column++) {
                int distance = 4 * Math.abs(row - wanted.row()) + Math.abs(column - wanted.column());
                if (distance < bestDistance && isFree(row, column)) {
                    best = new Cell(row, column);
                    bestDistance = distance;
                }
            }
        }
        return best;
    }

    private boolean isFree(int row, int column) {
        for (int i = -MARGIN - 1; i <= MARGIN + 1; i++) {
            int other = column + i;
            if (other >= 0 && other < owner[row].length && owner[row][other] != 0) {
                return false;
            }
        }
        return true;
    }

    /** Draws a line and returns its own cells between the two nodes. */
    private List<Cell> drawLine(Graph.Edge edge, int number) {
        Cell from = places.get(edge.from());
        Cell to = places.get(edge.to());
        int rows = to.row() - from.row();
        int columns = to.column() - from.column();
        int length = Math.max(Math.abs(rows), Math.abs(columns));
        List<Cell> cells = new ArrayList<>();
        Cell previous = from;
        for (int i = 1; i < length; i++) {
            Cell cell = new Cell(from.row() + Math.round((float) rows * i / length),
                    from.column() + Math.round((float) columns * i / length));
            char stroke = stroke(cell.row() - previous.row(), cell.column() - previous.column());
            previous = cell;
            int current = owner[cell.row()][cell.column()];
            if (current == 0) {
                canvas[cell.row()][cell.column()] = stroke;
                owner[cell.row()][cell.column()] = number;
                cells.add(cell);
            } else if (current != NODE) {
                canvas[cell.row()][cell.column()] = CROSSING;
                unclear = true;
            } else if (!belongsTo(cell, from, edge.from()) && !belongsTo(cell, to, edge.to())) {
                unclear = true; // the line passes behind a third node
            }
        }
        return cells;
    }

    private static boolean belongsTo(Cell cell, Cell node, String label) {
        return cell.row() == node.row() && Math.abs(cell.column() - node.column()) <= 1 + label.length() / 2;
    }

    private static char stroke(int rows, int columns) {
        if (rows == 0) {
            return '-';
        }
        if (columns == 0) {
            return '|';
        }
        return rows > 0 == columns > 0 ? '\\' : '/';
    }

    /** Adds the arrow head and the weight. */
    private void finishEdge(Graph.Edge edge, int number, List<Cell> line) {
        List<Cell> cells = new ArrayList<>(line);
        cells.removeIf(cell -> canvas[cell.row()][cell.column()] == CROSSING);
        if (graph.directed() && !cells.isEmpty()) {
            Cell end = cells.remove(cells.size() - 1);
            canvas[end.row()][end.column()] = arrow(places.get(edge.from()), places.get(edge.to()));
        }
        String weight = Integer.toString(edge.weight());
        Cell middle = new Cell((places.get(edge.from()).row() + places.get(edge.to()).row()) / 2,
                (places.get(edge.from()).column() + places.get(edge.to()).column()) / 2);
        cells.sort(Comparator.comparingInt(cell -> 2 * Math.abs(cell.row() - middle.row())
                + Math.abs(cell.column() - middle.column())));
        for (Cell cell : cells) {
            int start = cell.column() - weight.length() / 2;
            if (hasRoom(cell.row(), start, weight.length(), number)) {
                for (int i = 0; i < weight.length(); i++) {
                    canvas[cell.row()][start + i] = weight.charAt(i);
                    owner[cell.row()][start + i] = number;
                }
                return;
            }
        }
        unclear = true; // the weight is then in the edge list
    }

    private boolean hasRoom(int row, int start, int length, int number) {
        for (int column = start - 1; column <= start + length; column++) {
            if (column < 0 || column >= owner[row].length) {
                return false;
            }
            boolean inside = column >= start && column < start + length;
            boolean digit = Character.isDigit(canvas[row][column]);
            boolean foreign = owner[row][column] != 0 && owner[row][column] != number;
            if (digit || inside && (foreign || canvas[row][column] == CROSSING)) {
                return false;
            }
        }
        return true;
    }

    private static char arrow(Cell from, Cell to) {
        int rows = to.row() - from.row();
        int columns = to.column() - from.column();
        if (Math.abs(columns) >= 2 * Math.abs(rows)) { // characters are about twice as tall as wide
            return columns > 0 ? '>' : '<';
        }
        return rows > 0 ? 'v' : '^';
    }
}
