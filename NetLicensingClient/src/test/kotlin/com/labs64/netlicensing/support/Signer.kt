package com.labs64.netlicensing.support

import org.w3c.dom.Document
import org.xml.sax.InputSource
import java.io.StringReader
import java.io.StringWriter
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.util.Base64
import javax.xml.crypto.dsig.CanonicalizationMethod
import javax.xml.crypto.dsig.DigestMethod
import javax.xml.crypto.dsig.SignatureMethod
import javax.xml.crypto.dsig.Transform
import javax.xml.crypto.dsig.XMLSignatureFactory
import javax.xml.crypto.dsig.dom.DOMSignContext
import javax.xml.crypto.dsig.spec.C14NMethodParameterSpec
import javax.xml.crypto.dsig.spec.TransformParameterSpec
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.transform.TransformerFactory
import javax.xml.transform.dom.DOMSource
import javax.xml.transform.stream.StreamResult

/** Signs XML documents the way NetLicensing does: enveloped signature over the whole document, first child of root. */
object Signer {
    val keyPair: KeyPair by lazy { KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair() }

    val otherKeyPair: KeyPair by lazy { KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair() }

    /** Public key of [keyPair] as a PEM text. */
    fun publicKeyPem(pair: KeyPair = keyPair): String =
        "-----BEGIN PUBLIC KEY-----\n" + Base64.getMimeEncoder(64, "\n".toByteArray()).encodeToString(pair.public.encoded) +
            "\n-----END PUBLIC KEY-----\n"

    fun sign(
        xml: String,
        pair: KeyPair = keyPair,
        signatureMethod: String = SignatureMethod.RSA_SHA1,
        digestMethod: String = DigestMethod.SHA1,
        referenceUri: String = "",
        extraReference: Boolean = false,
        signingKey: java.security.Key = pair.private,
    ): String {
        val document = parse(xml)
        val idElements = document.getElementsByTagNameNS("*", "*")
        for (i in 0 until idElements.length) {
            val element = idElements.item(i) as org.w3c.dom.Element
            if (element.hasAttribute("Id")) {
                element.setIdAttribute("Id", true)
            }
        }
        val factory = XMLSignatureFactory.getInstance("DOM")
        val transforms =
            listOf(
                factory.newTransform(Transform.ENVELOPED, null as TransformParameterSpec?),
            )
        val references =
            mutableListOf(factory.newReference(referenceUri, factory.newDigestMethod(digestMethod, null), transforms, null, null))
        if (extraReference) {
            references.add(factory.newReference("", factory.newDigestMethod(digestMethod, null), transforms, null, null))
        }
        val signedInfo =
            factory.newSignedInfo(
                factory.newCanonicalizationMethod(CanonicalizationMethod.INCLUSIVE_WITH_COMMENTS, null as C14NMethodParameterSpec?),
                factory.newSignatureMethod(signatureMethod, null),
                references,
            )
        val root = document.documentElement
        val signContext = DOMSignContext(signingKey, root, root.firstChild)
        factory.newXMLSignature(signedInfo, null).sign(signContext)
        return write(document)
    }

    fun parse(xml: String): Document =
        DocumentBuilderFactory
            .newInstance()
            .apply { isNamespaceAware = true }
            .newDocumentBuilder()
            .parse(InputSource(StringReader(xml)))

    fun write(document: Document): String {
        val writer = StringWriter()
        TransformerFactory.newInstance().newTransformer().transform(DOMSource(document), StreamResult(writer))
        return writer.toString()
    }
}
