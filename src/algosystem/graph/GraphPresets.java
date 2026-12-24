package algosystem.graph;

import java.util.ArrayList;
import java.util.List;

/** Ready-made example graphs. The name of a preset is the text key preset.(id). */
public final class GraphPresets {

    /** A graph with sensible start and target nodes. */
    public record Preset(String id, Graph graph, String start, String target) {
    }

    private GraphPresets() {
    }

    public static List<Preset> all() {
        return List.of(
                new Preset("reference", reference(), "A", "F"),
                new Preset("roads", roads(), "Lun", "Kap"),
                new Preset("tree", binaryTree(), "A", "G"),
                new Preset("grid", grid(), "A1", "C4"),
                new Preset("cycle", undirected("A 500 80,B 800 230,C 690 500,D 310 500,E 200 230",
                        "A-B 3,B-C 4,C-D 2,D-E 6,A-E 1"), "A", "C"),
                new Preset("disconnected", undirected("A 180 150,B 420 150,C 300 420,D 700 180,E 850 420",
                        "A-B 2,A-C 5,B-C 1,D-E 3"), "A", "E"),
                new Preset("oneway", new Graph(true,
                        nodes("A 120 300,B 350 110,C 350 490,D 620 110,E 620 490,F 870 300"),
                        edges("A-B 4,A-C 2,C-B 1,B-D 5,C-E 9,D-E 2,E-F 3,D-F 7,F-A 6")), "A", "F"));
    }

    /** The graph whose results are fixed in the tests. */
    public static Graph reference() {
        return undirected("A 100 300,B 330 110,C 330 490,D 620 110,E 620 490,F 880 300",
                "A-B 4,A-C 2,B-C 1,B-D 5,C-D 8,C-E 10,D-E 2,D-F 6,E-F 3");
    }

    private static Graph roads() {
        return undirected("Lun 110 170,Mor 330 90,Tal 300 340,Zel 540 230,Bru 520 500,Nor 730 90,Win 760 390,"
                + "Kap 900 240", "Lun-Mor 24,Lun-Tal 18,Mor-Zel 31,Mor-Nor 52,Tal-Zel 27,Tal-Bru 33,"
                + "Zel-Nor 22,Zel-Win 29,Bru-Win 26,Nor-Kap 19,Win-Kap 21");
    }

    private static Graph binaryTree() {
        return undirected("A 500 90,B 270 280,C 730 280,D 150 480,E 390 480,F 610 480,G 850 480",
                "A-B 1,A-C 1,B-D 1,B-E 1,C-F 1,C-G 1");
    }

    private static Graph grid() {
        int rows = 3;
        int columns = 4;
        List<Graph.Node> nodes = new ArrayList<>();
        List<Graph.Edge> edges = new ArrayList<>();
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                nodes.add(new Graph.Node(gridLabel(row, column), 170 + column * 220, 110 + row * 190));
                int weight = 1 + (row * 5 + column * 3) % 7; // varied, but the same at every start
                if (column + 1 < columns) {
                    edges.add(new Graph.Edge(gridLabel(row, column), gridLabel(row, column + 1), weight));
                }
                if (row + 1 < rows) {
                    edges.add(new Graph.Edge(gridLabel(row, column), gridLabel(row + 1, column), 8 - weight));
                }
            }
        }
        return new Graph(false, nodes, edges);
    }

    private static String gridLabel(int row, int column) {
        return (char) ('A' + row) + "" + (column + 1);
    }

    private static Graph undirected(String nodes, String edges) {
        return new Graph(false, nodes(nodes), edges(edges));
    }

    private static List<Graph.Node> nodes(String text) {
        List<Graph.Node> nodes = new ArrayList<>();
        for (String part : text.split(",")) {
            String[] fields = part.split(" ");
            nodes.add(new Graph.Node(fields[0], Integer.parseInt(fields[1]), Integer.parseInt(fields[2])));
        }
        return nodes;
    }

    private static List<Graph.Edge> edges(String text) {
        List<Graph.Edge> edges = new ArrayList<>();
        for (String part : text.split(",")) {
            String[] fields = part.split("[- ]");
            edges.add(new Graph.Edge(fields[0], fields[1], Integer.parseInt(fields[2])));
        }
        return edges;
    }
}
