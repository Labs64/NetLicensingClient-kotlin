package com.labs64.netlicensing.domain.vo

import com.labs64.netlicensing.domain.Constants
import java.io.Serializable
import java.util.Calendar
import java.util.TimeZone

/**
 * Result of a licensee validation: one [Composition] per product module, keyed by product module number.
 *
 * The keys inside a composition depend on the licensing model; `valid` is always there.
 */
class ValidationResult : Serializable {
    /**
     * Time until which the result may be used without validating again. Taken from the response; when the response
     * has none, one day from the time of the validation.
     */
    var ttl: Calendar? =
        Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            add(Calendar.MINUTE, Constants.ValidationResult.DEFAULT_TTL_MINUTES)
        }

    private val entries: MutableMap<String, Composition> = LinkedHashMap()

    /** Results by product module number. */
    val validations: Map<String, Composition>
        get() = entries

    /** Returns the result of the product module, or null when the response has none. */
    fun getProductModuleValidation(productModuleNumber: String): Composition? = entries[productModuleNumber]

    fun setProductModuleValidation(
        productModuleNumber: String,
        productModuleValidation: Composition,
    ) {
        entries[productModuleNumber] = productModuleValidation
    }

    fun put(
        productModuleNumber: String,
        key: String,
        value: String,
    ) {
        entries.getOrPut(productModuleNumber) { Composition() }.put(key, value)
    }

    override fun toString(): String =
        entries.entries.joinToString(", ", "ValidationResult [", "]") { "ProductModule<${it.key}>${it.value}" }

    companion object {
        private const val serialVersionUID = 1L
    }
}
