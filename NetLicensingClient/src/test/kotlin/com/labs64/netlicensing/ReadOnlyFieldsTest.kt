package com.labs64.netlicensing

import com.labs64.netlicensing.domain.entity.impl.TokenImpl
import com.labs64.netlicensing.domain.vo.Context
import com.labs64.netlicensing.service.BundleService
import com.labs64.netlicensing.service.LicenseService
import com.labs64.netlicensing.service.LicenseTemplateService
import com.labs64.netlicensing.service.LicenseeService
import com.labs64.netlicensing.service.ProductModuleService
import com.labs64.netlicensing.service.ProductService
import com.labs64.netlicensing.service.TokenService
import com.labs64.netlicensing.service.TransactionService
import com.labs64.netlicensing.support.FakeServer
import com.labs64.netlicensing.support.Xml
import com.labs64.netlicensing.support.resource
import com.labs64.netlicensing.support.vendorContext
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The list of response-only fields shared by all NetLicensing clients (read-only-fields.json). */
class ReadOnlyFieldsTest {
    @ParameterizedTest
    @ValueSource(
        strings = [
            "Product", "ProductModule", "LicenseTemplate", "Licensee", "License", "Transaction", "Token", "Bundle",
        ],
    )
    fun `response-only fields are not sent back`(type: String) {
        val readOnly = fields(type, "readOnly")
        val sent = fields(type, "sent")
        val properties =
            fields(type, "required") + readOnly + sent + mapOf("number" to "X1", "myCustom" to "keep")

        FakeServer().use { server ->
            val response = Xml.envelope(Xml.item(type, properties))
            server.enqueue(response)
            server.enqueue(response)
            roundTrip(type, server.vendorContext())

            val keys = server.lastRequest.form.keys
            assertEquals(emptySet(), keys intersect readOnly.keys)
            assertTrue(keys.containsAll(sent.keys + "myCustom"))
        }
    }

    @Test
    fun `token toString still shows the links`() {
        val token = TokenImpl().apply { addProperty("shopURL", "https://shop.example.com") }

        assertTrue("shopURL=https://shop.example.com" in token.toString())
        assertTrue("shopURL" !in token.asRequestForm().asMap().keys)
    }

    private fun roundTrip(
        type: String,
        c: Context,
    ) {
        when (type) {
            "Product" -> ProductService.update(c, "X1", ProductService.get(c, "X1")!!)
            "ProductModule" -> ProductModuleService.update(c, "X1", ProductModuleService.get(c, "X1")!!)
            "LicenseTemplate" -> LicenseTemplateService.update(c, "X1", LicenseTemplateService.get(c, "X1")!!)
            "Licensee" -> LicenseeService.update(c, "X1", LicenseeService.get(c, "X1")!!)
            "License" -> LicenseService.update(c, "X1", null, LicenseService.get(c, "X1")!!)
            "Transaction" -> TransactionService.update(c, "X1", TransactionService.get(c, "X1")!!)
            "Token" -> TokenService.create(c, TokenService.get(c, "X1")!!)
            "Bundle" -> BundleService.update(c, "X1", BundleService.get(c, "X1")!!)
        }
    }

    // the file is flat: entity -> part -> name -> text
    private fun fields(
        type: String,
        part: String,
    ): Map<String, String> {
        val json = resource("read-only-fields.json")
        val from = json.indexOf("\"$part\"", json.indexOf("\"$type\": {"))
        val block = Regex("\\{([^{}]*)\\}").find(json, from)!!.groupValues[1]
        return Regex("\"([^\"]+)\"\\s*:\\s*\"([^\"]*)\"")
            .findAll(block)
            .associate { it.groupValues[1] to it.groupValues[2] }
    }
}
