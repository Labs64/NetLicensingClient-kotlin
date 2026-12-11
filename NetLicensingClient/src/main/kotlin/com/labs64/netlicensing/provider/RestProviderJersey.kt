package com.labs64.netlicensing.provider

import com.labs64.netlicensing.exception.MalformedArgumentsException
import com.labs64.netlicensing.exception.RestException
import com.labs64.netlicensing.provider.auth.Authentication
import com.labs64.netlicensing.util.PackageUtils
import jakarta.ws.rs.ProcessingException
import jakarta.ws.rs.client.Client
import jakarta.ws.rs.client.ClientBuilder
import jakarta.ws.rs.client.Entity
import jakarta.ws.rs.core.Form
import jakarta.ws.rs.core.HttpHeaders
import jakarta.ws.rs.core.MediaType
import org.glassfish.jersey.client.ClientProperties
import java.time.Duration
import java.util.Base64

/**
 * [RestProvider] based on the Jersey client. All instances share one thread-safe Jersey client; credentials,
 * `Accept` and timeouts are set per request.
 */
class RestProviderJersey(
    private val basePath: String,
) : AbstractRestProvider() {
    private var acceptType: String = MediaType.APPLICATION_XML
    private var timeout: Duration? = null

    init {
        configure(JerseyDefaultConfig())
    }

    override fun accept(mediaType: String): RestProvider {
        acceptType = mediaType
        return this
    }

    override fun timeout(timeout: Duration): RestProvider {
        this.timeout = timeout
        return this
    }

    override fun <REQ, RES> call(
        method: String,
        urlTemplate: String,
        request: REQ,
        responseType: Class<RES>,
        queryParams: Map<String, Any?>?,
    ): RestResponse<RES> {
        val builder =
            try {
                var target = client.target(basePath).path(urlTemplate)
                queryParams?.forEach { (name, value) ->
                    if (value != null) {
                        target = target.queryParam(name, encodeQueryValue(value.toString()))
                    }
                }
                target
                    .request(acceptType)
                    .header(HttpHeaders.USER_AGENT, configuration!!.userAgent)
            } catch (e: IllegalArgumentException) {
                throw MalformedArgumentsException("The base URL is not usable: ${e.message}", e)
            } catch (e: IllegalStateException) {
                // Jersey builds the URI when the request is created
                throw MalformedArgumentsException("The base URL is not usable: ${e.message}", e)
            }
        authentication?.let { builder.header(HttpHeaders.AUTHORIZATION, basicAuthorization(it)) }
        timeout?.let {
            val millis = it.toMillis().coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            builder.property(ClientProperties.CONNECT_TIMEOUT, millis)
            builder.property(ClientProperties.READ_TIMEOUT, millis)
        }

        try {
            val response =
                if (method == "POST" || method == "PUT") {
                    val form = request as? Form ?: Form()
                    builder.method(method, Entity.entity(form, MediaType.APPLICATION_FORM_URLENCODED_TYPE))
                } else {
                    builder.method(method)
                }
            response.use {
                val restResponse = RestResponse<RES>()
                restResponse.statusCode = it.status
                restResponse.headers = it.headers
                restResponse.contentType = it.getHeaderString(HttpHeaders.CONTENT_TYPE)
                restResponse.entity = if (it.hasEntity()) it.readEntity(responseType) else null
                return restResponse
            }
        } catch (e: ProcessingException) {
            val reason = e.cause?.let { cause -> "${cause.javaClass.simpleName}: ${cause.message}" } ?: e.message
            throw RestException("Request to NetLicensing failed: $reason", e)
        }
    }

    private inner class JerseyDefaultConfig : RestProvider.Configuration {
        override val userAgent: String
            get() =
                "NetLicensing/Kotlin " + PackageUtils.getImplementationVersion() + " (Kotlin " +
                    KotlinVersion.CURRENT + "; Java " + System.getProperty("java.version") + ")"

        override val isLoggingEnabled: Boolean
            get() = false
    }

    companion object {
        /** One client for all requests: creating a Jersey client is expensive, and the client is thread-safe. */
        private val client: Client by lazy { ClientBuilder.newClient() }

        private fun basicAuthorization(auth: Authentication): String {
            val credentials = "${auth.username}:${auth.password}".toByteArray(Charsets.UTF_8)
            return "Basic " + Base64.getEncoder().encodeToString(credentials)
        }

        /**
         * Percent-encodes a query value. Jersey keeps existing `%XX` sequences, and would otherwise read `{` and `}`
         * as template variables.
         */
        private fun encodeQueryValue(value: String): String = PathEncoder.encode(value)
    }
}
