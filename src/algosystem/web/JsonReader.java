package algosystem.web;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Small strict JSON parser. Objects become maps, arrays become lists, whole numbers become Long
 * and other numbers Double. Repeated keys are an error because their meaning is unclear.
 */
public final class JsonReader {

    private final String text;
    private final int maxDepth;
    private int position;

    private JsonReader(String text, int maxDepth) {
        this.text = text;
        this.maxDepth = maxDepth;
    }

    public static Object read(String text, int maxDepth) throws JsonException {
        JsonReader reader = new JsonReader(text, maxDepth);
        Object value = reader.value(1);
        reader.skipSpace();
        if (reader.position < text.length()) {
            throw reader.error("unexpected text after the end");
        }
        return value;
    }

    private Object value(int depth) throws JsonException {
        skipSpace();
        return switch (peek()) {
            case '{' -> object(depth);
            case '[' -> array(depth);
            case '"' -> string();
            case 't' -> word("true", true);
            case 'f' -> word("false", false);
            case 'n' -> word("null", null);
            default -> number();
        };
    }

    private Map<String, Object> object(int depth) throws JsonException {
        enter(depth);
        Map<String, Object> map = new LinkedHashMap<>();
        skipSpace();
        if (accept('}')) {
            return map;
        }
        do {
            skipSpace();
            String key = string();
            if (map.containsKey(key)) {
                throw error("repeated key");
            }
            skipSpace();
            expect(':');
            map.put(key, value(depth + 1));
            skipSpace();
        } while (accept(','));
        expect('}');
        return map;
    }

    private List<Object> array(int depth) throws JsonException {
        enter(depth);
        List<Object> list = new ArrayList<>();
        skipSpace();
        if (accept(']')) {
            return list;
        }
        do {
            list.add(value(depth + 1));
            skipSpace();
        } while (accept(','));
        expect(']');
        return list;
    }

    private void enter(int depth) throws JsonException {
        if (depth > maxDepth) {
            throw error("nested too deeply");
        }
        position++; // the opening bracket
    }

    private String string() throws JsonException {
        expect('"');
        StringBuilder out = new StringBuilder();
        while (true) {
            char c = next();
            if (c == '"') {
                return out.toString();
            }
            if (c < ' ') {
                throw error("control character in text");
            }
            out.append(c == '\\' ? escaped() : c);
        }
    }

    private char escaped() throws JsonException {
        char c = next();
        return switch (c) {
            case '"', '\\', '/' -> c;
            case 'b' -> '\b';
            case 'f' -> '\f';
            case 'n' -> '\n';
            case 'r' -> '\r';
            case 't' -> '\t';
            case 'u' -> unicode();
            default -> throw error("unknown escape");
        };
    }

    private char unicode() throws JsonException {
        int code = 0;
        for (int i = 0; i < 4; i++) {
            char c = next();
            int digit = c < 128 ? Character.digit(c, 16) : -1;
            if (digit < 0) {
                throw error("invalid unicode escape");
            }
            code = code * 16 + digit;
        }
        return (char) code;
    }

    private Object word(String word, Object value) throws JsonException {
        if (!text.startsWith(word, position)) {
            throw error("unknown word");
        }
        position += word.length();
        return value;
    }

    private Object number() throws JsonException {
        int begin = position;
        accept('-');
        if (!accept('0')) { // a leading zero must stand alone
            digits();
        }
        boolean whole = true;
        if (accept('.')) {
            whole = false;
            digits();
        }
        if (accept('e') || accept('E')) {
            whole = false;
            if (!accept('+')) {
                accept('-');
            }
            digits();
        }
        String number = text.substring(begin, position);
        try {
            if (whole) {
                return Long.valueOf(number);
            }
        } catch (NumberFormatException e) {
            throw error("number too large");
        }
        double value = Double.parseDouble(number);
        if (Double.isInfinite(value)) {
            throw error("number too large");
        }
        return value;
    }

    private void digits() throws JsonException {
        int begin = position;
        while (position < text.length() && text.charAt(position) >= '0' && text.charAt(position) <= '9') {
            position++;
        }
        if (position == begin) {
            throw error("value expected");
        }
    }

    private void skipSpace() {
        while (position < text.length() && " \t\r\n".indexOf(text.charAt(position)) >= 0) {
            position++;
        }
    }

    private char peek() throws JsonException {
        if (position == text.length()) {
            throw error("unexpected end");
        }
        return text.charAt(position);
    }

    private char next() throws JsonException {
        char c = peek();
        position++;
        return c;
    }

    private boolean accept(char c) {
        if (position < text.length() && text.charAt(position) == c) {
            position++;
            return true;
        }
        return false;
    }

    private void expect(char c) throws JsonException {
        if (!accept(c)) {
            throw error("expected " + c);
        }
    }

    private JsonException error(String message) {
        return new JsonException(message, position);
    }
}
