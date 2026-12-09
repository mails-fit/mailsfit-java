# Contributing

1. Java 11 or newer and Maven 3.9+.
2. `mvn verify` compiles with `-Xlint:all -Werror` and runs the tests against a local mock server (no network).
3. Keep the only runtime dependency Jackson. Add a test for every behaviour change.
4. Bump `version` in `pom.xml` and `MailsFitClient.VERSION` together, and add a `CHANGELOG.md` entry.

Releases are cut by pushing a `v*` tag; `release.yml` signs and publishes to Maven Central.
Report security issues privately through https://mails.fit rather than in a public issue.
