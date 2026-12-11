package com.labs64.netlicensing.service

import com.labs64.netlicensing.domain.Constants
import com.labs64.netlicensing.domain.entity.PaymentMethod
import com.labs64.netlicensing.domain.vo.Context
import com.labs64.netlicensing.domain.vo.Page
import com.labs64.netlicensing.exception.NetLicensingException
import com.labs64.netlicensing.util.CheckUtils

/** Payment methods of the NetShop, such as PayPal and Stripe. They cannot be created or deleted. */
object PaymentMethodService {
    /**
     * Returns the payment method with the given number, for example `PAYPAL`.
     *
     * @throws ServiceException with error id NotFoundException (HTTP 400) when no entity has the given number.
     * @throws MalformedArgumentsException when a number is blank.
     */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun get(
        context: Context,
        number: String,
    ): PaymentMethod {
        CheckUtils.paramNotEmpty(number, "number")
        return NetLicensingService.get(
            context,
            Requests.path(Constants.PaymentMethod.ENDPOINT_PATH, number),
            HashMap(),
            PaymentMethod::class.java,
        )
    }

    /** Returns the payment methods; [filter] is optional. */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun list(
        context: Context,
        filter: String?,
    ): Page<PaymentMethod> =
        NetLicensingService.list(
            context,
            Constants.PaymentMethod.ENDPOINT_PATH,
            Requests.filter(filter),
            PaymentMethod::class.java,
        )

    /**
     * Updates the payment method, for example to activate it.
     *
     * @throws ServiceException with error id NotFoundException (HTTP 400) when no entity has the given number.
     * @throws MalformedArgumentsException when a number is blank.
     */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun update(
        context: Context,
        number: String,
        paymentMethod: PaymentMethod,
    ): PaymentMethod {
        CheckUtils.paramNotEmpty(number, "number")
        CheckUtils.paramNotNull(paymentMethod, "paymentMethod")
        return Requests.postItem(
            context,
            Requests.path(Constants.PaymentMethod.ENDPOINT_PATH, number),
            paymentMethod.asRequestForm(),
            PaymentMethod::class.java,
        )
    }
}
