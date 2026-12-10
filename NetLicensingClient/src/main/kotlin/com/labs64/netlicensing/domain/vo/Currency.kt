package com.labs64.netlicensing.domain.vo

/** Currencies of prices. `NONE` stands for an empty value. */
enum class Currency {
    NONE,
    EUR,
    USD,
    ;

    companion object {
        /**
         * Returns the currency with the given code, ignoring case; [NONE] for a blank value.
         *
         * @throws IllegalArgumentException for an unknown code.
         */
        fun parseValue(value: String?): Currency {
            if (value != null && value.isBlank()) {
                return NONE
            }
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) }
                ?: throw IllegalArgumentException("Unknown currency: $value")
        }

        /** Like [parseValue], but returns null for an unknown code. */
        fun parseValueSafe(value: String?): Currency? = entries.firstOrNull { it.name.equals(value, ignoreCase = true) }
    }
}
