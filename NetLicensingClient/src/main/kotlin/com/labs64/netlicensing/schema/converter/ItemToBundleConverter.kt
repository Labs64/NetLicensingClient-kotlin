package com.labs64.netlicensing.schema.converter

import com.labs64.netlicensing.domain.Constants
import com.labs64.netlicensing.domain.entity.Bundle
import com.labs64.netlicensing.domain.entity.impl.BundleImpl
import com.labs64.netlicensing.domain.vo.Currency
import com.labs64.netlicensing.exception.ConversionException
import com.labs64.netlicensing.schema.SchemaFunction
import com.labs64.netlicensing.schema.context.Item

class ItemToBundleConverter : ItemToEntityBaseConverter<Bundle>() {
    @Throws(ConversionException::class)
    override fun convert(source: Item?): Bundle {
        val target = super.convert(source) as BundleImpl
        if (source == null) {
            return target
        }
        val properties = source.property
        target.name = SchemaFunction.propertyByName(properties, Constants.NAME).value
        target.description = SchemaFunction.propertyByName(properties, Constants.Bundle.DESCRIPTION).value
        SchemaFunction.propertyByName(properties, Constants.PRICE).value?.takeIf { it.isNotBlank() }?.let {
            target.price = it.trim().toBigDecimal()
        }
        target.currency = Currency.parseValueSafe(SchemaFunction.propertyByName(properties, Constants.CURRENCY).value)
        target.productNumber = SchemaFunction.propertyByName(properties, Constants.Bundle.PRODUCT_NUMBER).value
        target.licenseTemplateNumbers =
            splitList(SchemaFunction.propertyByName(properties, Constants.Bundle.LICENSE_TEMPLATE_NUMBERS).value)
        target.staleLicenseTemplateNumbers =
            splitList(SchemaFunction.propertyByName(properties, Constants.Bundle.STALE_LICENSE_TEMPLATE_NUMBERS).value)

        for (property in properties) {
            if (property.name !in BundleImpl.reservedProps) {
                target.addProperty(property.name, property.value)
            }
        }
        return target
    }

    override fun newTarget(): Bundle = BundleImpl()

    private fun splitList(value: String?): MutableList<String> =
        value
            ?.split(',')
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.toMutableList() ?: ArrayList()
}
