package com.labs64.netlicensing.service

import com.labs64.netlicensing.domain.Constants
import com.labs64.netlicensing.domain.vo.Composition
import com.labs64.netlicensing.domain.vo.Context
import com.labs64.netlicensing.exception.NetLicensingException
import com.labs64.netlicensing.exception.WrongResponseFormatException
import com.labs64.netlicensing.schema.converter.ItemsToValidationResultConverter
import com.labs64.netlicensing.util.CheckUtils
import jakarta.ws.rs.HttpMethod

/** Chart reports of the vendor account. */
object ReportingService {
    /**
     * Returns a chart report.
     *
     * The result holds the chart's properties. `report[Constants.Reporting.DATA]` is a JSON array with the data
     * points; parse it with the JSON library of your choice. A nested `Properties` list, when present, is an entry
     * of its own.
     *
     * @param reportName one of `Constants.Reporting.REQUESTS_DAY`, `LICENSES_REVENUE_DAY` or `REVENUE_LICENSE_TYPE`.
     * @param filter optional `;`-separated `key=value` pairs, for example the period `start` and `end`.
     * @throws NetLicensingException for example a `ServiceException` with error id `NotFoundException` for an
     * unknown report name.
     */
    @JvmOverloads
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun getReport(
        context: Context,
        reportName: String,
        filter: String? = null,
    ): Composition {
        CheckUtils.paramNotEmpty(reportName, "reportName")
        val response =
            NetLicensingService.request(
                context,
                HttpMethod.GET,
                Requests.path(Constants.Reporting.ENDPOINT_PATH, reportName),
                null,
                Requests.filter(filter),
            )
        val item =
            response?.items?.item?.firstOrNull()
                ?: throw WrongResponseFormatException("Report response contains no item")
        return ItemsToValidationResultConverter.toComposition(item)
    }
}
