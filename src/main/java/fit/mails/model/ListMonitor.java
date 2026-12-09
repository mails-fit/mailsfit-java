package fit.mails.model;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;

/** List monitoring state and run history. */
public class ListMonitor {
    private JsonNode monitor;
    private List<ListMonitorRun> runs;

    /** Instances are created by the client from API responses. */
    public ListMonitor() {}

    /** @return Monitoring settings, or null when the list is not monitored. */
    public JsonNode getMonitor() { return monitor; }

    /** @return Run history (absent in the response to a settings change). */
    public List<ListMonitorRun> getRuns() { return runs; }
}
