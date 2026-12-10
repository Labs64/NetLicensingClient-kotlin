package com.labs64.netlicensing.service

import com.labs64.netlicensing.domain.Constants
import com.labs64.netlicensing.domain.EntityFactory
import com.labs64.netlicensing.domain.vo.Context
import com.labs64.netlicensing.domain.vo.MetaInfo
import com.labs64.netlicensing.domain.vo.Page
import com.labs64.netlicensing.domain.vo.SecurityMode
import com.labs64.netlicensing.exception.MalformedArgumentsException
import com.labs64.netlicensing.exception.NetLicensingException
import com.labs64.netlicensing.exception.RestException
import com.labs64.netlicensing.exception.ServiceException
import com.labs64.netlicensing.exception.WrongResponseFormatException
import com.labs64.netlicensing.provider.RestProvider
import com.labs64.netlicensing.provider.RestProviderJersey
import com.labs64.netlicensing.schema.SchemaFunction
import com.labs64.netlicensing.schema.context.Netlicensing
import com.labs64.netlicensing.util.CheckUtils
import com.labs64.netlicensing.util.XmlUtils
import jakarta.ws.rs.HttpMethod
import jakarta.ws.rs.core.Form
import jakarta.ws.rs.core.MediaType
import jakarta.ws.rs.core.MultivaluedMap
import jakarta.ws.rs.core.Response

/**
 * Sends requests to NetLicensing and turns the responses into entities. The entity services (ProductService,
 * LicenseeService and so on) use it; call it directly only for requests they do not offer.
 */
object NetLicensingService {
    private val entityFactory = EntityFactory()

    /** Raw HTTP response: status, headers, content type and body text. */
    internal class RawResponse(
        val statusCode: Int,
        val headers: MultivaluedMap<String, Any>?,
        val contentType: String?,
        val body: String?,
    )

    @Throws(NetLicensingException::class)
    internal fun <RES> get(
        context: Context,
        urlTemplate: String,
        queryParams: MutableMap<String, Any?>,
        resultType: Class<RES>,
        vararg meta: MetaInfo,
    ): RES {
        val netlicensing =
            request(context, HttpMethod.GET, urlTemplate, null, queryParams)
                ?: throw WrongResponseFormatException("Service response is empty")
        fillMeta(netlicensing, meta)
        return entityFactory.create(netlicensing, resultType)
    }

    @Throws(NetLicensingException::class)
    internal fun delete(
        context: Context,
        urlTemplate: String,
        queryParams: MutableMap<String, Any?>?,
    ) {
        request(context, HttpMethod.DELETE, urlTemplate, null, queryParams)
    }

    @Throws(NetLicensingException::class)
    internal fun <RES> post(
        context: Context,
        urlTemplate: String,
        request: Form,
        resultType: Class<RES>,
        vararg meta: MetaInfo,
    ): RES? {
        val netlicensing = request(context, HttpMethod.POST, urlTemplate, request, null) ?: return null
        fillMeta(netlicensing, meta)
        return entityFactory.create(netlicensing, resultType)
    }

    @Throws(NetLicensingException::class)
    internal fun <RES : Any> list(
        context: Context,
        urlTemplate: String,
        queryParams: MutableMap<String, Any?>,
        resultType: Class<RES>,
    ): Page<RES> {
        val netlicensing = request(context, HttpMethod.GET, urlTemplate, null, queryParams)
        return entityFactory.createPage(netlicensing, resultType)
    }

    /**
     * Sends a request and parses the response.
     *
     * @param urlTemplate path relative to the base URL, for example `product/P001`.
     * @param request form for `POST` requests.
     * @param queryParams query parameters for `GET` and `DELETE` requests.
     * @return the response, or null when it has no content (HTTP 204).
     * @throws ServiceException if NetLicensing rejected the request.
     * @throws RestException if no usable response was received.
     */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun request(
        context: Context,
        method: String,
        urlTemplate: String,
        request: Form?,
        queryParams: MutableMap<String, Any?>?,
    ): Netlicensing? {
        val response = send(context, method, urlTemplate, request, queryParams, MediaType.APPLICATION_XML)
        return parse(response)
    }

    /** Parses the body of a successful response; null when it has none. */
    @Throws(NetLicensingException::class)
    internal fun parse(response: RawResponse): Netlicensing? {
        if (response.body.isNullOrBlank()) {
            return null
        }
        return XmlUtils.unmarshal(response.body)
    }

    /**
     * Sends a request and returns the raw response, or throws when the status is not 2xx.
     *
     * @param accept the `Accept` header, for example `application/xml` or `text/html`.
     */
    @Throws(NetLicensingException::class)
    internal fun send(
        context: Context,
        method: String,
        urlTemplate: String,
        request: Form?,
        queryParams: MutableMap<String, Any?>?,
        accept: String,
    ): RawResponse {
        CheckUtils.paramNotNull(context, "context")

        var form = request
        var query = queryParams
        val vendorNumber = context.getVendorNumber()
        if (!vendorNumber.isNullOrBlank()) {
            if (HttpMethod.POST == method) {
                form = (form ?: Form()).param(Constants.Vendor.VENDOR_NUMBER, vendorNumber)
            } else {
                query = (query ?: HashMap()).also { it[Constants.Vendor.VENDOR_NUMBER] = vendorNumber }
            }
        }

        val restProvider = RestProviderJersey(context.getBaseUrl()!!)
        configure(restProvider, context)
        restProvider.accept(accept)
        restProvider.timeout(context.getTimeout())

        val response = restProvider.call(method, urlTemplate, form, String::class.java, query)
        val raw = RawResponse(response.statusCode, response.headers, response.contentType, response.entity)

        if (raw.statusCode in 200..299) {
            return raw
        }
        throw toException(raw)
    }

    private fun toException(response: RawResponse): NetLicensingException {
        val statusText = statusText(response.statusCode)
        if (response.statusCode in 400..599) {
            val errorResponse =
                try {
                    if (response.body.isNullOrBlank()) null else XmlUtils.unmarshal(response.body)
                } catch (e: WrongResponseFormatException) {
                    null // not XML, for example an HTML error page
                }
            if (SchemaFunction.hasErrorInfos(errorResponse)) {
                return ServiceException(response.statusCode, response.headers, errorResponse)
            }
            return RestException(
                "NetLicensing request failed with HTTP status $statusText",
                null,
                response.statusCode,
            )
        }
        return RestException("Unsupported response status $statusText", null, response.statusCode)
    }

    private fun statusText(statusCode: Int): String {
        val reason = Response.Status.fromStatusCode(statusCode)?.reasonPhrase
        return if (reason == null) statusCode.toString() else "$statusCode $reason"
    }

    private fun fillMeta(
        netlicensing: Netlicensing,
        meta: Array<out MetaInfo>,
    ) {
        if (meta.isNotEmpty() && netlicensing.id != null) {
            meta[0].setValue(Constants.PROP_ID, netlicensing.id)
        }
    }

    @Throws(NetLicensingException::class)
    private fun configure(
        restProvider: RestProvider,
        context: Context,
    ) {
        when (context.getSecurityMode()) {
            SecurityMode.BASIC_AUTHENTICATION -> {
                val username = context.getUsername()
                val password = context.getPassword()
                if (username.isNullOrEmpty() || password == null) {
                    throw MalformedArgumentsException("Basic authentication needs a username and a password")
                }
                restProvider.authenticate(username, password)
            }

            SecurityMode.APIKEY_IDENTIFICATION -> {
                val apiKey = context.getApiKey()
                if (apiKey.isNullOrEmpty()) {
                    throw MalformedArgumentsException("API key identification needs an API key")
                }
                restProvider.authenticate(apiKey)
            }

            SecurityMode.ANONYMOUS_IDENTIFICATION -> {}

            null -> {
                throw MalformedArgumentsException("Security mode must be specified")
            }
        }
        val config = context.getObject(RestProvider.Configuration::class.java)
        if (config is RestProvider.Configuration) {
            restProvider.configure(config)
        }
    }
}
