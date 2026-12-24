package algosystem.core;

import java.util.List;

/**
 * A text key with its values. Algorithms only create messages, the wording lives in the
 * language file. That is why another language needs no change in any algorithm.
 */
public record Message(String key, List<Object> values) {

    public static Message of(String key, Object... values) {
        return new Message(key, List.of(values));
    }
}
