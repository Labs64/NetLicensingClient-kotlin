package com.labs64.netlicensing.exception

import com.labs64.netlicensing.schema.SchemaFunction
import com.labs64.netlicensing.schema.context.InfoEnum
import com.labs64.netlicensing.schema.context.Netlicensing
import jakarta.ws.rs.core.MultivaluedMap
import jakarta.ws.rs.core.Response

/**
 * NetLicensing rejected the request and explained why in the response infos.
 *
 * NetLicensing answers most errors with HTTP 400, including a missing entity: check [errorId] (for example
 * `NotFoundException`) rather than [statusCode] to tell errors apart.
 *
 * @property statusCode HTTP status of the response.
 * @property errorResponse the parsed response, with all infos.
 */
class ServiceException(
    val statusCode: Int,
    val headers: MultivaluedMap<String, Any>?,
    val errorResponse: Netlicensing?,
) : NetLicensingException(SchemaFunction.infosToMessage(errorResponse)) {
    constructor(status: Response.Status?, headers: MultivaluedMap<String, Any>?, errorResponse: Netlicensing?) :
        this(status?.statusCode ?: 0, headers, errorResponse)

    /** HTTP status as an enum constant, or null when JAX-RS has no constant for the code. */
    val status: Response.Status?
        get() = Response.Status.fromStatusCode(statusCode)

    /** Id of the first error info, such as `NotFoundException` or `MalformedRequestException`. */
    val errorId: String?
        get() {
            val infos = errorResponse?.infos?.info ?: return null
            return (infos.firstOrNull { it.type == InfoEnum.ERROR } ?: infos.firstOrNull())?.id
        }
}
