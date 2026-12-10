package com.labs64.netlicensing

import com.labs64.netlicensing.domain.entity.impl.BundleImpl
import com.labs64.netlicensing.domain.entity.impl.LicenseImpl
import com.labs64.netlicensing.domain.entity.impl.LicenseTemplateImpl
import com.labs64.netlicensing.domain.entity.impl.LicenseeImpl
import com.labs64.netlicensing.domain.entity.impl.NotificationImpl
import com.labs64.netlicensing.domain.entity.impl.PaymentMethodImpl
import com.labs64.netlicensing.domain.entity.impl.ProductImpl
import com.labs64.netlicensing.domain.entity.impl.ProductModuleImpl
import com.labs64.netlicensing.domain.entity.impl.TokenImpl
import com.labs64.netlicensing.domain.entity.impl.TransactionImpl
import com.labs64.netlicensing.domain.vo.Currency
import com.labs64.netlicensing.domain.vo.LicenseType
import com.labs64.netlicensing.domain.vo.NotificationEvent
import com.labs64.netlicensing.domain.vo.NotificationProtocol
import com.labs64.netlicensing.domain.vo.TokenType
import com.labs64.netlicensing.domain.vo.TransactionSource
import com.labs64.netlicensing.domain.vo.TransactionStatus
import com.labs64.netlicensing.exception.MalformedArgumentsException
import com.labs64.netlicensing.exception.RestException
import com.labs64.netlicensing.exception.ServiceException
import com.labs64.netlicensing.service.BundleService
import com.labs64.netlicensing.service.LicenseService
import com.labs64.netlicensing.service.LicenseTemplateService
import com.labs64.netlicensing.service.LicenseeService
import com.labs64.netlicensing.service.LicensingModelService
import com.labs64.netlicensing.service.NotificationService
import com.labs64.netlicensing.service.PaymentMethodService
import com.labs64.netlicensing.service.ProductModuleService
import com.labs64.netlicensing.service.ProductService
import com.labs64.netlicensing.service.ReportingService
import com.labs64.netlicensing.service.TokenService
import com.labs64.netlicensing.service.TransactionService
import com.labs64.netlicensing.service.UtilityService
import com.labs64.netlicensing.support.FakeResponse
import com.labs64.netlicensing.support.FakeServer
import com.labs64.netlicensing.support.Xml
import com.labs64.netlicensing.support.vendorContext
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.util.GregorianCalendar
import java.util.TimeZone
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ServicesTest {
    private val server = FakeServer()
    private val context = server.vendorContext()

    @AfterEach
    fun stop() = server.close()

    private fun respond(vararg items: String) = server.enqueue(Xml.envelope(*items, paging = true))

    @Test
    fun `product CRUD`() {
        val item =
            Xml.item(
                "Product",
                mapOf(
                    "number" to "P001",
                    "active" to "true",
                    "name" to "App",
                    "version" to "1.0",
                    "licenseeAutoCreate" to "true",
                    "custom" to "x",
                ),
                listOf(
                    Xml.ListNode("discount", mapOf("totalPrice" to "100.00", "currency" to "EUR", "amountPercent" to "10")),
                    Xml.ListNode("discount", mapOf("totalPrice" to "200.00", "currency" to "EUR", "amountFix" to "30.00")),
                ),
            )
        val product =
            ProductImpl().apply {
                number = "P001"
                name = "App"
                licenseeAutoCreate = true
            }

        respond(item)
        val created = ProductService.create(context, product)
        assertEquals("POST", server.lastRequest.method)
        assertEquals("product", server.lastRequest.rawPath)
        assertEquals(mapOf("number" to "P001", "name" to "App", "licenseeAutoCreate" to "true"), server.lastRequest.form)
        assertEquals("App", created.name)
        assertEquals("1.0", created.version)
        assertEquals(true, created.licenseeAutoCreate)
        assertEquals("x", created.properties!!["custom"])
        assertEquals(listOf(BigDecimal("200.00"), BigDecimal("100.00")), created.productDiscounts!!.map { it.totalPrice })
        assertEquals(BigDecimal("30.00"), created.productDiscounts!![0].amountFix)
        assertEquals(BigDecimal("10"), created.productDiscounts!![1].amountPercent)

        respond(item)
        assertEquals("P001", ProductService.get(context, "P001").number)
        assertEquals("GET", server.lastRequest.method)
        assertEquals("product/P001", server.lastRequest.rawPath)

        respond(item, Xml.item("Product", mapOf("number" to "P002")))
        val page = ProductService.list(context, "page=0;items=2")
        assertEquals(listOf("P001", "P002"), page.content.map { it.number })
        assertEquals("page=0;items=2", server.lastRequest.query["filter"])
        assertEquals(0, page.pageNumber)
        assertEquals(2L, page.totalItems)
        assertEquals(false, page.hasNext())

        respond(item)
        ProductService.update(context, "P001", ProductImpl().apply { name = "Renamed" })
        assertEquals("product/P001", server.lastRequest.rawPath)
        assertEquals(mapOf("name" to "Renamed"), server.lastRequest.form)

        server.enqueue(FakeResponse(204))
        ProductService.delete(context, "P001", true)
        assertEquals("DELETE", server.lastRequest.method)
        assertEquals("true", server.lastRequest.query["forceCascade"])
    }

    @Test
    fun `product discounts are sent and can be cleared`() {
        val product = ProductImpl()
        product.addDiscount(
            com.labs64.netlicensing.domain.entity.impl.ProductDiscountImpl().apply {
                totalPrice = BigDecimal("100.00")
                currency = "EUR"
                amountPercent = BigDecimal("10")
            },
        )
        respond(Xml.item("Product", mapOf("number" to "P001")))
        ProductService.update(context, "P001", product)
        assertEquals(listOf("100.00;EUR;10%"), server.lastRequest.formValues("discount"))

        val cleared = ProductImpl().apply { productDiscounts = ArrayList() }
        respond(Xml.item("Product", mapOf("number" to "P001")))
        ProductService.update(context, "P001", cleared)
        assertEquals(listOf(""), server.lastRequest.formValues("discount"))
    }

    @Test
    fun `resolve a promo code`() {
        respond(Xml.item("LicenseTemplate", mapOf("number" to "D001", "licenseType" to "FEATURE", "price" to "-5.00", "currency" to "EUR")))

        val template = ProductService.resolveDiscount(context, "P001", "SPRING 25%", BigDecimal("49.90"))
        assertEquals("POST", server.lastRequest.method)
        assertEquals("product/P001/discount/SPRING%2025%25/resolve", server.lastRequest.rawPath)
        assertEquals("49.90", server.lastRequest.form["cartTotal"])
        assertEquals("D001", template.number)
        assertEquals(BigDecimal("-5.00"), template.price)

        respond(Xml.item("LicenseTemplate", mapOf("number" to "D001", "licenseType" to "FEATURE")))
        ProductService.resolveDiscount(context, "P001", "CODE")
        assertTrue(server.lastRequest.form.isEmpty())
    }

    @Test
    fun `product module CRUD`() {
        val item =
            Xml.item(
                "ProductModule",
                mapOf(
                    "number" to "M001",
                    "name" to "Core",
                    "licensingModel" to "Subscription",
                    "productNumber" to "P001",
                ),
            )

        respond(item)
        val module =
            ProductModuleService.create(
                context,
                "P001",
                ProductModuleImpl().apply {
                    name = "Core"
                    licensingModel = "Subscription"
                },
            )
        assertEquals("productmodule", server.lastRequest.rawPath)
        assertEquals("P001", server.lastRequest.form["productNumber"])
        assertEquals("Subscription", server.lastRequest.form["licensingModel"])
        assertEquals("Subscription", module.licensingModel)
        assertEquals("P001", module.product!!.number)

        respond(item)
        assertEquals("Core", ProductModuleService.get(context, "M001").name)
        respond(item)
        assertEquals(1, ProductModuleService.list(context, null).content.size)
        assertNull(server.lastRequest.query["filter"])
        respond(item)
        ProductModuleService.update(context, "M001", ProductModuleImpl().apply { name = "New" })
        assertEquals("productmodule/M001", server.lastRequest.rawPath)
        server.enqueue(FakeResponse(204))
        ProductModuleService.delete(context, "M001", false)
        assertEquals("false", server.lastRequest.query["forceCascade"])
    }

    @Test
    fun `license template CRUD`() {
        val item =
            Xml.item(
                "LicenseTemplate",
                mapOf(
                    "number" to "T001",
                    "name" to "Year",
                    "licenseType" to "TIMEVOLUME",
                    "price" to "10.00",
                    "currency" to "EUR",
                    "automatic" to "false",
                    "hidden" to "true",
                    "hideLicenses" to "false",
                    "productModuleNumber" to "M001",
                    "timeVolume" to "1",
                ),
            )
        val template =
            LicenseTemplateImpl().apply {
                name = "Year"
                licenseType = LicenseType.TIMEVOLUME
                price = BigDecimal("10.00")
                currency = Currency.EUR
            }

        respond(item)
        val created = LicenseTemplateService.create(context, "M001", template)
        assertEquals(
            mapOf(
                "name" to "Year",
                "licenseType" to "TIMEVOLUME",
                "price" to "10.00",
                "currency" to "EUR",
                "productModuleNumber" to "M001",
            ),
            server.lastRequest.form,
        )
        assertEquals(LicenseType.TIMEVOLUME, created.licenseType)
        assertEquals(true, created.hidden)
        assertEquals("1", created.properties!!["timeVolume"])
        assertEquals("M001", created.productModule!!.number)

        respond(item)
        LicenseTemplateService.get(context, "T001")
        respond(item)
        LicenseTemplateService.list(context, "")
        respond(item)
        LicenseTemplateService.update(context, "T001", LicenseTemplateImpl().apply { hidden = false })
        assertEquals(mapOf("hidden" to "false"), server.lastRequest.form)
        server.enqueue(FakeResponse(204))
        LicenseTemplateService.delete(context, "T001", true)
        assertEquals("licensetemplate/T001", server.lastRequest.rawPath)
    }

    @Test
    fun `licensee CRUD and transfer`() {
        val item = Xml.item("Licensee", mapOf("number" to "L001", "active" to "true", "productNumber" to "P001", "name" to "Customer"))

        respond(item)
        val created =
            LicenseeService.create(
                context,
                "P001",
                LicenseeImpl().apply {
                    number = "L001"
                    addProperty("name", "Customer")
                },
            )
        assertEquals(mapOf("number" to "L001", "name" to "Customer", "productNumber" to "P001"), server.lastRequest.form)
        assertEquals("Customer", created.properties!!["name"])
        assertEquals("P001", created.product!!.number)

        respond(item)
        LicenseeService.get(context, "L001")
        respond(item)
        LicenseeService.list(context, null)
        respond(item)
        LicenseeService.update(context, "L001", LicenseeImpl().apply { active = false })
        assertEquals(mapOf("active" to "false"), server.lastRequest.form)
        server.enqueue(FakeResponse(204))
        LicenseeService.delete(context, "L001", false)

        server.enqueue(FakeResponse(204))
        LicenseeService.transfer(context, "L002", "L001")
        assertEquals("licensee/L002/transfer", server.lastRequest.rawPath)
        assertEquals(mapOf("sourceLicenseeNumber" to "L001"), server.lastRequest.form)
    }

    @Test
    fun `license CRUD sends no read-only fields`() {
        val item =
            Xml.item(
                "License",
                mapOf(
                    "number" to "LC1",
                    "active" to "true",
                    "name" to "Year",
                    "price" to "10.00",
                    "currency" to "EUR",
                    "hidden" to "false",
                    "licenseeNumber" to "L001",
                    "licenseTemplateNumber" to "T001",
                    "startDate" to "2026-01-01T00:00:00Z",
                ),
            )
        val license =
            LicenseImpl().apply {
                price = BigDecimal("1.00")
                currency = Currency.EUR
                addProperty("startDate", "2026-01-01T00:00:00Z")
            }

        respond(item)
        val created = LicenseService.create(context, "L001", "T001", "TR1", license)
        assertEquals(
            mapOf(
                "startDate" to "2026-01-01T00:00:00Z",
                "licenseeNumber" to "L001",
                "licenseTemplateNumber" to "T001",
                "transactionNumber" to "TR1",
            ),
            server.lastRequest.form,
        )
        assertEquals(BigDecimal("10.00"), created.price)
        assertEquals(Currency.EUR, created.currency)
        assertEquals("L001", created.licensee!!.number)
        assertEquals("T001", created.licenseTemplate!!.number)

        respond(item)
        LicenseService.create(context, "L001", "T001", null, LicenseImpl())
        assertNull(server.lastRequest.form["transactionNumber"])

        respond(item)
        LicenseService.get(context, "LC1")
        respond(item)
        LicenseService.list(context, null)
        respond(item)
        LicenseService.update(context, "LC1", "TR2", LicenseImpl().apply { active = false })
        assertEquals(mapOf("active" to "false", "transactionNumber" to "TR2"), server.lastRequest.form)
        server.enqueue(FakeResponse(204))
        LicenseService.delete(context, "LC1", true)
        assertEquals("license/LC1", server.lastRequest.rawPath)
    }

    @Test
    fun `transaction CRUD and order confirmation`() {
        val item =
            Xml.item(
                "Transaction",
                mapOf(
                    "number" to "TR1",
                    "status" to "CLOSED",
                    "source" to "OBTAIN_BUNDLE",
                    "grandTotal" to "9.99",
                    "discount" to "1.00",
                    "currency" to "USD",
                    "datecreated" to "2026-12-01T10:00:00Z",
                    "dateclosed" to "2026-12-01T10:05:00.000+01:00",
                ),
                listOf(Xml.ListNode("licenseTransactionJoin", mapOf("transactionNumber" to "TR1", "licenseNumber" to "LC1"))),
            )

        respond(item)
        val created =
            TransactionService.create(
                context,
                TransactionImpl().apply {
                    status = TransactionStatus.PENDING
                    source = TransactionSource.SHOP
                    grandTotal =
                        BigDecimal("9.99")
                },
            )
        assertEquals(mapOf("status" to "PENDING", "source" to "SHOP", "grandTotal" to "9.99"), server.lastRequest.form)
        assertEquals(TransactionStatus.CLOSED, created.status)
        assertEquals(TransactionSource.OBTAIN_BUNDLE, created.source)
        assertEquals(Currency.USD, created.currency)
        assertEquals(BigDecimal("1.00"), created.discount)
        assertEquals(
            java.time.Instant
                .parse("2026-12-01T10:00:00Z")
                .toEpochMilli(),
            created.dateCreated!!.time,
        )
        assertEquals(
            java.time.Instant
                .parse("2026-12-01T09:05:00Z")
                .toEpochMilli(),
            created.dateClosed!!.time,
        )
        assertEquals(
            "LC1",
            created.licenseTransactionJoins!!
                .single()
                .license!!
                .number,
        )

        respond(Xml.item("Transaction", mapOf("number" to "TR2", "status" to "SOMETHING_NEW", "source" to "SOMETHING_NEW")))
        val unknown = TransactionService.get(context, "TR2")
        assertNull(unknown.status)
        assertNull(unknown.source)

        respond(item)
        TransactionService.list(context, null)
        respond(item)
        TransactionService.update(context, "TR1", TransactionImpl().apply { status = TransactionStatus.CLOSED })
        assertEquals("transaction/TR1", server.lastRequest.rawPath)

        server.enqueue(FakeResponse(204))
        TransactionService.sendOrderConfirmation(context, "TR1")
        assertEquals("GET", server.lastRequest.method)
        assertEquals("transaction/TR1/sendorderconfirmation", server.lastRequest.rawPath)
    }

    @Test
    fun `tokens`() {
        val item =
            Xml.item(
                "Token",
                mapOf(
                    "number" to "TK1",
                    "active" to "true",
                    "tokenType" to "ACTION",
                    "expirationTime" to "2026-12-31T23:59:59Z",
                    "vendorNumber" to "V001",
                    "customerPortalURL" to "https://portal.example/x",
                ),
            )
        val expiration =
            GregorianCalendar(TimeZone.getTimeZone("UTC"))
                .apply {
                    clear()
                    set(2026, 11, 31, 23, 59, 59)
                }.time
        val token =
            TokenImpl().apply {
                tokenType = TokenType.ACTION
                expirationTime = expiration
                vendorNumber = "ignored"
                addProperty("action", "licenseeLogin")
                addProperty("licenseeNumber", "L001")
            }

        respond(item)
        val created = TokenService.create(context, token)
        assertEquals(
            mapOf(
                "action" to "licenseeLogin",
                "licenseeNumber" to "L001",
                "expirationTime" to "2026-12-31T23:59:59Z",
                "tokenType" to "ACTION",
            ),
            server.lastRequest.form,
        )
        assertEquals(TokenType.ACTION, created.tokenType)
        assertEquals(expiration, created.expirationTime)
        assertEquals("V001", created.vendorNumber)
        assertEquals("https://portal.example/x", created.properties!!["customerPortalURL"])

        respond(item)
        TokenService.get(context, "TK1")
        respond(item)
        TokenService.list(context, "tokenType=APIKEY")
        assertEquals("tokenType=APIKEY", server.lastRequest.query["filter"])
        server.enqueue(FakeResponse(204))
        TokenService.delete(context, "TK1")
        assertEquals("DELETE", server.lastRequest.method)
        assertNull(server.lastRequest.rawQuery)
    }

    @Test
    fun `payment methods`() {
        val item = Xml.item("PaymentMethod", mapOf("number" to "PAYPAL", "active" to "true", "paypal.subject" to "shop@example.com"))

        respond(item)
        assertEquals("shop@example.com", PaymentMethodService.get(context, "PAYPAL").properties!!["paypal.subject"])
        respond(item)
        PaymentMethodService.list(context, "active=true")
        respond(item)
        PaymentMethodService.update(context, "PAYPAL", PaymentMethodImpl().apply { active = false })
        assertEquals("paymentmethod/PAYPAL", server.lastRequest.rawPath)
    }

    @Test
    fun `bundle CRUD and obtain`() {
        val item =
            Xml.item(
                "Bundle",
                mapOf(
                    "number" to "B001",
                    "active" to "true",
                    "name" to "Suite",
                    "price" to "99.00",
                    "currency" to "EUR",
                    "description" to "All modules",
                    "productNumber" to "P001",
                    "licenseTemplateNumbers" to "T001, T002",
                    "staleLicenseTemplateNumbers" to "T009",
                    "custom" to "y",
                ),
            )
        val bundle =
            BundleImpl().apply {
                name = "Suite"
                price = BigDecimal("99.00")
                currency = Currency.EUR
                addLicenseTemplateNumber("T001")
                addLicenseTemplateNumber("T002")
                addLicenseTemplateNumber("T003")
                removeLicenseTemplateNumber("T003")
            }

        respond(item)
        val created = BundleService.create(context, bundle)
        assertEquals("bundle", server.lastRequest.rawPath)
        assertEquals(
            mapOf("name" to "Suite", "price" to "99.00", "currency" to "EUR", "licenseTemplateNumbers" to "T001,T002"),
            server.lastRequest.form,
        )
        assertEquals(listOf("T001", "T002"), created.licenseTemplateNumbers)
        assertEquals(listOf("T009"), created.staleLicenseTemplateNumbers)
        assertEquals("P001", created.productNumber)
        assertEquals("All modules", created.description)
        assertEquals("y", created.properties!!["custom"])

        respond(item)
        BundleService.get(context, "B001")
        respond(item)
        BundleService.list(context, null)
        respond(item)
        BundleService.update(context, "B001", BundleImpl().apply { description = "New" })
        assertEquals(mapOf("description" to "New"), server.lastRequest.form)
        server.enqueue(FakeResponse(204))
        BundleService.delete(context, "B001")
        assertEquals("bundle/B001", server.lastRequest.rawPath)
        assertNull(server.lastRequest.rawQuery)

        server.enqueue(
            Xml.envelope(
                Xml.item("License", mapOf("number" to "LC1", "licenseeNumber" to "L001", "licenseTemplateNumber" to "T001")),
                Xml.item("License", mapOf("number" to "LC2", "licenseeNumber" to "L001", "licenseTemplateNumber" to "T002")),
            ),
        )
        val licenses = BundleService.obtain(context, "B001", "L001", "TR1")
        assertEquals("bundle/B001/obtain", server.lastRequest.rawPath)
        assertEquals(mapOf("licenseeNumber" to "L001", "transactionNumber" to "TR1"), server.lastRequest.form)
        assertEquals(listOf("LC1", "LC2"), licenses.content.map { it.number })
    }

    @Test
    fun `notification CRUD`() {
        val item =
            Xml.item(
                "Notification",
                mapOf(
                    "number" to "N001",
                    "active" to "true",
                    "name" to "Hook",
                    "events" to "LICENSEE_CREATED,LICENSE_CREATED,UNKNOWN_EVENT",
                    "protocol" to "WEBHOOK",
                    "endpoint" to "https://example.com/hook",
                    "payload" to "{}",
                ),
            )
        val notification =
            NotificationImpl().apply {
                name = "Hook"
                endpoint = "https://example.com/hook"
                addEvent(NotificationEvent.LICENSEE_CREATED)
                addEvent(NotificationEvent.LICENSE_CREATED)
            }

        respond(item)
        val created = NotificationService.create(context, notification)
        assertEquals(
            mapOf(
                "name" to "Hook",
                "events" to "LICENSEE_CREATED,LICENSE_CREATED",
                "protocol" to "WEBHOOK",
                "endpoint" to "https://example.com/hook",
            ),
            server.lastRequest.form,
        )
        assertEquals(setOf(NotificationEvent.LICENSEE_CREATED, NotificationEvent.LICENSE_CREATED), created.events)
        assertEquals(NotificationProtocol.WEBHOOK, created.protocol)
        assertEquals("{}", created.payload)

        respond(item)
        NotificationService.get(context, "N001")
        respond(item)
        NotificationService.list(context, null)
        respond(item)
        NotificationService.update(
            context,
            "N001",
            NotificationImpl().apply {
                protocol = null
                active = false
            },
        )
        assertEquals(mapOf("active" to "false"), server.lastRequest.form)
        server.enqueue(FakeResponse(204))
        NotificationService.delete(context, "N001")
        assertEquals("notification/N001", server.lastRequest.rawPath)
    }

    @Test
    fun `utility lists`() {
        server.enqueue(
            Xml.envelope(
                Xml.item("LicenseType", mapOf("name" to "FEATURE")),
                Xml.item("LicenseType", mapOf("name" to "QUANTITY")),
                paging = true,
            ),
        )
        assertEquals(listOf("FEATURE", "QUANTITY"), UtilityService.listLicenseTypes(context).content)
        assertEquals("utility/licenseTypes", server.lastRequest.rawPath)

        server.enqueue(Xml.envelope(Xml.item("LicensingModelProperties", mapOf("name" to "Rental")), paging = true))
        assertEquals(listOf("Rental"), UtilityService.listLicensingModels(context).content)
        assertEquals("utility/licensingModels", server.lastRequest.rawPath)

        server.enqueue(Xml.envelope(Xml.item("Currency", mapOf("name" to "EUR")), Xml.item("Currency", mapOf("name" to "USD"))))
        val currencies = UtilityService.listCurrencies(context)
        assertEquals(listOf("EUR", "USD"), currencies.content)
        assertEquals("utility/currencies", server.lastRequest.rawPath)

        server.enqueue(
            Xml.envelope(
                Xml.item("Country", mapOf("code" to "DE", "name" to "Germany", "vatPercent" to "19", "isEu" to "true")),
                paging = true,
            ),
        )
        val germany = UtilityService.listCountries(context, null).content.single()
        assertEquals("utility/countries", server.lastRequest.rawPath)
        assertEquals("DE", germany.code)
        assertEquals("Germany", germany.name)
        assertEquals(BigDecimal("19"), germany.vatPercent)
        assertEquals(true, germany.isEu)
    }

    @Test
    fun `pricing table`() {
        server.enqueue(FakeResponse(200, "<html>table</html>", "text/html"))

        assertEquals("<html>table</html>", LicensingModelService.renderPricingTable(context, "M001"))
        assertEquals("licensingmodel/PricingTable/render", server.lastRequest.rawPath)
        assertEquals("M001", server.lastRequest.query["productModuleNumber"])
        assertEquals("text/html", server.lastRequest.header("Accept"))

        server.enqueue(FakeResponse(400, "<html>wrong licensing model</html>", "text/html"))
        val e = assertFailsWith<RestException> { LicensingModelService.renderPricingTable(context, "M002") }
        assertEquals(400, e.statusCode)
    }

    @Test
    fun `reports`() {
        server.enqueue(
            Xml.envelope(
                Xml.item(
                    "Chart",
                    mapOf("name" to "Requests", "data" to "[[1765324800000,12]]"),
                    listOf(Xml.ListNode("Properties", mapOf("unit" to "day"), listOf(Xml.ListNode("axis", mapOf("x" to "time"))))),
                ),
            ),
        )

        val report = ReportingService.getReport(context, "requests-day", "start=1;end=2")
        assertEquals("reporting/requests-day", server.lastRequest.rawPath)
        assertEquals("start=1;end=2", server.lastRequest.query["filter"])
        assertEquals("[[1765324800000,12]]", report["data"]!!.value)
        assertEquals("day", report["Properties"]!!["unit"]!!.value)
        assertEquals("time", report["Properties"]!!["axis"]!!["x"]!!.value)

        server.enqueue(Xml.error("NotFoundException", "Report not found"), status = 400)
        val e = assertFailsWith<ServiceException> { ReportingService.getReport(context, "unknown") }
        assertEquals("NotFoundException", e.errorId)
    }

    @Test
    fun `arguments are checked before anything is sent`() {
        assertFailsWith<MalformedArgumentsException> { ProductService.get(context, "") }
        assertFailsWith<MalformedArgumentsException> { ProductService.update(context, "P001", null) }
        assertFailsWith<MalformedArgumentsException> { LicenseeService.create(context, " ", LicenseeImpl()) }
        assertFailsWith<MalformedArgumentsException> { LicenseService.create(context, "L001", "", null, LicenseImpl()) }
        assertFailsWith<MalformedArgumentsException> { ProductService.resolveDiscount(context, "P001", "") }
        assertFailsWith<MalformedArgumentsException> { BundleService.obtain(context, "B001", "") }
        assertFailsWith<MalformedArgumentsException> { ReportingService.getReport(context, "") }
        assertFailsWith<MalformedArgumentsException> { LicenseeService.transfer(context, "L001", "") }
        assertFalse(server.requests.isNotEmpty())
    }
}
