package fit.mails.model;

import java.util.List;

/** An IP or domain watched on public blocklists. */
public class BlacklistMonitor {
    private Long id;
    private String kind;
    private String target;
    private List<Listing> listed;
    private String lastCheckedAt;
    private String nextCheckAt;
    private String createdAt;
    private Boolean verified;
    private String verifyRecord;

    /** Instances are created by the client from API responses. */
    public BlacklistMonitor() {}

    /** @return Monitor id. */
    public Long getId() { return id; }

    /** @return {@code ip} or {@code domain}. */
    public String getKind() { return kind; }

    /** @return The IP or domain. */
    public String getTarget() { return target; }

    /** @return Current listings. */
    public List<Listing> getListed() { return listed; }

    /** @return Last check, or null. */
    public String getLastCheckedAt() { return lastCheckedAt; }

    /** @return Next check. */
    public String getNextCheckAt() { return nextCheckAt; }

    /** @return Creation time. */
    public String getCreatedAt() { return createdAt; }

    /** @return Only verified monitors are checked. */
    public Boolean getVerified() { return verified; }

    /** @return TXT record to publish while unverified. */
    public String getVerifyRecord() { return verifyRecord; }
}
