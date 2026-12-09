package fit.mails.model;

/** Machine-readable error code and human message. */
public class ErrorDetail {
    private String code;
    private String message;

    /** Instances are created by the client from API responses. */
    public ErrorDetail() {}

    /** @return Stable error code. */
    public String getCode() { return code; }

    /** @return Human readable message. */
    public String getMessage() { return message; }
}
