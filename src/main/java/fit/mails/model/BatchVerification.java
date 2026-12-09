package fit.mails.model;

import java.util.List;

/** Batch result: one item per address, in request order. */
public class BatchVerification {
    private List<BatchItem> results;
    private Integer pending;

    /** Instances are created by the client from API responses. */
    public BatchVerification() {}

    /** @return One item per address, in order. */
    public List<BatchItem> getResults() { return results; }

    /** @return Items still checking; poll their ids. */
    public Integer getPending() { return pending; }
}
