package fit.mails.model;

/** Public data about a domain. */
public class Enrichment {
    private String domain;
    private String website;
    private String websiteError;
    private EnrichmentCompany company;
    private EnrichmentMail mail;
    private Boolean freeProvider;
    private Boolean disposable;
    private String fetchedAt;
    private Boolean cached;
    private EnrichmentGravatar gravatar;
    private Boolean charged;

    /** Instances are created by the client from API responses. */
    public Enrichment() {}

    /** @return The domain. */
    public String getDomain() { return domain; }

    /** @return Website URL that was read. */
    public String getWebsite() { return website; }

    /** @return Why the website could not be read. */
    public String getWebsiteError() { return websiteError; }

    /** @return Company data (untrusted text). */
    public EnrichmentCompany getCompany() { return company; }

    /** @return Mail setup. */
    public EnrichmentMail getMail() { return mail; }

    /** @return Free mail provider domain. */
    public Boolean getFreeProvider() { return freeProvider; }

    /** @return Disposable domain. */
    public Boolean getDisposable() { return disposable; }

    /** @return When the data was read. */
    public String getFetchedAt() { return fetchedAt; }

    /** @return Answered from cache. */
    public Boolean getCached() { return cached; }

    /** @return Gravatar presence when an email was sent. */
    public EnrichmentGravatar getGravatar() { return gravatar; }

    /** @return Whether a credit was charged. */
    public Boolean getCharged() { return charged; }
}
