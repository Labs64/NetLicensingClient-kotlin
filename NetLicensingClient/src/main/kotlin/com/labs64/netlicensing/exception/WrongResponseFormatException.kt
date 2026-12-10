package com.labs64.netlicensing.exception

/** The response is not the NetLicensing XML that the client expected. */
class WrongResponseFormatException
    @JvmOverloads
    constructor(
        message: String,
        cause: Throwable? = null,
    ) : NetLicensingException(message, cause)
