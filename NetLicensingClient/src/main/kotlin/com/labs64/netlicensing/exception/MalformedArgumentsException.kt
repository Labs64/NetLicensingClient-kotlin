package com.labs64.netlicensing.exception

/** A method was called with a missing or invalid argument. Nothing was sent to NetLicensing. */
class MalformedArgumentsException
    @JvmOverloads
    constructor(
        message: String,
        cause: Throwable? = null,
    ) : NetLicensingException(message, cause)
