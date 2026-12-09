package fit.mails.model;

/** One list re-verification run. */
public class ListMonitorRun {
    private Long id;
    private Long checked;
    private Long reused;
    private Long probed;
    private Long changed;
    private Long newlyUndeliverable;
    private Long unpaid;
    private String status;
    private String note;
    private String startedAt;
    private String finishedAt;

    /** Instances are created by the client from API responses. */
    public ListMonitorRun() {}

    /** @return Run id. */
    public Long getId() { return id; }

    /** @return Addresses checked. */
    public Long getChecked() { return checked; }

    /** @return Results reused. */
    public Long getReused() { return reused; }

    /** @return Addresses probed again. */
    public Long getProbed() { return probed; }

    /** @return Addresses whose status changed. */
    public Long getChanged() { return changed; }

    /** @return Newly undeliverable addresses. */
    public Long getNewlyUndeliverable() { return newlyUndeliverable; }

    /** @return Changes not applied for lack of credits. */
    public Long getUnpaid() { return unpaid; }

    /** @return {@code running}, {@code done} or {@code skipped}. */
    public String getStatus() { return status; }

    /** @return Run note. */
    public String getNote() { return note; }

    /** @return Start time. */
    public String getStartedAt() { return startedAt; }

    /** @return Finish time, or null. */
    public String getFinishedAt() { return finishedAt; }
}
