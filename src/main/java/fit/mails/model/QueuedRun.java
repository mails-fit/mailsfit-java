package fit.mails.model;

/** A started finder run or queued task; poll it by id. */
public class QueuedRun {
    private Long id;
    private String statusUrl;

    /** Instances are created by the client from API responses. */
    public QueuedRun() {}

    /** @return Run or task id. */
    public Long getId() { return id; }

    /** @return Path to poll. */
    public String getStatusUrl() { return statusUrl; }
}
