package com.labs64.netlicensing.domain.vo

/** Events that trigger a notification (webhook). */
enum class NotificationEvent {
    LICENSEE_CREATED,
    LICENSE_CREATED,
    WARNING_LEVEL_CHANGED,
    PAYMENT_TRANSACTION_PROCESSED,
    ;

    companion object {
        /** Returns the event with the given name, ignoring case, or null for an unknown value. */
        fun parseValueSafe(value: String?): NotificationEvent? = entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) }
    }
}
