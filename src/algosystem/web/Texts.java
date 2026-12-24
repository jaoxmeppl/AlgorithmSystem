package algosystem.web;

import algosystem.core.Message;
import algosystem.core.Translator;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** All visible texts, read from one language file. Placeholders look like {0}. */
public final class Texts implements Translator {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{(\\d)}");

    private final Map<String, String> templates;

    private Texts(Map<String, String> templates) {
        this.templates = Map.copyOf(templates);
    }

    public static Texts load(Path file) throws IOException {
        Map<String, String> templates = new HashMap<>();
        try {
            Object content = JsonReader.read(Files.readString(file, StandardCharsets.UTF_8), 1);
            for (Map.Entry<?, ?> entry : ((Map<?, ?>) content).entrySet()) {
                templates.put((String) entry.getKey(), (String) entry.getValue());
            }
        } catch (JsonException | ClassCastException e) {
            throw new IOException("invalid language file", e);
        }
        return new Texts(templates);
    }

    @Override
    public String text(Message message) {
        String template = templates.get(message.key());
        if (template == null) {
            throw new IllegalStateException("missing text " + message.key());
        }
        Matcher matcher = PLACEHOLDER.matcher(template);
        return matcher.replaceAll(match -> Matcher.quoteReplacement(
                message.values().get(Integer.parseInt(match.group(1))).toString()));
    }

    public Map<String, String> all() {
        return templates;
    }
}
