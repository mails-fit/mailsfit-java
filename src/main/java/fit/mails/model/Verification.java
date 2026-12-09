package fit.mails.model;

import java.util.List;

/** Result of one address check. {@code state} is {@code done} or {@code pending}. */
public class Verification {
    private Long id;
    private String state;
    private String email;
    private String status;
    private String reason;
    private Integer score;
    private String suggestion;
    private String didYouMean;
    private Boolean disposable;
    private Boolean free;
    private Boolean role;
    private Boolean catchAll;
    private Boolean mxFound;
    private String mxGroup;
    private String smtpProvider;
    private String mxHost;
    private Integer smtpCode;
    private List<String> spamTrapRisk;

    /** Instances are created by the client from API responses. */
    public Verification() {}

    /** @return Verification id; poll pending results with it. */
    public Long getId() { return id; }

    /** @return {@code done} or {@code pending}. */
    public String getState() { return state; }

    /** @return The checked address. */
    public String getEmail() { return email; }

    /** @return {@code deliverable}, {@code risky}, {@code undeliverable} or {@code unknown}. */
    public String getStatus() { return status; }

    /** @return Why the status was given, for example {@code accepted} or {@code user_unknown}. */
    public String getReason() { return reason; }

    /** @return Confidence 0 to 100. */
    public Integer getScore() { return score; }

    /** @return Typo fix, for example jane@gmail.com for jane@gmial.com. */
    public String getSuggestion() { return suggestion; }

    /** @return Same value as suggestion. */
    public String getDidYouMean() { return didYouMean; }

    /** @return Disposable provider. */
    public Boolean getDisposable() { return disposable; }

    /** @return Free mail provider. */
    public Boolean getFree() { return free; }

    /** @return Role address such as info@. */
    public Boolean getRole() { return role; }

    /** @return Domain accepts every address; null when unknown. */
    public Boolean getCatchAll() { return catchAll; }

    /** @return Domain publishes MX hosts; null when DNS was not read. */
    public Boolean getMxFound() { return mxFound; }

    /** @return {@code google}, {@code microsoft}, {@code yahoo}, {@code mimecast} or {@code other}. */
    public String getMxGroup() { return mxGroup; }

    /** @return Same value as mxGroup. */
    public String getSmtpProvider() { return smtpProvider; }

    /** @return MX host that was probed. */
    public String getMxHost() { return mxHost; }

    /** @return SMTP reply code. */
    public Integer getSmtpCode() { return smtpCode; }

    /** @return Spam-trap risk indicators; a signal, never a verdict. */
    public List<String> getSpamTrapRisk() { return spamTrapRisk; }

    /** @return true when the check finished. */
    public boolean isDone() { return "done".equals(state); }

    /** @return true while the check is still running; poll {@code getVerification(id)}. */
    public boolean isPending() { return "pending".equals(state); }
}
