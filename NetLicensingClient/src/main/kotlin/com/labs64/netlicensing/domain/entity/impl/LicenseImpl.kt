package com.labs64.netlicensing.domain.entity.impl

import com.labs64.netlicensing.domain.Constants
import com.labs64.netlicensing.domain.entity.License
import com.labs64.netlicensing.domain.entity.LicenseTemplate
import com.labs64.netlicensing.domain.entity.LicenseTransactionJoin
import com.labs64.netlicensing.domain.entity.Licensee
import com.labs64.netlicensing.domain.vo.Currency
import jakarta.ws.rs.core.MultivaluedMap
import java.math.BigDecimal
import java.util.ArrayList

class LicenseImpl :
    BaseEntityImpl(),
    License {
    override var name: String? = null

    override var price: BigDecimal? = null

    override var currency: Currency? = null

    override var hidden: Boolean? = null

    override var productModuleNumber: String? = null

    override var licensee: Licensee? = null
        set(licensee) {
            licensee?.licenses?.add(this)
            field = licensee
        }

    override var licenseTemplate: LicenseTemplate? = null
        set(licenseTemplate) {
            licenseTemplate?.licenses?.add(this)
            field = licenseTemplate
        }

    override var licenseTransactionJoins: List<LicenseTransactionJoin>? = null
        get() {
            if (field == null) {
                this.licenseTransactionJoins = ArrayList()
            }
            return field
        }

    val licenseProperties: MutableMap<String, String>?
        get() = properties

    override fun asPropertiesMap(): MultivaluedMap<String, Any> {
        val map = super.asPropertiesMap()
        map.add(Constants.NAME, name)
        // price and currency are read-only on licenses: NetLicensing copies them from the license template.
        map.add(Constants.License.HIDDEN, hidden)
        return map
    }

    companion object {
        val reservedProps: List<String>
            get() {
                val reserved = BaseEntityImpl.reservedProps
                reserved.add(Constants.NAME)
                reserved.add(Constants.PRICE)
                reserved.add(Constants.CURRENCY)
                reserved.add(Constants.License.HIDDEN)
                reserved.add(Constants.ProductModule.PRODUCT_MODULE_NUMBER)
                reserved.add(Constants.IN_USE)
                reserved.add(Constants.Licensee.LICENSEE_NUMBER)
                reserved.add(Constants.LicenseTemplate.LICENSE_TEMPLATE_NUMBER)
                reserved.add(Constants.Transaction.TRANSACTION_NUMBER)
                reserved.add(Constants.Shop.PROP_SHOP_LICENSE_ID)
                reserved.add(Constants.Shop.PROP_SHOPPING_CART)
                reserved.add(Constants.Vendor.VENDOR_NUMBER)
                return reserved
            }
    }
}
