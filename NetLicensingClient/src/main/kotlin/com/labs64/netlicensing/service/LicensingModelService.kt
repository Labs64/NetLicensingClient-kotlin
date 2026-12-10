package com.labs64.netlicensing.service

import com.labs64.netlicensing.domain.Constants
import com.labs64.netlicensing.domain.vo.Context
import com.labs64.netlicensing.exception.NetLicensingException
import com.labs64.netlicensing.util.CheckUtils
import jakarta.ws.rs.HttpMethod

/** Operations of specific licensing models. */
object LicensingModelService {
    /**
     * Renders the HTML pricing table of a product module that uses the `PricingTable` licensing model.
     *
     * @return the HTML page.
     * @throws NetLicensingException for example a `RestException` with status 400 when the module uses another
     * licensing model (NetLicensing answers that error with an HTML page, so there is no error id).
     */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun renderPricingTable(
        context: Context,
        productModuleNumber: String,
    ): String {
        CheckUtils.paramNotEmpty(productModuleNumber, "productModuleNumber")
        val query = hashMapOf<String, Any?>(Constants.ProductModule.PRODUCT_MODULE_NUMBER to productModuleNumber)
        val response =
            NetLicensingService.send(
                context,
                HttpMethod.GET,
                Constants.LicensingModel.PricingTable.ENDPOINT_PATH,
                null,
                query,
                "text/html",
            )
        return response.body ?: ""
    }
}
