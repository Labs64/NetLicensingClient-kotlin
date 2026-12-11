package com.labs64.netlicensing.provider

import com.labs64.netlicensing.exception.MalformedArgumentsException
import com.labs64.netlicensing.exception.RestException
import com.labs64.netlicensing.provider.auth.Authentication
import java.time.Duration

/** Sends HTTP requests to the NetLicensing API. */
interface RestProvider {
    interface Configuration {
        val userAgent: String

        /** Has no effect: the provider logs nothing. */
        @Deprecated("Has no effect; the provider logs nothing.")
        val isLoggingEnabled: Boolean
    }

    /**
     * Sends one request.
     *
     * @param method HTTP method, `GET`, `POST` or `DELETE`.
     * @param urlTemplate path relative to the base URL, with each segment already percent-encoded.
     * @param request form for `POST` requests, null otherwise.
     * @param responseType type to read the body as; the client always reads `String`.
     * @param queryParams query parameters; null values are skipped.
     * @throws RestException if no response was received.
     * @throws MalformedArgumentsException if the base URL or the path cannot be used.
     */
    @Throws(RestException::class, MalformedArgumentsException::class)
    fun <REQ, RES> call(
        method: String,
        urlTemplate: String,
        request: REQ,
        responseType: Class<RES>,
        queryParams: Map<String, Any?>?,
    ): RestResponse<RES>

    fun authenticate(
        username: String,
        password: String,
    ): RestProvider

    fun authenticate(token: String): RestProvider

    fun authenticate(authentication: Authentication): RestProvider

    fun configure(configuration: Configuration)

    /** Sets the `Accept` header of the requests. */
    fun accept(mediaType: String): RestProvider = this

    /** Sets the connect and read timeout of the requests. */
    fun timeout(timeout: Duration): RestProvider = this
}
