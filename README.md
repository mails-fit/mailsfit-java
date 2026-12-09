# mails.fit Java SDK

Official Java client for the [mails.fit](https://mails.fit) email verification API. Java 11+, works from Kotlin, one dependency (Jackson). Full API guides: https://mails.fit/docs

## Install

Maven:

```xml
<dependency>
  <groupId>fit.mails</groupId>
  <artifactId>mailsfit</artifactId>
  <version>0.1.0</version>
</dependency>
```

Gradle:

```kotlin
implementation("fit.mails:mailsfit:0.1.0")
```

## Quickstart

```java
import fit.mails.MailsFitClient;
import fit.mails.model.EmailList;
import fit.mails.model.Verification;
import java.util.List;

MailsFitClient client = new MailsFitClient(); // reads MAILSFIT_API_KEY

// One address. Waits for the result, polling if the check takes longer than the server wait.
Verification v = client.verify("jane@example.com");
System.out.println(v.getStatus() + " " + v.getReason() + " " + v.getScore());

// A list. Processing runs in the background; waitUntilDone polls until done or failed.
EmailList list = client.lists().create(List.of("jane@example.com", "joe@example.org"), "Leads");
EmailList done = client.lists().waitUntilDone(list.getId());
client.lists().downloadTo(done.getId(), "deliverable", java.nio.file.Path.of("deliverable.csv"));
```

Every call also has an async form returning `CompletableFuture`:

```java
client.verifyAsync("jane@example.com").thenAccept(r -> System.out.println(r.getStatus()));
```

### Kotlin

```kotlin
import fit.mails.MailsFitClient
import fit.mails.HookEvent
import kotlinx.coroutines.future.await

val client = MailsFitClient(System.getenv("MAILSFIT_API_KEY"))

val result = client.verify("jane@example.com")
println("${result.email}: ${result.status} (${result.score})")

// With coroutines (kotlinx-coroutines-jdk8):
suspend fun check(email: String) = client.verifyAsync(email).await()

client.hooks().subscribe("https://hooks.example.com/mailsfit", HookEvent.LIST_COMPLETED)
```

## Verifying webhook signatures

Deliveries (account webhooks and REST hooks) carry `X-Mailsfit-Timestamp` and `X-Mailsfit-Signature: sha256=<hex HMAC-SHA256 of "{timestamp}.{body}">`. Check them against the raw request body, before parsing it:

```java
import fit.mails.Webhooks;

boolean ok = Webhooks.verifyWebhookSignature(
    rawBody,                                    // String or byte[], exactly as received
    request.getHeader("X-Mailsfit-Signature"),
    System.getenv("MAILSFIT_WEBHOOK_SECRET"),
    request.getHeader("X-Mailsfit-Timestamp")); // rejects timestamps more than 5 minutes off; pass a Duration to change
if (!ok) {
    response.setStatus(401);
    return;
}
```

## Error handling

All errors extend `MailsFitException` (unchecked). API error responses are `ApiException` subclasses carrying `getStatus()`, `getCode()`, `getMessage()` and `getRequestId()`:

| Status | Exception |
|---|---|
| 401 | `AuthenticationException` |
| 402 | `InsufficientCreditsException` |
| 403 | `PermissionException` |
| 404 | `NotFoundException` |
| 400, 422 | `ValidationException` |
| 429 | `RateLimitException` (`getRetryAfter()`) |
| others | `ApiException` |

Connection failures are plain `MailsFitException`. Request timeouts and polling helpers that give up (`verify` on a pending check, `waitUntilDone`) throw `MailsFitTimeoutException`; the work may still finish, so fetch it again by id later.

```java
try {
    client.verify("jane@example.com");
} catch (InsufficientCreditsException e) {
    // add credits
} catch (ApiException e) {
    System.err.println(e.getStatus() + " " + e.getCode() + ": " + e.getMessage());
}
```

## Configuration

```java
MailsFitClient client = MailsFitClient.builder()
    .apiKey("mf_live_...")                 // default: MAILSFIT_API_KEY
    .baseUrl("https://api.mails.fit")      // https only, unless allowInsecureHttp(true)
    .timeout(Duration.ofSeconds(30))       // per request
    .maxRetries(2)                         // 429 and 503 (honouring Retry-After), failed GET connections
    .pollInterval(Duration.ofSeconds(2))   // verify / waitUntilDone polling
    .httpClient(HttpClient.newHttpClient()) // optional: proxy, executor, TLS settings
    .build();
```

Retries use exponential backoff with jitter (capped at 8 s); a `Retry-After` longer than 60 s is returned as `RateLimitException` instead of blocking. `verify`, `verifyBatch` and list creation send a random `Idempotency-Key` per call, reused by that call's retries, so a retry never charges twice; pass your own to dedupe across processes: `client.verify(email, new VerifyOptions().idempotencyKey("order-42"))`. The API key is only sent in the `Authorization` header and never logged.

## API coverage

| Area | Methods |
|---|---|
| Verify | `verify`, `verifyNoWait`, `verifyBatch` (up to 100), `getVerification`, `credits` |
| Lists | `lists().create`, `upload` (CSV/XLSX; buffered in memory, the API caps files at 50 MB), `list`, `get`, `waitUntilDone`, `download`, `downloadTo`, `getMonitor`, `setMonitor`, `deleteMonitor` |
| REST hooks | `hooks().subscribe`, `unsubscribe`; `Webhooks.verifyWebhookSignature` |
| Blocklist monitors | `monitors().list`, `create`, `get`, `delete`, `verify` |
| Enrich | `enrich(domain)`, `enrich(domain, email)` |
| Placement tests | `placementTests().list`, `create`, `get`, `markSent` |
| Tools | `tools().run`, `spamTrapChecker`, `emailFinder`, `domainSearch`, `getRun` |
| Finder tasks | `finderTasks().create`, `get`, `waitUntilDone` |

An example program is in [`examples/Quickstart.java`](examples/Quickstart.java).

## License

MIT © mails.fit
