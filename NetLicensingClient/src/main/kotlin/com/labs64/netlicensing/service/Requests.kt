package com.labs64.netlicensing.service

import com.labs64.netlicensing.domain.Constants
import com.labs64.netlicensing.domain.vo.Context
import com.labs64.netlicensing.exception.NetLicensingException
import com.labs64.netlicensing.exception.WrongResponseFormatException
import com.labs64.netlicensing.provider.PathEncoder
import jakarta.ws.rs.core.Form

/** Request building blocks shared by the services. */
internal object Requests {
    /** Path of an endpoint plus encoded segments, for example `product/P%2F1`. */
    fun path(
        endpoint: String,
        vararg segments: String,
    ): String = endpoint + segments.joinToString("") { "/" + PathEncoder.encode(it) }

    /** Query parameters with the optional filter. */
    fun filter(filter: String?): MutableMap<String, Any?> {
        val params = HashMap<String, Any?>()
        if (!filter.isNullOrBlank()) {
            params[Constants.FILTER] = filter
        }
        return params
    }

    /** Query parameters of a delete with the `forceCascade` flag. */
    fun cascade(forceCascade: Boolean): MutableMap<String, Any?> = hashMapOf(Constants.CASCADE to forceCascade)

    /** Adds [name]=[value] to the form when the value is not blank. */
    fun Form.paramIfSet(
        name: String,
        value: String?,
    ): Form = if (value.isNullOrBlank()) this else param(name, value)

    /** Sends a POST that must answer with one item of [resultType]. */
    @Throws(NetLicensingException::class)
    fun <T> postItem(
        context: Context,
        path: String,
        form: Form,
        resultType: Class<T>,
    ): T =
        NetLicensingService.post(context, path, form, resultType)
            ?: throw WrongResponseFormatException("Service response is empty")
}
