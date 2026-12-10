package com.labs64.netlicensing.service

import com.labs64.netlicensing.domain.Constants
import com.labs64.netlicensing.domain.entity.Country
import com.labs64.netlicensing.domain.vo.Context
import com.labs64.netlicensing.domain.vo.Page
import com.labs64.netlicensing.domain.vo.PageImpl
import com.labs64.netlicensing.exception.NetLicensingException
import com.labs64.netlicensing.exception.WrongResponseFormatException
import com.labs64.netlicensing.schema.SchemaFunction
import jakarta.ws.rs.HttpMethod

/** Reference data: license types, licensing models, countries and currencies. */
object UtilityService {
    /** Returns the license types, such as `FEATURE` and `TIMEVOLUME`. */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun listLicenseTypes(context: Context): Page<String> = listNames(context, Constants.Utility.ENDPOINT_PATH_LICENSE_TYPES)

    /** Returns the licensing models, such as `TryAndBuy` and `Subscription`. */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun listLicensingModels(context: Context): Page<String> = listNames(context, Constants.Utility.ENDPOINT_PATH_LICENSING_MODELS)

    /** Returns the currencies that prices may use, such as `EUR`. */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun listCurrencies(context: Context): Page<String> = listNames(context, Constants.Utility.ENDPOINT_PATH_CURRENCIES)

    /** Returns the countries with their VAT rates; [filter] is optional. */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun listCountries(
        context: Context,
        filter: String?,
    ): Page<Country> =
        NetLicensingService.list(
            context,
            Constants.Utility.ENDPOINT_PATH + "/" + Constants.Utility.ENDPOINT_PATH_COUNTRIES,
            Requests.filter(filter),
            Country::class.java,
        )

    private fun listNames(
        context: Context,
        endpoint: String,
    ): Page<String> {
        val response =
            NetLicensingService.request(
                context,
                HttpMethod.GET,
                Constants.Utility.ENDPOINT_PATH + "/" + endpoint,
                null,
                null,
            )
        val items = response?.items ?: throw WrongResponseFormatException("Service response is not a page response")
        val names = items.item.mapNotNull { SchemaFunction.propertyByName(it.property, Constants.NAME).value }
        return PageImpl.createInstance(
            names,
            items.pagenumber,
            items.itemsnumber,
            items.totalpages,
            items.totalitems,
            items.hasnext,
        )
    }
}
