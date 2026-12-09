package fit.mails;

import com.fasterxml.jackson.databind.JsonNode;
import fit.mails.model.QueuedRun;
import fit.mails.model.SpamTrapResult;
import fit.mails.model.ToolResult;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/**
 * Public DNS and deliverability tools (no key needed, limited per client IP), plus the email
 * finder and domain search (verify scope, 20 runs per tool per rolling 24 hours).
 */
public final class Tools {
    private final Transport transport;

    Tools(Transport transport) {
        this.transport = transport;
    }

    /**
     * Runs a public tool.
     *
     * @param slug {@code mx-lookup}, {@code dns-lookup}, {@code spf-checker}, {@code dkim-checker},
     *     {@code dmarc-checker}, {@code blacklist-checker} or {@code spam-trap-checker}
     * @param params query parameters: {@code q} (domain, address or IP) and, for dkim-checker, {@code selector}
     * @return the tool result
     */
    public ToolResult run(String slug, Map<String, String> params) {
        return Transport.await(runAsync(slug, params));
    }

    /**
     * @param slug tool slug
     * @param params query parameters
     * @return future of the tool result
     */
    public CompletableFuture<ToolResult> runAsync(String slug, Map<String, String> params) {
        Objects.requireNonNull(slug, "slug");
        Objects.requireNonNull(params, "params");
        return transport.json(new Transport.Call("GET", "/v1/tools/" + Transport.encode(slug)).query(params), ToolResult.class);
    }

    /**
     * Spam-trap risk of an address or domain: a risk indicator, never a verdict.
     *
     * @param q address or domain
     * @return the risk and its signals
     */
    public SpamTrapResult spamTrapChecker(String q) {
        return Transport.await(spamTrapCheckerAsync(q));
    }

    /**
     * @param q address or domain
     * @return future of the risk and its signals
     */
    public CompletableFuture<SpamTrapResult> spamTrapCheckerAsync(String q) {
        Objects.requireNonNull(q, "q");
        return transport.json(new Transport.Call("GET", "/v1/tools/spam-trap-checker").query(Map.of("q", q)), JsonNode.class)
                .thenApply(node -> Transport.MAPPER.convertValue(node.path("result"), SpamTrapResult.class));
    }

    /**
     * Starts a search for a person's address. Poll the run with {@link #getRun(long)}.
     *
     * @param firstName first name
     * @param lastName last name
     * @param domainOrCompany the company domain, or the company name (the run looks the domain up)
     * @return the started run
     */
    public QueuedRun emailFinder(String firstName, String lastName, String domainOrCompany) {
        return Transport.await(emailFinderAsync(firstName, lastName, domainOrCompany));
    }

    /**
     * @param firstName first name
     * @param lastName last name
     * @param domainOrCompany domain or company name
     * @return future of the started run
     */
    public CompletableFuture<QueuedRun> emailFinderAsync(String firstName, String lastName, String domainOrCompany) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("first_name", Objects.requireNonNull(firstName, "firstName"));
        body.put("last_name", Objects.requireNonNull(lastName, "lastName"));
        body.put("domain", Objects.requireNonNull(domainOrCompany, "domainOrCompany"));
        return transport.json(new Transport.Call("POST", "/v1/tools/email-finder").json(body), QueuedRun.class);
    }

    /**
     * Starts a search for public addresses on a domain. Poll the run with {@link #getRun(long)}.
     *
     * @param domain domain to search
     * @return the started run
     */
    public QueuedRun domainSearch(String domain) {
        return Transport.await(domainSearchAsync(domain));
    }

    /**
     * @param domain domain to search
     * @return future of the started run
     */
    public CompletableFuture<QueuedRun> domainSearchAsync(String domain) {
        Objects.requireNonNull(domain, "domain");
        return transport.json(new Transport.Call("POST", "/v1/tools/domain-search").json(Map.of("domain", domain)), QueuedRun.class);
    }

    /**
     * A finder or domain-search run and its results; poll while results are pending.
     *
     * @param id run id
     * @return the run as JSON (its shape depends on the tool)
     */
    public JsonNode getRun(long id) {
        return Transport.await(getRunAsync(id));
    }

    /**
     * @param id run id
     * @return future of the run
     */
    public CompletableFuture<JsonNode> getRunAsync(long id) {
        return transport.json(new Transport.Call("GET", "/v1/tools/runs/" + id), JsonNode.class);
    }
}
