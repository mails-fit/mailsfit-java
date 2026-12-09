package fit.mails;

import fit.mails.model.BatchVerification;
import fit.mails.model.Credits;
import fit.mails.model.Enrichment;
import fit.mails.model.Verification;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/**
 * Client for the mails.fit API. Thread-safe; create one and share it.
 *
 * <pre>{@code
 * MailsFitClient client = new MailsFitClient();           // key from MAILSFIT_API_KEY
 * Verification v = client.verify("jane@example.com");
 * }</pre>
 *
 * <p>Every operation has a blocking form and an {@code ...Async} form returning a
 * {@link CompletableFuture}. Blocking forms throw {@link MailsFitException} subclasses; async
 * forms complete exceptionally with the same exceptions.
 */
public final class MailsFitClient {
    /** SDK version sent in the User-Agent header. */
    public static final String VERSION = "0.1.0";
    /** Production API address. */
    public static final String DEFAULT_BASE_URL = "https://api.mails.fit";

    private static final Duration DEFAULT_VERIFY_TIMEOUT = Duration.ofMinutes(5);

    private final Transport transport;
    private final Lists lists;
    private final Hooks hooks;
    private final Monitors monitors;
    private final PlacementTests placementTests;
    private final Tools tools;
    private final FinderTasks finderTasks;

    /** Creates a client with the API key from the {@code MAILSFIT_API_KEY} environment variable and default settings. */
    public MailsFitClient() {
        this(builder());
    }

    /**
     * Creates a client with the given API key and default settings.
     *
     * @param apiKey API key starting with {@code mf_live_}
     */
    public MailsFitClient(String apiKey) {
        this(builder().apiKey(apiKey));
    }

    private MailsFitClient(Builder b) {
        String key = b.apiKey != null ? b.apiKey : System.getenv("MAILSFIT_API_KEY");
        if (key != null && key.isBlank()) {
            key = null;
        }
        String base = b.baseUrl.endsWith("/") ? b.baseUrl.substring(0, b.baseUrl.length() - 1) : b.baseUrl;
        URI uri;
        try {
            uri = URI.create(base);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("baseUrl is not a valid URL", e);
        }
        boolean https = "https".equalsIgnoreCase(uri.getScheme());
        boolean http = "http".equalsIgnoreCase(uri.getScheme());
        if (uri.getHost() == null || !(https || (http && b.allowInsecureHttp))) {
            throw new IllegalArgumentException("baseUrl must be an https URL (call allowInsecureHttp(true) for local testing)");
        }
        HttpClient http2 = b.httpClient != null ? b.httpClient
                : HttpClient.newBuilder().connectTimeout(b.timeout).followRedirects(HttpClient.Redirect.NEVER).build();
        this.transport = new Transport(http2, base, key, b.timeout, b.maxRetries, b.pollInterval);
        this.lists = new Lists(transport);
        this.hooks = new Hooks(transport);
        this.monitors = new Monitors(transport);
        this.placementTests = new PlacementTests(transport);
        this.tools = new Tools(transport);
        this.finderTasks = new FinderTasks(transport);
    }

    /** @return a builder for a client with custom settings */
    public static Builder builder() {
        return new Builder();
    }

    /** @return list upload, progress, download and monitoring */
    public Lists lists() { return lists; }

    /** @return REST hook subscriptions (Zapier, Make and similar) */
    public Hooks hooks() { return hooks; }

    /** @return blocklist monitors for IPs and domains */
    public Monitors monitors() { return monitors; }

    /** @return inbox placement tests */
    public PlacementTests placementTests() { return placementTests; }

    /** @return public DNS and deliverability tools, email finder and domain search */
    public Tools tools() { return tools; }

    /** @return queued person lookups */
    public FinderTasks finderTasks() { return finderTasks; }

    // ---- verify ----

    /**
     * Verifies one address and waits for the result, polling while the check is pending.
     *
     * @param email address to check
     * @return the finished verification
     * @throws MailsFitTimeoutException when the result is not ready within the timeout (5 minutes by default)
     * @throws MailsFitException when the request fails
     */
    public Verification verify(String email) {
        return Transport.await(verifyAsync(email, null));
    }

    /**
     * Verifies one address and waits for the result, polling while the check is pending.
     *
     * @param email address to check
     * @param options server wait, idempotency key and polling timeout; may be null
     * @return the finished verification
     */
    public Verification verify(String email, VerifyOptions options) {
        return Transport.await(verifyAsync(email, options));
    }

    /**
     * Async form of {@link #verify(String)}.
     *
     * @param email address to check
     * @return future of the finished verification
     */
    public CompletableFuture<Verification> verifyAsync(String email) {
        return verifyAsync(email, null);
    }

    /**
     * Async form of {@link #verify(String, VerifyOptions)}.
     *
     * @param email address to check
     * @param options may be null
     * @return future of the finished verification
     */
    public CompletableFuture<Verification> verifyAsync(String email, VerifyOptions options) {
        VerifyOptions o = options != null ? options : new VerifyOptions();
        Duration timeout = o.timeout() != null ? o.timeout() : DEFAULT_VERIFY_TIMEOUT;
        Instant deadline = Instant.now().plus(timeout);
        return verifyCall(email, o.waitSeconds(), o.idempotencyKey()).thenCompose(v -> v == null || !v.isPending()
                ? CompletableFuture.completedFuture(v)
                : transport.poll(() -> getVerificationAsync(v.getId()), r -> !r.isPending(), deadline, "verification " + v.getId()));
    }

    /**
     * Starts a verification and returns without polling: the result may be {@code pending}
     * (poll it with {@link #getVerification(long)}). The server does not wait unless
     * {@link VerifyOptions#waitSeconds(Integer)} is set.
     *
     * @param email address to check
     * @return the verification, finished or pending
     */
    public Verification verifyNoWait(String email) {
        return Transport.await(verifyNoWaitAsync(email, null));
    }

    /**
     * @param email address to check
     * @param options may be null
     * @return the verification, finished or pending
     * @see #verifyNoWait(String)
     */
    public Verification verifyNoWait(String email, VerifyOptions options) {
        return Transport.await(verifyNoWaitAsync(email, options));
    }

    /**
     * Async form of {@link #verifyNoWait(String, VerifyOptions)}.
     *
     * @param email address to check
     * @param options may be null
     * @return future of the verification, finished or pending
     */
    public CompletableFuture<Verification> verifyNoWaitAsync(String email, VerifyOptions options) {
        VerifyOptions o = options != null ? options : new VerifyOptions();
        return verifyCall(email, o.waitSeconds() != null ? o.waitSeconds() : 0, o.idempotencyKey());
    }

    private CompletableFuture<Verification> verifyCall(String email, Integer wait, String idempotencyKey) {
        Objects.requireNonNull(email, "email");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("email", email);
        if (wait != null) {
            body.put("wait", wait);
        }
        return transport.json(new Transport.Call("POST", "/v1/verify").json(body).headers(Transport.idempotency(idempotencyKey)), Verification.class);
    }

    /**
     * Verifies up to 100 addresses in one request. Items still pending carry an id to poll
     * with {@link #getVerification(long)}.
     *
     * @param emails 1 to 100 addresses
     * @return one item per address, in order
     */
    public BatchVerification verifyBatch(List<String> emails) {
        return Transport.await(verifyBatchAsync(emails, null));
    }

    /**
     * @param emails 1 to 100 addresses
     * @param options server wait and idempotency key (at most 190 characters); may be null
     * @return one item per address, in order
     */
    public BatchVerification verifyBatch(List<String> emails, VerifyOptions options) {
        return Transport.await(verifyBatchAsync(emails, options));
    }

    /**
     * Async form of {@link #verifyBatch(List, VerifyOptions)}.
     *
     * @param emails 1 to 100 addresses
     * @param options may be null
     * @return future of one item per address
     */
    public CompletableFuture<BatchVerification> verifyBatchAsync(List<String> emails, VerifyOptions options) {
        Objects.requireNonNull(emails, "emails");
        if (emails.isEmpty() || emails.size() > 100) {
            throw new IllegalArgumentException("verifyBatch takes 1 to 100 addresses");
        }
        VerifyOptions o = options != null ? options : new VerifyOptions();
        if (o.idempotencyKey() != null && o.idempotencyKey().length() > 190) {
            throw new IllegalArgumentException("A batch idempotency key may have at most 190 characters");
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("emails", emails);
        if (o.waitSeconds() != null) {
            body.put("wait", o.waitSeconds());
        }
        return transport.json(new Transport.Call("POST", "/v1/verify/batch").json(body).headers(Transport.idempotency(o.idempotencyKey())),
                BatchVerification.class);
    }

    /**
     * Fetches an earlier verification; it may still be pending.
     *
     * @param id verification id
     * @return the verification
     */
    public Verification getVerification(long id) {
        return Transport.await(getVerificationAsync(id));
    }

    /**
     * Async form of {@link #getVerification(long)}.
     *
     * @param id verification id
     * @return future of the verification
     */
    public CompletableFuture<Verification> getVerificationAsync(long id) {
        return transport.json(new Transport.Call("GET", "/v1/verify/" + id), Verification.class);
    }

    // ---- account ----

    /** @return the credit balance */
    public Credits credits() {
        return Transport.await(creditsAsync());
    }

    /** @return future of the credit balance */
    public CompletableFuture<Credits> creditsAsync() {
        return transport.json(new Transport.Call("GET", "/v1/credits"), Credits.class);
    }

    // ---- enrich ----

    /**
     * Enriches a domain from public data (1 credit, refunded when nothing was found).
     *
     * @param domain domain such as {@code example.com}
     * @return company, mail setup and flags
     */
    public Enrichment enrich(String domain) {
        return Transport.await(enrichAsync(domain, null));
    }

    /**
     * Enriches a domain and checks Gravatar presence of an address.
     *
     * @param domain domain, or null to use the address's domain
     * @param email address whose Gravatar presence to check, or null
     * @return company, mail setup, flags and Gravatar presence
     */
    public Enrichment enrich(String domain, String email) {
        return Transport.await(enrichAsync(domain, email));
    }

    /**
     * Async form of {@link #enrich(String, String)}.
     *
     * @param domain domain, or null
     * @param email address, or null
     * @return future of the enrichment
     */
    public CompletableFuture<Enrichment> enrichAsync(String domain, String email) {
        if (domain == null && email == null) {
            throw new IllegalArgumentException("enrich needs a domain or an email");
        }
        Map<String, Object> body = new LinkedHashMap<>();
        if (domain != null) {
            body.put("domain", domain);
        }
        if (email != null) {
            body.put("email", email);
        }
        return transport.json(new Transport.Call("POST", "/v1/enrich").json(body), Enrichment.class);
    }

    /** Client settings. All are optional. */
    public static final class Builder {
        private String apiKey;
        private String baseUrl = DEFAULT_BASE_URL;
        private Duration timeout = Duration.ofSeconds(30);
        private int maxRetries = 2;
        private boolean allowInsecureHttp;
        private HttpClient httpClient;
        private Duration pollInterval = Duration.ofSeconds(2);

        private Builder() {}

        /**
         * @param apiKey API key; defaults to the {@code MAILSFIT_API_KEY} environment variable
         * @return this builder
         */
        public Builder apiKey(String apiKey) { this.apiKey = apiKey; return this; }

        /**
         * @param baseUrl API address; defaults to {@value MailsFitClient#DEFAULT_BASE_URL}
         * @return this builder
         */
        public Builder baseUrl(String baseUrl) { this.baseUrl = Objects.requireNonNull(baseUrl, "baseUrl"); return this; }

        /**
         * @param timeout per-request timeout; defaults to 30 seconds
         * @return this builder
         */
        public Builder timeout(Duration timeout) {
            if (timeout == null || timeout.isNegative() || timeout.isZero()) {
                throw new IllegalArgumentException("timeout must be positive");
            }
            this.timeout = timeout;
            return this;
        }

        /**
         * @param maxRetries retries of 429/503 answers and of failed GET connections; defaults to 2
         * @return this builder
         */
        public Builder maxRetries(int maxRetries) {
            if (maxRetries < 0) {
                throw new IllegalArgumentException("maxRetries must not be negative");
            }
            this.maxRetries = maxRetries;
            return this;
        }

        /**
         * @param allow permit a plain {@code http://} base URL, for tests against a local server
         * @return this builder
         */
        public Builder allowInsecureHttp(boolean allow) { this.allowInsecureHttp = allow; return this; }

        /**
         * @param httpClient HTTP client to use (proxy, executor, SSL settings); the timeout still applies per request
         * @return this builder
         */
        public Builder httpClient(HttpClient httpClient) { this.httpClient = httpClient; return this; }

        /**
         * @param pollInterval pause between polls of {@code verify} and the {@code waitUntilDone} helpers; defaults to 2 seconds
         * @return this builder
         */
        public Builder pollInterval(Duration pollInterval) {
            if (pollInterval == null || pollInterval.isNegative()) {
                throw new IllegalArgumentException("pollInterval must not be negative");
            }
            this.pollInterval = pollInterval;
            return this;
        }

        /** @return a new client */
        public MailsFitClient build() {
            return new MailsFitClient(this);
        }
    }
}
