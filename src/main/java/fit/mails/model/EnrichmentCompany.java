package fit.mails.model;

import java.util.List;

/** Company data read from the domain home page. Untrusted text: escape before rendering. */
public class EnrichmentCompany {
    private String name;
    private String description;
    private String logo;
    private String favicon;
    private List<List<String>> socials;

    /** Instances are created by the client from API responses. */
    public EnrichmentCompany() {}

    /** @return Company name. */
    public String getName() { return name; }

    /** @return Description. */
    public String getDescription() { return description; }

    /** @return Logo URL. */
    public String getLogo() { return logo; }

    /** @return Favicon URL. */
    public String getFavicon() { return favicon; }

    /** @return Pairs of [network, url]. */
    public List<List<String>> getSocials() { return socials; }
}
