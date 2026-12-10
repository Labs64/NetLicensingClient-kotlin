package com.labs64.netlicensing.schema.converter

import com.labs64.netlicensing.domain.Constants
import com.labs64.netlicensing.domain.vo.Composition
import com.labs64.netlicensing.domain.vo.ValidationResult
import com.labs64.netlicensing.exception.ConversionException
import com.labs64.netlicensing.schema.context.Item
import com.labs64.netlicensing.schema.context.List
import com.labs64.netlicensing.schema.context.Netlicensing
import java.util.GregorianCalendar
import java.util.TimeZone

class ItemsToValidationResultConverter : Converter<Netlicensing, ValidationResult> {
    @Throws(ConversionException::class)
    override fun convert(source: Netlicensing?): ValidationResult {
        val target = ValidationResult()
        if (source == null) {
            return target
        }

        source.ttl?.let { ttl ->
            target.ttl = (ttl.toGregorianCalendar() as GregorianCalendar).apply { timeZone = TimeZone.getTimeZone("UTC") }
        }

        val items = source.items ?: return target
        for (item in items.item) {
            if (Constants.ValidationResult.VALIDATION_RESULT_TYPE != item.type) {
                continue
            }
            val productModuleNumber =
                item.property.firstOrNull { it.name == Constants.ProductModule.PRODUCT_MODULE_NUMBER }?.value
                    ?: throw ConversionException(
                        "Validation item does not contain property '${Constants.ProductModule.PRODUCT_MODULE_NUMBER}'",
                    )
            val composition = toComposition(item)
            target.setProductModuleValidation(productModuleNumber, composition)
        }
        return target
    }

    companion object {
        /** Converts the properties and nested lists of an item, except its product module number. */
        internal fun toComposition(item: Item): Composition {
            val composition = Composition()
            for (property in item.property) {
                if (property.name != Constants.ProductModule.PRODUCT_MODULE_NUMBER) {
                    composition.put(property.name, property.value)
                }
            }
            for (list in item.list) {
                composition.put(list.name, convertList(list))
            }
            return composition
        }

        private fun convertList(list: List): Composition {
            val composition = Composition()
            for (property in list.property) {
                composition.put(property.name, property.value)
            }
            for (sublist in list.list) {
                composition.put(sublist.name, convertList(sublist))
            }
            return composition
        }
    }
}
