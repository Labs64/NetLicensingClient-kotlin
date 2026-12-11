package com.labs64.netlicensing.service

import com.labs64.netlicensing.domain.Constants
import com.labs64.netlicensing.domain.entity.LicenseTemplate
import com.labs64.netlicensing.domain.entity.Product
import com.labs64.netlicensing.domain.vo.Context
import com.labs64.netlicensing.domain.vo.Page
import com.labs64.netlicensing.exception.NetLicensingException
import com.labs64.netlicensing.util.CheckUtils
import jakarta.ws.rs.core.Form
import java.math.BigDecimal

/** Products: the software you license. */
object ProductService {
    /** Creates a product. NetLicensing generates the number when [product] has none. */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun create(
        context: Context,
        product: Product,
    ): Product {
        CheckUtils.paramNotNull(product, "product")
        return Requests.postItem(context, Constants.Product.ENDPOINT_PATH, product.asRequestForm(), Product::class.java)
    }

    /**
     * Returns the product with the given number.
     *
     * @throws ServiceException with error id NotFoundException (HTTP 400) when no entity has the given number.
     * @throws MalformedArgumentsException when a number is blank.
     */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun get(
        context: Context,
        number: String,
    ): Product {
        CheckUtils.paramNotEmpty(number, "number")
        return NetLicensingService.get(
            context,
            Requests.path(Constants.Product.ENDPOINT_PATH, number),
            HashMap(),
            Product::class.java,
        )
    }

    /**
     * Returns one page of products.
     *
     * @param filter optional, for example `page=0;items=50`. NetLicensing returns at most 100 items per page.
     */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun list(
        context: Context,
        filter: String?,
    ): Page<Product> = NetLicensingService.list(context, Constants.Product.ENDPOINT_PATH, Requests.filter(filter), Product::class.java)

    /**
     * Updates the product with the given number. A new number in [product] renames it.
     *
     * @throws ServiceException with error id NotFoundException (HTTP 400) when no entity has the given number.
     * @throws MalformedArgumentsException when a number is blank.
     */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun update(
        context: Context,
        number: String,
        product: Product?,
    ): Product {
        CheckUtils.paramNotEmpty(number, "number")
        CheckUtils.paramNotNull(product, "product")
        return Requests.postItem(
            context,
            Requests.path(Constants.Product.ENDPOINT_PATH, number),
            product!!.asRequestForm(),
            Product::class.java,
        )
    }

    /**
     * Deletes the product.
     *
     * @param forceCascade also delete its product modules, licensees and the rest of what depends on it.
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
            Requests.path(Constants.Product.ENDPOINT_PATH, number),
            Requests.cascade(forceCascade),
        )
    }

    /**
     * Resolves a promo code of the product to its discount license template (licensing model `Discount`).
     *
     * @param cartTotal optional cart total that the discount is checked against.
     * @throws NetLicensingException for example a `ServiceException` when the code is unknown or not valid.
     */
    @JvmOverloads
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun resolveDiscount(
        context: Context,
        productNumber: String,
        promoCode: String,
        cartTotal: BigDecimal? = null,
    ): LicenseTemplate {
        CheckUtils.paramNotEmpty(productNumber, "productNumber")
        CheckUtils.paramNotEmpty(promoCode, "promoCode")
        val form = Form()
        if (cartTotal != null) {
            form.param(Constants.Product.CART_TOTAL, cartTotal.toPlainString())
        }
        val path =
            Requests.path(Constants.Product.ENDPOINT_PATH, productNumber) +
                Requests.path("/" + Constants.Product.ENDPOINT_PATH_DISCOUNT, promoCode) +
                "/" + Constants.Product.ENDPOINT_PATH_RESOLVE
        return Requests.postItem(context, path, form, LicenseTemplate::class.java)
    }
}
