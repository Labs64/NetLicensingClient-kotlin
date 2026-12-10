package com.labs64.netlicensing.domain.vo

import com.labs64.netlicensing.domain.Constants
import java.math.BigDecimal

/** An amount with its currency code. */
class Money {
    var amount: BigDecimal? = null

    var currencyCode: String? = null

    companion object {
        /**
         * Parses a price and its currency as they appear in responses.
         *
         * @throws IllegalArgumentException if the price is not a decimal, the currency is unknown, or only one of
         * the two is given.
         */
        fun convertPrice(
            rawPrice: String?,
            rawCurrency: String?,
        ): Money {
            val target = Money()
            if (!rawPrice.isNullOrBlank()) {
                target.amount =
                    rawPrice.trim().toBigDecimalOrNull()
                        ?: throw IllegalArgumentException("'${Constants.PRICE}' format is not correct, expected '0.00' format")
                if (rawCurrency.isNullOrBlank()) {
                    throw IllegalArgumentException(
                        "'${Constants.PRICE}' field must be accompanied with the '${Constants.CURRENCY}' field",
                    )
                }
                if (Currency.parseValueSafe(rawCurrency) == null) {
                    throw IllegalArgumentException("Unsupported currency: $rawCurrency")
                }
                target.currencyCode = rawCurrency
            } else if (!rawCurrency.isNullOrBlank()) {
                throw IllegalArgumentException(
                    "'${Constants.CURRENCY}' field can not be used without the '${Constants.PRICE}' field",
                )
            }
            return target
        }
    }
}
