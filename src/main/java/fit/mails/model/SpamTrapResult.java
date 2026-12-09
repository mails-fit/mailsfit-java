package fit.mails.model;

import java.util.List;

/** Spam-trap risk of an address or domain. A risk indicator, never a verdict. */
public class SpamTrapResult {
    private String risk;
    private List<SpamTrapSignal> signals;
    private String registered;
    private Integer registeredDays;
    private List<String> ns;
    private List<String> mx;

    /** Instances are created by the client from API responses. */
    public SpamTrapResult() {}

    /** @return {@code none}, {@code low}, {@code medium} or {@code high}. */
    public String getRisk() { return risk; }

    /** @return Signals found. */
    public List<SpamTrapSignal> getSignals() { return signals; }

    /** @return Domain registration date. */
    public String getRegistered() { return registered; }

    /** @return Domain age in days. */
    public Integer getRegisteredDays() { return registeredDays; }

    /** @return Name servers. */
    public List<String> getNs() { return ns; }

    /** @return MX hosts. */
    public List<String> getMx() { return mx; }
}
