package fit.mails;

/** 404: wrong id, or it belongs to another account. */
public class NotFoundException extends ApiException {
    private static final long serialVersionUID = 1L;

    /**
     * @param status HTTP status code
     * @param code error code, or null
     * @param message human readable message
     * @param requestId request id, or null
     */
    public NotFoundException(int status, String code, String message, String requestId) {
        super(status, code, message, requestId);
    }
}
