package algosystem.web;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;

/**
 * The files of the web folder. They are read once at the start, and only exactly these paths are
 * answered. A request can therefore never reach another file, no matter how its path is written.
 */
final class StaticFiles {

    private static final String TOKEN_PLACEHOLDER = "{{SESSION_TOKEN}}";
    private static final Map<String, String> CONTENT_TYPES = Map.of(
            "html", "text/html; charset=utf-8",
            "css", "text/css; charset=utf-8",
            "js", "text/javascript; charset=utf-8",
            "json", "application/json; charset=utf-8",
            "svg", "image/svg+xml");

    record Content(String type, byte[] bytes) {
    }

    private final Map<String, Content> files = new HashMap<>();

    StaticFiles(Path folder, String token) throws IOException {
        try (Stream<Path> paths = Files.walk(folder)) {
            for (Path file : paths.filter(path -> Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)).toList()) {
                String name = folder.relativize(file).toString().replace('\\', '/');
                String type = CONTENT_TYPES.get(name.substring(name.lastIndexOf('.') + 1));
                if (type != null) {
                    files.put("/" + name, new Content(type, Files.readAllBytes(file)));
                }
            }
        }
        String index = new String(files.get("/index.html").bytes(), StandardCharsets.UTF_8);
        files.put("/index.html", new Content(CONTENT_TYPES.get("html"),
                index.replace(TOKEN_PLACEHOLDER, token).getBytes(StandardCharsets.UTF_8)));
        files.put("/", files.get("/index.html"));
    }

    /** @return the file or null */
    Content find(String rawPath) {
        return files.get(rawPath);
    }
}
