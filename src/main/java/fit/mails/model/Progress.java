package fit.mails.model;

/** Per-status counts of a list. */
public class Progress {
    private Long pending;
    private Long queued;
    private Long deliverable;
    private Long risky;
    private Long undeliverable;
    private Long unknown;

    /** Instances are created by the client from API responses. */
    public Progress() {}

    /** @return Not yet checked. */
    public Long getPending() { return pending; }

    /** @return Queued for checking. */
    public Long getQueued() { return queued; }

    /** @return Deliverable. */
    public Long getDeliverable() { return deliverable; }

    /** @return Risky. */
    public Long getRisky() { return risky; }

    /** @return Undeliverable. */
    public Long getUndeliverable() { return undeliverable; }

    /** @return Unknown. */
    public Long getUnknown() { return unknown; }
}
