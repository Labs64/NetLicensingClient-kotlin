package com.labs64.netlicensing

import com.labs64.netlicensing.domain.Constants
import com.labs64.netlicensing.domain.vo.Context
import com.labs64.netlicensing.domain.vo.SecurityMode
import com.labs64.netlicensing.exception.MalformedArgumentsException
import com.labs64.netlicensing.exception.NetLicensingException
import com.labs64.netlicensing.exception.RestException
import com.labs64.netlicensing.exception.ServiceException
import com.labs64.netlicensing.exception.WrongResponseFormatException
import com.labs64.netlicensing.provider.RestProvider
import com.labs64.netlicensing.service.NetLicensingService
import com.labs64.netlicensing.service.ProductService
import com.labs64.netlicensing.service.TokenService
import com.labs64.netlicensing.support.FakeResponse
import com.labs64.netlicensing.support.FakeServer
import com.labs64.netlicensing.support.Xml
import com.labs64.netlicensing.support.apiKeyContext
import com.labs64.netlicensing.support.vendorContext
import jakarta.ws.rs.core.Response
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import java.net.ServerSocket
import java.time.Duration
import java.util.Base64
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TransportTest {
    private val server = FakeServer()

    @AfterEach
    fun stop() = server.close()

    private fun product(number: String = "P001") = Xml.item("Product", mapOf("number" to number, "active" to "true", "name" to "App"))

    @Test
    fun `basic authentication sends the vendor credentials`() {
        server.enqueue(Xml.envelope(product()))
        ProductService.get(server.vendorContext(), "P001")

        val expected = "Basic " + Base64.getEncoder().encodeToString("vendor:secret".toByteArray())
        assertEquals(expected, server.lastRequest.header("Authorization"))
        assertEquals("application/xml", server.lastRequest.header("Accept"))
        assertTrue(server.lastRequest.header("User-Agent")!!.startsWith("NetLicensing/Kotlin "))
    }

    @Test
    fun `API key identification sends apiKey as the user name`() {
        server.enqueue(Xml.envelope(product()))
        ProductService.get(server.apiKeyContext("KEY-42"), "P001")

        val expected = "Basic " + Base64.getEncoder().encodeToString("apiKey:KEY-42".toByteArray())
        assertEquals(expected, server.lastRequest.header("Authorization"))
    }

    @Test
    fun `anonymous identification sends no credentials`() {
        server.enqueue(Xml.envelope(product()))
        val context = Context().setBaseUrl(server.baseUrl).setSecurityMode(SecurityMode.ANONYMOUS_IDENTIFICATION)
        ProductService.get(context, "P001")

        assertNull(server.lastRequest.header("Authorization"))
    }

    @Test
    fun `credentials are checked before anything is sent`() {
        val noMode = Context().setBaseUrl(server.baseUrl)
        assertFailsWith<MalformedArgumentsException> { ProductService.get(noMode, "P001") }

        val noPassword = Context().setBaseUrl(server.baseUrl).setSecurityMode(SecurityMode.BASIC_AUTHENTICATION).setUsername("u")
        assertFailsWith<MalformedArgumentsException> { ProductService.get(noPassword, "P001") }

        val noKey = Context().setBaseUrl(server.baseUrl).setSecurityMode(SecurityMode.APIKEY_IDENTIFICATION)
        assertFailsWith<MalformedArgumentsException> { ProductService.get(noKey, "P001") }

        assertTrue(server.requests.isEmpty())
    }

    @Test
    fun `vendor number goes into the query of GET and the form of POST`() {
        val context = server.vendorContext().setVendorNumber("V001")
        server.enqueue(Xml.envelope(product()))
        ProductService.get(context, "P001")
        assertEquals("V001", server.lastRequest.query["vendorNumber"])

        server.enqueue(Xml.envelope(product()))
        ProductService.create(
            context,
            com.labs64.netlicensing.domain.entity.impl
                .ProductImpl(),
        )
        assertEquals("V001", server.lastRequest.form["vendorNumber"])
    }

    @Test
    fun `path segments and filters are percent-encoded`() {
        server.enqueue(Xml.envelope(product("A/B {x}"), paging = true))
        ProductService.get(server.vendorContext(), "A/B {x}")
        assertEquals("product/A%2FB%20%7Bx%7D", server.lastRequest.rawPath)

        server.enqueue(Xml.envelope(paging = true))
        ProductService.list(server.vendorContext(), "page=0;items={10}")
        assertEquals("page=0;items={10}", server.lastRequest.query["filter"])
    }

    @Test
    fun `an error with infos becomes a ServiceException with status and error id`() {
        server.enqueue(Xml.error("NotFoundException", "requested product does not exist"), status = 400)

        val e = assertFailsWith<ServiceException> { ProductService.get(server.vendorContext(), "P404") }
        assertEquals(400, e.statusCode)
        assertEquals(Response.Status.BAD_REQUEST, e.status)
        assertEquals("NotFoundException", e.errorId)
        assertEquals("NotFoundException: Requested product does not exist", e.message)
        assertTrue(
            e.errorResponse!!
                .infos.info
                .isNotEmpty(),
        )
    }

    @Test
    fun `an error id of an unusual status is still reported`() {
        server.enqueue(Xml.error("TooManyRequests", "slow down", type = "WARNING"), status = 499)

        val e = assertFailsWith<ServiceException> { ProductService.get(server.vendorContext(), "P001") }
        assertEquals(499, e.statusCode)
        assertNull(e.status)
        assertEquals("TooManyRequests", e.errorId)
    }

    @Test
    fun `an HTML error page becomes a RestException with the status`() {
        server.enqueue(FakeResponse(400, "<html><body>Bad</body></html>", "text/html"))

        val e = assertFailsWith<RestException> { ProductService.get(server.vendorContext(), "P001") }
        assertEquals(400, e.statusCode)
        assertEquals("NetLicensing request failed with HTTP status 400 Bad Request", e.message)
    }

    @Test
    fun `an empty server error becomes a RestException`() {
        server.enqueue(FakeResponse(503, ""))

        val e = assertFailsWith<RestException> { ProductService.get(server.vendorContext(), "P001") }
        assertEquals(503, e.statusCode)
    }

    @Test
    fun `an unexpected redirect status becomes a RestException`() {
        server.enqueue(FakeResponse(304, ""))

        val e = assertFailsWith<RestException> { ProductService.get(server.vendorContext(), "P001") }
        assertEquals(304, e.statusCode)
        assertTrue(e.message!!.startsWith("Unsupported response status 304"))
    }

    @Test
    fun `a success answer that is not XML is reported as a wrong format`() {
        server.enqueue(FakeResponse(200, "{\"json\":true}", "application/json"))
        assertFailsWith<WrongResponseFormatException> { ProductService.get(server.vendorContext(), "P001") }

        server.enqueue(FakeResponse(200, "<other/>"))
        assertFailsWith<WrongResponseFormatException> { ProductService.get(server.vendorContext(), "P001") }
    }

    @Test
    fun `XML with a DOCTYPE is rejected`() {
        val xxe =
            "<?xml version=\"1.0\"?><!DOCTYPE netlicensing [<!ENTITY x SYSTEM \"file:///etc/passwd\">]>" +
                "<netlicensing xmlns=\"http://netlicensing.labs64.com/schema/context\"><items>&x;</items></netlicensing>"
        server.enqueue(xxe)

        assertFailsWith<WrongResponseFormatException> { ProductService.get(server.vendorContext(), "P001") }
    }

    @Test
    fun `an answer without the expected item is reported as a wrong format`() {
        server.enqueue(Xml.envelope())
        assertFailsWith<WrongResponseFormatException> { ProductService.get(server.vendorContext(), "P001") }

        server.enqueue(FakeResponse(204, ""))
        assertFailsWith<WrongResponseFormatException> { ProductService.get(server.vendorContext(), "P001") }
    }

    @Test
    fun `a slow answer fails with a RestException after the timeout`() {
        server.enqueue(FakeResponse(body = Xml.envelope(product()), delayMillis = 2000))
        val context = server.vendorContext().setTimeout(Duration.ofMillis(300))

        val e = assertFailsWith<RestException> { ProductService.get(context, "P001") }
        assertNull(e.statusCode)
        assertTrue(e.message!!.startsWith("Request to NetLicensing failed"))
    }

    @Test
    fun `a refused connection fails with a RestException`() {
        val port = ServerSocket(0).use { it.localPort }
        val context = server.vendorContext().setBaseUrl("http://127.0.0.1:$port/core/v2/rest")

        val e = assertFailsWith<RestException> { TokenService.list(context, null) }
        assertTrue(NetLicensingException::class.java.isInstance(e))
        assertTrue(e.contains(java.net.ConnectException::class.java))
        assertTrue(e.rootCause is java.net.ConnectException)
        assertTrue(e.mostSpecificCause is java.net.ConnectException)
    }

    @Test
    fun `a custom configuration sets the user agent`() {
        val context = server.vendorContext()
        context.setObject(
            RestProvider.Configuration::class.java,
            object : RestProvider.Configuration {
                override val userAgent = "MyApp/1.0"
                override val isLoggingEnabled = false
            },
        )
        server.enqueue(Xml.envelope(product()))
        ProductService.get(context, "P001")

        assertEquals("MyApp/1.0", server.lastRequest.header("User-Agent"))
    }

    @Test
    fun `request returns null for an answer without content`() {
        server.enqueue(FakeResponse(204, ""))
        assertNull(NetLicensingService.request(server.vendorContext(), "GET", "product", null, null))
    }

    @Test
    fun `context defaults`() {
        val context = Context()
        assertEquals(Constants.DEFAULT_BASE_URL, context.getBaseUrl())
        assertEquals(Context.DEFAULT_TIMEOUT, context.getTimeout())
        assertFailsWith<IllegalArgumentException> { context.setTimeout(Duration.ZERO) }

        context.setPublicKey("-----BEGIN PUBLIC KEY-----\nAB\r\nCD\n-----END PUBLIC KEY-----\n")
        assertEquals("ABCD", context.getPublicKey())
    }
}
