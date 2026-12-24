package algosystem.core;

/** Invalid user input. The web layer answers it with HTTP 400 and the translated message. */
public final class ValidationException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String field;
    private final transient Message details;

    public ValidationException(String field, String key, Object... values) {
        super(key);
        this.field = field;
        this.details = Message.of(key, values);
    }

    public String field() {
        return field;
    }

    public Message details() {
        return details;
    }
}
