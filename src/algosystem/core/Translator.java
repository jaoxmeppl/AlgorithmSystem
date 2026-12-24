package algosystem.core;

/** Turns a message into readable text. */
@FunctionalInterface
public interface Translator {

    String text(Message message);

    default String text(String key, Object... values) {
        return text(Message.of(key, values));
    }
}
