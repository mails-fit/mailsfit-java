package fit.mails.model;

/** Gravatar presence of the given address. */
public class EnrichmentGravatar {
    private String email;
    private Boolean exists;
    private String url;

    /** Instances are created by the client from API responses. */
    public EnrichmentGravatar() {}

    /** @return Address looked up. */
    public String getEmail() { return email; }

    /** @return Whether a Gravatar exists; null when unknown. */
    public Boolean getExists() { return exists; }

    /** @return Gravatar URL. */
    public String getUrl() { return url; }
}
