package com.labs64.netlicensing.domain.entity

import jakarta.ws.rs.core.Form
import java.io.Serializable

interface BaseEntity : Serializable {
    var number: String?

    var active: Boolean?

    val properties: MutableMap<String, String>?

    fun addProperty(
        property: String,
        value: String,
    )

    fun removeProperty(property: String?)

    fun asRequestForm(): Form
}
