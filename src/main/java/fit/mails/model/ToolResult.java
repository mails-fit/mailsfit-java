package fit.mails.model;

import com.fasterxml.jackson.databind.JsonNode;

/** Result of a public DNS or deliverability tool. */
public class ToolResult {
    private String tool;
    private JsonNode result;

    /** Instances are created by the client from API responses. */
    public ToolResult() {}

    /** @return Tool slug. */
    public String getTool() { return tool; }

    /** @return Tool-specific result. */
    public JsonNode getResult() { return result; }
}
