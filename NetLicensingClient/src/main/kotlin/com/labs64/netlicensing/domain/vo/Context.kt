package com.labs64.netlicensing.domain.vo

import com.labs64.netlicensing.domain.Constants
import java.time.Duration

/**
 * Connection settings and credentials for calls to NetLicensing.
 *
 * Choose the credentials with [setSecurityMode]:
 * - [SecurityMode.BASIC_AUTHENTICATION]: vendor username and password, full access to the account.
 * - [SecurityMode.APIKEY_IDENTIFICATION]: an API key; its role limits what it may do.
 * - [SecurityMode.ANONYMOUS_IDENTIFICATION]: no credentials.
 *
 * A context may be shared between threads once it is set up.
 */
class Context : GenericContext<String>(String::class.java) {
    private var publicKey: String? = null

    /** Sets the API endpoint. Defaults to [Constants.DEFAULT_BASE_URL]. */
    fun setBaseUrl(baseUrl: String): Context = this.setValue(Constants.BASE_URL, baseUrl) as Context

    /** The API endpoint: the value set with [setBaseUrl], or [Constants.DEFAULT_BASE_URL]. */
    fun getBaseUrl(): String? = getValue(Constants.BASE_URL) ?: Constants.DEFAULT_BASE_URL

    fun setUsername(username: String): Context = this.setValue(Constants.USERNAME, username) as Context

    fun getUsername(): String? = getValue(Constants.USERNAME)

    fun setPassword(password: String): Context = this.setValue(Constants.PASSWORD, password) as Context

    fun getPassword(): String? = getValue(Constants.PASSWORD)

    /** Sets the API key; null removes it. */
    fun setApiKey(apiKey: String?): Context = this.setValue(Constants.Token.API_KEY, apiKey) as Context

    fun getApiKey(): String? = getValue(Constants.Token.API_KEY)

    fun setSecurityMode(securityMode: SecurityMode): Context = this.setValue(Constants.SECURITY_MODE, securityMode.toString()) as Context

    fun getSecurityMode(): SecurityMode? = getValue(Constants.SECURITY_MODE)?.let { SecurityMode.valueOf(it) }

    /**
     * Stores a vendor number in the context. It is not sent: the NetLicensing API has no such request parameter,
     * and a form field of that name would be stored as a custom property of the entity.
     */
    @Deprecated("Has no effect on requests; NetLicensing takes the vendor from the credentials.")
    fun setVendorNumber(vendorNumber: String): Context = this.setValue(Constants.Vendor.VENDOR_NUMBER, vendorNumber) as Context

    @Deprecated("Has no effect on requests; NetLicensing takes the vendor from the credentials.")
    fun getVendorNumber(): String? = getValue(Constants.Vendor.VENDOR_NUMBER)

    /**
     * Sets how long a request may take to connect, and then to receive the response. Defaults to
     * [DEFAULT_TIMEOUT]. A request that runs out of time fails with a `RestException`.
     *
     * @throws IllegalArgumentException if [timeout] is zero or negative.
     */
    fun setTimeout(timeout: Duration): Context {
        require(!timeout.isNegative && !timeout.isZero) { "Timeout must be positive" }
        return this.setObject(Constants.TIMEOUT, timeout) as Context
    }

    /** The request timeout, see [setTimeout]. */
    fun getTimeout(): Duration = getObject(Constants.TIMEOUT) as? Duration ?: DEFAULT_TIMEOUT

    /**
     * Sets the public key that checks signed validation responses. Accepts a PEM text
     * (`-----BEGIN PUBLIC KEY-----` ...) or its Base64 body.
     *
     * With a public key set, `ValidationService.validateOffline` checks the signature of the validation file, and
     * `ValidationService.validate` checks the signature of the response when the context uses [SecurityMode.APIKEY_IDENTIFICATION].
     */
    fun setPublicKey(publicKey: String): Context {
        this.publicKey =
            publicKey
                .replace("-----BEGIN PUBLIC KEY-----", "")
                .replace("-----END PUBLIC KEY-----", "")
                .replace(Regex("\\s"), "")
        return this
    }

    fun getPublicKey(): String? = publicKey

    companion object {
        /** Default request timeout: 30 seconds. */
        @JvmField
        val DEFAULT_TIMEOUT: Duration = Duration.ofSeconds(30)
    }
}
