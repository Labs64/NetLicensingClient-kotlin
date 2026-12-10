package com.labs64.netlicensing.domain.entity.impl

import com.labs64.netlicensing.domain.Constants
import com.labs64.netlicensing.domain.entity.Bundle
import com.labs64.netlicensing.domain.vo.Currency
import jakarta.ws.rs.core.MultivaluedMap
import java.math.BigDecimal

class BundleImpl :
    BaseEntityImpl(),
    Bundle {
    override var name: String? = null

    override var price: BigDecimal? = null

    override var currency: Currency? = null

    override var description: String? = null

    override var licenseTemplateNumbers: MutableList<String> = ArrayList()

    override var productNumber: String? = null

    override var staleLicenseTemplateNumbers: List<String> = emptyList()

    override fun addLicenseTemplateNumber(licenseTemplateNumber: String) {
        licenseTemplateNumbers.add(licenseTemplateNumber)
    }

    override fun removeLicenseTemplateNumber(licenseTemplateNumber: String) {
        licenseTemplateNumbers.remove(licenseTemplateNumber)
    }

    override fun asPropertiesMap(): MultivaluedMap<String, Any> {
        val map = super.asPropertiesMap()
        map.add(Constants.NAME, name)
        map.add(Constants.PRICE, price?.toPlainString())
        map.add(Constants.CURRENCY, currency)
        map.add(Constants.Bundle.DESCRIPTION, description)
        if (licenseTemplateNumbers.isNotEmpty()) {
            map.add(Constants.Bundle.LICENSE_TEMPLATE_NUMBERS, licenseTemplateNumbers.joinToString(","))
        }
        return map
    }

    companion object {
        private const val serialVersionUID = 1L

        val reservedProps: List<String>
            get() =
                BaseEntityImpl.reservedProps +
                    listOf(
                        Constants.NAME,
                        Constants.PRICE,
                        Constants.CURRENCY,
                        Constants.Bundle.DESCRIPTION,
                        Constants.Bundle.PRODUCT_NUMBER,
                        Constants.Bundle.LICENSE_TEMPLATE_NUMBERS,
                        Constants.Bundle.STALE_LICENSE_TEMPLATE_NUMBERS,
                        Constants.IN_USE,
                    )
    }
}
