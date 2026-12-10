package com.labs64.netlicensing.service

import com.labs64.netlicensing.domain.Constants
import com.labs64.netlicensing.domain.EntityFactory
import com.labs64.netlicensing.domain.vo.Context
import com.labs64.netlicensing.domain.vo.MetaInfo
import com.labs64.netlicensing.domain.vo.SecurityMode
import com.labs64.netlicensing.domain.vo.ValidationParameters
import com.labs64.netlicensing.domain.vo.ValidationResult
import com.labs64.netlicensing.exception.MalformedArgumentsException
import com.labs64.netlicensing.exception.NetLicensingException
import com.labs64.netlicensing.exception.WrongResponseFormatException
import com.labs64.netlicensing.schema.context.Netlicensing
import com.labs64.netlicensing.util.CheckUtils
import com.labs64.netlicensing.util.SignatureUtils
import com.labs64.netlicensing.util.XmlUtils
import jakarta.ws.rs.HttpMethod
import jakarta.ws.rs.core.Form
import jakarta.ws.rs.core.MediaType

/**
 * Licensee validation, online and offline.
 *
 * NetLicensing signs the validation response when the API key used has a private key. Set the matching public key
 * with [Context.setPublicKey] to have the signature checked.
 */
object ValidationService {
    /**
     * Validates the licenses of the licensee [number] online.
     *
     * When the context uses an API key ([SecurityMode.APIKEY_IDENTIFICATION]) and has a public key, the response
     * signature is checked first.
     *
     * @param validationParameters optional parameters, for example the product number and the parameters of the
     * product modules; see [ValidationParameters].
     * @param meta optional; receives the response id under `Constants.PROP_ID`.
     * @throws com.labs64.netlicensing.exception.BadSignatureException if the signature is missing or does not
     * match the public key.
     */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun validate(
        context: Context,
        number: String,
        validationParameters: ValidationParameters?,
        vararg meta: MetaInfo,
    ): ValidationResult {
        val xml = retrieveValidationFileXml(context, number, validationParameters)
        if (context.getSecurityMode() == SecurityMode.APIKEY_IDENTIFICATION) {
            SignatureUtils.check(context, xml)
        }
        return convertValidationResult(XmlUtils.unmarshal(xml), *meta)
    }

    /**
     * Validates online and returns the response as a [Netlicensing] object, for a later [validateOffline].
     *
     * Prefer [retrieveValidationFileXml]: the XML text is easier to store and keeps the signature intact.
     */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun retrieveValidationFile(
        context: Context,
        number: String,
        validationParameters: ValidationParameters?,
    ): Netlicensing? = XmlUtils.unmarshal(retrieveValidationFileXml(context, number, validationParameters))

    /**
     * Validates online and returns the response XML as it was received. Store it and pass it to [validateOffline]
     * when there is no connection. Set [ValidationParameters.forOfflineUse] to prepare the response for that.
     *
     * To get a signed file, use an API key that has a private key.
     */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun retrieveValidationFileXml(
        context: Context,
        number: String,
        validationParameters: ValidationParameters?,
    ): String {
        CheckUtils.paramNotEmpty(number, "number")
        val response =
            NetLicensingService.send(
                context,
                HttpMethod.POST,
                Requests.path(Constants.Licensee.ENDPOINT_PATH, number) + "/" +
                    Constants.Licensee.ENDPOINT_PATH_VALIDATE,
                convertValidationParameters(validationParameters),
                null,
                MediaType.APPLICATION_XML,
            )
        if (response.body.isNullOrBlank()) {
            throw WrongResponseFormatException("Validation response is empty")
        }
        return response.body
    }

    /**
     * Validates without a connection, using a file from [retrieveValidationFileXml]. The signature of the file is
     * checked against the public key of the context first.
     *
     * Check the `ttl` of the result: past it, validate online again.
     *
     * @throws MalformedArgumentsException if the context has no public key.
     * @throws com.labs64.netlicensing.exception.BadSignatureException if the file is not signed with the matching
     * private key, or was changed.
     */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun validateOffline(
        context: Context,
        validationFile: String,
        vararg meta: MetaInfo,
    ): ValidationResult {
        requirePublicKey(context)
        SignatureUtils.check(context, validationFile)
        return convertValidationResult(XmlUtils.unmarshal(validationFile), *meta)
    }

    /**
     * Validates without a connection, using a file from [retrieveValidationFile]. The signature of the file is
     * checked against the public key of the context first.
     *
     * @throws MalformedArgumentsException if the context has no public key.
     * @throws com.labs64.netlicensing.exception.BadSignatureException if the file is not signed with the matching
     * private key, or was changed.
     */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun validateOffline(
        context: Context,
        validationFile: Netlicensing,
        vararg meta: MetaInfo,
    ): ValidationResult {
        requirePublicKey(context)
        SignatureUtils.check(context, validationFile)
        return convertValidationResult(validationFile, *meta)
    }

    private fun requirePublicKey(context: Context) {
        if (context.getPublicKey().isNullOrEmpty()) {
            throw MalformedArgumentsException(
                "Offline validation needs the public key of the API key that signed the file: call setPublicKey",
            )
        }
    }

    private fun convertValidationParameters(validationParameters: ValidationParameters?): Form {
        val form = Form()
        if (validationParameters == null) {
            return form
        }
        if (!validationParameters.productNumber.isNullOrBlank()) {
            form.param(Constants.Product.PRODUCT_NUMBER, validationParameters.productNumber)
        }
        validationParameters.licenseeProperties?.forEach { (key, value) ->
            if (key.isNotBlank()) {
                form.param(key, value)
            }
        }
        if (validationParameters.dryRun) {
            form.param(Constants.Validation.DRY_RUN, true.toString())
        }
        if (validationParameters.forOfflineUse) {
            form.param(Constants.Validation.FOR_OFFLINE_USE, true.toString())
        }
        var pmIndex = 0
        for ((productModuleNumber, parameters) in validationParameters.parameters!!) {
            form.param(Constants.ProductModule.PRODUCT_MODULE_NUMBER + pmIndex, productModuleNumber)
            for ((key, value) in parameters) {
                form.param(key + pmIndex, value)
            }
            ++pmIndex
        }
        return form
    }

    @Throws(NetLicensingException::class)
    private fun convertValidationResult(
        validationFile: Netlicensing,
        vararg meta: MetaInfo,
    ): ValidationResult {
        if (meta.isNotEmpty() && validationFile.id != null) {
            meta[0].setValue(Constants.PROP_ID, validationFile.id)
        }
        return EntityFactory().create(validationFile, ValidationResult::class.java)
    }
}
