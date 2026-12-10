---
name: build-and-test
description: Use when building or testing the NetLicensing Kotlin client (NetLicensingClient-kotlin) - toolchain, commands, JDK versions and what needs permission.
---

# Build and test: NetLicensing Kotlin client

## Toolchain

- JDK 17, 21 or 25 and Maven 3.9 or newer. The enforcer plugin fails the build on older versions.
- Kotlin, ktlint and the JAXB code generator come through Maven; nothing else needs installing.
- `NetLicensingClient` is the library, `NetLicensingClient-demo` the demo (not installed or deployed).

## Commands

Run from the repository root, as CI does (`.github/workflows/netlicensing-kotlin-ci.yml`):

    mvn verify                                   # ktlint, tests, coverage gate (90% of lines)
    mvn ktlint:format                            # fix formatting
    mvn -pl NetLicensingClient test -Dtest=ValidationTest
    JAVA_HOME=$(/usr/libexec/java_home -v 17) mvn verify     # another JDK (macOS)

- The response classes (`com.labs64.netlicensing.schema.context`) are generated from
  `src/main/resources/schema/netlicensing-context-2.1.xsd` with `nlic-schema-bindings.xjb`. The bindings put the
  context namespace under the prefix `ns2`, as NetLicensing writes it: a parsed validation file only verifies
  again after writing it back because of that.
- The coverage report is `NetLicensingClient/target/site/jacoco/index.html`; generated classes are excluded.
- The tests need no network: `support/FakeServer.kt` runs the JDK HTTP server, records each request and answers
  with queued responses (status, body, content type, delay). Signed responses are signed in the test with a key
  pair made at run time (`support/Signer.kt`); there is no private key in the repository.
  `src/test/resources/signature/validation-signed.xml` is a real file signed by NetLicensing, with its public key.

## Ask first

- The demo (`java -jar NetLicensingClient-demo/target/netlicensing-client-demo.jar`) creates and deletes products,
  licensees, bundles, notifications and tokens on the shared public demo account; CI runs it too. Say so before
  running it; see the data-checks skill.
- The release workflow (`netlicensing-kotlin-release.yml`) creates a tag and a public GitHub release.
