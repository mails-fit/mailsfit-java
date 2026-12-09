package fit.mails;

import java.util.Objects;

/** A person to look up. Send a domain, a company name, or both. */
public final class FinderTaskRequest {
    private final String firstName;
    private final String lastName;
    private String company;
    private String domain;
    private String title;
    private String sourceUrl;

    /**
     * @param firstName first name
     * @param lastName last name
     */
    public FinderTaskRequest(String firstName, String lastName) {
        this.firstName = Objects.requireNonNull(firstName, "firstName");
        this.lastName = Objects.requireNonNull(lastName, "lastName");
    }

    /**
     * @param company company name, looked up when no domain is sent
     * @return this request
     */
    public FinderTaskRequest company(String company) { this.company = company; return this; }

    /**
     * @param domain company domain
     * @return this request
     */
    public FinderTaskRequest domain(String domain) { this.domain = domain; return this; }

    /**
     * @param title job title
     * @return this request
     */
    public FinderTaskRequest title(String title) { this.title = title; return this; }

    /**
     * @param sourceUrl https URL where the person was seen, at most 512 characters
     * @return this request
     */
    public FinderTaskRequest sourceUrl(String sourceUrl) {
        if (sourceUrl != null && sourceUrl.length() > 512) {
            throw new IllegalArgumentException("sourceUrl may have at most 512 characters");
        }
        this.sourceUrl = sourceUrl;
        return this;
    }

    /** @return first name */
    public String firstName() { return firstName; }

    /** @return last name */
    public String lastName() { return lastName; }

    /** @return company name, or null */
    public String company() { return company; }

    /** @return domain, or null */
    public String domain() { return domain; }

    /** @return job title, or null */
    public String title() { return title; }

    /** @return source URL, or null */
    public String sourceUrl() { return sourceUrl; }
}
