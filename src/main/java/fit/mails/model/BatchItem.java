package fit.mails.model;

/** One item of a batch: a verification, or an error when that address was not charged. */
public class BatchItem extends Verification {
    private ErrorDetail error;

    /** Instances are created by the client from API responses. */
    public BatchItem() {}

    /** @return Set when this address was refused and not charged. */
    public ErrorDetail getError() { return error; }

    /** @return true when this address was refused (see {@link #getError()}). */
    public boolean isError() { return error != null; }
}
