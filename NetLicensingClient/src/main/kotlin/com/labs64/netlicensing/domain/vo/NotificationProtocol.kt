package com.labs64.netlicensing.domain.vo

/** How a notification is delivered. */
enum class NotificationProtocol {
    /** HTTP POST to the notification endpoint. */
    WEBHOOK,
    ;

    companion object {
        /** Returns the protocol with the given name, ignoring case, or null for an unknown value. */
        fun parseValueSafe(value: String?): NotificationProtocol? = entries.firstOrNull { it.name.equals(value, ignoreCase = true) }
    }
}
