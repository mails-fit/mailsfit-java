package fit.mails;

import java.time.Duration;

/** Optional settings of {@code verify}, {@code verifyNoWait} and {@code verifyBatch}. */
public final class VerifyOptions {
    private Integer waitSeconds;
    private String idempotencyKey;
    private Duration timeout;

    /** Creates empty options (server defaults). */
    public VerifyOptions() {}

    /**
     * @param seconds how long the server waits for the probe before answering pending, 0 to 25
     * @return these options
     */
    public VerifyOptions waitSeconds(Integer seconds) {
        if (seconds != null && (seconds < 0 || seconds > 25)) {
            throw new IllegalArgumentException("waitSeconds must be between 0 and 25");
        }
        this.waitSeconds = seconds;
        return this;
    }

    /**
     * @param key makes retries charge once; at most 200 characters (190 for batches). When unset a random
     *     key is generated per call and reused by that call's retries
     * @return these options
     */
    public VerifyOptions idempotencyKey(String key) {
        if (key != null && (key.isEmpty() || key.length() > 200)) {
            throw new IllegalArgumentException("idempotencyKey must have 1 to 200 characters");
        }
        this.idempotencyKey = key;
        return this;
    }

    /**
     * @param timeout how long {@code verify} polls a pending result before giving up; defaults to 5 minutes
     * @return these options
     */
    public VerifyOptions timeout(Duration timeout) {
        if (timeout != null && timeout.isNegative()) {
            throw new IllegalArgumentException("timeout must not be negative");
        }
        this.timeout = timeout;
        return this;
    }

    /** @return server wait in seconds, or null for the server default */
    public Integer waitSeconds() { return waitSeconds; }

    /** @return idempotency key, or null */
    public String idempotencyKey() { return idempotencyKey; }

    /** @return polling timeout, or null for the default */
    public Duration timeout() { return timeout; }
}
