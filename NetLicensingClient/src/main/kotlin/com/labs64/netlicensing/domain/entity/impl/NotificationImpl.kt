package com.labs64.netlicensing.domain.entity.impl

import com.labs64.netlicensing.domain.Constants
import com.labs64.netlicensing.domain.entity.Notification
import com.labs64.netlicensing.domain.vo.NotificationEvent
import com.labs64.netlicensing.domain.vo.NotificationProtocol
import jakarta.ws.rs.core.MultivaluedMap

class NotificationImpl :
    BaseEntityImpl(),
    Notification {
    override var name: String? = null

    override var events: MutableSet<NotificationEvent> = LinkedHashSet()

    override var protocol: NotificationProtocol? = NotificationProtocol.WEBHOOK

    override var endpoint: String? = null

    override var payload: String? = null

    override fun addEvent(event: NotificationEvent) {
        events.add(event)
    }

    override fun asPropertiesMap(): MultivaluedMap<String, Any> {
        val map = super.asPropertiesMap()
        map.add(Constants.NAME, name)
        if (events.isNotEmpty()) {
            map.add(Constants.Notification.EVENTS, events.joinToString(","))
        }
        map.add(Constants.Notification.PROTOCOL, protocol)
        map.add(Constants.Notification.ENDPOINT, endpoint)
        map.add(Constants.Notification.PAYLOAD, payload)
        return map
    }

    companion object {
        private const val serialVersionUID = 1L

        val reservedProps: List<String>
            get() =
                BaseEntityImpl.reservedProps +
                    listOf(
                        Constants.NAME,
                        Constants.Notification.EVENTS,
                        Constants.Notification.PROTOCOL,
                        Constants.Notification.ENDPOINT,
                        Constants.Notification.PAYLOAD,
                    )
    }
}
