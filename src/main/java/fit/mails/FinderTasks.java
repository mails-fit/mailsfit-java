package fit.mails;

import fit.mails.model.FinderTask;
import fit.mails.model.QueuedRun;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/** Queued person lookups (counts as an email-finder run, 20 per rolling 24 hours). */
public final class FinderTasks {
    private static final Duration DEFAULT_WAIT_TIMEOUT = Duration.ofMinutes(10);

    private final Transport transport;

    FinderTasks(Transport transport) {
        this.transport = transport;
    }

    /**
     * @param request the person to look up; needs a domain or a company
     * @return the queued task
     */
    public QueuedRun create(FinderTaskRequest request) {
        return Transport.await(createAsync(request));
    }

    /**
     * @param request the person to look up
     * @return future of the queued task
     */
    public CompletableFuture<QueuedRun> createAsync(FinderTaskRequest request) {
        Objects.requireNonNull(request, "request");
        if (request.domain() == null && request.company() == null) {
            throw new IllegalArgumentException("A finder task needs a domain or a company");
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("first_name", request.firstName());
        body.put("last_name", request.lastName());
        put(body, "company", request.company());
        put(body, "domain", request.domain());
        put(body, "title", request.title());
        put(body, "source_url", request.sourceUrl());
        return transport.json(new Transport.Call("POST", "/v1/finder/tasks").json(body), QueuedRun.class);
    }

    private static void put(Map<String, Object> body, String key, String value) {
        if (value != null) {
            body.put(key, value);
        }
    }

    /**
     * @param id task id
     * @return the task with its status and results
     */
    public FinderTask get(long id) {
        return Transport.await(getAsync(id));
    }

    /**
     * @param id task id
     * @return future of the task
     */
    public CompletableFuture<FinderTask> getAsync(long id) {
        return transport.json(new Transport.Call("GET", "/v1/finder/tasks/" + id), FinderTask.class);
    }

    /**
     * Polls the task until it is {@code done} or {@code failed}, for at most 10 minutes.
     *
     * @param id task id
     * @return the finished task
     * @throws MailsFitTimeoutException when the task is still open after the timeout
     */
    public FinderTask waitUntilDone(long id) {
        return Transport.await(waitUntilDoneAsync(id, DEFAULT_WAIT_TIMEOUT));
    }

    /**
     * @param id task id
     * @param timeout how long to poll
     * @return the finished task
     */
    public FinderTask waitUntilDone(long id, Duration timeout) {
        return Transport.await(waitUntilDoneAsync(id, timeout));
    }

    /**
     * @param id task id
     * @param timeout how long to poll
     * @return future of the finished task
     */
    public CompletableFuture<FinderTask> waitUntilDoneAsync(long id, Duration timeout) {
        Instant deadline = Instant.now().plus(Objects.requireNonNull(timeout, "timeout"));
        return transport.poll(() -> getAsync(id), FinderTask::isFinished, deadline, "finder task " + id);
    }
}
