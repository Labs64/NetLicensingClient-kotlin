package com.labs64.netlicensing.domain.vo

import java.io.Serializable

/**
 * A value or a tree of named values, as returned by validation and reporting. A leaf has a [value]; a node has
 * named entries.
 *
 * Example: `result.getProductModuleValidation("M001")?.get("valid")?.value` gives `"true"` or `"false"`.
 */
class Composition : Serializable {
    private val entries: MutableMap<String, Composition> = LinkedHashMap()

    var value: String? = null

    constructor()

    constructor(value: String?) {
        this.value = value
    }

    /** Named entries of this node, in response order. Empty for a leaf. */
    val properties: Map<String, Composition>
        get() = entries

    /** Returns the entry named [key], or null. */
    operator fun get(key: String): Composition? = entries[key]

    fun put(
        key: String,
        value: String?,
    ) {
        entries[key] = Composition(value)
    }

    fun put(
        key: String,
        value: Composition,
    ) {
        entries[key] = value
    }

    override fun toString(): String {
        if (value != null) {
            return value!!
        }
        return entries.entries.joinToString(", ", "{", "}") { "${it.key}=${it.value}" }
    }

    companion object {
        private const val serialVersionUID = 1L
    }
}
