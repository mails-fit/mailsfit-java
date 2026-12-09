import fit.mails.ApiException;
import fit.mails.MailsFitClient;
import fit.mails.Webhooks;
import fit.mails.model.EmailList;
import fit.mails.model.Verification;
import java.util.List;

/**
 * Run with a real key:
 *   mvn -q package -DskipTests dependency:build-classpath -Dmdep.outputFile=cp.txt
 *   MAILSFIT_API_KEY=mf_live_... java -cp "target/mailsfit-0.1.0.jar:$(cat cp.txt)" examples/Quickstart.java jane@example.com
 */
public class Quickstart {
    public static void main(String[] args) {
        String email = args.length > 0 ? args[0] : "jane@example.com";
        MailsFitClient client = new MailsFitClient();
        try {
            System.out.println("Credits: " + client.credits().getBalance());

            Verification v = client.verify(email);
            System.out.println(v.getEmail() + ": " + v.getStatus() + " (" + v.getReason() + ", score " + v.getScore() + ")");

            EmailList list = client.lists().create(List.of(email), "SDK quickstart");
            EmailList done = client.lists().waitUntilDone(list.getId());
            System.out.println("List " + done.getId() + " " + done.getStatus());

            String body = "{\"event\":\"list.completed\"}";
            String ts = String.valueOf(System.currentTimeMillis() / 1000);
            String sig = Webhooks.sign(body.getBytes(java.nio.charset.StandardCharsets.UTF_8), Long.parseLong(ts), "secret");
            System.out.println("Webhook signature valid: " + Webhooks.verifyWebhookSignature(body, sig, "secret", ts));
        } catch (ApiException e) {
            System.err.println("API error " + e.getStatus() + " " + e.getCode() + ": " + e.getMessage());
            System.exit(1);
        }
    }
}
