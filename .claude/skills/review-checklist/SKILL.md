---
name: review-checklist
description: Use when reviewing a change to the NetLicensing Kotlin client (NetLicensingClient-kotlin) - lists its risk areas, compatibility promises and recurring defects to check in every review.
---

# Review checklist: NetLicensing Kotlin client

The source of truth for the API is the OpenAPI spec:
https://netlicensing.io/NetLicensing-API/v2.x/netlicensing.yaml. Check names, paths, enum values, roles and error
ids against it, not against memory or another client.

## Security model

- `Context` security mode decides the credentials: `BASIC_AUTHENTICATION` (vendor username and password, full
  access), `APIKEY_IDENTIFICATION` (user `apiKey`, the key as password) or `ANONYMOUS_IDENTIFICATION` (none).
  A missing mode or missing credentials fail with `MalformedArgumentsException` before anything is sent.
- The Jersey `Client` is shared (`RestProviderJersey` companion): credentials, `Accept` and timeouts are set per
  request, never on the client.
- Signatures: NetLicensing signs only XML validation responses, and only for an API key with a `privateKey`.
  `ValidationService.validate` checks them when the context has a public key and uses API key identification;
  `validateOffline` requires a public key. A change that widens or narrows this scope is a security decision.
- `SignatureUtils` uses the JDK XML-DSig with secure validation off, because that mode refuses RSA-SHA1, which
  NetLicensing uses. It enforces the rules itself instead: one `Signature`, child of the root; one `Reference`
  with `URI=""`; only enveloped and C14N transforms; RSA signature methods only (an HMAC keyed with the public
  key text would otherwise verify); SHA digests; the context key only (`KeySelector.singletonKeySelector`).
  Keep all of them.
- `XmlUtils` parses with DOCTYPE disallowed and no external entities. Every XML parse goes through it.
- Never commit private keys or real API keys.

## Compatibility promises

- Java 17 or newer; Jakarta namespaces (Jersey 4, JAXB 4). The package stays `com.labs64.netlicensing`, the same
  as the Java client: do not put both on one classpath.
- Services are Kotlin objects with `@JvmStatic` methods taking the `Context` first, so Java can call them as
  static methods. New API follows that.
- Lists return `Page` (at most 100 items). Single entities return the entity, never null; a missing entity is a
  `ServiceException`.
- Every exception extends `NetLicensingException`. Network errors and unreadable answers become `RestException`
  or `WrongResponseFormatException`; nothing else may escape.
- Any change a caller can observe goes into the GitHub release notes under "Behaviour change".

## API contracts that are easy to get wrong

- A missing entity is HTTP 400 with `NotFoundException`, not 404. Some errors are HTML (pricing table): no error id.
- Every unknown form field becomes a custom property on the server: a typo in a property name is stored silently,
  and a read-only property sent back (license `price`, `currency`) is refused. Entities send only what was set:
  boolean defaults are null, not false, so an update does not reset them.
- There is no `vendorNumber` request parameter: the server stores it as a custom property of the entity, and a GET
  with it answers 403 (checked live). `Context.setVendorNumber` is deprecated and sends nothing.
- Bundles and notifications have no `forceCascade`; transactions cannot be deleted.
- `sendOrderConfirmation` sends a real e-mail: never call it in tests or the demo.
- Unknown enum values from the server (new transaction sources, statuses) must not fail a whole list:
  converters use `parseValueSafe`.

## Release

- The version is in the three `pom.xml` files (sent in the User-Agent through the jar manifest).
- Releases: bump the version on master, then run `netlicensing-kotlin-release.yml` by hand; it builds, creates the
  tag and a GitHub release with the jars and generated notes. Edit the notes into "New", "Fixed",
  "Behaviour change". No CHANGELOG.md. The client is not on Maven Central.

## Recurring defects

- A lazy getter that assigns through its own setter marks the property as changed (`ProductImpl.productDiscounts`
  sent an empty discount list and wiped discounts on every update).
- `HashMap` where the order reaches the wire or a test: use `LinkedHashMap` (validation parameters are numbered
  in insertion order).
- Dates go out as ISO 8601 UTC (`DateUtils.printDate`), never `Date.toString()`.
