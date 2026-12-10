package com.labs64.netlicensing.schema.converter

import com.labs64.netlicensing.domain.Constants
import com.labs64.netlicensing.domain.entity.Notification
import com.labs64.netlicensing.domain.entity.impl.NotificationImpl
import com.labs64.netlicensing.domain.vo.NotificationEvent
import com.labs64.netlicensing.domain.vo.NotificationProtocol
import com.labs64.netlicensing.exception.ConversionException
import com.labs64.netlicensing.schema.SchemaFunction
import com.labs64.netlicensing.schema.context.Item

class ItemToNotificationConverter : ItemToEntityBaseConverter<Notification>() {
    @Throws(ConversionException::class)
    override fun convert(source: Item?): Notification {
        val target = super.convert(source)
        if (source == null) {
            return target
        }
        val properties = source.property
        target.name = SchemaFunction.propertyByName(properties, Constants.NAME).value
        target.events =
            SchemaFunction
                .propertyByName(properties, Constants.Notification.EVENTS)
                .value
                ?.split(',')
                ?.mapNotNull { NotificationEvent.parseValueSafe(it) }
                ?.toMutableSet()
                ?: LinkedHashSet()
        target.protocol =
            NotificationProtocol.parseValueSafe(SchemaFunction.propertyByName(properties, Constants.Notification.PROTOCOL).value)
        target.endpoint = SchemaFunction.propertyByName(properties, Constants.Notification.ENDPOINT).value
        target.payload = SchemaFunction.propertyByName(properties, Constants.Notification.PAYLOAD).value

        for (property in properties) {
            if (property.name !in NotificationImpl.reservedProps) {
                target.addProperty(property.name, property.value)
            }
        }
        return target
    }

    override fun newTarget(): Notification = NotificationImpl()
}
