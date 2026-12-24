package algosystem.test;

import algosystem.web.Texts;

import java.io.PrintStream;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/** Small test runner without any library. */
public final class TestRunner {

    private TestRunner() {
    }

    /** @return true if every test passed */
    public static boolean runAll(Path webFolder, Texts texts, PrintStream out) {
        Checks checks = new Checks();
        Map<String, Checks.Body> tests = new LinkedHashMap<>();
        new SearchTests(checks, texts).addTo(tests);
        new SortTests(checks, texts).addTo(tests);
        new AvlTests(checks, texts).addTo(tests);
        new HeapTests(checks, texts).addTo(tests);
        new GraphTests(checks, texts).addTo(tests);
        new AsciiTests(checks, texts).addTo(tests);
        new JsonTests(checks, texts).addTo(tests);
        new BenchmarkTests(checks).addTo(tests);
        new WebTests(checks, texts, webFolder).addTo(tests);
        int failed = 0;
        for (Map.Entry<String, Checks.Body> test : tests.entrySet()) {
            try {
                test.getValue().run();
                out.println("[ OK ] " + test.getKey());
            } catch (Exception | AssertionError e) {
                failed++;
                out.println("[FAIL] " + test.getKey());
                e.printStackTrace(out);
            }
        }
        out.println(failed == 0
                ? "ALL " + tests.size() + " TESTS PASSED (" + checks.count() + " checks)"
                : failed + " OF " + tests.size() + " TESTS FAILED");
        return failed == 0;
    }
}
