package fit.mails;

/** 401: missing, unknown or revoked API key. */
public class AuthenticationException extends ApiException {
    private static final long serialVersionUID = 1L;

    /**
     * @param status HTTP status code
     * @param code error code, or null
     * @param message human readable message
     * @param requestId request id, or null
     */
    public AuthenticationException(int status, String code, String message, String requestId) {
        super(status, code, message, requestId);
    }
}
