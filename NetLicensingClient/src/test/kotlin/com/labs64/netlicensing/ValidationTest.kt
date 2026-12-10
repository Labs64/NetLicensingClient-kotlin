package com.labs64.netlicensing

import com.labs64.netlicensing.domain.Constants
import com.labs64.netlicensing.domain.vo.Context
import com.labs64.netlicensing.domain.vo.MetaInfo
import com.labs64.netlicensing.domain.vo.ValidationParameters
import com.labs64.netlicensing.exception.BadSignatureException
import com.labs64.netlicensing.exception.ConversionException
import com.labs64.netlicensing.exception.MalformedArgumentsException
import com.labs64.netlicensing.exception.WrongResponseFormatException
import com.labs64.netlicensing.service.LicenseeService
import com.labs64.netlicensing.service.ValidationService
import com.labs64.netlicensing.support.FakeResponse
import com.labs64.netlicensing.support.FakeServer
import com.labs64.netlicensing.support.Signer
import com.labs64.netlicensing.support.Xml
import com.labs64.netlicensing.support.apiKeyContext
import com.labs64.netlicensing.support.resource
import com.labs64.netlicensing.support.vendorContext
import com.labs64.netlicensing.util.SignatureUtils
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import java.security.SignatureException
import javax.xml.crypto.dsig.DigestMethod
import javax.xml.crypto.dsig.SignatureMethod
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ValidationTest {
    private val server = FakeServer()

    @AfterEach
    fun stop() = server.close()

    private val validationXml =
        Xml.envelope(
            Xml.item(
                "ProductModuleValidation",
                mapOf("productModuleNumber" to "M001", "valid" to "true", "licensingModel" to "Floating", "productModuleName" to "Core"),
                listOf(
                    Xml.ListNode("session-1", mapOf("sessionId" to "s1", "valid" to "true")),
                    Xml.ListNode("feature", mapOf("valid" to "false"), listOf(Xml.ListNode("detail", mapOf("reason" to "expired")))),
                ),
            ),
            Xml.item("ProductModuleValidation", mapOf("productModuleNumber" to "M002", "valid" to "false")),
            Xml.item("SomethingElse", mapOf("x" to "y")),
            ttl = "2026-12-10T10:00:00Z",
            id = "response-1",
        )

    @Test
    fun `validation sends the parameters and reads the result`() {
        server.enqueue(validationXml)
        val params =
            ValidationParameters().apply {
                productNumber = "P001"
                licenseeName = "Customer"
                licenseeProperties!!["region"] = "EU"
                dryRun = true
                forOfflineUse = true
                put("M001", "sessionId", "s1")
                put("M001", "action", "checkOut")
                setProductModuleValidationParameters("M002", mutableMapOf("nodeSecret" to "n2"))
            }
        val meta = MetaInfo()

        val result = LicenseeService.validate(server.vendorContext(), "L001", params, meta)

        val request = server.lastRequest
        assertEquals("POST", request.method)
        assertEquals("licensee/L001/validate", request.rawPath)
        assertEquals(
            mapOf(
                "productNumber" to "P001",
                "licenseeName" to "Customer",
                "region" to "EU",
                "dryRun" to "true",
                "forOfflineUse" to "true",
                "productModuleNumber0" to "M001",
                "sessionId0" to "s1",
                "action0" to "checkOut",
                "productModuleNumber1" to "M002",
                "nodeSecret1" to "n2",
            ),
            request.form,
        )

        assertEquals("response-1", meta.getValue(Constants.PROP_ID))
        assertEquals(setOf("M001", "M002"), result.validations.keys)
        val m1 = result.getProductModuleValidation("M001")!!
        assertEquals("true", m1["valid"]!!.value)
        assertEquals("Floating", m1["licensingModel"]!!.value)
        assertNull(m1["productModuleNumber"])
        assertEquals("s1", m1["session-1"]!!["sessionId"]!!.value)
        assertEquals("expired", m1["feature"]!!["detail"]!!["reason"]!!.value)
        assertEquals("false", result.getProductModuleValidation("M002")!!["valid"]!!.value)
        assertEquals(
            java.time.Instant
                .parse("2026-12-10T10:00:00Z")
                .toEpochMilli(),
            result.ttl!!.timeInMillis,
        )
        assertTrue(result.toString().startsWith("ValidationResult [ProductModule<M001>{valid=true"))
    }

    @Test
    fun `validation without parameters sends an empty form`() {
        server.enqueue(Xml.envelope())
        val result = ValidationService.validate(server.vendorContext(), "L001", null)
        assertTrue(server.lastRequest.form.isEmpty())
        assertTrue(result.validations.isEmpty())
        assertNotNull(result.ttl)
    }

    @Test
    fun `a validation item without product module number is a conversion error`() {
        server.enqueue(Xml.envelope(Xml.item("ProductModuleValidation", mapOf("valid" to "true"))))
        assertFailsWith<ConversionException> { ValidationService.validate(server.vendorContext(), "L001", null) }
    }

    @Test
    fun `an empty validation response is a wrong format`() {
        server.enqueue(FakeResponse(204))
        assertFailsWith<WrongResponseFormatException> { ValidationService.validate(server.vendorContext(), "L001", null) }
    }

    @Test
    fun `online validation with API key and public key checks the signature`() {
        val context = server.apiKeyContext().also { it.setPublicKey(Signer.publicKeyPem()) }

        server.enqueue(Signer.sign(validationXml))
        assertEquals("true", ValidationService.validate(context, "L001", null).getProductModuleValidation("M001")!!["valid"]!!.value)

        server.enqueue(validationXml)
        val unsigned = assertFailsWith<BadSignatureException> { ValidationService.validate(context, "L001", null) }
        assertEquals("Response is not signed", unsigned.message)

        server.enqueue(Signer.sign(validationXml, Signer.otherKeyPair))
        assertFailsWith<BadSignatureException> { ValidationService.validate(context, "L001", null) }

        server.enqueue(Signer.sign(validationXml).replace(">true<", ">false<"))
        assertFailsWith<BadSignatureException> { ValidationService.validate(context, "L001", null) }
    }

    @Test
    fun `online validation with basic authentication does not expect a signature`() {
        val context = server.vendorContext().also { it.setPublicKey(Signer.publicKeyPem()) }
        server.enqueue(validationXml)
        assertEquals(2, ValidationService.validate(context, "L001", null).validations.size)
    }

    @Test
    fun `offline validation from the XML text`() {
        val context = Context().also { it.setPublicKey(Signer.publicKeyPem()) }
        server.enqueue(Signer.sign(validationXml, signatureMethod = SignatureMethod.RSA_SHA256, digestMethod = DigestMethod.SHA256))

        val file =
            ValidationService.retrieveValidationFileXml(
                server.apiKeyContext(),
                "L001",
                ValidationParameters().apply {
                    forOfflineUse =
                        true
                },
            )
        val result = ValidationService.validateOffline(context, file)
        assertEquals("true", result.getProductModuleValidation("M001")!!["valid"]!!.value)

        assertFailsWith<BadSignatureException> { ValidationService.validateOffline(context, file.replace(">true<", ">false<")) }
        assertFailsWith<MalformedArgumentsException> { ValidationService.validateOffline(Context(), file) }
    }

    @Test
    fun `offline validation of a file signed by NetLicensing`() {
        val file = resource("signature/validation-signed.xml")
        val context = Context().also { it.setPublicKey(resource("signature/public.pem")) }

        val result = ValidationService.validateOffline(context, file)
        assertEquals("true", result.getProductModuleValidation("Msb-DEMO")!!["valid"]!!.value)
        assertEquals("Subscription", result.getProductModuleValidation("Msb-DEMO")!!["licensingModel"]!!.value)

        val other = Context().also { it.setPublicKey(resource("signature/public-other.pem")) }
        assertFailsWith<BadSignatureException> { ValidationService.validateOffline(other, file) }
    }

    @Test
    fun `offline validation of a parsed file object`() {
        // A parsed file is written back to XML for the check; that works for the layout NetLicensing writes (ns2 prefix).
        val signed =
            Signer.sign(
                com.labs64.netlicensing.util.XmlUtils
                    .marshalToString(
                        com.labs64.netlicensing.util.XmlUtils
                            .unmarshal(validationXml),
                    ),
            )
        server.enqueue(signed)
        val file = ValidationService.retrieveValidationFile(server.apiKeyContext(), "L001", null)!!
        val context = Context().also { it.setPublicKey(Signer.publicKeyPem()) }

        assertEquals(2, ValidationService.validateOffline(context, file).validations.size)
        assertFailsWith<MalformedArgumentsException> { ValidationService.validateOffline(Context(), file) }

        // The file from NetLicensing still verifies after parsing and writing it back.
        server.enqueue(resource("signature/validation-signed.xml"))
        val real = ValidationService.retrieveValidationFile(server.apiKeyContext(), "L001", null)!!
        val realContext = Context().also { it.setPublicKey(resource("signature/public.pem")) }
        assertEquals(1, ValidationService.validateOffline(realContext, real).validations.size)
        SignatureUtils.check(real, realContext.getPublicKey()!!.toByteArray())

        real.items.item[0]
            .property[1]
            .value = "false"
        assertFailsWith<BadSignatureException> { ValidationService.validateOffline(realContext, real) }
        assertFailsWith<SignatureException> { SignatureUtils.check(real, realContext.getPublicKey()!!.toByteArray()) }
    }

    @Test
    fun `signature rules`() {
        val context = Context().also { it.setPublicKey(Signer.publicKeyPem()) }

        // Accepted digest and signature algorithms.
        SignatureUtils.check(
            context,
            Signer.sign(validationXml, signatureMethod = SignatureMethod.RSA_SHA512, digestMethod = DigestMethod.SHA512),
        )

        // HMAC is refused, also when keyed with the public key text.
        val hmacKey = javax.crypto.spec.SecretKeySpec(context.getPublicKey()!!.toByteArray(), "HmacSHA256")
        val hmac = Signer.sign(validationXml, signatureMethod = SignatureMethod.HMAC_SHA256, signingKey = hmacKey)
        assertFailsWith<BadSignatureException> { SignatureUtils.check(context, hmac) }

        // A reference to part of the document, or more than one reference.
        val partial = Signer.sign(validationXml.replace("<items", "<items Id=\"part\""), referenceUri = "#part")
        assertFailsWith<BadSignatureException> { SignatureUtils.check(context, partial) }
        val twoRefs = Signer.sign(validationXml, extraReference = true)
        assertFailsWith<BadSignatureException> { SignatureUtils.check(context, twoRefs) }

        // Two signatures, or one that is not at the document root.
        val signed = Signer.sign(validationXml)
        val signatureElement = signed.substring(signed.indexOf("<Signature"), signed.indexOf("</Signature>") + "</Signature>".length)
        assertFailsWith<BadSignatureException> { SignatureUtils.check(context, signed.replace("<infos/>", "<infos/>$signatureElement")) }
        val moved = signed.replace(signatureElement, "").replace("<infos/>", "<infos>$signatureElement</infos>")
        assertFailsWith<BadSignatureException> { SignatureUtils.check(context, moved) }

        // Malformed signature and unusable key.
        assertFailsWith<BadSignatureException> {
            SignatureUtils.check(context, signed.replace("<SignatureMethod", "<Bogus").replace("</SignatureMethod", "</Bogus"))
        }
        assertFailsWith<BadSignatureException> { SignatureUtils.check(context, signed.replace("<SignatureValue>", "<SignatureValue>AAAA")) }
        val badKey = Context().also { it.setPublicKey("not a key") }
        assertFailsWith<BadSignatureException> { SignatureUtils.check(badKey, signed) }

        // Without a public key there is nothing to check.
        SignatureUtils.check(Context(), validationXml)
        SignatureUtils.check(
            Context(),
            com.labs64.netlicensing.schema.context
                .Netlicensing(),
        )
    }
}
