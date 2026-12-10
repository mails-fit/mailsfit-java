<p align="center">
  <a href="https://mails.fit"><img src="https://raw.githubusercontent.com/mails-fit/mailsfit-java/main/assets/logo.png" width="96" height="96" alt="mails.fit logo"></a>
</p>

# mails.fit Java SDK – Email Verification API client

[![Maven Central](https://img.shields.io/maven-central/v/fit.mails/mailsfit)](https://central.sonatype.com/artifact/fit.mails/mailsfit)
[![javadoc](https://javadoc.io/badge2/fit.mails/mailsfit/javadoc.svg)](https://javadoc.io/doc/fit.mails/mailsfit)
[![Java 11+](https://img.shields.io/badge/java-11%2B-blue)](https://openjdk.org/)
[![CI](https://github.com/mails-fit/mailsfit-java/actions/workflows/ci.yml/badge.svg)](https://github.com/mails-fit/mailsfit-java/actions/workflows/ci.yml)
[![License: MIT](https://img.shields.io/badge/license-MIT-blue.svg)](https://github.com/mails-fit/mailsfit-java/blob/main/LICENSE)

The official Java client for the [mails.fit](https://mails.fit) email verification API. Verify
email addresses in real time or clean whole email lists in bulk: every address gets an SMTP
mailbox check plus catch-all, disposable, role-account and typo detection. The same client finds
email addresses with the email finder and domain search, runs DNS, SPF, DKIM, DMARC and blacklist
checks, watches your IPs and domains on blocklists, runs inbox placement tests, and verifies signed
webhooks. mails.fit also runs an MCP server, so AI assistants can verify email addresses too.

Java 11+, works from Kotlin, one dependency (Jackson), sync and `CompletableFuture` async methods,
typed errors and automatic retries.

## Why mails.fit

- **Clear verdicts.** Each address comes back `deliverable`, `risky`, `undeliverable` or `unknown`,
  with a reason, a 0–100 score, disposable / role / free / catch-all flags and a typo suggestion.
  See what is checked on [mails.fit](https://mails.fit).
- **Bulk email list cleaning.** Send addresses or upload a CSV/XLSX file, get a webhook when the
  list is done, download only the rows you want, and re-verify the list every 7 or 30 days.
- **Find and check, not just verify.** Email finder, domain search, domain enrichment, DNS / SPF /
  DKIM / DMARC / blacklist / spam-trap tools, blacklist monitors and inbox placement tests share
  one API key.
- **Start free.** Every account starts with 100 free credits, no credit card needed; pack credits
  never expire. See [pricing](https://mails.fit/pricing).
- **Documented API.** Guides at [mails.fit/docs](https://mails.fit/docs) and the full REST
  reference at [mails.fit/docs/api](https://mails.fit/docs/api).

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

Create an API key in the [mails.fit dashboard](https://mails.fit) and export it as
`MAILSFIT_API_KEY`.

## Quickstart

```java
import fit.mails.MailsFitClient;
import fit.mails.model.Verification;

MailsFitClient client = new MailsFitClient(); // reads MAILSFIT_API_KEY

Verification v = client.verify("jane@example.com");
System.out.println(v.getStatus() + " " + v.getReason() + " " + v.getScore()); // deliverable accepted 95
```

Every call also has an async form returning `CompletableFuture`:

```java
client.verifyAsync("jane@example.com").thenAccept(r -> System.out.println(r.getStatus()));
```

### Kotlin

```kotlin
import fit.mails.MailsFitClient
import kotlinx.coroutines.future.await

val client = MailsFitClient(System.getenv("MAILSFIT_API_KEY"))

val result = client.verify("jane@example.com")
println("${result.email}: ${result.status} (${result.score})")

// With coroutines (kotlinx-coroutines-jdk8):
suspend fun check(email: String) = client.verifyAsync(email).await()
```

## Features

### Verify email addresses

`verify` waits for the final result, polling if the SMTP check takes a while. `verifyBatch` checks
up to 100 addresses in one call.

```java
Verification r = client.verify("jane@gmial.com");
if (r.getSuggestion() != null) System.out.println("Did you mean " + r.getSuggestion() + "?");
System.out.println(r.getDisposable() + " " + r.getRole() + " " + r.getFree() + " " + r.getCatchAll());

BatchVerification batch = client.verifyBatch(List.of("a@example.com", "b@example.com"));
long balance = client.credits().getBalance();
```

### Bulk email list cleaning

Create a list from addresses or upload a CSV/XLSX file, wait for it, then download the results as
CSV, filtered to the rows you want.

```java
EmailList list = client.lists().create(List.of("a@example.com", "b@example.com"), "Leads");
// or: client.lists().upload(Path.of("leads.csv"), new ListUploadOptions().name("Leads").emailColumn("Email"));
EmailList done = client.lists().waitUntilDone(list.getId());
client.lists().downloadTo(done.getId(), "deliverable", Path.of("deliverable.csv"));

// Re-verify the list every 30 days and get "list.monitor_changed" events.
client.lists().setMonitor(done.getId(), 30);
```

### Email finder

Find a person's work address from their name and a domain (or a company name). The run is queued;
poll it with `tools().getRun`, or use finder tasks with a wait helper.

```java
QueuedRun run = client.tools().emailFinder("Jane", "Doe", "example.com");
JsonNode found = client.tools().getRun(run.getId());

QueuedRun task = client.finderTasks().create(new FinderTaskRequest("Jane", "Doe").company("Example Inc"));
FinderTask result = client.finderTasks().waitUntilDone(task.getId());
for (FinderResult f : result.getResults()) {
    System.out.println(f.getEmail() + " " + f.getStatus() + " " + f.getScore());
}
```

### Domain search

```java
QueuedRun search = client.tools().domainSearch("example.com");
JsonNode addresses = client.tools().getRun(search.getId());
```

### DNS, SPF, DKIM, DMARC and blacklist checks

Seven public tools need no API key and use no credits (they are rate-limited per client IP):
`mx-lookup`, `dns-lookup`, `spf-checker`, `dkim-checker`, `dmarc-checker`, `blacklist-checker`
and `spam-trap-checker`.

```java
ToolResult spf = client.tools().run("spf-checker", Map.of("q", "example.com"));
ToolResult dkim = client.tools().run("dkim-checker", Map.of("q", "example.com", "selector", "google"));
ToolResult listed = client.tools().run("blacklist-checker", Map.of("q", "203.0.113.7"));
SpamTrapResult trap = client.tools().spamTrapChecker("info@example.com");
System.out.println(spf.getResult() + " " + trap.getRisk());
```

### Webhooks and signature verification

Subscribe a URL to an event (`LIST_COMPLETED`, `VERIFY_COMPLETED`, `MONITOR_CHANGED`,
`LIST_MONITOR_CHANGED`):

```java
Hook hook = client.hooks().subscribe("https://example.com/hooks/mailsfit", HookEvent.LIST_COMPLETED);
```

Deliveries (account webhooks and REST hooks) carry `X-Mailsfit-Timestamp` and
`X-Mailsfit-Signature: sha256=<hex HMAC-SHA256 of "{timestamp}.{body}">`. Check them against the
raw request body, before parsing it:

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

### Blacklist monitors

Watch an IP or domain on public blocklists and get `monitor.changed` events when it is listed or
delisted.

```java
BlacklistMonitor monitor = client.monitors().create("example.com");
MonitorDetail detail = client.monitors().get(monitor.getId()); // getChecks(): the last 50 checks
client.monitors().verify(monitor.getId()); // prove domain ownership via the TXT record in getVerifyRecord()
```

### Inbox placement tests

See whether your message lands in the inbox, a tab or spam at the major mailbox providers.

```java
PlacementTest test = client.placementTests().create();
// Send your message to every address in test.getSeeds() with test.getToken() in the subject or body, then:
client.placementTests().markSent(test.getId());
PlacementTest report = client.placementTests().get(test.getId()); // status "done", score and per-seed folder
```

### Domain enrichment

```java
Enrichment info = client.enrich("example.com"); // company, website and mail setup of a domain
```

## Errors, retries and idempotency

All errors extend `MailsFitException` (unchecked). API error responses are `ApiException`
subclasses carrying `getStatus()`, `getCode()`, `getMessage()` and `getRequestId()`:

| Status | Exception |
|---|---|
| 401 | `AuthenticationException` |
| 402 | `InsufficientCreditsException` |
| 403 | `PermissionException` |
| 404 | `NotFoundException` |
| 400, 422 | `ValidationException` |
| 429 | `RateLimitException` (`getRetryAfter()`) |
| others | `ApiException` |

Connection failures are plain `MailsFitException`. Request timeouts and polling helpers that give
up (`verify` on a pending check, `waitUntilDone`) throw `MailsFitTimeoutException`; the work may
still finish, so fetch it again by id later.

```java
try {
    client.verify("jane@example.com");
} catch (InsufficientCreditsException e) {
    // top up at https://mails.fit/pricing
} catch (ApiException e) {
    System.err.println(e.getStatus() + " " + e.getCode() + ": " + e.getMessage());
}
```

Retries use exponential backoff with jitter (capped at 8 s) for 429 and 503, honoring
`Retry-After`; a `Retry-After` longer than 60 s is returned as `RateLimitException` instead of
blocking. `verify`, `verifyBatch` and list creation send a random `Idempotency-Key` per call,
reused by that call's retries, so a retry never charges twice; pass your own to dedupe across
processes: `client.verify(email, new VerifyOptions().idempotencyKey("order-42"))`.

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

The API key is only sent in the `Authorization` header and never logged. List uploads are buffered
in memory (the API caps files at 50 MB).

## API coverage

| Area | Methods |
|---|---|
| Verify | `verify`, `verifyNoWait`, `verifyBatch` (up to 100), `getVerification`, `credits` |
| Lists | `lists().create`, `upload`, `list`, `get`, `waitUntilDone`, `download`, `downloadTo`, `getMonitor`, `setMonitor`, `deleteMonitor` |
| REST hooks | `hooks().subscribe`, `unsubscribe`; `Webhooks.verifyWebhookSignature` |
| Blacklist monitors | `monitors().list`, `create`, `get`, `delete`, `verify` |
| Enrich | `enrich(domain)`, `enrich(domain, email)` |
| Placement tests | `placementTests().list`, `create`, `get`, `markSent` |
| Tools | `tools().run`, `spamTrapChecker`, `emailFinder`, `domainSearch`, `getRun` |
| Finder tasks | `finderTasks().create`, `get`, `waitUntilDone` |

Model classes live in `fit.mails.model`; an example program is in
[`examples/Quickstart.java`](examples/Quickstart.java).

## Use mails.fit from AI assistants (MCP)

mails.fit runs a hosted MCP server at `https://mcp.mails.fit/mcp`. Connect Claude, Cursor or any
other MCP client with your API key and the assistant can verify an address or a whole list, check a
domain's DNS and blacklist status, and find email addresses. Setup:
[mails.fit/docs/mcp](https://mails.fit/docs/mcp).

## Other SDKs

| Language | Package | Repository |
|---|---|---|
| Node.js | [`mailsfit`](https://www.npmjs.com/package/mailsfit) | [mails-fit/mailsfit-node](https://github.com/mails-fit/mailsfit-node) |
| Python | [`mailsfit`](https://pypi.org/project/mailsfit/) | [mails-fit/mailsfit-python](https://github.com/mails-fit/mailsfit-python) |
| Go | [`github.com/mails-fit/mailsfit-go`](https://pkg.go.dev/github.com/mails-fit/mailsfit-go) | [mails-fit/mailsfit-go](https://github.com/mails-fit/mailsfit-go) |
| Java | [`fit.mails:mailsfit`](https://central.sonatype.com/artifact/fit.mails/mailsfit) | [mails-fit/mailsfit-java](https://github.com/mails-fit/mailsfit-java) |
| .NET | [`MailsFit`](https://www.nuget.org/packages/MailsFit) | [mails-fit/mailsfit-dotnet](https://github.com/mails-fit/mailsfit-dotnet) |
| PHP | [`mailsfit/mailsfit`](https://packagist.org/packages/mailsfit/mailsfit) | [mails-fit/mailsfit-php](https://github.com/mails-fit/mailsfit-php) |
| Ruby | [`mailsfit`](https://rubygems.org/gems/mailsfit) | [mails-fit/mailsfit-ruby](https://github.com/mails-fit/mailsfit-ruby) |
| Rust | [`mailsfit`](https://crates.io/crates/mailsfit) | [mails-fit/mailsfit-rust](https://github.com/mails-fit/mailsfit-rust) |
| Swift | [`MailsFit`](https://swiftpackageindex.com/mails-fit/mailsfit-swift) | [mails-fit/mailsfit-swift](https://github.com/mails-fit/mailsfit-swift) |
| Dart | [`mailsfit`](https://pub.dev/packages/mailsfit) | [mails-fit/mailsfit-dart](https://github.com/mails-fit/mailsfit-dart) |

## Support

- Documentation: [mails.fit/docs](https://mails.fit/docs) · API reference: [mails.fit/docs/api](https://mails.fit/docs/api)
- Email: [support@mails.fit](mailto:support@mails.fit)
- Service status: [status.mails.fit](https://status.mails.fit)
- Bugs and feature requests: [GitHub issues](https://github.com/mails-fit/mailsfit-java/issues)

## License

MIT © mails.fit. See [LICENSE](https://github.com/mails-fit/mailsfit-java/blob/main/LICENSE).
