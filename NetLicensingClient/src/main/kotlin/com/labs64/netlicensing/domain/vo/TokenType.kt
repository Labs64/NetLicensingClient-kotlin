package com.labs64.netlicensing.domain.vo

/**
 * Token types. `APIKEY`: API key. `SHOP`: link to the NetShop for a licensee. `ACTION`: link for an action such as
 * opening the customer portal. `REGISTRATION` and `PASSWORDRESET` are kept for compatibility; the API no longer
 * lists them.
 */
enum class TokenType {
    DEFAULT,
    APIKEY,
    REGISTRATION,
    PASSWORDRESET,
    SHOP,
    ACTION,
    ;

    companion object {
        /** Returns the type with the given name, ignoring case, or null. */
        fun parseString(token: String?): TokenType? = entries.firstOrNull { it.name.equals(token, ignoreCase = true) }
    }
}
