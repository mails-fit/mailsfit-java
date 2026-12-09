package fit.mails.model;

import java.util.List;

/** A queued person lookup. */
public class FinderTask {
    private Long id;
    private String status;
    private String domain;
    private String error;
    private List<FinderResult> results;

    /** Instances are created by the client from API responses. */
    public FinderTask() {}

    /** @return Task id. */
    public Long getId() { return id; }

    /** @return {@code queued}, {@code running}, {@code done} or {@code failed}. */
    public String getStatus() { return status; }

    /** @return Company domain (resolved from the company name when none was sent). */
    public String getDomain() { return domain; }

    /** @return Why the task failed. */
    public String getError() { return error; }

    /** @return Candidate addresses. */
    public List<FinderResult> getResults() { return results; }

    /** @return true when the task is {@code done} or {@code failed}. */
    public boolean isFinished() { return "done".equals(status) || "failed".equals(status); }
}
