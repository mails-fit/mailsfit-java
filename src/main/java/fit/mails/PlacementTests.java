package fit.mails;

import com.fasterxml.jackson.databind.JsonNode;
import fit.mails.model.PlacementTest;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Inbox placement tests: send a message with the token to every seed, then call {@link #markSent(long)}. */
public final class PlacementTests {
    private final Transport transport;

    PlacementTests(Transport transport) {
        this.transport = transport;
    }

    /** @return your placement tests */
    public List<PlacementTest> list() {
        return Transport.await(listAsync());
    }

    /** @return future of your placement tests */
    public CompletableFuture<List<PlacementTest>> listAsync() {
        return transport.json(new Transport.Call("GET", "/v1/placement-tests"), JsonNode.class)
                .thenApply(node -> Transport.decodeList(node, "data", PlacementTest.class));
    }

    /** @return a new test with its token and seed addresses */
    public PlacementTest create() {
        return Transport.await(createAsync());
    }

    /** @return future of the new test */
    public CompletableFuture<PlacementTest> createAsync() {
        return transport.json(new Transport.Call("POST", "/v1/placement-tests"), PlacementTest.class);
    }

    /**
     * @param id test id
     * @return the test report
     */
    public PlacementTest get(long id) {
        return Transport.await(getAsync(id));
    }

    /**
     * @param id test id
     * @return future of the test report
     */
    public CompletableFuture<PlacementTest> getAsync(long id) {
        return transport.json(new Transport.Call("GET", "/v1/placement-tests/" + id), PlacementTest.class);
    }

    /**
     * Confirms the test message was sent; seeds are searched for 30 minutes from now. Idempotent.
     *
     * @param id test id
     * @return the test
     */
    public PlacementTest markSent(long id) {
        return Transport.await(markSentAsync(id));
    }

    /**
     * @param id test id
     * @return future of the test
     */
    public CompletableFuture<PlacementTest> markSentAsync(long id) {
        return transport.json(new Transport.Call("POST", "/v1/placement-tests/" + id + "/sent"), PlacementTest.class);
    }
}
