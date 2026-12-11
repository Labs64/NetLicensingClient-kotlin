package com.labs64.netlicensing.domain.vo

import java.util.concurrent.ConcurrentHashMap

open class GenericContext<T : Any>(
    val valueClass: Class<T>,
) {
    private var contextMap: MutableMap<String, Any> = ConcurrentHashMap()

    protected fun getContextMap(): MutableMap<String, Any> = contextMap

    fun containsKey(key: String): Boolean = getContextMap().containsKey(key)

    fun containsKey(key: Class<*>): Boolean = getContextMap().containsKey(key.name)

    /** Stores [value] under [key]; a null [value] removes the key. */
    fun setValue(
        key: String,
        value: T?,
    ): GenericContext<T> {
        if (value == null) {
            getContextMap().remove(key)
        } else {
            getContextMap()[key] = value
        }
        return this
    }

    fun setValue(
        key: Class<*>,
        value: T?,
    ): GenericContext<T> = setValue(key.name, value)

    fun setValue(value: T?): GenericContext<T> =
        if (value == null) {
            this
        } else {
            setValue(value.javaClass, value)
        }

    fun getValue(key: String): T? {
        val value = getContextMap()[key]
        return if (value != null && valueClass.isAssignableFrom(value.javaClass)) {
            valueClass.cast(value)
        } else {
            null
        }
    }

    fun getValue(key: Class<*>): T? = getValue(key.name)

    /** Stores [value] under [key]; a null [value] removes the key. */
    fun setObject(
        key: String,
        value: Any?,
    ): GenericContext<T> {
        if (value == null) {
            getContextMap().remove(key)
        } else {
            getContextMap()[key] = value
        }
        return this
    }

    fun setObject(
        key: Class<*>,
        value: Any?,
    ): GenericContext<T> = setObject(key.name, value)

    fun setObject(value: Any?): GenericContext<T> =
        if (value == null) {
            this
        } else {
            setObject(value.javaClass, value)
        }

    fun getObject(key: String): Any? = getContextMap()[key]

    fun getObject(key: Class<*>): Any? = getObject(key.name)
}
