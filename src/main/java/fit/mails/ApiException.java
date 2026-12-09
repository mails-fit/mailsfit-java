package fit.mails;

/**
 * The API answered with an error status. Thrown as is for statuses without a more specific
 * subclass (for example 404 is {@link NotFoundException}, 409 and 5xx are plain ApiException).
 */
public class ApiException extends MailsFitException {
    private static final long serialVersionUID = 1L;

    private final int status;
    private final String code;
    private final String requestId;

    /**
     * @param status HTTP status code
     * @param code machine-readable error code, or null when the body had none
     * @param message human readable message
     * @param requestId value of the X-Request-Id response header, or null
     */
    public ApiException(int status, String code, String message, String requestId) {
        super(message, null);
        this.status = status;
        this.code = code;
        this.requestId = requestId;
    }

    /** @return HTTP status code */
    public int getStatus() { return status; }

    /** @return stable error code such as {@code insufficient_credits}, or null */
    public String getCode() { return code; }

    /** @return request id for support, or null when the response carried none */
    public String getRequestId() { return requestId; }
}
