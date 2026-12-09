package fit.mails;

/** 402: the credit balance cannot cover the request; nothing was charged. */
public class InsufficientCreditsException extends ApiException {
    private static final long serialVersionUID = 1L;

    /**
     * @param status HTTP status code
     * @param code error code, or null
     * @param message human readable message
     * @param requestId request id, or null
     */
    public InsufficientCreditsException(int status, String code, String message, String requestId) {
        super(status, code, message, requestId);
    }
}
