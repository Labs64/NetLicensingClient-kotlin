package com.labs64.netlicensing.domain.entity.impl

import com.labs64.netlicensing.domain.Constants
import com.labs64.netlicensing.domain.entity.Token
import com.labs64.netlicensing.domain.vo.TokenType
import com.labs64.netlicensing.util.DateUtils
import jakarta.ws.rs.core.Form
import jakarta.ws.rs.core.MultivaluedMap
import java.util.Date

class TokenImpl :
    BaseEntityImpl(),
    Token {
    override var vendorNumber: String? = null

    override var expirationTime: Date? = null
        set(expirationTime) {
            if (expirationTime == null) {
                field = null
            } else {
                field = Date(expirationTime.time)
            }
        }
        get() {
            if (field == null) {
                return null
            }
            return Date(field!!.time)
        }

    override var tokenType: TokenType? = null

    val tokenProperties: Map<String, String>?
        get() = properties

    // Set by NetLicensing and not sent back; toString() still shows them. vendorNumber comes from the credentials.
    override fun asRequestForm(): Form {
        val form = super.asRequestForm()
        form.asMap().keys.removeAll(
            setOf(
                Constants.Token.TOKEN_PROP_VENDORNUMBER,
                Constants.Token.TOKEN_PROP_SHOP_URL,
                Constants.Token.TOKEN_PROP_CUSTOMER_PORTAL_URL,
                "oAuth",
            ),
        )
        return form
    }

    override fun asPropertiesMap(): MultivaluedMap<String, Any> {
        val map = super.asPropertiesMap()
        map.add(Constants.Token.EXPIRATION_TIME, expirationTime?.let { DateUtils.printDate(it) })
        map.add(Constants.Token.TOKEN_TYPE, tokenType)
        return map
    }

    companion object {
        val reservedProps: List<String>
            get() {
                val reserved = BaseEntityImpl.reservedProps
                reserved.add(Constants.Token.EXPIRATION_TIME)
                reserved.add(Constants.Token.TOKEN_TYPE)
                return reserved
            }
    }
}
