package fit.mails;

import fit.mails.model.BlacklistMonitor;
import fit.mails.model.MonitorDetail;
import fit.mails.model.MonitorList;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/** Blocklist monitors: an IP or domain checked every 6 hours at no credit cost. */
public final class Monitors {
    private final Transport transport;

    Monitors(Transport transport) {
        this.transport = transport;
    }

    /** @return your monitors and plan limits */
    public MonitorList list() {
        return Transport.await(listAsync());
    }

    /** @return future of your monitors */
    public CompletableFuture<MonitorList> listAsync() {
        return transport.json(new Transport.Call("GET", "/v1/monitors"), MonitorList.class);
    }

    /**
     * @param target public IPv4/IPv6 address or domain
     * @return the new monitor; Free-plan domains need {@link #verify(long)} first
     */
    public BlacklistMonitor create(String target) {
        return Transport.await(createAsync(target));
    }

    /**
     * @param target public IP or domain
     * @return future of the new monitor
     */
    public CompletableFuture<BlacklistMonitor> createAsync(String target) {
        Objects.requireNonNull(target, "target");
        return transport.json(new Transport.Call("POST", "/v1/monitors").json(Map.of("target", target)), BlacklistMonitor.class);
    }

    /**
     * @param id monitor id
     * @return the monitor and its last 50 checks
     */
    public MonitorDetail get(long id) {
        return Transport.await(getAsync(id));
    }

    /**
     * @param id monitor id
     * @return future of the monitor and its checks
     */
    public CompletableFuture<MonitorDetail> getAsync(long id) {
        return transport.json(new Transport.Call("GET", "/v1/monitors/" + id), MonitorDetail.class);
    }

    /** @param id monitor id to stop */
    public void delete(long id) {
        Transport.await(deleteAsync(id));
    }

    /**
     * @param id monitor id
     * @return future completing when the monitor is gone
     */
    public CompletableFuture<Void> deleteAsync(long id) {
        return transport.json(new Transport.Call("DELETE", "/v1/monitors/" + id), Void.class);
    }

    /**
     * Checks the domain's TXT records for the monitor's {@code verify_record}.
     *
     * @param id monitor id
     * @return the verified monitor
     */
    public BlacklistMonitor verify(long id) {
        return Transport.await(verifyAsync(id));
    }

    /**
     * @param id monitor id
     * @return future of the verified monitor
     */
    public CompletableFuture<BlacklistMonitor> verifyAsync(long id) {
        return transport.json(new Transport.Call("POST", "/v1/monitors/" + id + "/verify"), BlacklistMonitor.class);
    }
}
