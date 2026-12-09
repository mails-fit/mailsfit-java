package fit.mails;

/** 400 or 422: the request is invalid; the message says what is wrong. */
public class ValidationException extends ApiException {
    private static final long serialVersionUID = 1L;

    /**
     * @param status HTTP status code
     * @param code error code, or null
     * @param message human readable message
     * @param requestId request id, or null
     */
    public ValidationException(int status, String code, String message, String requestId) {
        super(status, code, message, requestId);
    }
}
