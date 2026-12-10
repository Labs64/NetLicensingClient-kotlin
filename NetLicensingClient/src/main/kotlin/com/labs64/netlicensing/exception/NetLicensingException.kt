package com.labs64.netlicensing.exception

/**
 * Base class of every exception the client throws. Catch this type to handle all NetLicensing errors in one place.
 */
abstract class NetLicensingException : Exception {
    constructor(message: String) : super(message)

    constructor(message: String, cause: Throwable?) : super(message, cause)

    /** The innermost cause, or null when there is none. */
    val rootCause: Throwable?
        get() {
            var rootCause: Throwable? = null
            var cause: Throwable? = cause
            while (cause != null && cause !== rootCause) {
                rootCause = cause
                cause = cause.cause
            }
            return rootCause
        }

    /** The innermost cause, or this exception when there is no cause. */
    val mostSpecificCause: Throwable
        get() = rootCause ?: this

    /** Returns true when this exception or one of its causes is an instance of [exType]. */
    operator fun contains(exType: Class<out Throwable>?): Boolean {
        if (exType == null) {
            return false
        }
        var current: Throwable? = this
        while (current != null) {
            if (exType.isInstance(current)) {
                return true
            }
            if (current.cause === current) {
                break
            }
            current = current.cause
        }
        return false
    }
}
