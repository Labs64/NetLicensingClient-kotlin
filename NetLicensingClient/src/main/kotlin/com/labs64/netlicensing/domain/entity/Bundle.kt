package com.labs64.netlicensing.domain.entity

import com.labs64.netlicensing.domain.vo.Currency
import java.math.BigDecimal

/** A set of license templates sold or granted together. */
interface Bundle : BaseEntity {
    /** Name shown to the end customer. Required. */
    var name: String?

    /** Price; a price above 0 needs a [currency]. */
    var price: BigDecimal?

    var currency: Currency?

    var description: String?

    /** Numbers of the license templates in the bundle. */
    var licenseTemplateNumbers: MutableList<String>

    /** Read-only: product of the bundle's license templates. */
    val productNumber: String?

    /** Read-only: template numbers of the bundle that no longer exist. */
    val staleLicenseTemplateNumbers: List<String>

    fun addLicenseTemplateNumber(licenseTemplateNumber: String)

    fun removeLicenseTemplateNumber(licenseTemplateNumber: String)
}
