package com.labs64.netlicensing.util

import com.labs64.netlicensing.exception.MalformedArgumentsException

/** Argument checks. They throw [MalformedArgumentsException] before any request is sent. */
object CheckUtils {
    @Throws(MalformedArgumentsException::class)
    @JvmStatic
    fun paramNotNull(
        parameter: Any?,
        parameterName: String,
    ) {
        if (parameter == null) {
            throw MalformedArgumentsException("Parameter '$parameterName' cannot be null")
        }
    }

    @Throws(MalformedArgumentsException::class)
    @JvmStatic
    fun paramNotEmpty(
        parameter: String?,
        parameterName: String,
    ) {
        if (parameter.isNullOrBlank()) {
            throw MalformedArgumentsException("Parameter '$parameterName' cannot be null or empty string")
        }
    }
}
