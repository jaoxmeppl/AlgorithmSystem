package algosystem.visual;

import algosystem.search.SearchStep;

/** Draws arrays as ASCII boxes. Long arrays are split into several rows. */
public final class ArrayRenderer {

    private static final int MAX_WIDTH = 100;
    private static final String INDENT = "         ";

    private ArrayRenderer() {
    }

    /** Array without any markers. */
    public static String render(int[] array) {
        return draw(array, null);
    }

    /** Array with active range (===) and the inspected element (>value< and ^). */
    public static String render(int[] array, SearchStep step) {
        return draw(array, step);
    }

    private static String draw(int[] array, SearchStep step) {
        if (array.length == 0) {
            return "  (empty array)\n";
        }
        int digits = String.valueOf(array.length - 1).length();
        for (int value : array) {
            digits = Math.max(digits, String.valueOf(value).length());
        }
        int cell = digits + 2; // room for the > < markers
        int perRow = Math.max(1, (MAX_WIDTH - INDENT.length()) / (cell + 1));

        StringBuilder out = new StringBuilder();
        for (int from = 0; from < array.length; from += perRow) {
            drawRow(out, array, step, from, Math.min(from + perRow, array.length), cell);
        }
        return out.toString();
    }

    private static void drawRow(StringBuilder out, int[] array, SearchStep step, int from, int to, int cell) {
        StringBuilder index = new StringBuilder("  index  ");
        StringBuilder border = new StringBuilder(INDENT);
        StringBuilder values = new StringBuilder("  value  ");
        StringBuilder marks = new StringBuilder("  range  ");
        for (int i = from; i < to; i++) {
            boolean current = step != null && i == step.current();
            boolean active = step != null && i >= step.low() && i <= step.high();
            index.append(' ').append(center(String.valueOf(i), cell));
            border.append('+').append("-".repeat(cell));
            values.append('|').append(center(current ? ">" + array[i] + "<" : String.valueOf(array[i]), cell));
            marks.append(' ').append(current ? center("^", cell) : (active ? "=" : " ").repeat(cell));
        }
        border.append('+');
        values.append('|');
        out.append(index.toString().stripTrailing()).append('\n')
                .append(border).append('\n')
                .append(values).append('\n')
                .append(border).append('\n');
        if (step != null) {
            out.append(marks.toString().stripTrailing()).append('\n');
        }
    }

    private static String center(String text, int width) {
        int left = (width - text.length()) / 2;
        return " ".repeat(left) + text + " ".repeat(width - text.length() - left);
    }
}
