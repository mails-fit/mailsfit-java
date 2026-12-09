package fit.mails.model;

import java.util.List;

/** An inbox placement test. */
public class PlacementTest {
    private Long id;
    private String token;
    private String status;
    private Integer score;
    private String createdAt;
    private String expiresAt;
    private List<PlacementSeed> seeds;
    private String sentAt;

    /** Instances are created by the client from API responses. */
    public PlacementTest() {}

    /** @return Test id. */
    public Long getId() { return id; }

    /** @return Put it in the subject or body of the message sent to every seed. */
    public String getToken() { return token; }

    /** @return {@code waiting} or {@code done}. */
    public String getStatus() { return status; }

    /** @return Inbox 100, Gmail tab 75, spam or missing 0. */
    public Integer getScore() { return score; }

    /** @return Creation time. */
    public String getCreatedAt() { return createdAt; }

    /** @return End of the search window. */
    public String getExpiresAt() { return expiresAt; }

    /** @return Seed mailboxes. */
    public List<PlacementSeed> getSeeds() { return seeds; }

    /** @return When the send was confirmed. */
    public String getSentAt() { return sentAt; }
}
