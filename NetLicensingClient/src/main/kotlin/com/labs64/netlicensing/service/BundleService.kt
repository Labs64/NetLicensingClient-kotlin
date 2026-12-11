package com.labs64.netlicensing.service

import com.labs64.netlicensing.domain.Constants
import com.labs64.netlicensing.domain.EntityFactory
import com.labs64.netlicensing.domain.entity.Bundle
import com.labs64.netlicensing.domain.entity.License
import com.labs64.netlicensing.domain.vo.Context
import com.labs64.netlicensing.domain.vo.Page
import com.labs64.netlicensing.exception.NetLicensingException
import com.labs64.netlicensing.service.Requests.paramIfSet
import com.labs64.netlicensing.util.CheckUtils
import jakarta.ws.rs.HttpMethod
import jakarta.ws.rs.core.Form

/** Bundles: sets of license templates sold or granted together. */
object BundleService {
    /** Creates a bundle. */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun create(
        context: Context,
        bundle: Bundle,
    ): Bundle {
        CheckUtils.paramNotNull(bundle, "bundle")
        return Requests.postItem(context, Constants.Bundle.ENDPOINT_PATH, bundle.asRequestForm(), Bundle::class.java)
    }

    /**
     * Returns the bundle with the given number.
     *
     * @throws ServiceException with error id NotFoundException (HTTP 400) when no entity has the given number.
     * @throws MalformedArgumentsException when a number is blank.
     */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun get(
        context: Context,
        number: String,
    ): Bundle {
        CheckUtils.paramNotEmpty(number, "number")
        return NetLicensingService.get(
            context,
            Requests.path(Constants.Bundle.ENDPOINT_PATH, number),
            HashMap(),
            Bundle::class.java,
        )
    }

    /** Returns one page of bundles; [filter] is optional, for example `page=0;items=50`. */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun list(
        context: Context,
        filter: String?,
    ): Page<Bundle> = NetLicensingService.list(context, Constants.Bundle.ENDPOINT_PATH, Requests.filter(filter), Bundle::class.java)

    /**
     * Updates the bundle with the given number.
     *
     * @throws ServiceException with error id NotFoundException (HTTP 400) when no entity has the given number.
     * @throws MalformedArgumentsException when a number is blank.
     */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun update(
        context: Context,
        number: String,
        bundle: Bundle,
    ): Bundle {
        CheckUtils.paramNotEmpty(number, "number")
        CheckUtils.paramNotNull(bundle, "bundle")
        return Requests.postItem(
            context,
            Requests.path(Constants.Bundle.ENDPOINT_PATH, number),
            bundle.asRequestForm(),
            Bundle::class.java,
        )
    }

    /**
     * Deletes the bundle. Licenses already created from it stay.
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
        NetLicensingService.delete(context, Requests.path(Constants.Bundle.ENDPOINT_PATH, number), null)
    }

    /**
     * Creates the licenses of the bundle for the licensee [licenseeNumber].
     *
     * @param transactionNumber optional transaction the licenses are linked to.
     * @return the created licenses, one per license template of the bundle.
     *
     * @throws ServiceException with error id NotFoundException (HTTP 400) when no entity has the given number.
     * @throws MalformedArgumentsException when a number is blank.
     */
    @JvmOverloads
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun obtain(
        context: Context,
        number: String,
        licenseeNumber: String,
        transactionNumber: String? = null,
    ): Page<License> {
        CheckUtils.paramNotEmpty(number, "number")
        CheckUtils.paramNotEmpty(licenseeNumber, "licenseeNumber")
        val form =
            Form()
                .param(Constants.Licensee.LICENSEE_NUMBER, licenseeNumber)
                .paramIfSet(Constants.Transaction.TRANSACTION_NUMBER, transactionNumber)
        val response =
            NetLicensingService.request(
                context,
                HttpMethod.POST,
                Requests.path(Constants.Bundle.ENDPOINT_PATH, number) + "/" + Constants.Bundle.ENDPOINT_PATH_OBTAIN,
                form,
                null,
            )
        return EntityFactory().createPage(response, License::class.java)
    }
}
