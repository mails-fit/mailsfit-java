package fit.mails.model;

/** A list as shown in the list index. */
public class ListSummary {
    private String id;
    private String name;
    private String status;
    private Long rows;
    private Long uniqueEmails;
    private String createdAt;
    private String finishedAt;

    /** Instances are created by the client from API responses. */
    public ListSummary() {}

    /** @return Opaque 8-character list code. */
    public String getId() { return id; }

    /** @return List name. */
    public String getName() { return name; }

    /** @return {@code ingesting}, {@code processing}, {@code paused}, {@code done} or {@code failed}. */
    public String getStatus() { return status; }

    /** @return Rows in the upload. */
    public Long getRows() { return rows; }

    /** @return Distinct addresses. */
    public Long getUniqueEmails() { return uniqueEmails; }

    /** @return RFC 3339 creation time. */
    public String getCreatedAt() { return createdAt; }

    /** @return RFC 3339 finish time, or null. */
    public String getFinishedAt() { return finishedAt; }

    /** @return true when the list is {@code done} or {@code failed}. */
    public boolean isFinished() { return "done".equals(status) || "failed".equals(status); }
}
