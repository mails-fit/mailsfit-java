package fit.mails;

/**
 * Base class of every error the client throws: connection failures, timeouts while waiting
 * for a result, and (through {@link ApiException}) error responses of the API.
 */
public class MailsFitException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    /**
     * @param message what went wrong
     * @param cause underlying failure, or null
     */
    public MailsFitException(String message, Throwable cause) {
        super(message, cause);
    }
}
