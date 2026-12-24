package algosystem.ascii;

/** Rules shared by all diagrams. */
final class AsciiText {

    static final int MAX_WIDTH = 100;

    private AsciiText() {
    }

    static String trimRight(String line) {
        return line.stripTrailing();
    }

    static String padRight(String text, int width) {
        return text + " ".repeat(Math.max(0, width - text.length()));
    }
}
