package fit.mails;

import java.time.Duration;

/** 429: rate limited or a daily limit is used up. Thrown after the client's own retries ran out. */
public class RateLimitException extends ApiException {
    private static final long serialVersionUID = 1L;

    private final Duration retryAfter;

    /**
     * @param status HTTP status code
     * @param code error code, or null
     * @param message human readable message
     * @param requestId request id, or null
     * @param retryAfter how long the server asked to wait, or null when it did not say
     */
    public RateLimitException(int status, String code, String message, String requestId, Duration retryAfter) {
        super(status, code, message, requestId);
        this.retryAfter = retryAfter;
    }

    /** @return how long to wait before retrying, or null when the server did not say */
    public Duration getRetryAfter() { return retryAfter; }
}
