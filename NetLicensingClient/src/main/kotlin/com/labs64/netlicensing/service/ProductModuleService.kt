package com.labs64.netlicensing.service

import com.labs64.netlicensing.domain.Constants
import com.labs64.netlicensing.domain.entity.ProductModule
import com.labs64.netlicensing.domain.vo.Context
import com.labs64.netlicensing.domain.vo.Page
import com.labs64.netlicensing.exception.NetLicensingException
import com.labs64.netlicensing.service.Requests.paramIfSet
import com.labs64.netlicensing.util.CheckUtils

/** Product modules: parts of a product, each with its own licensing model. */
object ProductModuleService {
    /** Creates a product module in the product [productNumber]. */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun create(
        context: Context,
        productNumber: String,
        productModule: ProductModule,
    ): ProductModule {
        CheckUtils.paramNotEmpty(productNumber, "productNumber")
        CheckUtils.paramNotNull(productModule, "productModule")
        val form = productModule.asRequestForm().paramIfSet(Constants.Product.PRODUCT_NUMBER, productNumber)
        return Requests.postItem(context, Constants.ProductModule.ENDPOINT_PATH, form, ProductModule::class.java)
    }

    /**
     * Returns the product module with the given number.
     *
     * @throws ServiceException with error id NotFoundException (HTTP 400) when no entity has the given number.
     * @throws MalformedArgumentsException when a number is blank.
     */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun get(
        context: Context,
        number: String,
    ): ProductModule {
        CheckUtils.paramNotEmpty(number, "number")
        return NetLicensingService.get(
            context,
            Requests.path(Constants.ProductModule.ENDPOINT_PATH, number),
            HashMap(),
            ProductModule::class.java,
        )
    }

    /** Returns one page of product modules; [filter] is optional, for example `page=0;items=50`. */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun list(
        context: Context,
        filter: String?,
    ): Page<ProductModule> =
        NetLicensingService.list(
            context,
            Constants.ProductModule.ENDPOINT_PATH,
            Requests.filter(filter),
            ProductModule::class.java,
        )

    /**
     * Updates the product module with the given number.
     *
     * @throws ServiceException with error id NotFoundException (HTTP 400) when no entity has the given number.
     * @throws MalformedArgumentsException when a number is blank.
     */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun update(
        context: Context,
        number: String,
        productModule: ProductModule,
    ): ProductModule {
        CheckUtils.paramNotEmpty(number, "number")
        CheckUtils.paramNotNull(productModule, "productModule")
        return Requests.postItem(
            context,
            Requests.path(Constants.ProductModule.ENDPOINT_PATH, number),
            productModule.asRequestForm(),
            ProductModule::class.java,
        )
    }

    /**
     * Deletes the product module; [forceCascade] also deletes what depends on it.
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
            Requests.path(Constants.ProductModule.ENDPOINT_PATH, number),
            Requests.cascade(forceCascade),
        )
    }
}
