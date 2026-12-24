package algosystem.web;

import algosystem.benchmark.BenchmarkService;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.PrintStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.file.Path;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/** The local web server. It listens on the loopback address only. */
public final class LabServer implements AutoCloseable {

    private static final int THREADS = 4;
    private static final int QUEUE = 64;
    private static final byte[] LOOPBACK = {127, 0, 0, 1};

    private final HttpServer server;
    private final ExecutorService executor;
    private final BenchmarkService benchmarks;
    private final SecurityGuard guard;
    private final CountDownLatch quit = new CountDownLatch(1);

    /**
     * @param port 0 = any free port, only used by the tests
     * @throws java.net.BindException if the port is already in use
     */
    public LabServer(int port, Path webFolder, Texts texts, BenchmarkService benchmarks, PrintStream log)
            throws IOException {
        this.benchmarks = benchmarks;
        server = HttpServer.create(new InetSocketAddress(InetAddress.getByAddress(LOOPBACK), port), 0);
        guard = new SecurityGuard(server.getAddress().getPort());
        Router router = new Router(new DemoApi(texts), new BenchmarkApi(benchmarks, texts));
        server.createContext("/", new RequestHandler(guard, new StaticFiles(webFolder, guard.token()),
                router, texts, log, quit::countDown));
        executor = new ThreadPoolExecutor(THREADS, THREADS, 0, TimeUnit.SECONDS, new ArrayBlockingQueue<>(QUEUE));
        server.setExecutor(executor);
    }

    public void start() {
        server.start();
    }

    public int port() {
        return server.getAddress().getPort();
    }

    /** For tests only; the browser gets the token through the page. */
    public String token() {
        return guard.token();
    }

    /** Waits until somebody used the menu entry for quitting. */
    public void awaitQuit() throws InterruptedException {
        quit.await();
    }

    @Override
    public void close() {
        benchmarks.close();
        server.stop(1);
        executor.shutdown();
    }
}
