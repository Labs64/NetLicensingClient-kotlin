package com.labs64.netlicensing.service

import com.labs64.netlicensing.domain.Constants
import com.labs64.netlicensing.domain.entity.LicenseTemplate
import com.labs64.netlicensing.domain.vo.Context
import com.labs64.netlicensing.domain.vo.Page
import com.labs64.netlicensing.exception.NetLicensingException
import com.labs64.netlicensing.service.Requests.paramIfSet
import com.labs64.netlicensing.util.CheckUtils

/** License templates: what a licensee can get for a product module (type, price, time volume and so on). */
object LicenseTemplateService {
    /** Creates a license template in the product module [productModuleNumber]. */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun create(
        context: Context,
        productModuleNumber: String,
        licenseTemplate: LicenseTemplate,
    ): LicenseTemplate {
        CheckUtils.paramNotEmpty(productModuleNumber, "productModuleNumber")
        CheckUtils.paramNotNull(licenseTemplate, "licenseTemplate")
        val form =
            licenseTemplate
                .asRequestForm()
                .paramIfSet(Constants.ProductModule.PRODUCT_MODULE_NUMBER, productModuleNumber)
        return Requests.postItem(context, Constants.LicenseTemplate.ENDPOINT_PATH, form, LicenseTemplate::class.java)
    }

    /**
     * Returns the license template with the given number.
     *
     * @throws ServiceException with error id NotFoundException (HTTP 400) when no entity has the given number.
     * @throws MalformedArgumentsException when a number is blank.
     */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun get(
        context: Context,
        number: String,
    ): LicenseTemplate {
        CheckUtils.paramNotEmpty(number, "number")
        return NetLicensingService.get(
            context,
            Requests.path(Constants.LicenseTemplate.ENDPOINT_PATH, number),
            HashMap(),
            LicenseTemplate::class.java,
        )
    }

    /** Returns one page of license templates; [filter] is optional, for example `page=0;items=50`. */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun list(
        context: Context,
        filter: String?,
    ): Page<LicenseTemplate> =
        NetLicensingService.list(
            context,
            Constants.LicenseTemplate.ENDPOINT_PATH,
            Requests.filter(filter),
            LicenseTemplate::class.java,
        )

    /**
     * Updates the license template with the given number.
     *
     * @throws ServiceException with error id NotFoundException (HTTP 400) when no entity has the given number.
     * @throws MalformedArgumentsException when a number is blank.
     */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun update(
        context: Context,
        number: String,
        licenseTemplate: LicenseTemplate,
    ): LicenseTemplate {
        CheckUtils.paramNotEmpty(number, "number")
        CheckUtils.paramNotNull(licenseTemplate, "licenseTemplate")
        return Requests.postItem(
            context,
            Requests.path(Constants.LicenseTemplate.ENDPOINT_PATH, number),
            licenseTemplate.asRequestForm(),
            LicenseTemplate::class.java,
        )
    }

    /**
     * Deletes the license template; [forceCascade] also deletes the licenses created from it.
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
            Requests.path(Constants.LicenseTemplate.ENDPOINT_PATH, number),
            Requests.cascade(forceCascade),
        )
    }
}
