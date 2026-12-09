package fit.mails;

/** Optional fields of a list file upload. */
public final class ListUploadOptions {
    private String name;
    private String emailColumn;
    private String webhookUrl;

    /** Creates empty options. */
    public ListUploadOptions() {}

    /**
     * @param name list name
     * @return these options
     */
    public ListUploadOptions name(String name) { this.name = name; return this; }

    /**
     * @param emailColumn header name or 0-based index of the address column; detected when unset
     * @return these options
     */
    public ListUploadOptions emailColumn(String emailColumn) { this.emailColumn = emailColumn; return this; }

    /**
     * @param webhookUrl https URL notified with {@code list.completed}
     * @return these options
     */
    public ListUploadOptions webhookUrl(String webhookUrl) { this.webhookUrl = webhookUrl; return this; }

    /** @return list name, or null */
    public String name() { return name; }

    /** @return address column, or null */
    public String emailColumn() { return emailColumn; }

    /** @return webhook URL, or null */
    public String webhookUrl() { return webhookUrl; }
}
