package fit.mails;

import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Checks webhook and REST hook deliveries. mails.fit sends {@code X-Mailsfit-Timestamp} (unix
 * seconds) and {@code X-Mailsfit-Signature: sha256=<hex HMAC-SHA256 of "{timestamp}.{body}">}
 * keyed with your account's signing secret.
 */
public final class Webhooks {
    /** Deliveries whose timestamp is further than this from now are refused by default, against replays. */
    public static final Duration DEFAULT_TOLERANCE = Duration.ofMinutes(5);

    private Webhooks() {}

    /**
     * Verifies a delivery, refusing timestamps more than 5 minutes from now.
     *
     * @param payload raw request body, exactly as received (UTF-8)
     * @param signature value of {@code X-Mailsfit-Signature}
     * @param secret your signing secret
     * @param timestamp value of {@code X-Mailsfit-Timestamp}
     * @return true when the signature matches and the timestamp is recent
     */
    public static boolean verifyWebhookSignature(String payload, String signature, String secret, String timestamp) {
        return verifyWebhookSignature(payload == null ? null : payload.getBytes(StandardCharsets.UTF_8), signature, secret, timestamp,
                DEFAULT_TOLERANCE);
    }

    /**
     * Verifies a delivery.
     *
     * @param payload raw request body bytes, exactly as received
     * @param signature value of {@code X-Mailsfit-Signature}
     * @param secret your signing secret
     * @param timestamp value of {@code X-Mailsfit-Timestamp}
     * @param tolerance accepted distance between the timestamp and now
     * @return true when the signature matches and the timestamp is within tolerance
     */
    public static boolean verifyWebhookSignature(byte[] payload, String signature, String secret, String timestamp, Duration tolerance) {
        Objects.requireNonNull(tolerance, "tolerance");
        if (payload == null || signature == null || timestamp == null || secret == null || secret.isEmpty()) {
            return false;
        }
        long ts;
        try {
            ts = Long.parseLong(timestamp.trim());
        } catch (NumberFormatException e) {
            return false;
        }
        if (Math.abs(Instant.now().getEpochSecond() - ts) > tolerance.getSeconds()) {
            return false;
        }
        String expected = sign(payload, ts, secret);
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.US_ASCII), signature.trim().getBytes(StandardCharsets.US_ASCII));
    }

    /**
     * Computes the signature header value for a payload, as mails.fit does.
     *
     * @param payload raw body bytes
     * @param timestamp unix seconds
     * @param secret signing secret
     * @return {@code sha256=<hex>}
     */
    public static String sign(byte[] payload, long timestamp, String secret) {
        Objects.requireNonNull(payload, "payload");
        Objects.requireNonNull(secret, "secret");
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            mac.update((timestamp + ".").getBytes(StandardCharsets.US_ASCII));
            byte[] digest = mac.doFinal(payload);
            StringBuilder hex = new StringBuilder("sha256=");
            for (byte b : digest) {
                hex.append(Character.forDigit((b >> 4) & 0xf, 16)).append(Character.forDigit(b & 0xf, 16));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            // HmacSHA256 is mandatory on every Java platform and accepts keys of any length.
            throw new IllegalStateException(e);
        }
    }
}
