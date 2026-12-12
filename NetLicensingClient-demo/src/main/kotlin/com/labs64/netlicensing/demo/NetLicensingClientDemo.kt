package com.labs64.netlicensing.demo

import com.labs64.netlicensing.domain.Constants
import com.labs64.netlicensing.domain.entity.impl.BundleImpl
import com.labs64.netlicensing.domain.entity.impl.LicenseImpl
import com.labs64.netlicensing.domain.entity.impl.LicenseTemplateImpl
import com.labs64.netlicensing.domain.entity.impl.LicenseeImpl
import com.labs64.netlicensing.domain.entity.impl.NotificationImpl
import com.labs64.netlicensing.domain.entity.impl.ProductImpl
import com.labs64.netlicensing.domain.entity.impl.ProductModuleImpl
import com.labs64.netlicensing.domain.entity.impl.TokenImpl
import com.labs64.netlicensing.domain.vo.Context
import com.labs64.netlicensing.domain.vo.Currency
import com.labs64.netlicensing.domain.vo.LicenseType
import com.labs64.netlicensing.domain.vo.NotificationEvent
import com.labs64.netlicensing.domain.vo.SecurityMode
import com.labs64.netlicensing.domain.vo.TokenType
import com.labs64.netlicensing.domain.vo.ValidationParameters
import com.labs64.netlicensing.exception.NetLicensingException
import com.labs64.netlicensing.exception.RestException
import com.labs64.netlicensing.exception.ServiceException
import com.labs64.netlicensing.service.BundleService
import com.labs64.netlicensing.service.LicenseService
import com.labs64.netlicensing.service.LicenseTemplateService
import com.labs64.netlicensing.service.LicenseeService
import com.labs64.netlicensing.service.NotificationService
import com.labs64.netlicensing.service.PaymentMethodService
import com.labs64.netlicensing.service.ProductModuleService
import com.labs64.netlicensing.service.ProductService
import com.labs64.netlicensing.service.TokenService
import com.labs64.netlicensing.service.TransactionService
import com.labs64.netlicensing.service.UtilityService
import com.labs64.netlicensing.service.ValidationService
import java.math.BigDecimal
import java.security.KeyPairGenerator
import java.util.Base64
import java.util.UUID
import kotlin.system.exitProcess

/**
 * Walks through the main features of the client against a NetLicensing account and deletes what it created.
 *
 * Credentials come from the environment variables `NETLICENSING_USERNAME` and `NETLICENSING_PASSWORD`; without
 * them the demo uses the public demo account (demo/demo), which everyone shares. Exits with status 1 on failure.
 */
fun main() {
    val context =
        Context()
            .setSecurityMode(SecurityMode.BASIC_AUTHENTICATION)
            .setUsername(System.getenv("NETLICENSING_USERNAME") ?: "demo")
            .setPassword(System.getenv("NETLICENSING_PASSWORD") ?: "demo")
    System.getenv("NETLICENSING_BASE_URL")?.let { context.setBaseUrl(it) }

    val demo = Demo(context)
    val ok =
        try {
            demo.run()
            true
        } catch (e: NetLicensingException) {
            println("FAILED: ${e.javaClass.simpleName}: ${e.message}")
            false
        } finally {
            demo.cleanUp()
        }
    exitProcess(if (ok) 0 else 1)
}

private class Demo(
    private val context: Context,
) {
    private val suffix =
        UUID
            .randomUUID()
            .toString()
            .substring(0, 8)
            .uppercase()
    private val productNumber = "DEMO-P-$suffix"
    private val moduleNumber = "DEMO-M-$suffix"
    private val templateNumber = "DEMO-T-$suffix"
    private val licenseeNumber = "DEMO-L-$suffix"
    private val bundleLicenseeNumber = "DEMO-L2-$suffix"
    private val bundleNumber = "DEMO-B-$suffix"
    private val notificationNumber = "DEMO-N-$suffix"
    private val tokenNumbers = mutableListOf<String>()

    fun run() {
        section("Reference data")
        println("License types:    ${UtilityService.listLicenseTypes(context).content}")
        println("Licensing models: ${UtilityService.listLicensingModels(context).content}")
        println("Currencies:       ${UtilityService.listCurrencies(context).content}")
        println("Countries:        ${UtilityService.listCountries(context, null).content.size}")
        println("Payment methods:  ${PaymentMethodService.list(context, null).content.map { it.number }}")

        section("Product, module, license template")
        val product =
            retryThrottled {
                ProductService.create(
                    context,
                    ProductImpl().apply {
                        number = productNumber
                        name = "Kotlin client demo"
                        version = "1.0"
                        licenseeAutoCreate = true
                    },
                )
            }
        println("Created ${product.number}")
        retryThrottled {
            ProductService.update(
                context,
                productNumber,
                ProductImpl().apply {
                    description =
                        "Created by the Kotlin client demo"
                },
            )
        }
        val page = retryThrottled { ProductService.list(context, "page=0;items=5") }
        println("Products: page ${page.pageNumber} of ${page.totalPages}, ${page.totalItems} in total")

        retryThrottled {
            ProductModuleService.create(
                context,
                productNumber,
                ProductModuleImpl().apply {
                    number = moduleNumber
                    name = "Core"
                    licensingModel = Constants.LicensingModel.TryAndBuy.NAME
                },
            )
        }
        retryThrottled {
            LicenseTemplateService.create(
                context,
                moduleNumber,
                LicenseTemplateImpl().apply {
                    number = templateNumber
                    name = "Full version"
                    licenseType = LicenseType.FEATURE
                    price = BigDecimal("19.90")
                    currency = Currency.EUR
                },
            )
        }
        println("Created $moduleNumber (TryAndBuy) and $templateNumber (FEATURE, 19.90 EUR)")

        section("Licensee and license")
        retryThrottled { LicenseeService.create(context, productNumber, LicenseeImpl().apply { number = licenseeNumber }) }
        val license = retryThrottled { LicenseService.create(context, licenseeNumber, templateNumber, null, LicenseImpl()) }
        println("Created $licenseeNumber with license ${license.number} (price taken from the template: ${license.price})")

        section("Validation")
        val dryRun =
            ValidationParameters().apply {
                this.productNumber = this@Demo.productNumber
                dryRun = true
            }
        val result = retryThrottled { LicenseeService.validate(context, licenseeNumber, dryRun) }
        println("Dry run: valid = ${result.getProductModuleValidation(moduleNumber)?.get("valid")?.value}")

        section("Bundle")
        retryThrottled {
            BundleService.create(
                context,
                BundleImpl().apply {
                    number = bundleNumber
                    name = "Demo bundle"
                    addLicenseTemplateNumber(templateNumber)
                },
            )
        }
        // A licensee may hold only one FEATURE license per template, so the bundle goes to a second licensee.
        retryThrottled { LicenseeService.create(context, productNumber, LicenseeImpl().apply { number = bundleLicenseeNumber }) }
        val obtained = retryThrottled { BundleService.obtain(context, bundleNumber, bundleLicenseeNumber) }
        println("$bundleLicenseeNumber obtained ${obtained.content.size} license(s) from $bundleNumber")

        section("Shop and customer portal links")
        val shopToken =
            createToken(
                TokenImpl().apply {
                    tokenType = TokenType.SHOP
                    addProperty(Constants.Token.TOKEN_PROP_LICENSEE_NUMBER, licenseeNumber)
                },
            )
        println("Shop URL:            ${shopToken.properties!![Constants.Token.TOKEN_PROP_SHOP_URL]}")
        val portalToken =
            createToken(
                TokenImpl().apply {
                    tokenType = TokenType.ACTION
                    addProperty(Constants.Token.TOKEN_PROP_ACTION, Constants.Token.ACTION_LICENSEE_LOGIN)
                    addProperty(Constants.Token.TOKEN_PROP_LICENSEE_NUMBER, licenseeNumber)
                },
            )
        println("Customer portal URL: ${portalToken.properties!![Constants.Token.TOKEN_PROP_CUSTOMER_PORTAL_URL]}")

        signedValidation()

        section("Notification (webhook)")
        retryThrottled {
            NotificationService.create(
                context,
                NotificationImpl().apply {
                    number = notificationNumber
                    name = "Demo webhook"
                    endpoint = "https://example.com/netlicensing-demo"
                    addEvent(NotificationEvent.LICENSEE_CREATED)
                },
            )
        }
        println("Created $notificationNumber: ${NotificationService.get(context, notificationNumber).events}")

        section("Transactions")
        val transactions = retryThrottled { TransactionService.list(context, "page=0;items=1") }
        println("${transactions.totalItems} transactions in the account")

        section("Errors")
        try {
            retryThrottled { ProductService.get(context, "DEMO-DOES-NOT-EXIST-$suffix") }
        } catch (e: ServiceException) {
            println("HTTP ${e.statusCode}, error id ${e.errorId}: ${e.message}")
        }
    }

    /**
     * An API key with a private key gets signed validation responses. The client checks them with the public key,
     * online and offline.
     */
    private fun signedValidation() {
        section("Signed validation, online and offline")
        val keyPair = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
        val privateKeyPem =
            "-----BEGIN PRIVATE KEY-----\n" +
                Base64.getMimeEncoder(64, "\n".toByteArray()).encodeToString(keyPair.private.encoded) +
                "\n-----END PRIVATE KEY-----\n"
        val publicKeyBase64 = Base64.getEncoder().encodeToString(keyPair.public.encoded)

        val apiKey =
            createToken(
                TokenImpl().apply {
                    tokenType = TokenType.APIKEY
                    addProperty(Constants.Token.TOKEN_PROP_API_KEY_ROLE, Constants.ApiKeyRole.ROLE_APIKEY_LICENSEE)
                    addProperty(Constants.Token.TOKEN_PROP_PRIVATE_KEY, privateKeyPem)
                },
            )
        val apiKeyContext =
            Context()
                .setBaseUrl(context.getBaseUrl()!!)
                .setSecurityMode(SecurityMode.APIKEY_IDENTIFICATION)
                .setApiKey(apiKey.number)
        apiKeyContext.setPublicKey(publicKeyBase64)

        val params = ValidationParameters().apply { productNumber = this@Demo.productNumber }
        val online = retryThrottled { ValidationService.validate(apiKeyContext, licenseeNumber, params) }
        println("Online, signature checked: valid = ${online.getProductModuleValidation(moduleNumber)?.get("valid")?.value}")

        params.forOfflineUse = true
        val file = retryThrottled { ValidationService.retrieveValidationFileXml(apiKeyContext, licenseeNumber, params) }
        val offlineContext = Context().also { it.setPublicKey(publicKeyBase64) }
        val offline = retryThrottled { ValidationService.validateOffline(offlineContext, file) }
        println("Offline, signature checked: valid = ${offline.getProductModuleValidation(moduleNumber)?.get("valid")?.value}")
        println("Valid offline until ${offline.ttl?.toInstant()}")
    }

    private fun createToken(token: TokenImpl) =
        retryThrottled { TokenService.create(context, token) }.also { tokenNumbers.add(it.number!!) }

    /** Deletes everything the demo created. Errors are reported, not thrown. */
    fun cleanUp() {
        section("Clean up")
        tokenNumbers.forEach { number -> attempt("token $number") { retryThrottled { TokenService.delete(context, number) } } }
        attempt(notificationNumber) { retryThrottled { NotificationService.delete(context, notificationNumber) } }
        attempt(bundleNumber) { retryThrottled { BundleService.delete(context, bundleNumber) } }
        attempt(productNumber) { retryThrottled { ProductService.delete(context, productNumber, true) } }
    }

    private fun attempt(
        what: String,
        action: () -> Unit,
    ) {
        try {
            action()
            println("Deleted $what")
        } catch (e: ServiceException) {
            if (e.errorId != "NotFoundException") {
                println("Could not delete $what: ${e.message}")
            }
        } catch (e: NetLicensingException) {
            println("Could not delete $what: ${e.message}")
        }
    }

    private fun section(title: String) = println("\n== $title")
}

// A 403 without a NetLicensing message is taken to come from the gateway in front of NetLicensing, which
// throttles frequent writes to the shared demo account. The assumption, not verified, is that the gateway
// rejects such a request before NetLicensing handles it, so that repeating it duplicates nothing.
// A permission error carries a message and is not retried. The waits add up to eleven and a half minutes.
private fun <T> retryThrottled(call: () -> T): T {
    for (seconds in listOf(30L, 60L, 120L, 240L, 240L)) {
        try {
            return call()
        } catch (e: RestException) {
            // an error NetLicensing reports is a ServiceException and is not retried
            if (e.statusCode != 403) throw e
            println("Throttled by the gateway, retrying in $seconds s")
            Thread.sleep(seconds * 1000)
        }
    }
    return call()
}
