package fit.mails.model;

/** A candidate address of a person lookup. */
public class FinderResult {
    private String email;
    private String status;
    private Integer score;
    private String source;
    private String sourceUrl;

    /** Instances are created by the client from API responses. */
    public FinderResult() {}

    /** @return Address. */
    public String getEmail() { return email; }

    /** @return Verdict, {@code pending} or {@code known}. */
    public String getStatus() { return status; }

    /** @return Confidence 0 to 100. */
    public Integer getScore() { return score; }

    /** @return {@code pattern}, {@code search}, {@code github}, {@code site} or {@code extension}. */
    public String getSource() { return source; }

    /** @return Where it was found. */
    public String getSourceUrl() { return sourceUrl; }
}
