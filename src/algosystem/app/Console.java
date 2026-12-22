package algosystem.app;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.io.UncheckedIOException;

/** Safe console input and output shared by all menus. */
public final class Console {

    /** Thrown when the input ends (Ctrl+Z / Ctrl+D), so the program can exit cleanly. */
    public static final class EndOfInput extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }

    private final BufferedReader in;
    private final PrintStream out;
    private boolean stepMode = true;

    public Console(InputStream in, PrintStream out) {
        this.in = new BufferedReader(new InputStreamReader(in));
        this.out = out;
    }

    public PrintStream out() {
        return out;
    }

    public boolean stepMode() {
        return stepMode;
    }

    public void toggleStepMode() {
        stepMode = !stepMode;
    }

    public void title(String text) {
        String line = "=".repeat(text.length() + 4);
        out.printf("%n%s%n  %s%n%s%n", line, text, line);
    }

    /** Waits for ENTER, but only in step mode. */
    public void pause() {
        if (stepMode) {
            readLine("  [ENTER = next step] ");
            out.println();
        }
    }

    public String readLine(String prompt) {
        out.print(prompt);
        out.flush();
        try {
            String line = in.readLine();
            if (line == null) {
                throw new EndOfInput();
            }
            return line.trim();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Asks until the user enters a whole number between min and max. */
    public int readInt(String prompt, int min, int max) {
        while (true) {
            String line = readLine(prompt);
            try {
                int value = Integer.parseInt(line);
                if (value >= min && value <= max) {
                    return value;
                }
                out.printf("  ! Please enter a number from %d to %d.%n", min, max);
            } catch (NumberFormatException e) {
                out.println("  ! That is not a valid whole number.");
            }
        }
    }

    public int readInt(String prompt) {
        return readInt(prompt, Integer.MIN_VALUE, Integer.MAX_VALUE);
    }

    /** Asks until the user enters 1..maxCount numbers separated by spaces, commas or semicolons. */
    public int[] readInts(String prompt, int maxCount) {
        while (true) {
            String line = readLine(prompt).replaceAll("[,;\\s]+", " ").trim();
            if (line.isEmpty()) {
                out.println("  ! Please enter at least one number.");
                continue;
            }
            String[] parts = line.split(" ");
            if (parts.length > maxCount) {
                out.printf("  ! At most %d numbers, please.%n", maxCount);
                continue;
            }
            try {
                int[] values = new int[parts.length];
                for (int i = 0; i < parts.length; i++) {
                    values[i] = Integer.parseInt(parts[i]);
                }
                return values;
            } catch (NumberFormatException e) {
                out.println("  ! Only whole numbers, e.g.: 5 12 7 30");
            }
        }
    }
}
