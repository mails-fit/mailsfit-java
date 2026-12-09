package fit.mails.model;

import java.util.List;

/** Your monitors and plan limits. */
public class MonitorList {
    private List<BlacklistMonitor> data;
    private Integer limit;
    private Integer intervalHours;

    /** Instances are created by the client from API responses. */
    public MonitorList() {}

    /** @return Monitors. */
    public List<BlacklistMonitor> getData() { return data; }

    /** @return Monitors allowed on your plan. */
    public Integer getLimit() { return limit; }

    /** @return Hours between checks. */
    public Integer getIntervalHours() { return intervalHours; }
}
