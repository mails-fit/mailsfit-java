package fit.mails;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpTimeoutException;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandler;
import java.net.http.HttpResponse.BodyHandlers;
import java.net.http.HttpResponse.BodySubscribers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** HTTP plumbing shared by every resource: auth, retries, error mapping, JSON and polling. */
final class Transport {
    static final ObjectMapper MAPPER = new ObjectMapper()
            .setPropertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
            .setVisibility(PropertyAccessor.FIELD, JsonAutoDetect.Visibility.ANY)
            .setSerializationInclusion(JsonInclude.Include.NON_NULL)
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    private static final Duration BASE_BACKOFF = Duration.ofMillis(500);
    private static final Duration MAX_BACKOFF = Duration.ofSeconds(8);
    /** A longer Retry-After is surfaced as {@link RateLimitException} instead of blocking the caller. */
    private static final Duration MAX_RETRY_AFTER = Duration.ofSeconds(60);

    private final HttpClient http;
    private final String baseUrl;
    private final String apiKey;
    private final Duration timeout;
    private final int maxRetries;
    final Duration pollInterval;

    Transport(HttpClient http, String baseUrl, String apiKey, Duration timeout, int maxRetries, Duration pollInterval) {
        this.http = http;
        this.baseUrl = baseUrl;
        this.apiKey = apiKey;
        this.timeout = timeout;
        this.maxRetries = maxRetries;
        this.pollInterval = pollInterval;
    }

    /** One API call: method, path (already encoded), optional query, body and extra headers. */
    static final class Call {
        final String method;
        final String path;
        Map<String, String> query = Map.of();
        byte[] body;
        String contentType;
        Map<String, String> headers = Map.of();

        Call(String method, String path) {
            this.method = method;
            this.path = path;
        }

        Call query(Map<String, String> q) { this.query = q; return this; }

        Call headers(Map<String, String> h) { this.headers = h; return this; }

        Call json(Object value) {
            try {
                this.body = MAPPER.writeValueAsBytes(value);
            } catch (IOException e) {
                throw new MailsFitException("Could not encode the request body", e);
            }
            this.contentType = "application/json";
            return this;
        }

        Call body(byte[] bytes, String type) { this.body = bytes; this.contentType = type; return this; }
    }

    /**
     * Idempotency-Key header for a charging call: the caller's key, or a random one. The same
     * {@link Call} (and so the same key) is reused by every retry of that call.
     */
    static Map<String, String> idempotency(String key) {
        return Map.of("Idempotency-Key", key != null ? key : UUID.randomUUID().toString());
    }

    /** Sends the call and decodes a JSON response into {@code type}; null for an empty body (204). */
    <T> CompletableFuture<T> json(Call call, Class<T> type) {
        return json(call, MAPPER.constructType(type));
    }

    <T> CompletableFuture<T> json(Call call, JavaType type) {
        return execute(call, BodyHandlers.ofByteArray(), b -> b, 0).thenApply(res -> decode(res.body(), type));
    }

    /** Sends the call and hands back the body as a stream; error bodies are buffered and mapped. */
    CompletableFuture<InputStream> stream(Call call) {
        BodyHandler<InputStream> handler = info -> info.statusCode() < 400
                ? BodySubscribers.ofInputStream()
                : BodySubscribers.mapping(BodySubscribers.ofByteArray(), b -> (InputStream) new ByteArrayInputStream(b));
        return execute(call, handler, Transport::drain, 0).thenApply(HttpResponse::body);
    }

    static <T> T decode(byte[] body, JavaType type) {
        if (body == null || body.length == 0) {
            return null;
        }
        try {
            return MAPPER.readValue(body, type);
        } catch (IOException e) {
            throw new MailsFitException("Could not decode the API response", e);
        }
    }

    /** Reads {@code node[field]} as a list of {@code type}; empty when absent. */
    static <T> List<T> decodeList(JsonNode node, String field, Class<T> type) {
        JsonNode items = node == null ? null : node.get(field);
        if (items == null || items.isNull()) {
            return List.of();
        }
        try {
            return MAPPER.convertValue(items, MAPPER.getTypeFactory().constructCollectionType(List.class, type));
        } catch (IllegalArgumentException e) {
            throw new MailsFitException("Could not decode the API response", e);
        }
    }

    private <B> CompletableFuture<HttpResponse<B>> execute(Call call, BodyHandler<B> handler, Function<B, byte[]> errorBody, int attempt) {
        HttpRequest request = build(call);
        return http.sendAsync(request, handler).handle((res, err) -> {
            if (err != null) {
                Throwable cause = err instanceof CompletionException && err.getCause() != null ? err.getCause() : err;
                if (cause instanceof IOException && "GET".equals(call.method) && attempt < maxRetries) {
                    return later(backoff(attempt), () -> execute(call, handler, errorBody, attempt + 1));
                }
                MailsFitException failure = cause instanceof HttpTimeoutException
                        ? new MailsFitTimeoutException("Request to mails.fit timed out after " + timeout.toSeconds() + " s", cause)
                        : new MailsFitException("Request to mails.fit failed: " + cause.getMessage(), cause);
                return CompletableFuture.<HttpResponse<B>>failedFuture(failure);
            }
            int status = res.statusCode();
            if (status < 400) {
                return CompletableFuture.completedFuture(res);
            }
            byte[] body = errorBody.apply(res.body());
            Duration retryAfter = retryAfter(res, body);
            boolean retriable = status == 429 || status == 503;
            if (retriable && attempt < maxRetries && (retryAfter == null || retryAfter.compareTo(MAX_RETRY_AFTER) <= 0)) {
                return later(retryAfter != null ? retryAfter : backoff(attempt), () -> execute(call, handler, errorBody, attempt + 1));
            }
            return CompletableFuture.<HttpResponse<B>>failedFuture(toException(status, body, res, retryAfter));
        }).thenCompose(f -> f);
    }

    private HttpRequest build(Call call) {
        StringBuilder url = new StringBuilder(baseUrl).append(call.path);
        char sep = '?';
        for (Map.Entry<String, String> q : call.query.entrySet()) {
            if (q.getValue() == null) {
                continue;
            }
            url.append(sep).append(encode(q.getKey())).append('=').append(encode(q.getValue()));
            sep = '&';
        }
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(url.toString()))
                .timeout(timeout)
                .header("User-Agent", "mailsfit-java/" + MailsFitClient.VERSION)
                .header("Accept", "application/json");
        if (apiKey != null) {
            b.header("Authorization", "Bearer " + apiKey);
        }
        call.headers.forEach(b::header);
        if (call.body != null) {
            b.header("Content-Type", call.contentType);
            b.method(call.method, HttpRequest.BodyPublishers.ofByteArray(call.body));
        } else {
            b.method(call.method, HttpRequest.BodyPublishers.noBody());
        }
        return b.build();
    }

    /** Polls {@code fetch} every poll interval until {@code done} holds or {@code timeout} passes. */
    <T> CompletableFuture<T> poll(Supplier<CompletableFuture<T>> fetch, Predicate<T> done, Instant deadline, String what) {
        return fetch.get().thenCompose(value -> {
            if (done.test(value)) {
                return CompletableFuture.completedFuture(value);
            }
            if (Instant.now().plus(pollInterval).isAfter(deadline)) {
                return CompletableFuture.failedFuture(new MailsFitTimeoutException("Timed out waiting for " + what, null));
            }
            return later(pollInterval, () -> poll(fetch, done, deadline, what));
        });
    }

    /** Blocks for a future and rethrows its failure unwrapped, so sync callers see the typed exception. */
    static <T> T await(CompletableFuture<T> future) {
        try {
            return future.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            future.cancel(true);
            throw new MailsFitException("Interrupted while waiting for mails.fit", e);
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException) {
                throw (RuntimeException) cause;
            }
            throw new MailsFitException("Request to mails.fit failed", cause);
        }
    }

    static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private static <T> CompletableFuture<T> later(Duration delay, Supplier<CompletableFuture<T>> next) {
        return CompletableFuture.supplyAsync(() -> null, CompletableFuture.delayedExecutor(delay.toMillis(), TimeUnit.MILLISECONDS))
                .thenCompose(ignored -> next.get());
    }

    /** Exponential backoff with jitter: between half and all of 500 ms * 2^attempt, capped at 8 s. */
    static Duration backoff(int attempt) {
        long cap = Math.min(MAX_BACKOFF.toMillis(), BASE_BACKOFF.toMillis() << Math.min(attempt, 10));
        return Duration.ofMillis(cap / 2 + ThreadLocalRandom.current().nextLong(cap / 2 + 1));
    }

    private static byte[] drain(InputStream in) {
        try (InputStream s = in) {
            return s.readAllBytes();
        } catch (IOException e) {
            return new byte[0];
        }
    }

    /** Retry-After header in seconds or as an HTTP date; tools endpoints also send {@code retry_after} in the body. */
    static Duration retryAfter(HttpResponse<?> res, byte[] body) {
        String header = res.headers().firstValue("Retry-After").orElse(null);
        if (header != null) {
            try {
                return Duration.ofSeconds(Math.max(0, Long.parseLong(header.trim())));
            } catch (NumberFormatException notSeconds) {
                try {
                    Duration d = Duration.between(Instant.now(), ZonedDateTime.parse(header.trim(), DateTimeFormatter.RFC_1123_DATE_TIME));
                    return d.isNegative() ? Duration.ZERO : d;
                } catch (DateTimeParseException ignored) {
                    // Unparseable header: fall through to the body.
                }
            }
        }
        JsonNode node = parse(body);
        if (node != null && node.path("retry_after").isNumber()) {
            return Duration.ofSeconds(Math.max(0, node.path("retry_after").asLong()));
        }
        return null;
    }

    private static JsonNode parse(byte[] body) {
        if (body == null || body.length == 0) {
            return null;
        }
        try {
            return MAPPER.readTree(body);
        } catch (IOException e) {
            return null;
        }
    }

    /** Maps an error response ({@code {"error":{"code","message"}}} or {@code {"error":"message"}}) to a typed exception. */
    static ApiException toException(int status, byte[] body, HttpResponse<?> res, Duration retryAfter) {
        String code = null;
        String message = null;
        JsonNode node = parse(body);
        if (node != null) {
            JsonNode error = node.path("error");
            if (error.isObject()) {
                code = error.path("code").isTextual() ? error.path("code").asText() : null;
                message = error.path("message").isTextual() ? error.path("message").asText() : null;
            } else if (error.isTextual()) {
                message = error.asText();
            }
        }
        if (message == null) {
            message = "mails.fit answered HTTP " + status;
        }
        String requestId = res.headers().firstValue("X-Request-Id").orElse(null);
        switch (status) {
            case 400:
            case 422:
                return new ValidationException(status, code, message, requestId);
            case 401:
                return new AuthenticationException(status, code, message, requestId);
            case 402:
                return new InsufficientCreditsException(status, code, message, requestId);
            case 403:
                return new PermissionException(status, code, message, requestId);
            case 404:
                return new NotFoundException(status, code, message, requestId);
            case 429:
                return new RateLimitException(status, code, message, requestId, retryAfter);
            default:
                return new ApiException(status, code, message, requestId);
        }
    }
}
