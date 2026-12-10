package com.labs64.netlicensing.domain

import com.labs64.netlicensing.domain.entity.Bundle
import com.labs64.netlicensing.domain.entity.Country
import com.labs64.netlicensing.domain.entity.License
import com.labs64.netlicensing.domain.entity.LicenseTemplate
import com.labs64.netlicensing.domain.entity.Licensee
import com.labs64.netlicensing.domain.entity.Notification
import com.labs64.netlicensing.domain.entity.PaymentMethod
import com.labs64.netlicensing.domain.entity.Product
import com.labs64.netlicensing.domain.entity.ProductModule
import com.labs64.netlicensing.domain.entity.Token
import com.labs64.netlicensing.domain.entity.Transaction
import com.labs64.netlicensing.domain.vo.LicenseTypeProperties
import com.labs64.netlicensing.domain.vo.LicensingModelProperties
import com.labs64.netlicensing.domain.vo.Page
import com.labs64.netlicensing.domain.vo.PageImpl
import com.labs64.netlicensing.domain.vo.ValidationResult
import com.labs64.netlicensing.exception.ConversionException
import com.labs64.netlicensing.exception.NetLicensingException
import com.labs64.netlicensing.exception.WrongResponseFormatException
import com.labs64.netlicensing.schema.context.Item
import com.labs64.netlicensing.schema.context.Netlicensing
import com.labs64.netlicensing.schema.converter.Converter
import com.labs64.netlicensing.schema.converter.ItemToBundleConverter
import com.labs64.netlicensing.schema.converter.ItemToCountryConverter
import com.labs64.netlicensing.schema.converter.ItemToLicenseConverter
import com.labs64.netlicensing.schema.converter.ItemToLicenseTemplateConverter
import com.labs64.netlicensing.schema.converter.ItemToLicenseTypePropertiesConverter
import com.labs64.netlicensing.schema.converter.ItemToLicenseeConverter
import com.labs64.netlicensing.schema.converter.ItemToLicensingModelPropertiesConverter
import com.labs64.netlicensing.schema.converter.ItemToNotificationConverter
import com.labs64.netlicensing.schema.converter.ItemToPaymentMethodConverter
import com.labs64.netlicensing.schema.converter.ItemToProductConverter
import com.labs64.netlicensing.schema.converter.ItemToProductModuleConverter
import com.labs64.netlicensing.schema.converter.ItemToTokenConverter
import com.labs64.netlicensing.schema.converter.ItemToTransactionConverter
import com.labs64.netlicensing.schema.converter.ItemsToValidationResultConverter
import com.labs64.netlicensing.util.Visitable

/** Turns response items into entities. */
class EntityFactory {
    @Throws(NetLicensingException::class)
    fun <T : Any> createPage(
        netlicensing: Netlicensing?,
        entityClass: Class<T>,
    ): Page<T> {
        val items = netlicensing?.items ?: throw WrongResponseFormatException("Service response is not a page response")
        val entities = ArrayList<T>()
        val linkedEntities = ArrayList<Any>()

        for (item in items.item) {
            // Item types this client does not know (added to the API later) are skipped.
            val itemEntityClass = entityClassOf(item) ?: continue
            if (entityClass.isAssignableFrom(itemEntityClass)) {
                entities.add(convert(item, entityClass))
            } else {
                linkedEntities.add(convert(item, itemEntityClass))
            }
        }

        if (linkedEntities.isNotEmpty()) {
            for (entity in entities) {
                if (entity is Visitable) {
                    try {
                        entity.accept(LinkedEntitiesPopulator(linkedEntities))
                    } catch (e: Exception) {
                        throw ConversionException("Error processing linked entities", e)
                    }
                }
            }
        }

        return PageImpl.createInstance(
            entities,
            items.pagenumber,
            items.itemsnumber,
            items.totalpages,
            items.totalitems,
            items.hasnext,
        )
    }

    @Suppress("UNCHECKED_CAST")
    @Throws(NetLicensingException::class)
    fun <T> create(
        netlicensing: Netlicensing,
        entityClass: Class<T>,
    ): T {
        if (entityClass == ValidationResult::class.java) {
            return ItemsToValidationResultConverter().convert(netlicensing) as T
        }
        val item =
            netlicensing.items?.item?.firstOrNull { isItemOfType(it, entityClass) }
                ?: throw WrongResponseFormatException(
                    "Service response doesn't contain item of type " + entityClass.simpleName,
                )
        return convert(item, entityClass)
    }

    private fun <T> convert(
        item: Item,
        entityClass: Class<T>,
    ): T {
        try {
            return converterFor(entityClass).convert(item)
        } catch (e: NetLicensingException) {
            throw e
        } catch (e: Exception) {
            throw ConversionException("Could not convert item of type '${item.type}': ${e.message}", e)
        }
    }

    private fun isItemOfType(
        item: Item,
        type: Class<*>,
    ): Boolean = type.simpleName == item.type || type.simpleName == item.type + "Properties"

    private fun entityClassOf(item: Item): Class<*>? = CONVERTERS.keys.firstOrNull { isItemOfType(item, it) }

    @Suppress("UNCHECKED_CAST")
    private fun <T> converterFor(entityClass: Class<T>): Converter<Item, T> {
        val converter =
            CONVERTERS[entityClass]
                ?: throw IllegalArgumentException("No converter is found for entity of class " + entityClass.name)
        return converter as Converter<Item, T>
    }

    private companion object {
        /** Converters by entity type. They hold no state, so one instance of each serves all threads. */
        val CONVERTERS: Map<Class<*>, Converter<Item, *>> =
            linkedMapOf(
                Country::class.java to ItemToCountryConverter(),
                LicenseTypeProperties::class.java to ItemToLicenseTypePropertiesConverter(),
                LicensingModelProperties::class.java to ItemToLicensingModelPropertiesConverter(),
                Product::class.java to ItemToProductConverter(),
                ProductModule::class.java to ItemToProductModuleConverter(),
                LicenseTemplate::class.java to ItemToLicenseTemplateConverter(),
                Licensee::class.java to ItemToLicenseeConverter(),
                License::class.java to ItemToLicenseConverter(),
                PaymentMethod::class.java to ItemToPaymentMethodConverter(),
                Token::class.java to ItemToTokenConverter(),
                Transaction::class.java to ItemToTransactionConverter(),
                Bundle::class.java to ItemToBundleConverter(),
                Notification::class.java to ItemToNotificationConverter(),
            )
    }
}
