package fit.mails.model;

/** A seed mailbox of a placement test. */
public class PlacementSeed {
    private String name;
    private String provider;
    private String address;
    private String folder;
    private String spf;
    private String dkim;
    private String dmarc;
    private String foundAt;

    /** Instances are created by the client from API responses. */
    public PlacementSeed() {}

    /** @return Seed name. */
    public String getName() { return name; }

    /** @return Mailbox provider. */
    public String getProvider() { return provider; }

    /** @return Seed address to send to. */
    public String getAddress() { return address; }

    /** @return {@code inbox}, {@code promotions}, {@code updates}, {@code spam}, {@code missing}, {@code error} or null. */
    public String getFolder() { return folder; }

    /** @return SPF result. */
    public String getSpf() { return spf; }

    /** @return DKIM result. */
    public String getDkim() { return dkim; }

    /** @return DMARC result. */
    public String getDmarc() { return dmarc; }

    /** @return When the message was found. */
    public String getFoundAt() { return foundAt; }
}
