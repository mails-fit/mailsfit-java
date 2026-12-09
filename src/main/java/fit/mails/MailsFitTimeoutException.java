package fit.mails;

/**
 * A request timed out, or a polling helper ({@code verify} waiting on a pending check,
 * {@code waitUntilDone}) gave up before the result was ready. The work may still finish on the
 * server; fetch it again by id later.
 */
public class MailsFitTimeoutException extends MailsFitException {
    private static final long serialVersionUID = 1L;

    /**
     * @param message what timed out
     * @param cause underlying failure, or null
     */
    public MailsFitTimeoutException(String message, Throwable cause) {
        super(message, cause);
    }
}
