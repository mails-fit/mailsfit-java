package fit.mails.model;

import java.util.List;

/** A monitor and its last 50 checks. */
public class MonitorDetail {
    private BlacklistMonitor monitor;
    private List<MonitorCheck> checks;

    /** Instances are created by the client from API responses. */
    public MonitorDetail() {}

    /** @return The monitor. */
    public BlacklistMonitor getMonitor() { return monitor; }

    /** @return Recent checks, newest first. */
    public List<MonitorCheck> getChecks() { return checks; }
}
