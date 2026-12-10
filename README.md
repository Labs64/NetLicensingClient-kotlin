<a href="https://netlicensing.io"><img src="https://netlicensing.io/img/netlicensing-stage-twitter.jpg" alt="Innovative License Management Solution"></a>

# [Labs64 NetLicensing](https://netlicensing.io) Client (Kotlin)

[![CI](https://github.com/Labs64/NetLicensingClient-kotlin/actions/workflows/netlicensing-kotlin-ci.yml/badge.svg)](https://github.com/Labs64/NetLicensingClient-kotlin/actions/workflows/netlicensing-kotlin-ci.yml)
[![Apache License 2.0](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)
[![Documentation](https://img.shields.io/badge/Documentation-Wiki-AB6543.svg)](https://netlicensing.io/wiki/restful-api)

A Kotlin client for the [NetLicensing RESTful API](https://netlicensing.io/wiki/restful-api). Use it to validate
licenses in your application and to manage products, licensees, licenses, bundles, tokens and notifications from
your backend. It runs on the JVM, so Java code can call it too.

## Requirements

- Java 17 or newer.
- A NetLicensing account. The public demo account (username `demo`, password `demo`) works for trying things
  out; everyone shares it, so do not store anything there you want to keep.

## Installation

The client is not on Maven Central. Download `netlicensing-client-kotlin-<version>.jar` from the
[GitHub releases](https://github.com/Labs64/NetLicensingClient-kotlin/releases), or build it and install it into
your local Maven repository:

```sh
git clone https://github.com/Labs64/NetLicensingClient-kotlin.git
cd NetLicensingClient-kotlin
mvn install
```

```xml
<dependency>
    <groupId>com.labs64.netlicensing</groupId>
    <artifactId>netlicensing-client-kotlin</artifactId>
    <version>2.6.0</version>
</dependency>
```

The client depends on `kotlin-stdlib`, Jersey 4 (`jersey-client`, `jersey-hk2`) and `jaxb-runtime` 4. With the
release jar, add these to your build yourself.

## Connecting

Each call takes a `Context` that says where to connect and how to authenticate.

```kotlin
// Your backend: vendor credentials, full access to your account.
val vendor = Context()
    .setSecurityMode(SecurityMode.BASIC_AUTHENTICATION)
    .setUsername("demo")
    .setPassword("demo")

// Your application: an API key with the role ROLE_APIKEY_LICENSEE can validate, and little else.
// Do not ship vendor credentials in an application.
val app = Context()
    .setSecurityMode(SecurityMode.APIKEY_IDENTIFICATION)
    .setApiKey("your-api-key")
```

The base URL defaults to `https://go.netlicensing.io/core/v2/rest` and the timeout to 30 seconds; change them with
`setBaseUrl` and `setTimeout(Duration)`. See [Security](https://netlicensing.io/wiki/security) for the security
modes and API key roles.

## Validating a license

```kotlin
val params = ValidationParameters().apply { productNumber = "P001" }
val result = LicenseeService.validate(app, "customer-123", params)

val valid = result.getProductModuleValidation("M001")?.get("valid")?.value == "true"
```

The result holds one entry per product module. What else an entry contains depends on the licensing model, see
[Licensing Models](https://netlicensing.io/wiki/licensing-models). Set `dryRun = true` to validate without saving
changes on the server.

### Signed responses

When the API key has a private key attached, NetLicensing signs the validation response. Give the context the
matching public key and the client rejects any response that is unsigned or whose signature does not match, with
a `BadSignatureException`:

```kotlin
app.setPublicKey(File("netlicensing-public.pem").readText())
val result = LicenseeService.validate(app, "customer-123", params) // signature checked
```

### Offline validation

Fetch a signed validation file while online, store it, and validate from it later without a connection. The
public key is required; the file is valid until `result.ttl`.

```kotlin
params.forOfflineUse = true
val file: String = ValidationService.retrieveValidationFileXml(app, "customer-123", params)
// ... store the file ...

val offline = Context().setPublicKey(File("netlicensing-public.pem").readText())
val result = ValidationService.validateOffline(offline, file)
```

See [Offline Validation](https://netlicensing.io/wiki/offline-validation).

## Managing your account

Every service is an object with `create`, `get`, `list`, `update` and `delete` where the API offers them. Lists
return a `Page` of at most 100 items; ask for further pages in the filter (`"page=1;items=100"`).

```kotlin
val product = ProductService.create(vendor, ProductImpl().apply {
    number = "P001"
    name = "My App"
    licenseeAutoCreate = true
})

ProductModuleService.create(vendor, "P001", ProductModuleImpl().apply {
    number = "M001"
    name = "Core"
    licensingModel = Constants.LicensingModel.TryAndBuy.NAME
})

val page = LicenseeService.list(vendor, "page=0;items=50")
page.content.forEach { println(it.number) }

ProductService.delete(vendor, "P001", forceCascade = true) // also deletes modules, licensees and licenses
```

| Service | Covers |
|---|---|
| `ProductService` | products, `resolveDiscount` for promo codes |
| `ProductModuleService` | product modules |
| `LicenseTemplateService` | license templates |
| `LicenseeService` | licensees, `validate`, `transfer` |
| `LicenseService` | licenses |
| `BundleService` | bundles, `obtain` |
| `TokenService` | API keys, shop tokens, customer portal links (`TokenType.ACTION`) |
| `TransactionService` | transactions, `sendOrderConfirmation` |
| `PaymentMethodService` | payment methods |
| `NotificationService` | webhooks, see [Notifications](https://netlicensing.io/wiki/notifications) |
| `LicensingModelService` | `renderPricingTable` (HTML) |
| `ReportingService` | `getReport`, see [Reporting](https://netlicensing.io/wiki/reporting) |
| `UtilityService` | license types, licensing models, currencies, countries |
| `ValidationService` | `validate`, `retrieveValidationFile`, `validateOffline` |

The [OpenAPI specification](https://netlicensing.io/NetLicensing-API/v2.x/netlicensing.yaml) lists every
endpoint, property and the role each call needs.

## Errors

Every exception the client throws extends `NetLicensingException`:

| Exception | When |
|---|---|
| `ServiceException` | NetLicensing rejected the request. `errorId` names the reason, for example `NotFoundException` (sent with HTTP 400, not 404); `statusCode` is the HTTP status. |
| `RestException` | No usable answer: connection failure, timeout, an unexpected status. |
| `MalformedArgumentsException` | A required argument is missing or empty, checked before sending. |
| `BadSignatureException` | A signed response did not verify. |
| `WrongResponseFormatException`, `ConversionException` | The response could not be read. |

```kotlin
try {
    LicenseeService.get(vendor, "customer-123")
} catch (e: ServiceException) {
    if (e.errorId == "NotFoundException") { /* create it */ } else throw e
}
```

## Demo

`NetLicensingClient-demo` walks through the main features against a live account and deletes what it created:

```sh
mvn install -DskipTests
java -jar NetLicensingClient-demo/target/netlicensing-client-demo.jar
```

It uses the demo account unless `NETLICENSING_USERNAME` and `NETLICENSING_PASSWORD` are set.

## Development

```sh
mvn verify          # ktlint, tests and the coverage gate (90% of lines)
mvn ktlint:format   # fix formatting
```

The tests need no network: they run against a local fake server. Release notes are in the
[GitHub releases](https://github.com/Labs64/NetLicensingClient-kotlin/releases).

## License

[Apache License 2.0](LICENSE)
