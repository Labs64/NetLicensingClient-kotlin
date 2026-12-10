package com.labs64.netlicensing.support

import com.labs64.netlicensing.domain.vo.Context
import com.labs64.netlicensing.domain.vo.SecurityMode

fun FakeServer.vendorContext(): Context =
    Context()
        .setBaseUrl(baseUrl)
        .setSecurityMode(SecurityMode.BASIC_AUTHENTICATION)
        .setUsername("vendor")
        .setPassword("secret")

fun FakeServer.apiKeyContext(apiKey: String = "API-KEY-1"): Context =
    Context()
        .setBaseUrl(baseUrl)
        .setSecurityMode(SecurityMode.APIKEY_IDENTIFICATION)
        .setApiKey(apiKey)

/** Reads a test resource as text. */
fun resource(path: String): String =
    requireNotNull(FakeServer::class.java.getResource("/$path")) { "Missing test resource $path" }.readText()
