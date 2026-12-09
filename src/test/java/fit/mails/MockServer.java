package fit.mails;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Local scripted HTTP server: each route answers its queued replies in order, repeating the last. */
final class MockServer implements AutoCloseable {
    static final class Recorded {
        final String method;
        final String path;
        final String query;
        final Map<String, List<String>> headers;
        final byte[] body;

        Recorded(HttpExchange ex, byte[] body) {
            this.method = ex.getRequestMethod();
            this.path = ex.getRequestURI().getRawPath();
            this.query = ex.getRequestURI().getRawQuery();
            this.headers = ex.getRequestHeaders();
            this.body = body;
        }

        String header(String name) {
            List<String> v = headers.get(name);
            return v == null ? null : v.get(0);
        }

        String bodyText() {
            return new String(body, StandardCharsets.UTF_8);
        }
    }

    private static final class Reply {
        final int status;
        final String body;
        final String[] headers;

        Reply(int status, String body, String[] headers) {
            this.status = status;
            this.body = body;
            this.headers = headers;
        }
    }

    private final HttpServer server;
    private final Map<String, Deque<Reply>> routes = new ConcurrentHashMap<>();
    final List<Recorded> requests = Collections.synchronizedList(new ArrayList<>());

    MockServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", this::handle);
        server.start();
    }

    /** Queues a reply; {@code headers} are name, value pairs. */
    MockServer on(String method, String path, int status, String body, String... headers) {
        routes.computeIfAbsent(method + " " + path, k -> new ArrayDeque<>()).add(new Reply(status, body, headers));
        return this;
    }

    String url() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    MailsFitClient client() {
        return MailsFitClient.builder().apiKey("mf_live_test").baseUrl(url()).allowInsecureHttp(true)
                .pollInterval(Duration.ofMillis(10)).build();
    }

    Recorded last() {
        return requests.get(requests.size() - 1);
    }

    private void handle(HttpExchange ex) throws IOException {
        byte[] body = ex.getRequestBody().readAllBytes();
        Recorded rec = new Recorded(ex, body);
        requests.add(rec);
        Deque<Reply> queue = routes.get(rec.method + " " + rec.path);
        Reply reply;
        if (queue == null || queue.isEmpty()) {
            reply = new Reply(500, "{\"error\":{\"code\":\"no_route\",\"message\":\"" + rec.method + " " + rec.path + "\"}}", new String[0]);
        } else {
            reply = queue.size() > 1 ? queue.poll() : queue.peek();
        }
        for (int i = 0; i + 1 < reply.headers.length; i += 2) {
            ex.getResponseHeaders().add(reply.headers[i], reply.headers[i + 1]);
        }
        byte[] out = reply.body == null ? new byte[0] : reply.body.getBytes(StandardCharsets.UTF_8);
        if (reply.body != null && !ex.getResponseHeaders().containsKey("Content-Type")) {
            ex.getResponseHeaders().add("Content-Type", "application/json");
        }
        ex.sendResponseHeaders(reply.status, out.length == 0 ? -1 : out.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(out);
        }
    }

    @Override
    public void close() {
        server.stop(0);
    }
}
