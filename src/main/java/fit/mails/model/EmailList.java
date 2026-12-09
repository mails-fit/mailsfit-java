package fit.mails.model;

/** A list with its progress. */
public class EmailList extends ListSummary {
    private String pauseReason;
    private String error;
    private Progress progress;
    private Long etaSeconds;

    /** Instances are created by the client from API responses. */
    public EmailList() {}

    /** @return Why processing paused, for example no credits. */
    public String getPauseReason() { return pauseReason; }

    /** @return Why the list failed. */
    public String getError() { return error; }

    /** @return Per-status counts. */
    public Progress getProgress() { return progress; }

    /** @return Estimated seconds left; null while estimating. */
    public Long getEtaSeconds() { return etaSeconds; }
}
