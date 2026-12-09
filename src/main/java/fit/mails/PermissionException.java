package fit.mails;

/** 403: the key lacks a scope, the account email is unconfirmed, or the IP is not allowed. */
public class PermissionException extends ApiException {
    private static final long serialVersionUID = 1L;

    /**
     * @param status HTTP status code
     * @param code error code, or null
     * @param message human readable message
     * @param requestId request id, or null
     */
    public PermissionException(int status, String code, String message, String requestId) {
        super(status, code, message, requestId);
    }
}
