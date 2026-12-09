package fit.mails;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class WebhooksTest {
    private static final String BODY = "{\"event\":\"list.completed\",\"list_id\":\"k3v9q2mx\"}";
    private static final String SECRET = "whsec_test_secret";
    // Independently computed: HMAC-SHA256("whsec_test_secret", "1700000000." + BODY).
    private static final String VECTOR = "sha256=4467ffd76cfc55c6c95a14385ffe748d754ecf66bd526a620ab6815e5ffaf2e6";

    @Test
    void signMatchesServerVector() {
        assertEquals(VECTOR, Webhooks.sign(BODY.getBytes(StandardCharsets.UTF_8), 1700000000L, SECRET));
        // Same reference as the server's own test: key "Jefe", payload "0." + RFC 4231 case 2 data.
        assertEquals("sha256=37f471929915ccd2cbbe79feb84ffcff4f2bb25e15fc41c2506687331ae179cc",
                Webhooks.sign("what do ya want for nothing?".getBytes(StandardCharsets.UTF_8), 0, "Jefe"));
    }

    @Test
    void verifiesVectorWithinTolerance() {
        Duration sinceVector = Duration.ofSeconds(Instant.now().getEpochSecond() - 1700000000L + 60);
        assertTrue(Webhooks.verifyWebhookSignature(BODY.getBytes(StandardCharsets.UTF_8), VECTOR, SECRET, "1700000000", sinceVector));
    }

    @Test
    void rejectsOldTimestampTamperingAndBadInput() {
        assertFalse(Webhooks.verifyWebhookSignature(BODY, VECTOR, SECRET, "1700000000"), "too old for the default tolerance");
        String now = String.valueOf(Instant.now().getEpochSecond());
        String sig = Webhooks.sign(BODY.getBytes(StandardCharsets.UTF_8), Long.parseLong(now), SECRET);
        assertTrue(Webhooks.verifyWebhookSignature(BODY, sig, SECRET, now));
        assertFalse(Webhooks.verifyWebhookSignature(BODY + " ", sig, SECRET, now), "body changed");
        assertFalse(Webhooks.verifyWebhookSignature(BODY, sig, "other", now), "wrong secret");
        assertFalse(Webhooks.verifyWebhookSignature(BODY, sig, SECRET, "abc"), "bad timestamp");
        assertFalse(Webhooks.verifyWebhookSignature(BODY, null, SECRET, now), "missing header");
    }
}
