package com.labs64.netlicensing.util

import com.labs64.netlicensing.domain.vo.Context
import com.labs64.netlicensing.exception.BadSignatureException
import com.labs64.netlicensing.exception.NetLicensingException
import com.labs64.netlicensing.schema.context.Netlicensing
import org.w3c.dom.Document
import org.w3c.dom.Element
import java.security.KeyFactory
import java.security.PublicKey
import java.security.SignatureException
import java.security.spec.X509EncodedKeySpec
import java.util.Base64
import javax.xml.crypto.KeySelector
import javax.xml.crypto.dsig.CanonicalizationMethod
import javax.xml.crypto.dsig.DigestMethod
import javax.xml.crypto.dsig.Reference
import javax.xml.crypto.dsig.SignatureMethod
import javax.xml.crypto.dsig.Transform
import javax.xml.crypto.dsig.XMLSignature
import javax.xml.crypto.dsig.XMLSignatureFactory
import javax.xml.crypto.dsig.dom.DOMValidateContext

/**
 * Verifies the XML signature (XML-DSig) of NetLicensing validation responses.
 *
 * NetLicensing signs a validation response when the request used an API key that has a private key. The signature
 * covers the whole document and is checked against the public key set with [Context.setPublicKey].
 *
 * NetLicensing signs with RSA-SHA1, which the JDK's secure validation mode rejects. This class turns that mode off
 * and enforces the rules that matter itself: one signature at the document root, one reference to the whole
 * document, only the enveloped-signature and canonicalization transforms, RSA with a SHA digest, and the key from
 * the context (never a key embedded in the document).
 */
object SignatureUtils {
    private val SIGNATURE_METHODS =
        setOf(
            SignatureMethod.RSA_SHA1,
            SignatureMethod.RSA_SHA256,
            SignatureMethod.RSA_SHA384,
            SignatureMethod.RSA_SHA512,
        )

    private val DIGEST_METHODS = setOf(DigestMethod.SHA1, DigestMethod.SHA256, DigestMethod.SHA384, DigestMethod.SHA512)

    private val CANONICALIZATION_METHODS =
        setOf(
            CanonicalizationMethod.INCLUSIVE,
            CanonicalizationMethod.INCLUSIVE_WITH_COMMENTS,
            CanonicalizationMethod.EXCLUSIVE,
            CanonicalizationMethod.EXCLUSIVE_WITH_COMMENTS,
        )

    private val TRANSFORMS = CANONICALIZATION_METHODS + Transform.ENVELOPED

    /**
     * Checks the signature of [response] against the public key of [context]. Does nothing when the context has no
     * public key.
     *
     * The object is written back to XML for the check. Prefer [check] with the XML text when you have it.
     *
     * @throws BadSignatureException if the signature is missing or does not match.
     */
    @Throws(BadSignatureException::class)
    @JvmStatic
    fun check(
        context: Context,
        response: Netlicensing,
    ) {
        val publicKey = context.getPublicKey()
        if (publicKey.isNullOrEmpty()) {
            return
        }
        val document =
            try {
                XmlUtils.marshalToDocument(response)
            } catch (e: Exception) {
                throw BadSignatureException("Could not prepare the response for the signature check: ${e.message}", e)
            }
        verify(document, publicKey)
    }

    /**
     * Checks the signature of the XML document [xml] against the public key of [context]. Does nothing when the
     * context has no public key.
     *
     * @throws BadSignatureException if the signature is missing or does not match.
     * @throws NetLicensingException if [xml] is not well-formed.
     */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun check(
        context: Context,
        xml: String,
    ) {
        val publicKey = context.getPublicKey()
        if (publicKey.isNullOrEmpty()) {
            return
        }
        verify(XmlUtils.parse(xml), publicKey)
    }

    /**
     * Checks the signature of [response] against [publicKeyByteArray], the Base64 text of an X.509 (PEM body)
     * RSA public key.
     *
     * @throws SignatureException if the key is unusable or the signature is missing or does not match.
     */
    @Throws(SignatureException::class)
    @JvmStatic
    fun check(
        response: Netlicensing,
        publicKeyByteArray: ByteArray,
    ) {
        val document =
            try {
                XmlUtils.marshalToDocument(response)
            } catch (e: Exception) {
                throw SignatureException("Could not prepare the response for the signature check", e)
            }
        verifySignature(document, parsePublicKey(String(publicKeyByteArray, Charsets.US_ASCII)))
    }

    internal fun verify(
        document: Document,
        publicKey: String,
    ) {
        try {
            verifySignature(document, parsePublicKey(publicKey))
        } catch (e: SignatureException) {
            throw BadSignatureException(e.message ?: "Response signature verification failure", e)
        }
    }

    private fun parsePublicKey(base64: String): PublicKey {
        try {
            val encoded = Base64.getMimeDecoder().decode(base64.replace(Regex("-----[A-Z ]+-----"), ""))
            return KeyFactory.getInstance("RSA").generatePublic(X509EncodedKeySpec(encoded))
        } catch (e: Exception) {
            throw SignatureException("Public key is not a Base64-encoded X.509 RSA public key", e)
        }
    }

    private fun verifySignature(
        document: Document,
        publicKey: PublicKey,
    ) {
        val root = document.documentElement ?: throw SignatureException("Response is empty")
        val signatures = document.getElementsByTagNameNS(XMLSignature.XMLNS, "Signature")
        if (signatures.length == 0) {
            throw SignatureException("Response is not signed")
        }
        val signatureElement = signatures.item(0) as Element
        if (signatures.length > 1 || signatureElement.parentNode !== root) {
            throw SignatureException("Response must contain exactly one signature, at the document root")
        }

        val validateContext = DOMValidateContext(KeySelector.singletonKeySelector(publicKey), signatureElement)
        // Secure validation rejects RSA-SHA1, which NetLicensing uses; the equivalent checks are made below.
        validateContext.setProperty("org.jcp.xml.dsig.secureValidation", java.lang.Boolean.FALSE)

        val signature =
            try {
                XMLSignatureFactory.getInstance("DOM").unmarshalXMLSignature(validateContext)
            } catch (e: Exception) {
                throw SignatureException("Response signature is malformed", e)
            }

        val signedInfo = signature.signedInfo
        if (signedInfo.signatureMethod.algorithm !in SIGNATURE_METHODS) {
            throw SignatureException("Unsupported signature method ${signedInfo.signatureMethod.algorithm}")
        }
        if (signedInfo.canonicalizationMethod.algorithm !in CANONICALIZATION_METHODS) {
            throw SignatureException("Unsupported canonicalization ${signedInfo.canonicalizationMethod.algorithm}")
        }
        val references = signedInfo.references
        val reference = references.singleOrNull() as Reference?
        if (reference == null || reference.uri != "") {
            throw SignatureException("Signature must have exactly one reference, to the whole document")
        }
        if (reference.digestMethod.algorithm !in DIGEST_METHODS) {
            throw SignatureException("Unsupported digest method ${reference.digestMethod.algorithm}")
        }
        if (reference.transforms.any { (it as Transform).algorithm !in TRANSFORMS }) {
            throw SignatureException("Signature uses an unsupported transform")
        }

        val valid =
            try {
                signature.validate(validateContext)
            } catch (e: Exception) {
                throw SignatureException("Response signature could not be verified", e)
            }
        if (!valid) {
            throw SignatureException("Response signature verification failure")
        }
    }
}
