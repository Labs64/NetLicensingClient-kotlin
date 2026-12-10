package com.labs64.netlicensing.provider

import jakarta.ws.rs.core.MultivaluedMap

/** Status, headers and body of an HTTP response. */
class RestResponse<T> {
    var statusCode: Int = 0

    var headers: MultivaluedMap<String, Any>? = null

    var entity: T? = null

    /** Value of the `Content-Type` header, or null. */
    var contentType: String? = null
}
