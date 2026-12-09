package fit.mails;

/** Events a REST hook can subscribe to. */
public enum HookEvent {
    /** A list finished (needs the lists scope). */
    LIST_COMPLETED("list.completed"),
    /** A /v1/verify request finished (needs the verify scope). */
    VERIFY_COMPLETED("verify.completed"),
    /** A list monitoring run found changed results (needs the lists scope). */
    LIST_MONITOR_CHANGED("list.monitor_changed"),
    /** A blocklist monitor found a listing or delisting (needs the verify scope). */
    MONITOR_CHANGED("monitor.changed");

    private final String value;

    HookEvent(String value) {
        this.value = value;
    }

    /** @return the wire name, for example {@code list.completed} */
    public String value() { return value; }
}
