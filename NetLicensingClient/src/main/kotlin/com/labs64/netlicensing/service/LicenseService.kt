package com.labs64.netlicensing.service

import com.labs64.netlicensing.domain.Constants
import com.labs64.netlicensing.domain.entity.License
import com.labs64.netlicensing.domain.vo.Context
import com.labs64.netlicensing.domain.vo.Page
import com.labs64.netlicensing.exception.NetLicensingException
import com.labs64.netlicensing.service.Requests.paramIfSet
import com.labs64.netlicensing.util.CheckUtils

/** Licenses: what a licensee holds, created from a license template. */
object LicenseService {
    /**
     * Creates a license for the licensee [licenseeNumber] from the template [licenseTemplateNumber].
     *
     * @param transactionNumber optional transaction the license is linked to.
     */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun create(
        context: Context,
        licenseeNumber: String,
        licenseTemplateNumber: String,
        transactionNumber: String?,
        license: License,
    ): License {
        CheckUtils.paramNotEmpty(licenseeNumber, "licenseeNumber")
        CheckUtils.paramNotEmpty(licenseTemplateNumber, "licenseTemplateNumber")
        CheckUtils.paramNotNull(license, "license")
        val form =
            license
                .asRequestForm()
                .paramIfSet(Constants.Licensee.LICENSEE_NUMBER, licenseeNumber)
                .paramIfSet(Constants.LicenseTemplate.LICENSE_TEMPLATE_NUMBER, licenseTemplateNumber)
                .paramIfSet(Constants.Transaction.TRANSACTION_NUMBER, transactionNumber)
        return Requests.postItem(context, Constants.License.ENDPOINT_PATH, form, License::class.java)
    }

    /**
     * Returns the license with the given number.
     *
     * @throws ServiceException with error id NotFoundException (HTTP 400) when no entity has the given number.
     * @throws MalformedArgumentsException when a number is blank.
     */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun get(
        context: Context,
        number: String,
    ): License {
        CheckUtils.paramNotEmpty(number, "number")
        return NetLicensingService.get(
            context,
            Requests.path(Constants.License.ENDPOINT_PATH, number),
            HashMap(),
            License::class.java,
        )
    }

    /** Returns one page of licenses; [filter] is optional, for example `page=0;items=50`. */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun list(
        context: Context,
        filter: String?,
    ): Page<License> = NetLicensingService.list(context, Constants.License.ENDPOINT_PATH, Requests.filter(filter), License::class.java)

    /**
     * Updates the license with the given number.
     *
     * @param transactionNumber optional transaction the change is linked to.
     *
     * @throws ServiceException with error id NotFoundException (HTTP 400) when no entity has the given number.
     * @throws MalformedArgumentsException when a number is blank.
     */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun update(
        context: Context,
        number: String,
        transactionNumber: String?,
        license: License,
    ): License {
        CheckUtils.paramNotEmpty(number, "number")
        CheckUtils.paramNotNull(license, "license")
        val form = license.asRequestForm().paramIfSet(Constants.Transaction.TRANSACTION_NUMBER, transactionNumber)
        return Requests.postItem(
            context,
            Requests.path(Constants.License.ENDPOINT_PATH, number),
            form,
            License::class.java,
        )
    }

    /**
     * Deletes the license.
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
            Requests.path(Constants.License.ENDPOINT_PATH, number),
            Requests.cascade(forceCascade),
        )
    }
}
