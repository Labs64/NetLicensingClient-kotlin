package com.labs64.netlicensing.service

import com.labs64.netlicensing.domain.Constants
import com.labs64.netlicensing.domain.entity.Token
import com.labs64.netlicensing.domain.vo.Context
import com.labs64.netlicensing.domain.vo.Page
import com.labs64.netlicensing.exception.NetLicensingException
import com.labs64.netlicensing.util.CheckUtils

/**
 * Tokens: API keys (`APIKEY`), shop links (`SHOP`), customer portal links (`ACTION`) and others. Tokens cannot be
 * updated; delete and create them instead.
 */
object TokenService {
    /**
     * Returns the token with the given number.
     *
     * @throws ServiceException with error id NotFoundException (HTTP 400) when no entity has the given number.
     * @throws MalformedArgumentsException when a number is blank.
     */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun get(
        context: Context,
        number: String,
    ): Token {
        CheckUtils.paramNotEmpty(number, "number")
        return NetLicensingService.get(
            context,
            Requests.path(Constants.Token.ENDPOINT_PATH, number),
            HashMap(),
            Token::class.java,
        )
    }

    /** Returns one page of tokens; [filter] is optional, for example `tokenType=APIKEY`. */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun list(
        context: Context,
        filter: String?,
    ): Page<Token> = NetLicensingService.list(context, Constants.Token.ENDPOINT_PATH, Requests.filter(filter), Token::class.java)

    /**
     * Creates a token. Set the token type and its properties, for example `licenseeNumber` for a `SHOP` token, or
     * `apiKeyRole` and `privateKey` for an `APIKEY` token; see the `Constants.Token.TOKEN_PROP_*` names.
     */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun create(
        context: Context,
        token: Token,
    ): Token {
        CheckUtils.paramNotNull(token, "token")
        return Requests.postItem(context, Constants.Token.ENDPOINT_PATH, token.asRequestForm(), Token::class.java)
    }

    /**
     * Deletes the token.
     *
     * @throws ServiceException with error id NotFoundException (HTTP 400) when no entity has the given number.
     * @throws MalformedArgumentsException when a number is blank.
     */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun delete(
        context: Context,
        number: String,
    ) {
        CheckUtils.paramNotEmpty(number, "number")
        NetLicensingService.delete(context, Requests.path(Constants.Token.ENDPOINT_PATH, number), null)
    }
}
