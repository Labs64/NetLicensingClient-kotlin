package com.labs64.netlicensing

import com.labs64.netlicensing.domain.entity.impl.LicenseImpl
import com.labs64.netlicensing.domain.entity.impl.LicenseTemplateImpl
import com.labs64.netlicensing.domain.entity.impl.LicenseeImpl
import com.labs64.netlicensing.domain.entity.impl.ProductDiscountImpl
import com.labs64.netlicensing.domain.entity.impl.ProductImpl
import com.labs64.netlicensing.domain.entity.impl.TransactionImpl
import com.labs64.netlicensing.domain.vo.Context
import com.labs64.netlicensing.domain.vo.SecurityMode
import com.labs64.netlicensing.exception.MalformedArgumentsException
import com.labs64.netlicensing.service.LicenseService
import com.labs64.netlicensing.service.NetLicensingService
import com.labs64.netlicensing.service.ProductService
import com.labs64.netlicensing.support.FakeServer
import com.labs64.netlicensing.support.Xml
import com.labs64.netlicensing.support.vendorContext
import com.labs64.netlicensing.util.DateUtils
import com.labs64.netlicensing.util.SignatureUtils
import jakarta.ws.rs.core.Form
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import java.lang.reflect.Modifier
import java.math.BigDecimal
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Regressions for the findings of the master branch review. */
class ReviewFindingsTest {
    private val server = FakeServer()

    @AfterEach
    fun stop() = server.close()

    private val licenseItem =
        Xml.item(
            "License",
            mapOf(
                "number" to "LC1",
                "active" to "true",
                "name" to "Year",
                "hidden" to "false",
                "inUse" to "true",
                "productModuleNumber" to "M001",
                "licenseeNumber" to "L001",
                "licenseTemplateNumber" to "T001",
                "startDate" to "2026-01-01T00:00:00Z",
            ),
        )

    @Test
    fun `a fetched license is sent back without its read-only fields`() {
        server.enqueue(Xml.envelope(licenseItem))
        val license = LicenseService.get(server.vendorContext(), "LC1")
        assertEquals("M001", license.productModuleNumber)
        assertEquals("2026-01-01T00:00:00Z", license.properties!!["startDate"])

        server.enqueue(Xml.envelope(licenseItem))
        LicenseService.update(server.vendorContext(), "LC1", null, license)

        val form = server.lastRequest.form
        assertFalse("productModuleNumber" in form)
        assertFalse("inUse" in form)
        assertEquals("2026-01-01T00:00:00Z", form["startDate"])
    }

    @Test
    fun `the vendor number of the context is not sent`() {
        val context = server.vendorContext().setVendorNumber("V001")
        val item = Xml.item("Product", mapOf("number" to "P001", "active" to "true"))

        server.enqueue(Xml.envelope(item))
        ProductService.get(context, "P001")
        assertFalse("vendorNumber" in server.lastRequest.query)

        server.enqueue(Xml.envelope(item))
        ProductService.create(context, ProductImpl())
        assertFalse("vendorNumber" in server.lastRequest.form)
    }

    @Test
    fun `a form and a query passed by the caller are not changed`() {
        val form = Form().param("name", "App")
        val query: MutableMap<String, Any?> = java.util.Collections.unmodifiableMap(HashMap<String, Any?>())
        val context = server.vendorContext().setVendorNumber("V001")
        server.enqueue(Xml.envelope(Xml.item("Product", mapOf("number" to "P001", "active" to "true"))))
        NetLicensingService.request(context, "POST", "product", form, query)
        assertEquals(setOf("name"), form.asMap().keys)
    }

    @Test
    fun `decimals go out without an exponent`() {
        val template = LicenseTemplateImpl().apply { price = BigDecimal("1E+2") }
        assertEquals("100", template.asRequestForm().asMap()["price"]!!.single())

        val small = LicenseTemplateImpl().apply { price = BigDecimal("0.0000001") }
        assertEquals("0.0000001", small.asRequestForm().asMap()["price"]!!.single())

        val transaction = TransactionImpl().apply { grandTotal = BigDecimal("1E+3") }
        assertEquals("1000", transaction.asRequestForm().asMap()["grandTotal"]!!.single())

        val discount =
            ProductDiscountImpl().apply {
                totalPrice = BigDecimal("1E+2")
                currency = "EUR"
                amountFix = BigDecimal("1E+1")
            }
        assertEquals("100;EUR;10", discount.toString())
    }

    @Test
    fun `links can be cleared with null`() {
        val license = LicenseImpl()
        license.licensee = LicenseeImpl()
        license.licensee = null
        license.licenseTemplate = LicenseTemplateImpl()
        license.licenseTemplate = null
        val licensee = LicenseeImpl()
        licensee.product = ProductImpl()
        licensee.product = null
        assertNull(license.licensee)
        assertNull(license.licenseTemplate)
        assertNull(licensee.product)
    }

    @Test
    fun `setting the API key to null removes it`() {
        val context = Context().setApiKey("KEY")
        context.setApiKey(null)
        assertNull(context.getApiKey())
        assertFalse(context.containsKey("apiKey"))
    }

    @Test
    fun `an unusable base URL is a NetLicensingException`() {
        val context = Context().setBaseUrl("http://exa mple{").setSecurityMode(SecurityMode.ANONYMOUS_IDENTIFICATION)
        val error = kotlin.test.assertFailsWith<MalformedArgumentsException> { ProductService.get(context, "P001") }
        assertTrue(error.message!!.contains("base URL"))
    }

    @Test
    fun `utility functions are static for Java`() {
        val check = SignatureUtils::class.java.getMethod("check", Context::class.java, String::class.java)
        assertTrue(Modifier.isStatic(check.modifiers))
        assertTrue(Modifier.isStatic(DateUtils::class.java.getMethod("parseDate", String::class.java).modifiers))
        assertTrue(Modifier.isStatic(DateUtils::class.java.getMethod("printDate", java.util.Calendar::class.java).modifiers))
    }
}
