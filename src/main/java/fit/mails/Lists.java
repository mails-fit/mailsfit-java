package fit.mails;

import com.fasterxml.jackson.databind.JsonNode;
import fit.mails.model.EmailList;
import fit.mails.model.ListMonitor;
import fit.mails.model.ListSummary;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/** Bulk lists: upload, progress, CSV download and scheduled re-verification. */
public final class Lists {
    private static final Duration DEFAULT_WAIT_TIMEOUT = Duration.ofHours(1);

    private final Transport transport;

    Lists(Transport transport) {
        this.transport = transport;
    }

    /**
     * Creates a list from addresses (JSON body, at most 5 MB; upload a file for bigger lists).
     *
     * @param emails addresses to check
     * @param name list name, or null
     * @return the list, processing in the background
     */
    public EmailList create(List<String> emails, String name) {
        return Transport.await(createAsync(emails, name, null));
    }

    /**
     * @param emails addresses to check
     * @param name list name, or null
     * @param webhookUrl https URL notified with {@code list.completed}, or null
     * @return the list, processing in the background
     */
    public EmailList create(List<String> emails, String name, String webhookUrl) {
        return Transport.await(createAsync(emails, name, webhookUrl));
    }

    /**
     * Async form of {@link #create(List, String, String)}.
     *
     * @param emails addresses to check
     * @param name list name, or null
     * @param webhookUrl https URL, or null
     * @return future of the list
     */
    public CompletableFuture<EmailList> createAsync(List<String> emails, String name, String webhookUrl) {
        Objects.requireNonNull(emails, "emails");
        if (emails.isEmpty()) {
            throw new IllegalArgumentException("A list needs at least one address");
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("emails", emails);
        if (name != null) {
            body.put("name", name);
        }
        if (webhookUrl != null) {
            body.put("webhook_url", webhookUrl);
        }
        return transport.json(new Transport.Call("POST", "/v1/lists").json(body).headers(Transport.idempotency(null)), EmailList.class);
    }

    /**
     * Uploads a CSV or XLSX file (up to 50 MB and 1,000,000 rows). The file is buffered in memory.
     *
     * @param file the file
     * @param options name, email column and webhook URL; may be null
     * @return the list, processing in the background
     */
    public EmailList upload(Path file, ListUploadOptions options) {
        return Transport.await(uploadAsync(file, options));
    }

    /**
     * Async form of {@link #upload(Path, ListUploadOptions)}. The file is read when this is called.
     *
     * @param file the file
     * @param options may be null
     * @return future of the list
     */
    public CompletableFuture<EmailList> uploadAsync(Path file, ListUploadOptions options) {
        Objects.requireNonNull(file, "file");
        byte[] content;
        try {
            content = Files.readAllBytes(file);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read " + file, e);
        }
        return uploadAsync(file.getFileName().toString(), content, options);
    }

    /**
     * Uploads CSV or XLSX content held in memory.
     *
     * @param filename file name sent with the upload, for example {@code leads.csv}
     * @param content file bytes
     * @param options may be null
     * @return the list, processing in the background
     */
    public EmailList upload(String filename, byte[] content, ListUploadOptions options) {
        return Transport.await(uploadAsync(filename, content, options));
    }

    /**
     * Async form of {@link #upload(String, byte[], ListUploadOptions)}.
     *
     * @param filename file name
     * @param content file bytes
     * @param options may be null
     * @return future of the list
     */
    public CompletableFuture<EmailList> uploadAsync(String filename, byte[] content, ListUploadOptions options) {
        Objects.requireNonNull(filename, "filename");
        Objects.requireNonNull(content, "content");
        ListUploadOptions o = options != null ? options : new ListUploadOptions();
        // Known limit: the multipart body is built in memory (the API caps files at 50 MB); stream it if that cap grows.
        String boundary = "mailsfit-" + UUID.randomUUID();
        ByteArrayOutputStream out = new ByteArrayOutputStream(content.length + 1024);
        textPart(out, boundary, "name", o.name());
        textPart(out, boundary, "email_column", o.emailColumn());
        textPart(out, boundary, "webhook_url", o.webhookUrl());
        write(out, "--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"" + quote(filename)
                + "\"\r\nContent-Type: application/octet-stream\r\n\r\n");
        out.writeBytes(content);
        write(out, "\r\n--" + boundary + "--\r\n");
        return transport.json(new Transport.Call("POST", "/v1/lists").body(out.toByteArray(), "multipart/form-data; boundary=" + boundary)
                .headers(Transport.idempotency(null)), EmailList.class);
    }

    private static void textPart(ByteArrayOutputStream out, String boundary, String name, String value) {
        if (value != null) {
            write(out, "--" + boundary + "\r\nContent-Disposition: form-data; name=\"" + name + "\"\r\n\r\n" + value + "\r\n");
        }
    }

    private static void write(ByteArrayOutputStream out, String s) {
        out.writeBytes(s.getBytes(StandardCharsets.UTF_8));
    }

    /** Keeps a user-supplied file name from breaking the multipart header. */
    private static String quote(String filename) {
        return filename.replace("\\", "\\\\").replace("\"", "\\\"").replace("\r", "").replace("\n", "");
    }

    /** @return your 100 most recent lists */
    public List<ListSummary> list() {
        return Transport.await(listAsync());
    }

    /** @return future of your 100 most recent lists */
    public CompletableFuture<List<ListSummary>> listAsync() {
        return transport.json(new Transport.Call("GET", "/v1/lists"), JsonNode.class)
                .thenApply(node -> Transport.decodeList(node, "lists", ListSummary.class));
    }

    /**
     * @param id list code
     * @return the list with its progress
     */
    public EmailList get(String id) {
        return Transport.await(getAsync(id));
    }

    /**
     * @param id list code
     * @return future of the list
     */
    public CompletableFuture<EmailList> getAsync(String id) {
        return transport.json(new Transport.Call("GET", path(id)), EmailList.class);
    }

    /**
     * Polls the list until it is {@code done} or {@code failed}, for at most one hour.
     *
     * @param id list code
     * @return the finished list (check {@code getStatus()} for {@code failed})
     * @throws MailsFitTimeoutException when the list is still open after the timeout
     */
    public EmailList waitUntilDone(String id) {
        return Transport.await(waitUntilDoneAsync(id, DEFAULT_WAIT_TIMEOUT));
    }

    /**
     * @param id list code
     * @param timeout how long to poll
     * @return the finished list
     */
    public EmailList waitUntilDone(String id, Duration timeout) {
        return Transport.await(waitUntilDoneAsync(id, timeout));
    }

    /**
     * Async form of {@link #waitUntilDone(String, Duration)}.
     *
     * @param id list code
     * @param timeout how long to poll
     * @return future of the finished list
     */
    public CompletableFuture<EmailList> waitUntilDoneAsync(String id, Duration timeout) {
        Instant deadline = Instant.now().plus(Objects.requireNonNull(timeout, "timeout"));
        return transport.poll(() -> getAsync(id), EmailList::isFinished, deadline, "list " + id);
    }

    /**
     * Opens the results CSV as a stream. The caller must close it.
     *
     * @param id list code
     * @param filter {@code all} (or null) or a comma list of deliverable, risky, undeliverable, unknown
     * @return CSV stream
     */
    public InputStream download(String id, String filter) {
        return Transport.await(downloadAsync(id, filter));
    }

    /**
     * Async form of {@link #download(String, String)}.
     *
     * @param id list code
     * @param filter may be null
     * @return future of the CSV stream
     */
    public CompletableFuture<InputStream> downloadAsync(String id, String filter) {
        Map<String, String> query = new LinkedHashMap<>();
        query.put("filter", filter);
        return transport.stream(new Transport.Call("GET", path(id) + "/download").query(query));
    }

    /**
     * Saves the results CSV to a file, replacing it if present.
     *
     * @param id list code
     * @param filter may be null
     * @param target destination file
     */
    public void downloadTo(String id, String filter, Path target) {
        try (InputStream in = download(id, filter)) {
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not save the list download to " + target, e);
        }
    }

    /**
     * @param id list code
     * @return monitoring settings and run history
     */
    public ListMonitor getMonitor(String id) {
        return Transport.await(getMonitorAsync(id));
    }

    /**
     * @param id list code
     * @return future of the monitoring state
     */
    public CompletableFuture<ListMonitor> getMonitorAsync(String id) {
        return transport.json(new Transport.Call("GET", path(id) + "/monitor"), ListMonitor.class);
    }

    /**
     * Re-verifies a finished list every 7 or 30 days.
     *
     * @param id list code
     * @param intervalDays 7 or 30
     * @return the new monitoring settings
     */
    public ListMonitor setMonitor(String id, int intervalDays) {
        return Transport.await(setMonitorAsync(id, intervalDays));
    }

    /**
     * @param id list code
     * @param intervalDays 7 or 30
     * @return future of the monitoring settings
     */
    public CompletableFuture<ListMonitor> setMonitorAsync(String id, int intervalDays) {
        if (intervalDays != 7 && intervalDays != 30) {
            throw new IllegalArgumentException("intervalDays must be 7 or 30");
        }
        return transport.json(new Transport.Call("PUT", path(id) + "/monitor").json(Map.of("interval_days", intervalDays)), ListMonitor.class);
    }

    /**
     * Stops monitoring the list.
     *
     * @param id list code
     */
    public void deleteMonitor(String id) {
        Transport.await(deleteMonitorAsync(id));
    }

    /**
     * @param id list code
     * @return future completing when monitoring stopped
     */
    public CompletableFuture<Void> deleteMonitorAsync(String id) {
        return transport.json(new Transport.Call("DELETE", path(id) + "/monitor"), Void.class);
    }

    private static String path(String id) {
        Objects.requireNonNull(id, "id");
        if (id.isEmpty()) {
            throw new IllegalArgumentException("id must not be empty");
        }
        return "/v1/lists/" + Transport.encode(id);
    }
}
