package com.labs64.netlicensing.service

import com.labs64.netlicensing.domain.Constants
import com.labs64.netlicensing.domain.entity.Notification
import com.labs64.netlicensing.domain.vo.Context
import com.labs64.netlicensing.domain.vo.Page
import com.labs64.netlicensing.exception.NetLicensingException
import com.labs64.netlicensing.util.CheckUtils

/** Notifications: webhooks that NetLicensing calls on events such as a new licensee. */
object NotificationService {
    /** Creates a notification. Name, events and endpoint are required. */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun create(
        context: Context,
        notification: Notification,
    ): Notification {
        CheckUtils.paramNotNull(notification, "notification")
        return Requests.postItem(
            context,
            Constants.Notification.ENDPOINT_PATH,
            notification.asRequestForm(),
            Notification::class.java,
        )
    }

    /**
     * Returns the notification with the given number.
     *
     * @throws ServiceException with error id NotFoundException (HTTP 400) when no entity has the given number.
     * @throws MalformedArgumentsException when a number is blank.
     */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun get(
        context: Context,
        number: String,
    ): Notification {
        CheckUtils.paramNotEmpty(number, "number")
        return NetLicensingService.get(
            context,
            Requests.path(Constants.Notification.ENDPOINT_PATH, number),
            HashMap(),
            Notification::class.java,
        )
    }

    /** Returns one page of notifications; [filter] is optional. */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun list(
        context: Context,
        filter: String?,
    ): Page<Notification> =
        NetLicensingService.list(
            context,
            Constants.Notification.ENDPOINT_PATH,
            Requests.filter(filter),
            Notification::class.java,
        )

    /**
     * Updates the notification with the given number.
     *
     * @throws ServiceException with error id NotFoundException (HTTP 400) when no entity has the given number.
     * @throws MalformedArgumentsException when a number is blank.
     */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun update(
        context: Context,
        number: String,
        notification: Notification,
    ): Notification {
        CheckUtils.paramNotEmpty(number, "number")
        CheckUtils.paramNotNull(notification, "notification")
        return Requests.postItem(
            context,
            Requests.path(Constants.Notification.ENDPOINT_PATH, number),
            notification.asRequestForm(),
            Notification::class.java,
        )
    }

    /**
     * Deletes the notification.
     *
     * @throws ServiceException with error id NotFoundException (HTTP 400) when no entity has the given number.
     * @throws MalformedArgumentsException when a number is blank.
     */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun delete(
        context: Context,
        number: String,
    ) {
        CheckUtils.paramNotEmpty(number, "number")
        NetLicensingService.delete(context, Requests.path(Constants.Notification.ENDPOINT_PATH, number), null)
    }
}
