package com.labs64.netlicensing.provider

/** Percent-encodes path segments and query values (RFC 3986): everything except unreserved characters. */
internal object PathEncoder {
    private const val UNRESERVED = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-._~"
    private const val HEX = "0123456789ABCDEF"

    fun encode(value: String): String {
        val result = StringBuilder(value.length)
        for (byte in value.toByteArray(Charsets.UTF_8)) {
            val char = (byte.toInt() and 0xFF).toChar()
            if (char in UNRESERVED) {
                result.append(char)
            } else {
                val code = byte.toInt() and 0xFF
                result.append('%').append(HEX[code shr 4]).append(HEX[code and 0x0F])
            }
        }
        return result.toString()
    }

    /** Joins path segments with `/`, encoding each one. */
    fun path(vararg segments: String): String = segments.joinToString("/") { encode(it) }
}
