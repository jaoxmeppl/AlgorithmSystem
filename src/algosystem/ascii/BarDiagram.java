package algosystem.ascii;

import algosystem.core.Translator;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

/** Draws numbers as vertical bars of # characters standing on a common zero line. */
final class BarDiagram {

    static final int ROWS = 12;

    private static final String INDEX = "idx ";
    private static final String VALUE = "val ";
    private static final int MIN_CELL = 3;
    private static final String BAR = "##";

    private final Translator texts;
    private final Integer[] values;
    private final String[] signs;
    private final String[] letters;
    private final int largest;
    private final int cell;

    /**
     * @param values one entry per column, null = empty place
     * @param all    all values of the run, they decide scale and column width
     */
    BarDiagram(Translator texts, Integer[] values, int[] all) {
        this.texts = texts;
        this.values = values.clone();
        signs = new String[values.length];
        letters = new String[values.length];
        int max = 0;
        int widest = Integer.toString(Math.max(0, values.length - 1)).length();
        for (int i = 0; i < values.length; i++) {
            signs[i] = "";
            letters[i] = "";
        }
        for (int value : all) {
            max = Math.max(max, Math.abs(value));
            widest = Math.max(widest, Integer.toString(value).length());
        }
        largest = max;
        cell = Math.max(MIN_CELL, widest + 1);
    }

    /** Sign such as ^ or *; the first one set for a column wins. */
    void sign(int column, String sign) {
        if (signs[column].isEmpty()) {
            signs[column] = sign;
        }
    }

    /** Letters are collected, e.g. LM. */
    void letter(int column, String letter) {
        letters[column] += letter;
    }

    /** Number of rows for a value, negative for a bar below the zero line. */
    static int rows(int value, int largest) {
        if (value == 0) {
            return 0;
        }
        int rows = (int) Math.max(1, Math.round((double) Math.abs((long) value) * ROWS / largest));
        return value > 0 ? rows : -rows;
    }

    String draw() {
        if (values.length == 0) {
            return texts.text("ascii.emptyArray") + "\n";
        }
        int perBlock = (AsciiText.MAX_WIDTH - VALUE.length()) / cell;
        List<String> blocks = new ArrayList<>();
        for (int from = 0; from < values.length; from += perBlock) {
            int to = Math.min(from + perBlock, values.length);
            String title = values.length > perBlock ? texts.text("ascii.block", from, to - 1) + "\n" : "";
            blocks.add(title + block(from, to));
        }
        return String.join("\n", blocks);
    }

    private String block(int from, int to) {
        int top = 0;
        int bottom = 0;
        for (Integer value : values) { // all blocks share one scale
            if (value != null) {
                top = Math.max(top, rows(value, largest));
                bottom = Math.min(bottom, rows(value, largest));
            }
        }
        StringBuilder out = new StringBuilder();
        for (int row = top; row > bottom; row--) {
            int level = row;
            if (row == 0) {
                out.append(zeroLine(from, to));
            } else if (row > 0) {
                out.append(line("", from, to, i -> height(i) >= level ? BAR : ""));
            }
            if (row <= 0) {
                out.append(line("", from, to, i -> height(i) < level ? BAR : ""));
            }
        }
        if (bottom == 0) {
            out.append(zeroLine(from, to));
        }
        out.append(line(VALUE, from, to, i -> values[i] == null ? "" : values[i].toString()));
        out.append(line(INDEX, from, to, Integer::toString));
        out.append(line("", from, to, i -> signs[i]));
        out.append(line("", from, to, i -> letters[i]));
        return out.toString();
    }

    private int height(int column) {
        return values[column] == null ? 0 : rows(values[column], largest);
    }

    private String zeroLine(int from, int to) {
        return " ".repeat(VALUE.length()) + "-".repeat((to - from) * cell) + "\n";
    }

    /** One text line, every entry right-aligned in its column. */
    private String line(String label, int from, int to, IntFunction<String> content) {
        StringBuilder line = new StringBuilder(AsciiText.padRight(label, VALUE.length()));
        for (int i = from; i < to; i++) {
            line.append(String.format("%" + cell + "s", content.apply(i)));
        }
        return AsciiText.trimRight(line.toString()) + "\n";
    }
}
