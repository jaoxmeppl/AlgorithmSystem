package algosystem.web;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.List;

/** Checks that a request really comes from our own page in the browser on this computer. */
final class SecurityGuard {

    private static final int TOKEN_BYTES = 32;

    private final String token;
    private final List<String> allowedHosts;

    SecurityGuard(int port) {
        byte[] bytes = new byte[TOKEN_BYTES];
        new SecureRandom().nextBytes(bytes);
        token = HexFormat.of().formatHex(bytes);
        allowedHosts = List.of("127.0.0.1:" + port, "localhost:" + port);
    }

    String token() {
        return token;
    }

    static void addHeaders(Headers headers) {
        headers.set("Content-Security-Policy", "default-src 'self'; script-src 'self'; style-src 'self'; "
                + "object-src 'none'; base-uri 'none'; form-action 'none'; frame-ancestors 'none'");
        headers.set("X-Content-Type-Options", "nosniff");
        headers.set("Referrer-Policy", "no-referrer");
        headers.set("Cross-Origin-Resource-Policy", "same-origin");
    }

    /** A foreign Host means DNS rebinding, a foreign Origin means another website is calling. */
    void checkSource(HttpExchange exchange) {
        List<String> hosts = exchange.getRequestHeaders().getOrDefault("Host", List.of());
        if (hosts.size() != 1 || !allowedHosts.contains(hosts.get(0))) {
            throw new HttpProblem(403, "FORBIDDEN_HOST", "error.forbidden");
        }
        for (String origin : exchange.getRequestHeaders().getOrDefault("Origin", List.of())) {
            if (!origin.equals("http://" + hosts.get(0))) {
                throw new HttpProblem(403, "FORBIDDEN_ORIGIN", "error.forbidden");
            }
        }
    }

    void checkToken(HttpExchange exchange) {
        String sent = exchange.getRequestHeaders().getFirst("X-Session-Token");
        boolean valid = sent != null && MessageDigest.isEqual(
                sent.getBytes(StandardCharsets.UTF_8), token.getBytes(StandardCharsets.UTF_8));
        if (!valid) {
            throw new HttpProblem(403, "INVALID_TOKEN", "error.token");
        }
    }
}
