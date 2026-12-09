package fit.mails.model;

import java.util.List;

/** One blocklist check. */
public class MonitorCheck {
    private String checkedAt;
    private List<String> listed;
    private List<String> added;
    private List<String> removed;
    private Integer unanswered;

    /** Instances are created by the client from API responses. */
    public MonitorCheck() {}

    /** @return Check time. */
    public String getCheckedAt() { return checkedAt; }

    /** @return Zones listing the target. */
    public List<String> getListed() { return listed; }

    /** @return Newly listed zones. */
    public List<String> getAdded() { return added; }

    /** @return Zones that delisted the target. */
    public List<String> getRemoved() { return removed; }

    /** @return Lists that did not answer. */
    public Integer getUnanswered() { return unanswered; }
}
