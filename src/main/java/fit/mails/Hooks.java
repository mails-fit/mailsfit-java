package fit.mails;

import fit.mails.model.Hook;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/**
 * REST hooks for Zapier, Make and similar tools. Deliveries are signed; check them with
 * {@link Webhooks#verifyWebhookSignature(String, String, String, String)}.
 */
public final class Hooks {
    private final Transport transport;

    Hooks(Transport transport) {
        this.transport = transport;
    }

    /**
     * @param targetUrl public https URL receiving the deliveries
     * @param event event to subscribe to
     * @return the subscription
     */
    public Hook subscribe(String targetUrl, HookEvent event) {
        return Transport.await(subscribeAsync(targetUrl, event));
    }

    /**
     * @param targetUrl public https URL
     * @param event event to subscribe to
     * @return future of the subscription
     */
    public CompletableFuture<Hook> subscribeAsync(String targetUrl, HookEvent event) {
        Objects.requireNonNull(targetUrl, "targetUrl");
        Objects.requireNonNull(event, "event");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("target_url", targetUrl);
        body.put("event", event.value());
        return transport.json(new Transport.Call("POST", "/v1/hooks").json(body), Hook.class);
    }

    /** @param id subscription id */
    public void unsubscribe(long id) {
        Transport.await(unsubscribeAsync(id));
    }

    /**
     * @param id subscription id
     * @return future completing when the subscription is gone
     */
    public CompletableFuture<Void> unsubscribeAsync(long id) {
        return transport.json(new Transport.Call("DELETE", "/v1/hooks/" + id), Void.class);
    }
}
