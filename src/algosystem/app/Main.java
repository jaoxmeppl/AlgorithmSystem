package algosystem.app;

import algosystem.benchmark.BenchmarkService;
import algosystem.core.Limits;
import algosystem.test.TestRunner;
import algosystem.web.LabServer;
import algosystem.web.Texts;

import java.awt.Desktop;
import java.io.IOException;
import java.net.BindException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

/** Entry point: starts the local website or, with --test, runs all tests. */
public final class Main {

    private static final int PORT = 8080;
    private static final Path WEB_FOLDER = Path.of("web");
    private static final String NO_BROWSER = "--no-browser";
    private static final String TEST = "--test";

    private Main() {
    }

    public static void main(String[] args) throws IOException, InterruptedException {
        // These few texts cannot come from the language file, because it may be what is missing.
        if (!Files.isRegularFile(WEB_FOLDER.resolve("index.html"))) {
            System.err.println("Der Ordner \"web\" wurde nicht gefunden. "
                    + "Bitte starte das Programm im Hauptordner des Projekts (dort liegen src und web).");
            System.exit(1);
        }
        Texts texts = Texts.load(WEB_FOLDER.resolve("lang").resolve("de.json"));
        List<String> options = List.of(args);
        if (!Set.of(NO_BROWSER, TEST).containsAll(options)) {
            System.err.println(texts.text("console.unknownOption", NO_BROWSER, TEST));
            System.exit(1);
        }
        if (options.contains(TEST)) {
            System.exit(TestRunner.runAll(WEB_FOLDER, texts, System.out) ? 0 : 1);
        }
        serve(texts, !options.contains(NO_BROWSER));
    }

    private static void serve(Texts texts, boolean openBrowser) throws IOException, InterruptedException {
        // Read by the JDK server: seconds until a slow or stuck connection is closed
        System.setProperty("sun.net.httpserver.maxReqTime", "20");
        System.setProperty("sun.net.httpserver.maxRspTime", "60");
        System.setProperty("sun.net.httpserver.nodelay", "true");
        BenchmarkService benchmarks = new BenchmarkService(Limits.BENCHMARK_SECONDS * 1000L);
        try (LabServer server = new LabServer(PORT, WEB_FOLDER, texts, benchmarks, System.out)) {
            Thread onCtrlC = new Thread(server::close, "shutdown");
            Runtime.getRuntime().addShutdownHook(onCtrlC);
            server.start();
            String address = "http://127.0.0.1:" + PORT;
            System.out.println(texts.text("console.started", address));
            if (openBrowser) {
                open(texts, address);
            }
            server.awaitQuit();
            Runtime.getRuntime().removeShutdownHook(onCtrlC);
        } catch (BindException e) {
            System.err.println(texts.text("console.portBusy", PORT));
            System.exit(1);
        }
        System.out.println(texts.text("console.stopped"));
        System.exit(0); // the browser launcher of the JDK may keep a thread alive
    }

    private static void open(Texts texts, String address) {
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(URI.create(address));
                return;
            }
        } catch (IOException | UnsupportedOperationException e) {
            System.out.println(texts.text("console.browserFailed", e.getClass().getSimpleName()));
        }
        System.out.println(texts.text("console.openYourself", address));
    }
}
