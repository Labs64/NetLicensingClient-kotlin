package com.labs64.netlicensing.exception

/** A response item could not be converted into an entity, for example because a value is malformed. */
class ConversionException
    @JvmOverloads
    constructor(
        message: String,
        cause: Throwable? = null,
    ) : NetLicensingException(message, cause)
