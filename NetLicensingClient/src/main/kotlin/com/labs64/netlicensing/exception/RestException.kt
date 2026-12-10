package com.labs64.netlicensing.exception

/**
 * The request did not complete: the connection failed or timed out, or the server answered with an error that
 * carries no NetLicensing error details (for example an HTML page).
 *
 * @property statusCode HTTP status of the response, or null when no response was received.
 */
class RestException
    @JvmOverloads
    constructor(
        message: String,
        cause: Throwable? = null,
        val statusCode: Int? = null,
    ) : NetLicensingException(message, cause)
