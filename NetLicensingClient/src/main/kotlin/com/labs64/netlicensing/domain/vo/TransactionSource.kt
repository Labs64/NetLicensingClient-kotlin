package com.labs64.netlicensing.domain.vo

/** What created a transaction. Use [SHOP] for transactions you create; NetLicensing sets the others. */
enum class TransactionSource {
    SHOP,
    AUTO_LICENSE_CREATE,
    AUTO_LICENSE_UPDATE,
    AUTO_LICENSE_DELETE,
    AUTO_LICENSEE_CREATE,
    AUTO_LICENSEE_DELETE,
    AUTO_LICENSEE_VALIDATE,
    AUTO_LICENSETEMPLATE_DELETE,
    AUTO_PRODUCTMODULE_DELETE,
    AUTO_PRODUCT_DELETE,
    AUTO_LICENSES_TRANSFER,
    SUBSCRIPTION_UPDATE,
    RECURRING_PAYMENT,
    CANCEL_RECURRING_PAYMENT,
    OBTAIN_BUNDLE,
    ;

    companion object {
        /** Returns the source with the given name, ignoring case, or null for an unknown value. */
        fun parseValueSafe(value: String?): TransactionSource? = entries.firstOrNull { it.name.equals(value, ignoreCase = true) }
    }
}
