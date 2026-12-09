package fit.mails.model;

/** A blocklist entry. */
public class Listing {
    private String zone;
    private String subject;
    private String delist;

    /** Instances are created by the client from API responses. */
    public Listing() {}

    /** @return Blocklist zone. */
    public String getZone() { return zone; }

    /** @return The IP or domain the list answered for. */
    public String getSubject() { return subject; }

    /** @return Delisting URL, or null. */
    public String getDelist() { return delist; }
}
