package com.labs64.netlicensing.exception

/** The response signature is missing, malformed or does not match the public key of the context. */
class BadSignatureException
    @JvmOverloads
    constructor(
        message: String,
        cause: Throwable? = null,
    ) : NetLicensingException(message, cause)
