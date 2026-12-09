package fit.mails.model;

/** One spam-trap risk signal. */
public class SpamTrapSignal {
    private String code;
    private String risk;
    private String detail;

    /** Instances are created by the client from API responses. */
    public SpamTrapSignal() {}

    /** @return Signal code. */
    public String getCode() { return code; }

    /** @return Signal risk. */
    public String getRisk() { return risk; }

    /** @return Human detail. */
    public String getDetail() { return detail; }
}
