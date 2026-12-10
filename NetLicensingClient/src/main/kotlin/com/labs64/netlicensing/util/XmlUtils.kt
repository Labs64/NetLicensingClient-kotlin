package com.labs64.netlicensing.util

import com.labs64.netlicensing.exception.WrongResponseFormatException
import com.labs64.netlicensing.schema.context.Netlicensing
import jakarta.xml.bind.JAXBContext
import jakarta.xml.bind.JAXBException
import org.w3c.dom.Document
import org.xml.sax.InputSource
import java.io.StringReader
import java.io.StringWriter
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Parses and writes NetLicensing XML. Parsing rejects DOCTYPE declarations, so external entities and entity
 * expansion attacks cannot reach the parser.
 */
internal object XmlUtils {
    private val jaxbContext: JAXBContext by lazy { JAXBContext.newInstance(Netlicensing::class.java) }

    private val documentBuilderFactory: DocumentBuilderFactory by lazy {
        DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
            isExpandEntityReferences = false
            isXIncludeAware = false
            setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
            setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
        }
    }

    /** Parses [xml] into a DOM document. */
    @Throws(WrongResponseFormatException::class)
    fun parse(xml: String): Document {
        try {
            val builder = documentBuilderFactory.newDocumentBuilder()
            builder.setErrorHandler(null)
            return builder.parse(InputSource(StringReader(xml)))
        } catch (e: Exception) {
            throw WrongResponseFormatException("Response is not well-formed XML: ${e.message}", e)
        }
    }

    /** Converts a DOM document into the NetLicensing response envelope. */
    @Throws(WrongResponseFormatException::class)
    fun unmarshal(document: Document): Netlicensing {
        try {
            val result = jaxbContext.createUnmarshaller().unmarshal(document)
            return result as? Netlicensing
                ?: throw WrongResponseFormatException("Response root element is not <netlicensing>")
        } catch (e: JAXBException) {
            throw WrongResponseFormatException("Response is not a NetLicensing document: ${e.message}", e)
        }
    }

    /** Parses [xml] into the NetLicensing response envelope. */
    @Throws(WrongResponseFormatException::class)
    fun unmarshal(xml: String): Netlicensing = unmarshal(parse(xml))

    /**
     * Writes [netlicensing] into a DOM document, without formatting, so that a signature still matches. Goes through
     * the XML text: marshalling straight into a DOM leaves out the namespace declarations that the signature covers.
     */
    @Throws(JAXBException::class, WrongResponseFormatException::class)
    fun marshalToDocument(netlicensing: Netlicensing): Document = parse(marshalToString(netlicensing))

    /** Writes [netlicensing] as an XML string. */
    @Throws(JAXBException::class)
    fun marshalToString(netlicensing: Netlicensing): String {
        val writer = StringWriter()
        jaxbContext.createMarshaller().marshal(netlicensing, writer)
        return writer.toString()
    }
}
