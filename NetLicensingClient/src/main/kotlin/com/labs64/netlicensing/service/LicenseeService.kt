package com.labs64.netlicensing.service

import com.labs64.netlicensing.domain.Constants
import com.labs64.netlicensing.domain.entity.Licensee
import com.labs64.netlicensing.domain.vo.Context
import com.labs64.netlicensing.domain.vo.MetaInfo
import com.labs64.netlicensing.domain.vo.Page
import com.labs64.netlicensing.domain.vo.ValidationParameters
import com.labs64.netlicensing.domain.vo.ValidationResult
import com.labs64.netlicensing.exception.NetLicensingException
import com.labs64.netlicensing.service.Requests.paramIfSet
import com.labs64.netlicensing.util.CheckUtils
import jakarta.ws.rs.HttpMethod
import jakarta.ws.rs.core.Form

/** Licensees: your customers, or the devices and accounts that hold licenses. */
object LicenseeService {
    /** Creates a licensee of the product [productNumber]. */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun create(
        context: Context,
        productNumber: String,
        licensee: Licensee,
    ): Licensee {
        CheckUtils.paramNotEmpty(productNumber, "productNumber")
        CheckUtils.paramNotNull(licensee, "licensee")
        val form = licensee.asRequestForm().paramIfSet(Constants.Product.PRODUCT_NUMBER, productNumber)
        return Requests.postItem(context, Constants.Licensee.ENDPOINT_PATH, form, Licensee::class.java)
    }

    /**
     * Returns the licensee with the given number.
     *
     * @throws ServiceException with error id NotFoundException (HTTP 400) when no entity has the given number.
     * @throws MalformedArgumentsException when a number is blank.
     */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun get(
        context: Context,
        number: String,
    ): Licensee {
        CheckUtils.paramNotEmpty(number, "number")
        return NetLicensingService.get(
            context,
            Requests.path(Constants.Licensee.ENDPOINT_PATH, number),
            HashMap(),
            Licensee::class.java,
        )
    }

    /** Returns one page of licensees; [filter] is optional, for example `page=0;items=50`. */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun list(
        context: Context,
        filter: String?,
    ): Page<Licensee> =
        NetLicensingService.list(
            context,
            Constants.Licensee.ENDPOINT_PATH,
            Requests.filter(filter),
            Licensee::class.java,
        )

    /**
     * Updates the licensee with the given number.
     *
     * @throws ServiceException with error id NotFoundException (HTTP 400) when no entity has the given number.
     * @throws MalformedArgumentsException when a number is blank.
     */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun update(
        context: Context,
        number: String,
        licensee: Licensee,
    ): Licensee {
        CheckUtils.paramNotEmpty(number, "number")
        CheckUtils.paramNotNull(licensee, "licensee")
        return Requests.postItem(
            context,
            Requests.path(Constants.Licensee.ENDPOINT_PATH, number),
            licensee.asRequestForm(),
            Licensee::class.java,
        )
    }

    /**
     * Deletes the licensee; [forceCascade] also deletes its licenses.
     *
     * @throws ServiceException with error id NotFoundException (HTTP 400) when no entity has the given number.
     * @throws MalformedArgumentsException when a number is blank.
     */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun delete(
        context: Context,
        number: String,
        forceCascade: Boolean,
    ) {
        CheckUtils.paramNotEmpty(number, "number")
        NetLicensingService.delete(
            context,
            Requests.path(Constants.Licensee.ENDPOINT_PATH, number),
            Requests.cascade(forceCascade),
        )
    }

    /**
     * Validates the licensee; same as [ValidationService.validate].
     *
     * @throws ServiceException with error id NotFoundException (HTTP 400) when no entity has the given number.
     * @throws MalformedArgumentsException when a number is blank.
     */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun validate(
        context: Context,
        number: String,
        validationParameters: ValidationParameters?,
        vararg meta: MetaInfo,
    ): ValidationResult = ValidationService.validate(context, number, validationParameters, *meta)

    /**
     * Moves the licenses of [sourceLicenseeNumber] to the licensee [number]. The source licensee must be marked for
     * transfer (`markedForTransfer`), and both licensees must be active.
     *
     * @throws ServiceException with error id NotFoundException (HTTP 400) when no entity has the given number.
     * @throws MalformedArgumentsException when a number is blank.
     */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun transfer(
        context: Context,
        number: String,
        sourceLicenseeNumber: String,
    ) {
        CheckUtils.paramNotEmpty(number, "number")
        CheckUtils.paramNotEmpty(sourceLicenseeNumber, Constants.Licensee.SOURCE_LICENSEE_NUMBER)
        val form = Form().param(Constants.Licensee.SOURCE_LICENSEE_NUMBER, sourceLicenseeNumber)
        NetLicensingService.request(
            context,
            HttpMethod.POST,
            Requests.path(Constants.Licensee.ENDPOINT_PATH, number) + "/" + Constants.Licensee.ENDPOINT_PATH_TRANSFER,
            form,
            null,
        )
    }
}
