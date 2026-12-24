package algosystem.web;

/** The text is not valid JSON or exceeds a limit. */
public final class JsonException extends Exception {

    private static final long serialVersionUID = 1L;

    JsonException(String message, int position) {
        super(message + " at position " + position);
    }
}
