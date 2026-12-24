package algosystem.test;

import algosystem.web.JsonException;
import algosystem.web.JsonReader;
import algosystem.web.JsonWriter;
import algosystem.web.Texts;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class JsonTests {

    private static final int DEPTH = 8;

    private final Checks checks;
    private final Texts texts;

    JsonTests(Checks checks, Texts texts) {
        this.checks = checks;
        this.texts = texts;
    }

    void addTo(Map<String, Checks.Body> tests) {
        tests.put("JSON: round trips and escaping", this::roundTrips);
        tests.put("JSON: malformed input and nesting depth", this::malformed);
        tests.put("Texts: every text is filled", this::language);
    }

    private void roundTrips() throws JsonException {
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("text", "\"quoted\" \\ / \n\r\t\u0001 äöüß \u20ac \uD83D\uDE00 </script>");
        value.put("numbers", Arrays.asList(0L, -1L, Long.MAX_VALUE, Long.MIN_VALUE, 1.5, -2.0e-9));
        value.put("words", Arrays.asList(true, false, null));
        value.put("empty", List.of(List.of(), Map.of(), ""));
        checks.equal(value, JsonReader.read(JsonWriter.write(value), DEPTH), "round trip");
        checks.equal("{\"a\\\"b\":[1,2]}", JsonWriter.write(Map.of("a\"b", new int[]{1, 2})), "writer");
        checks.equal("\"\\ud800\"", JsonWriter.write("\uD800"), "lone surrogate");
        checks.equal("Aä/", JsonReader.read(" \"\\u0041\\u00e4\\/\" ", DEPTH), "escapes");
        checks.equal(List.of(0L, -0.5, 100.0), JsonReader.read("[0, -0.5, 1E2]", DEPTH), "numbers");
        checks.fails(IllegalArgumentException.class, () -> JsonWriter.write(Double.NaN), "NaN");
        checks.fails(IllegalArgumentException.class, () -> JsonWriter.write(new Object()), "unknown type");
    }

    private void malformed() throws JsonException {
        for (String wrong : List.of("", " ", "{", "[", "[1", "[1,]", "[,1]", "{\"a\"}", "{\"a\":}", "{\"a\":1,}",
                "{a:1}", "{'a':1}", "01", "+1", "1.", ".5", "1e", "-", "--1", "tru", "True", "nul", "NaN", "\"abc",
                "\"\\x\"", "\"\\u12g4\"", "\"\\u12\"", "\"a\nb\"", "1 2", "[1] x", "{\"a\":1,\"a\":2}", "0x10",
                "99999999999999999999", "1e999", "[1 2]", "// x\n1")) {
            checks.fails(JsonException.class, () -> JsonReader.read(wrong, DEPTH), "accepted: " + wrong);
        }
        JsonReader.read("[".repeat(DEPTH) + "]".repeat(DEPTH), DEPTH);
        checks.fails(JsonException.class,
                () -> JsonReader.read("[".repeat(DEPTH + 1) + "]".repeat(DEPTH + 1), DEPTH), "too deep");
        checks.fails(JsonException.class, () -> JsonReader.read("[".repeat(60_000), DEPTH), "very deep");
    }

    private void language() {
        checks.check(texts.all().size() > 100, "language file");
        texts.all().forEach((key, text) -> checks.check(!text.isBlank(), "empty text " + key));
        texts.all().forEach((key, text) -> {
            if (key.startsWith("ascii.") || key.startsWith("console.")) {
                checks.check(text.chars().allMatch(c -> c < 127), "must be ASCII: " + key);
            }
        });
        checks.equal("Zwischen 3 und $1\\ Wiederholungen.", texts.text("error.repetitions", 3, "$1\\"), "values");
        checks.fails(IllegalStateException.class, () -> texts.text("no.such.key"), "unknown key");
    }
}
