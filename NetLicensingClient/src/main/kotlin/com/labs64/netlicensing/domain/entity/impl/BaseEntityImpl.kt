package com.labs64.netlicensing.domain.entity.impl

import com.labs64.netlicensing.domain.Constants
import com.labs64.netlicensing.domain.entity.BaseEntity
import com.labs64.netlicensing.util.Visitable
import jakarta.ws.rs.core.Form
import jakarta.ws.rs.core.MultivaluedHashMap
import jakarta.ws.rs.core.MultivaluedMap
import java.math.BigDecimal
import java.util.concurrent.ConcurrentHashMap

abstract class BaseEntityImpl :
    Visitable(),
    BaseEntity {
    override var number: String? = null

    override var active: Boolean? = null

    override var properties: MutableMap<String, String>? = null
        get() {
            if (field == null) {
                this.properties = ConcurrentHashMap()
            }
            return field
        }

    override fun addProperty(
        property: String,
        value: String,
    ) {
        properties?.set(property, value)
    }

    override fun removeProperty(property: String?) {
        properties?.remove(property)
    }

    override fun toString(): String = toString(asPropertiesMap())

    override fun asRequestForm(): Form {
        val form = Form()
        for ((key, value1) in asPropertiesMap()) {
            for (value in value1) {
                if (value != null) {
                    form.param(key, if (value is BigDecimal) value.toPlainString() else value.toString())
                }
            }
        }
        return form
    }

    protected open fun asPropertiesMap(): MultivaluedMap<String, Any> {
        val map = MultivaluedHashMap<String, Any>()
        map.add(Constants.NUMBER, number)
        map.add(Constants.ACTIVE, active)
        if (properties != null) {
            for ((key, value) in properties!!) {
                map.add(key, value)
            }
        }
        return map
    }

    protected fun toString(propMap: MultivaluedMap<String, Any>): String {
        val props =
            propMap.entries.mapNotNull { (key, values) ->
                val present = values.orEmpty().filterNotNull()
                if (present.isEmpty()) {
                    null
                } else {
                    val text = present.joinToString(",")
                    key + "=" + if (text.length > 50) text.substring(0, 50) else text
                }
            }
        return props.joinToString(", ", javaClass.simpleName + " [", "]")
    }

    companion object {
        val reservedProps: MutableList<String>
            get() {
                val reserved = ArrayList<String>()
                reserved.add(Constants.ID)
                reserved.add(Constants.NUMBER)
                reserved.add(Constants.ACTIVE)
                reserved.add(Constants.DELETED)
                return reserved
            }
    }
}
