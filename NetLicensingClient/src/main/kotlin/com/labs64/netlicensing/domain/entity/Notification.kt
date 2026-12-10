package com.labs64.netlicensing.domain.entity

import com.labs64.netlicensing.domain.vo.NotificationEvent
import com.labs64.netlicensing.domain.vo.NotificationProtocol

/** A webhook: NetLicensing calls [endpoint] when one of the [events] happens. */
interface Notification : BaseEntity {
    /** Name of the notification. Required. */
    var name: String?

    /** Events that trigger the notification. At least one is required. */
    var events: MutableSet<NotificationEvent>

    /** Delivery protocol. Defaults to [NotificationProtocol.WEBHOOK]. */
    var protocol: NotificationProtocol?

    /** URL that receives the webhook. Required for [NotificationProtocol.WEBHOOK]. */
    var endpoint: String?

    /** Optional custom payload sent with the webhook. */
    var payload: String?

    fun addEvent(event: NotificationEvent)
}
