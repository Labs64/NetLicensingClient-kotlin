<a href="https://netlicensing.io"><img src="https://netlicensing.io/img/netlicensing-stage-twitter.jpg" alt="Labs64 NetLicensing"></a>

# NetLicensing Client for Kotlin

Official Kotlin client, built for [Labs64 NetLicensing](https://netlicensing.io).

[![CI](https://github.com/Labs64/NetLicensingClient-kotlin/actions/workflows/netlicensing-kotlin-ci.yml/badge.svg?branch=master)](https://github.com/Labs64/NetLicensingClient-kotlin/actions/workflows/netlicensing-kotlin-ci.yml)
[![Release](https://img.shields.io/github/v/release/Labs64/NetLicensingClient-kotlin)](https://github.com/Labs64/NetLicensingClient-kotlin/releases/latest)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](https://github.com/Labs64/NetLicensingClient-kotlin/blob/master/LICENSE)
[![Wiki](https://img.shields.io/badge/Documentation-Wiki-AB6543.svg)](https://netlicensing.io/wiki/)

Validate licenses in your application, and manage products, customers and licenses from your backend. Runs on Java 17 or newer, so Java code can call it too.

## Install

The client is not on Maven Central yet. Build it into your local Maven repository:

```sh
git clone --branch 2.6.0 https://github.com/Labs64/NetLicensingClient-kotlin.git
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

## Quickstart

Check whether a customer may use your product:

```kotlin
import com.labs64.netlicensing.domain.vo.Context
import com.labs64.netlicensing.domain.vo.SecurityMode
import com.labs64.netlicensing.domain.vo.ValidationParameters
import com.labs64.netlicensing.service.LicenseeService

fun main() {
    val context = Context()
        .setSecurityMode(SecurityMode.APIKEY_IDENTIFICATION)
        .setApiKey("YOUR_API_KEY")

    val parameters = ValidationParameters().apply { productNumber = "P001" }
    val result = LicenseeService.validate(context, "customer-42", parameters)

    val licensed = result.getProductModuleValidation("M001")?.get("valid")?.value == "true"
    println("licensed: $licensed")
}
```

Replace `YOUR_API_KEY` with an [API key](https://netlicensing.io/wiki/security) (use the role `ROLE_APIKEY_LICENSEE` in software you ship), `P001` with your product number and `M001` with your product module number. `customer-42` is your own ID for the customer.

## Documentation

| Read | For |
|---|---|
| [Licensing models](https://netlicensing.io/wiki/licensing-models) | Try & Buy, Subscription, Floating, Node-Locked and more |
| [Security](https://netlicensing.io/wiki/security) | API keys and roles |
| [Offline validation](https://netlicensing.io/wiki/offline-license-validation) | keep licensing without a connection |
| [REST API](https://netlicensing.io/wiki/restful-api) | every operation and field |
| [Demo app](https://github.com/Labs64/NetLicensingClient-kotlin/tree/master/NetLicensingClient-demo) | a walk through the main features |

Found a bug or missing something? [Open an issue](https://github.com/Labs64/NetLicensingClient-kotlin/issues). Pull requests are welcome.

## License

[Apache License 2.0](https://github.com/Labs64/NetLicensingClient-kotlin/blob/master/LICENSE)
