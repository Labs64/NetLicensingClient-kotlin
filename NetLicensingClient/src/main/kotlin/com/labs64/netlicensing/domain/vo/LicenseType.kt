package com.labs64.netlicensing.domain.vo

/** License types: what a license grants. */
enum class LicenseType {
    FEATURE,
    TIMEVOLUME,
    FLOATING,
    QUANTITY,
    ;

    companion object {
        /**
         * Returns the license type with the given name, ignoring case.
         *
         * @throws IllegalArgumentException for an unknown name.
         */
        fun parseValue(value: String?): LicenseType =
            parseValueSafe(value) ?: throw IllegalArgumentException("Unknown license type: $value")

        /** Like [parseValue], but returns null for an unknown name. */
        fun parseValueSafe(value: String?): LicenseType? = entries.firstOrNull { it.name.equals(value, ignoreCase = true) }
    }
}
