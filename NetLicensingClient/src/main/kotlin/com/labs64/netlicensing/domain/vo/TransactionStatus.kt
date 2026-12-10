package com.labs64.netlicensing.domain.vo

/** Status of a transaction. The API uses [PENDING] and [CLOSED]; [CANCELLED] is kept for compatibility. */
enum class TransactionStatus {
    PENDING,
    CLOSED,
    CANCELLED,
    ;

    companion object {
        /** Returns the status with the given name, ignoring case, or null for an unknown value. */
        fun parseValueSafe(value: String?): TransactionStatus? = entries.firstOrNull { it.name.equals(value, ignoreCase = true) }
    }
}
