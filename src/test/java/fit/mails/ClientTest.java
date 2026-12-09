package fit.mails;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import fit.mails.model.BatchVerification;
import fit.mails.model.EmailList;
import fit.mails.model.FinderTask;
import fit.mails.model.Hook;
import fit.mails.model.ListSummary;
import fit.mails.model.MonitorDetail;
import fit.mails.model.PlacementTest;
import fit.mails.model.QueuedRun;
import fit.mails.model.SpamTrapResult;
import fit.mails.model.Verification;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ClientTest {
    private static final String PENDING = "{\"id\":7,\"state\":\"pending\",\"email\":\"jane@example.com\"}";
    private static final String DONE = "{\"id\":7,\"state\":\"done\",\"email\":\"jane@example.com\",\"status\":\"deliverable\","
            + "\"reason\":\"accepted\",\"score\":95,\"catch_all\":false,\"mx_found\":true,\"smtp_code\":250,\"future_field\":{\"x\":1}}";

    private MockServer server;
    private MailsFitClient client;

    @BeforeEach
    void start() throws Exception {
        server = new MockServer();
        client = server.client();
    }

    @AfterEach
    void stop() {
        server.close();
    }

    @Test
    void verifyPollsPendingResultAndSendsAuth() {
        server.on("POST", "/v1/verify", 202, PENDING).on("GET", "/v1/verify/7", 202, PENDING).on("GET", "/v1/verify/7", 200, DONE);
        Verification v = client.verify("jane@example.com", new VerifyOptions().idempotencyKey("k1"));
        assertTrue(v.isDone());
        assertEquals("deliverable", v.getStatus());
        assertEquals(95, v.getScore());
        assertEquals(Boolean.FALSE, v.getCatchAll());
        assertEquals(250, v.getSmtpCode());
        assertEquals(3, server.requests.size());
        MockServer.Recorded first = server.requests.get(0);
        assertEquals("Bearer mf_live_test", first.header("Authorization"));
        assertEquals("mailsfit-java/" + MailsFitClient.VERSION, first.header("User-Agent"));
        assertEquals("k1", first.header("Idempotency-Key"));
        assertEquals("{\"email\":\"jane@example.com\"}", first.bodyText());
    }

    @Test
    void verifyTimesOutWhenStillPending() {
        server.on("POST", "/v1/verify", 202, PENDING).on("GET", "/v1/verify/7", 202, PENDING);
        MailsFitTimeoutException e = assertThrows(MailsFitTimeoutException.class,
                () -> client.verify("jane@example.com", new VerifyOptions().timeout(Duration.ofMillis(50))));
        assertTrue(e.getMessage().contains("verification 7"));
    }

    @Test
    void verifyNoWaitReturnsPendingWithoutPolling() {
        server.on("POST", "/v1/verify", 202, PENDING);
        Verification v = client.verifyNoWait("jane@example.com");
        assertTrue(v.isPending());
        assertEquals(1, server.requests.size());
        assertEquals("{\"email\":\"jane@example.com\",\"wait\":0}", server.last().bodyText());
    }

    @Test
    void verifyAsyncCompletesAndFailsWithTypedErrors() throws Exception {
        server.on("POST", "/v1/verify", 200, DONE);
        assertEquals(7L, client.verifyAsync("jane@example.com").get().getId());

        server.on("GET", "/v1/credits", 401, "{\"error\":{\"code\":\"unauthorized\",\"message\":\"Bad key\"}}");
        CompletableFuture<?> f = client.creditsAsync();
        ExecutionException e = assertThrows(ExecutionException.class, f::get);
        assertInstanceOf(AuthenticationException.class, e.getCause());
    }

    @Test
    void verifyBatchDecodesErrorItems() {
        server.on("POST", "/v1/verify/batch", 200, "{\"results\":[" + DONE
                + ",{\"email\":\"bad\",\"error\":{\"code\":\"invalid_request\",\"message\":\"Not an address\"}}],\"pending\":0}");
        BatchVerification b = client.verifyBatch(List.of("jane@example.com", "bad"), new VerifyOptions().waitSeconds(5));
        assertEquals(2, b.getResults().size());
        assertFalse(b.getResults().get(0).isError());
        assertTrue(b.getResults().get(1).isError());
        assertEquals("invalid_request", b.getResults().get(1).getError().getCode());
        assertEquals("{\"emails\":[\"jane@example.com\",\"bad\"],\"wait\":5}", server.last().bodyText());
        assertThrows(IllegalArgumentException.class, () -> client.verifyBatch(List.of()));
    }

    @Test
    void errorStatusesMapToTypedExceptions() {
        String body = "{\"error\":{\"code\":\"c\",\"message\":\"m\"}}";
        Object[][] cases = {
            {402, InsufficientCreditsException.class}, {403, PermissionException.class}, {404, NotFoundException.class},
            {422, ValidationException.class}, {400, ValidationException.class}, {409, ApiException.class},
        };
        for (Object[] c : cases) {
            MockServer s = server;
            s.on("GET", "/v1/lists/x" + c[0], (Integer) c[0], body, "X-Request-Id", "req-" + c[0]);
            ApiException e = assertThrows(ApiException.class, () -> client.lists().get("x" + c[0]));
            assertEquals(c[1], e.getClass());
            assertEquals((int) (Integer) c[0], e.getStatus());
            assertEquals("c", e.getCode());
            assertEquals("m", e.getMessage());
            assertEquals("req-" + c[0], e.getRequestId());
        }
    }

    @Test
    void toolErrorBodyWithPlainMessage() {
        server.on("GET", "/v1/tools/mx-lookup", 422, "{\"error\":\"Enter a domain\"}");
        ValidationException e = assertThrows(ValidationException.class, () -> client.tools().run("mx-lookup", Map.of("q", "")));
        assertNull(e.getCode());
        assertEquals("Enter a domain", e.getMessage());
    }

    @Test
    void retries429HonoringRetryAfterThenSucceeds() {
        server.on("GET", "/v1/credits", 429, "{\"error\":{\"code\":\"rate_limited\",\"message\":\"slow\"}}", "Retry-After", "0")
                .on("GET", "/v1/credits", 200, "{\"balance\":42}");
        assertEquals(42L, client.credits().getBalance());
        assertEquals(2, server.requests.size());
    }

    @Test
    void chargingCallsSendOneGeneratedIdempotencyKeyAcrossRetries() {
        server.on("POST", "/v1/verify", 503, "{\"error\":{\"code\":\"busy\",\"message\":\"busy\"}}", "Retry-After", "0")
                .on("POST", "/v1/verify", 200, DONE)
                .on("POST", "/v1/verify/batch", 200, "{\"results\":[],\"pending\":0}")
                .on("POST", "/v1/lists", 202, "{\"id\":\"abc12345\",\"status\":\"ingesting\"}");
        client.verify("jane@example.com");
        String k1 = server.requests.get(0).header("Idempotency-Key");
        assertEquals(36, k1.length(), "random UUID");
        assertEquals(k1, server.requests.get(1).header("Idempotency-Key"), "retry reuses the key");

        client.verify("jane@example.com");
        assertFalse(k1.equals(server.last().header("Idempotency-Key")), "each logical call gets its own key");

        client.verifyBatch(List.of("a@b.co"));
        assertEquals(36, server.last().header("Idempotency-Key").length());
        client.lists().create(List.of("a@b.co"), null);
        assertEquals(36, server.last().header("Idempotency-Key").length());
        client.lists().upload("a.csv", new byte[] {'a'}, null);
        assertEquals(36, server.last().header("Idempotency-Key").length());
    }

    @Test
    void waitUntilDoneThrowsTimeout() {
        server.on("GET", "/v1/finder/tasks/1", 200, "{\"id\":1,\"status\":\"queued\",\"results\":[]}");
        assertThrows(MailsFitTimeoutException.class, () -> client.finderTasks().waitUntilDone(1, Duration.ofMillis(30)));
    }

    @Test
    void rateLimitSurfacesAfterRetriesRunOut() {
        server.on("POST", "/v1/verify", 429, "{\"error\":{\"code\":\"rate_limited\",\"message\":\"slow\"}}", "Retry-After", "0");
        RateLimitException e = assertThrows(RateLimitException.class, () -> client.verify("a@b.co"));
        assertEquals(Duration.ZERO, e.getRetryAfter());
        assertEquals(3, server.requests.size(), "one attempt plus two retries");
    }

    @Test
    void longRetryAfterIsNotWaitedFor() {
        server.on("GET", "/v1/credits", 429, "{\"error\":\"slow\",\"retry_after\":3600}");
        RateLimitException e = assertThrows(RateLimitException.class, () -> client.credits());
        assertEquals(Duration.ofHours(1), e.getRetryAfter());
        assertEquals(1, server.requests.size());
    }

    @Test
    void retries503ButNot500() {
        server.on("POST", "/v1/placement-tests", 503, "{\"error\":{\"code\":\"busy\",\"message\":\"busy\"}}", "Retry-After", "0")
                .on("POST", "/v1/placement-tests", 201, "{\"id\":3,\"token\":\"t\",\"status\":\"waiting\",\"seeds\":[{\"address\":\"s@x.io\"}]}");
        PlacementTest t = client.placementTests().create();
        assertEquals("t", t.getToken());
        assertEquals("s@x.io", t.getSeeds().get(0).getAddress());

        server.on("POST", "/v1/enrich", 500, "{\"error\":{\"code\":\"internal\",\"message\":\"boom\"}}");
        int before = server.requests.size();
        assertThrows(ApiException.class, () -> client.enrich("example.com"));
        assertEquals(before + 1, server.requests.size());
    }

    @Test
    void connectionFailureIsMailsFitException() {
        MailsFitClient dead = MailsFitClient.builder().apiKey("k").baseUrl("http://127.0.0.1:1").allowInsecureHttp(true).maxRetries(1).build();
        MailsFitException e = assertThrows(MailsFitException.class, dead::credits);
        assertFalse(e instanceof ApiException);
    }

    @Test
    void refusesPlainHttpUnlessAllowed() {
        assertThrows(IllegalArgumentException.class, () -> MailsFitClient.builder().apiKey("k").baseUrl("http://api.mails.fit").build());
        assertThrows(IllegalArgumentException.class, () -> MailsFitClient.builder().apiKey("k").baseUrl("not a url").build());
    }

    @Test
    void listsCreateGetWaitDownloadAndMonitor() throws Exception {
        String processing = "{\"id\":\"k3v9q2mx\",\"status\":\"processing\",\"progress\":{\"pending\":2}}";
        String done = "{\"id\":\"k3v9q2mx\",\"status\":\"done\",\"rows\":2,\"progress\":{\"deliverable\":2},\"eta_seconds\":null}";
        server.on("POST", "/v1/lists", 202, processing)
                .on("GET", "/v1/lists/k3v9q2mx", 200, processing).on("GET", "/v1/lists/k3v9q2mx", 200, done)
                .on("GET", "/v1/lists", 200, "{\"lists\":[{\"id\":\"k3v9q2mx\",\"name\":\"Leads\",\"status\":\"done\"}]}")
                .on("GET", "/v1/lists/k3v9q2mx/download", 200, "email,mf_status\na@b.co,deliverable\n", "Content-Type", "text/csv")
                .on("PUT", "/v1/lists/k3v9q2mx/monitor", 200, "{\"monitor\":{\"interval_days\":7}}")
                .on("DELETE", "/v1/lists/k3v9q2mx/monitor", 204, null);

        EmailList created = client.lists().create(List.of("a@b.co", "c@d.co"), "Leads");
        assertEquals("{\"emails\":[\"a@b.co\",\"c@d.co\"],\"name\":\"Leads\"}", server.last().bodyText());
        assertEquals(2L, created.getProgress().getPending());

        EmailList finished = client.lists().waitUntilDone("k3v9q2mx");
        assertTrue(finished.isFinished());
        assertEquals(2L, finished.getProgress().getDeliverable());

        List<ListSummary> all = client.lists().list();
        assertEquals("Leads", all.get(0).getName());

        try (InputStream in = client.lists().download("k3v9q2mx", "deliverable,risky")) {
            assertEquals("email,mf_status\na@b.co,deliverable\n", new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
        assertEquals("filter=deliverable%2Crisky", server.last().query);

        assertEquals(7, client.lists().setMonitor("k3v9q2mx", 7).getMonitor().path("interval_days").asInt());
        assertEquals("{\"interval_days\":7}", server.last().bodyText());
        client.lists().deleteMonitor("k3v9q2mx");
        assertThrows(IllegalArgumentException.class, () -> client.lists().setMonitor("k3v9q2mx", 14));
    }

    @Test
    void downloadErrorIsMapped() {
        server.on("GET", "/v1/lists/k3v9q2mx/download", 409, "{\"error\":{\"code\":\"not_finished\",\"message\":\"Still processing\"}}");
        ApiException e = assertThrows(ApiException.class, () -> client.lists().download("k3v9q2mx", null));
        assertEquals(409, e.getStatus());
        assertEquals("not_finished", e.getCode());
    }

    @Test
    void listUploadSendsMultipart() {
        server.on("POST", "/v1/lists", 202, "{\"id\":\"abc12345\",\"status\":\"ingesting\"}");
        byte[] csv = "email\na@b.co\n".getBytes(StandardCharsets.UTF_8);
        EmailList list = client.lists().upload("leads.csv", csv, new ListUploadOptions().name("Q4").emailColumn("email"));
        assertEquals("abc12345", list.getId());
        MockServer.Recorded r = server.last();
        assertTrue(r.header("Content-Type").startsWith("multipart/form-data; boundary=mailsfit-"));
        String body = r.bodyText();
        assertTrue(body.contains("name=\"name\"\r\n\r\nQ4\r\n"));
        assertTrue(body.contains("name=\"email_column\"\r\n\r\nemail\r\n"));
        assertTrue(body.contains("name=\"file\"; filename=\"leads.csv\"\r\nContent-Type: application/octet-stream\r\n\r\nemail\na@b.co\n\r\n"));
        assertFalse(body.contains("webhook_url"));
    }

    @Test
    void hooksSubscribeAndUnsubscribe() {
        server.on("POST", "/v1/hooks", 201, "{\"id\":9,\"event\":\"list.completed\",\"target_url\":\"https://hooks.example.com/x\"}")
                .on("DELETE", "/v1/hooks/9", 204, null);
        Hook h = client.hooks().subscribe("https://hooks.example.com/x", HookEvent.LIST_COMPLETED);
        assertEquals("https://hooks.example.com/x", h.getTargetUrl());
        assertEquals("{\"target_url\":\"https://hooks.example.com/x\",\"event\":\"list.completed\"}", server.last().bodyText());
        client.hooks().unsubscribe(9);
        assertEquals("DELETE", server.last().method);
    }

    @Test
    void monitorsCrud() {
        String m = "{\"id\":5,\"kind\":\"domain\",\"target\":\"example.com\",\"verified\":false,\"verify_record\":\"mailsfit-verify=abc\","
                + "\"listed\":[{\"zone\":\"dbl.example\",\"subject\":\"example.com\",\"delist\":null}]}";
        server.on("GET", "/v1/monitors", 200, "{\"data\":[" + m + "],\"limit\":3,\"interval_hours\":6}")
                .on("POST", "/v1/monitors", 201, m)
                .on("GET", "/v1/monitors/5", 200, "{\"monitor\":" + m + ",\"checks\":[{\"checked_at\":\"t\",\"listed\":[\"dbl.example\"],\"unanswered\":1}]}")
                .on("POST", "/v1/monitors/5/verify", 200, m.replace("\"verified\":false", "\"verified\":true"))
                .on("DELETE", "/v1/monitors/5", 204, null);
        assertEquals(6, client.monitors().list().getIntervalHours());
        assertEquals("mailsfit-verify=abc", client.monitors().create("example.com").getVerifyRecord());
        MonitorDetail d = client.monitors().get(5);
        assertEquals("dbl.example", d.getMonitor().getListed().get(0).getZone());
        assertEquals(1, d.getChecks().get(0).getUnanswered());
        assertTrue(client.monitors().verify(5).getVerified());
        client.monitors().delete(5);
    }

    @Test
    void placementTestsListGetMarkSent() {
        server.on("GET", "/v1/placement-tests", 200, "{\"data\":[{\"id\":3,\"status\":\"waiting\"}]}")
                .on("GET", "/v1/placement-tests/3", 200, "{\"id\":3,\"status\":\"done\",\"score\":75}")
                .on("POST", "/v1/placement-tests/3/sent", 200, "{\"id\":3,\"status\":\"waiting\",\"sent_at\":\"now\"}");
        assertEquals(1, client.placementTests().list().size());
        assertEquals(75, client.placementTests().get(3).getScore());
        assertEquals("now", client.placementTests().markSent(3).getSentAt());
    }

    @Test
    void enrichDecodesNestedObjects() {
        server.on("POST", "/v1/enrich", 200, "{\"domain\":\"example.com\",\"company\":{\"name\":\"Example\",\"socials\":[[\"x\",\"https://x.com/e\"]]},"
                + "\"mail\":{\"spf\":\"ok\",\"mx_hosts\":[\"mx.example.com\"]},\"gravatar\":{\"exists\":null},\"charged\":true}");
        var e = client.enrich("example.com", "jane@example.com");
        assertEquals("Example", e.getCompany().getName());
        assertEquals("https://x.com/e", e.getCompany().getSocials().get(0).get(1));
        assertEquals("mx.example.com", e.getMail().getMxHosts().get(0));
        assertNull(e.getGravatar().getExists());
        assertEquals("{\"domain\":\"example.com\",\"email\":\"jane@example.com\"}", server.last().bodyText());
    }

    @Test
    void toolsRunSpamTrapFinderAndRuns() {
        server.on("GET", "/v1/tools/dkim-checker", 200, "{\"tool\":\"dkim-checker\",\"result\":{\"found\":true}}")
                .on("GET", "/v1/tools/spam-trap-checker", 200,
                        "{\"tool\":\"spam-trap-checker\",\"result\":{\"risk\":\"low\",\"signals\":[{\"code\":\"new_domain\",\"risk\":\"low\"}],\"registered_days\":40}}")
                .on("POST", "/v1/tools/email-finder", 202, "{\"id\":12,\"status_url\":\"/v1/tools/runs/12\"}")
                .on("POST", "/v1/tools/domain-search", 202, "{\"id\":13,\"status_url\":\"/v1/tools/runs/13\"}")
                .on("GET", "/v1/tools/runs/12", 200, "{\"id\":12,\"results\":[]}");
        assertTrue(client.tools().run("dkim-checker", Map.of("q", "example.com")).getResult().path("found").asBoolean());
        assertTrue(server.last().query.contains("q=example.com"));

        SpamTrapResult s = client.tools().spamTrapChecker("a b@example.com");
        assertEquals("low", s.getRisk());
        assertEquals(40, s.getRegisteredDays());
        assertEquals("q=a%20b%40example.com", server.last().query);

        QueuedRun run = client.tools().emailFinder("Jane", "Doe", "Example Inc");
        assertEquals("/v1/tools/runs/12", run.getStatusUrl());
        assertEquals("{\"first_name\":\"Jane\",\"last_name\":\"Doe\",\"domain\":\"Example Inc\"}", server.last().bodyText());
        assertEquals(13L, client.tools().domainSearch("example.com").getId());
        JsonNode r = client.tools().getRun(12);
        assertTrue(r.path("results").isArray());
    }

    @Test
    void finderTasksCreateAndWait() {
        server.on("POST", "/v1/finder/tasks", 202, "{\"id\":42,\"status_url\":\"/v1/finder/tasks/42\"}")
                .on("GET", "/v1/finder/tasks/42", 200, "{\"id\":42,\"status\":\"running\",\"results\":[]}")
                .on("GET", "/v1/finder/tasks/42", 200,
                        "{\"id\":42,\"status\":\"done\",\"domain\":\"example.com\",\"results\":[{\"email\":\"jane@example.com\",\"score\":90,\"source\":\"pattern\"}]}");
        QueuedRun q = client.finderTasks().create(new FinderTaskRequest("Jane", "Doe").company("Example").title("CTO"));
        assertEquals(42L, q.getId());
        assertEquals("{\"first_name\":\"Jane\",\"last_name\":\"Doe\",\"company\":\"Example\",\"title\":\"CTO\"}", server.last().bodyText());
        FinderTask t = client.finderTasks().waitUntilDone(42);
        assertEquals("jane@example.com", t.getResults().get(0).getEmail());
        assertThrows(IllegalArgumentException.class, () -> client.finderTasks().create(new FinderTaskRequest("A", "B")));
    }

    @Test
    void keylessClientSendsNoAuthorization() {
        server.on("GET", "/v1/tools/mx-lookup", 200, "{\"tool\":\"mx-lookup\",\"result\":{}}");
        MailsFitClient anon = MailsFitClient.builder().apiKey(" ").baseUrl(server.url()).allowInsecureHttp(true).build();
        anon.tools().run("mx-lookup", Map.of("q", "example.com"));
        assertNull(server.last().header("Authorization"));
        assertArrayEquals(new byte[0], server.last().body);
    }
}
