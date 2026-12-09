package fit.mails.model;

import java.util.List;

/** Mail setup of the domain. */
public class EnrichmentMail {
    private List<String> mxHosts;
    private String provider;
    private String spf;
    private String dmarc;
    private List<String> dkimSelectors;

    /** Instances are created by the client from API responses. */
    public EnrichmentMail() {}

    /** @return MX hosts. */
    public List<String> getMxHosts() { return mxHosts; }

    /** @return Mail provider. */
    public String getProvider() { return provider; }

    /** @return {@code ok}, {@code warning}, {@code error} or {@code missing}. */
    public String getSpf() { return spf; }

    /** @return DMARC summary. */
    public String getDmarc() { return dmarc; }

    /** @return DKIM selectors found. */
    public List<String> getDkimSelectors() { return dkimSelectors; }
}
