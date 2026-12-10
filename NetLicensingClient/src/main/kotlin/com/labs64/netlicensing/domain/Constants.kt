package com.labs64.netlicensing.domain

/**
 * Names used by the NetLicensing API: endpoint paths, request parameters and response properties.
 * Values follow the OpenAPI specification at https://netlicensing.io/NetLicensing-API/v2.x/netlicensing.yaml.
 */
object Constants {
    /** Production endpoint of the NetLicensing REST API, used when the context sets no base URL. */
    const val DEFAULT_BASE_URL = "https://go.netlicensing.io/core/v2/rest"

    const val ID = "id"
    const val ACTIVE = "active"
    const val NUMBER = "number"
    const val NAME = "name"
    const val VERSION = "version"
    const val DELETED = "deleted"
    const val CASCADE = "forceCascade"
    const val PRICE = "price"
    const val DISCOUNT = "discount"
    const val CURRENCY = "currency"
    const val IN_USE = "inUse"
    const val FILTER = "filter"
    const val BASE_URL = "baseUrl"
    const val USERNAME = "username"
    const val PASSWORD = "password"
    const val SECURITY_MODE = "securityMode"
    const val TIMEOUT = "timeout"
    const val PROP_ID = "ID"

    object Utility {
        const val ENDPOINT_PATH = "utility"
        const val ENDPOINT_PATH_LICENSE_TYPES = "licenseTypes"
        const val ENDPOINT_PATH_LICENSING_MODELS = "licensingModels"
        const val ENDPOINT_PATH_COUNTRIES = "countries"
        const val ENDPOINT_PATH_CURRENCIES = "currencies"
        const val LICENSING_MODEL_PROPERTIES = "LicensingModelProperties"
        const val LICENSE_TYPE = "LicenseType"
        const val CURRENCY_TYPE = "Currency"
    }

    object Token {
        const val ENDPOINT_PATH = "token"
        const val EXPIRATION_TIME = "expirationTime"
        const val TOKEN_TYPE = "tokenType"

        const val API_KEY = "apiKey"

        const val TOKEN_PROP_EMAIL = "email"
        const val TOKEN_PROP_VENDORNUMBER = "vendorNumber"
        const val TOKEN_PROP_SHOP_URL = "shopURL"

        /** `APIKEY` tokens: role of the key, see [ApiKeyRole]. */
        const val TOKEN_PROP_API_KEY_ROLE = "apiKeyRole"

        /** `APIKEY` tokens: private key that signs the validation responses made with this key. */
        const val TOKEN_PROP_PRIVATE_KEY = "privateKey"

        /** `SHOP` and `ACTION` tokens: target licensee. */
        const val TOKEN_PROP_LICENSEE_NUMBER = "licenseeNumber"
        const val TOKEN_PROP_PRODUCT_NUMBER = "productNumber"
        const val TOKEN_PROP_SUCCESS_URL = "successURL"
        const val TOKEN_PROP_SUCCESS_URL_TITLE = "successURLTitle"
        const val TOKEN_PROP_CANCEL_URL = "cancelURL"
        const val TOKEN_PROP_CANCEL_URL_TITLE = "cancelURLTitle"
        const val TOKEN_PROP_BUNDLE_NUMBER = "bundleNumber"
        const val TOKEN_PROP_BUNDLE_PRICE = "bundlePrice"
        const val TOKEN_PROP_PREDEFINED_SHOPPING_ITEM = "predefinedShoppingItem"

        /** `ACTION` tokens: the action, see [ACTION_LICENSEE_LOGIN]. */
        const val TOKEN_PROP_ACTION = "action"

        /** `ACTION` tokens: URL of the customer portal, returned by NetLicensing. */
        const val TOKEN_PROP_CUSTOMER_PORTAL_URL = "customerPortalURL"

        /** `ACTION` token action that opens the customer portal for a licensee. */
        const val ACTION_LICENSEE_LOGIN = "licenseeLogin"
    }

    /** Roles of API keys, lowest first. */
    object ApiKeyRole {
        const val ROLE_APIKEY_LICENSEE = "ROLE_APIKEY_LICENSEE"
        const val ROLE_APIKEY_ANALYTICS = "ROLE_APIKEY_ANALYTICS"
        const val ROLE_APIKEY_OPERATION = "ROLE_APIKEY_OPERATION"
        const val ROLE_APIKEY_MAINTENANCE = "ROLE_APIKEY_MAINTENANCE"
        const val ROLE_APIKEY_ADMIN = "ROLE_APIKEY_ADMIN"
    }

    object Vendor {
        const val VENDOR_NUMBER = "vendorNumber"
        const val VENDOR_TYPE = "Vendor"
    }

    object Product {
        const val ENDPOINT_PATH = "product"
        const val ENDPOINT_PATH_DISCOUNT = "discount"
        const val ENDPOINT_PATH_RESOLVE = "resolve"
        const val PRODUCT_NUMBER = "productNumber"
        const val LICENSEE_AUTO_CREATE = "licenseeAutoCreate"
        const val DESCRIPTION = "description"
        const val LICENSING_INFO = "licensingInfo"
        const val DISCOUNTS = "discounts"
        const val PROP_VAT_MODE = "vatMode"
        const val PROP_LICENSEE_SECRET_MODE = "licenseeSecretMode"

        /** Cart total sent when resolving a promo code. */
        const val CART_TOTAL = "cartTotal"

        object Discount {
            const val TOTAL_PRICE = "totalPrice"
            const val AMOUNT_FIX = "amountFix"
            const val AMOUNT_PERCENT = "amountPercent"
        }
    }

    object ProductModule {
        const val ENDPOINT_PATH = "productmodule"
        const val PRODUCT_MODULE_NUMBER = "productModuleNumber"
        const val PRODUCT_MODULE_NAME = "productModuleName"
        const val LICENSING_MODEL = "licensingModel"
        const val PROP_LICENSEE_SECRET_MODE = "licenseeSecretMode"
    }

    object LicenseTemplate {
        const val ENDPOINT_PATH = "licensetemplate"
        const val LICENSE_TEMPLATE_NUMBER = "licenseTemplateNumber"
        const val LICENSE_TYPE = "licenseType"
        const val AUTOMATIC = "automatic"
        const val HIDDEN = "hidden"
        const val HIDE_LICENSES = "hideLicenses"
        const val PROP_LICENSEE_SECRET = "licenseeSecret"
    }

    object Licensee {
        const val ENDPOINT_PATH = "licensee"
        const val ENDPOINT_PATH_VALIDATE = "validate"
        const val ENDPOINT_PATH_TRANSFER = "transfer"
        const val LICENSEE_NUMBER = "licenseeNumber"
        const val SOURCE_LICENSEE_NUMBER = "sourceLicenseeNumber"
        const val PROP_LICENSEE_NAME = "licenseeName"
        const val PROP_MARKED_FOR_TRANSFER = "markedForTransfer"
    }

    object License {
        const val ENDPOINT_PATH = "license"
        const val HIDDEN = "hidden"
        const val LICENSE_NUMBER = "licenseNumber"
        const val PROP_LICENSEE_SECRET = "licenseeSecret"
    }

    object Bundle {
        const val ENDPOINT_PATH = "bundle"
        const val ENDPOINT_PATH_OBTAIN = "obtain"
        const val BUNDLE_NUMBER = "bundleNumber"
        const val DESCRIPTION = "description"
        const val PRODUCT_NUMBER = "productNumber"
        const val LICENSE_TEMPLATE_NUMBERS = "licenseTemplateNumbers"

        /** Read-only: template numbers of the bundle that no longer exist. */
        const val STALE_LICENSE_TEMPLATE_NUMBERS = "staleLicenseTemplateNumbers"
    }

    object Notification {
        const val ENDPOINT_PATH = "notification"
        const val EVENTS = "events"
        const val PROTOCOL = "protocol"
        const val ENDPOINT = "endpoint"
        const val PAYLOAD = "payload"
    }

    object LicensingModel {
        const val VALID = "valid"

        object TryAndBuy {
            const val NAME = "TryAndBuy"
        }

        object Rental {
            const val NAME = "Rental"
            const val RED_THRESHOLD = "redThreshold"
            const val YELLOW_THRESHOLD = "yellowThreshold"
            const val EXPIRATION_WARNING_LEVEL = "expirationWarningLevel"
        }

        object Subscription {
            const val NAME = "Subscription"
        }

        object Floating {
            const val NAME = "Floating"
        }

        object MultiFeature {
            const val NAME = "MultiFeature"
        }

        object PayPerUse {
            const val NAME = "PayPerUse"
        }

        object PricingTable {
            const val NAME = "PricingTable"
            const val PROP_PLAN = "plan"
            const val PROP_SKU = "sku"

            /** Renders the HTML pricing table of a product module. */
            const val ENDPOINT_PATH = "licensingmodel/PricingTable/render"
        }

        object Quota {
            const val NAME = "Quota"
        }

        object NodeLocked {
            const val NAME = "NodeLocked"
            const val LICENSEE_SECRET = "licenseeSecret"
        }

        object Discount {
            const val NAME = "Discount"
        }
    }

    object Transaction {
        const val ENDPOINT_PATH = "transaction"
        const val ENDPOINT_PATH_SEND_ORDER_CONFIRMATION = "sendorderconfirmation"
        const val TRANSACTION_NUMBER = "transactionNumber"
        const val GRAND_TOTAL = "grandTotal"
        const val STATUS = "status"
        const val SOURCE = "source"
        const val DATE_CREATED = "datecreated"
        const val DATE_CLOSED = "dateclosed"
        const val VAT = "vat"
        const val VAT_MODE = "vatMode"
        const val LICENSE_TRANSACTION_JOIN = "licenseTransactionJoin"
        const val SOURCE_SHOP_ONLY = "shopOnly"
    }

    object PaymentMethod {
        const val ENDPOINT_PATH = "paymentmethod"
    }

    object Country {
        const val ENDPOINT_PATH = "countries"
        const val CODE = "code"
        const val NAME = "name"
        const val VAT_PERCENT = "vatPercent"
        const val IS_EU = "isEu"
    }

    object Reporting {
        const val ENDPOINT_PATH = "reporting"

        /** API requests per day. */
        const val REQUESTS_DAY = "requests-day"

        /** Licenses and revenue per day. */
        const val LICENSES_REVENUE_DAY = "licenses-revenue-day"

        /** Revenue per license type. */
        const val REVENUE_LICENSE_TYPE = "revenue-license-type"

        /** Property that holds the data points of a report, as a JSON array. */
        const val DATA = "data"
    }

    object Shop {
        const val PROP_SHOP_LICENSE_ID = "shop-license-id"
        const val PROP_SHOPPING_CART = "shopping-cart"
    }

    object ValidationResult {
        const val VALIDATION_RESULT_TYPE = "ProductModuleValidation"
        const val DEFAULT_TTL_MINUTES = 60 * 24 // 1 day
    }

    object Validation {
        const val DRY_RUN = "dryRun"
        const val FOR_OFFLINE_USE = "forOfflineUse"
    }
}
