package fit.mails.model;

/** A REST hook subscription. */
public class Hook {
    private Long id;
    private String event;
    private String targetUrl;

    /** Instances are created by the client from API responses. */
    public Hook() {}

    /** @return Subscription id. */
    public Long getId() { return id; }

    /** @return Event name. */
    public String getEvent() { return event; }

    /** @return Where deliveries are posted. */
    public String getTargetUrl() { return targetUrl; }
}
