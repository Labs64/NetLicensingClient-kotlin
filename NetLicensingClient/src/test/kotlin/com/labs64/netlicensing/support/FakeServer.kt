package com.labs64.netlicensing.support

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.net.URLDecoder
import java.util.concurrent.CopyOnWriteArrayList

/** A request as the fake server received it. */
class RecordedRequest(
    val method: String,
    /** Raw (still percent-encoded) path, without the `/core/v2/rest/` prefix. */
    val rawPath: String,
    val rawQuery: String?,
    val headers: Map<String, List<String>>,
    val body: String,
) {
    /** Decoded query parameters. */
    val query: Map<String, String> get() = decodeForm(rawQuery)

    /** Decoded form parameters of the body; repeated names keep the last value. */
    val form: Map<String, String> get() = decodeForm(body)

    /** All values of a form parameter, in order. */
    fun formValues(name: String): List<String> = pairs(body).filter { it.first == name }.map { it.second }

    fun header(name: String): String? =
        headers.entries
            .firstOrNull { it.key.equals(name, ignoreCase = true) }
            ?.value
            ?.firstOrNull()

    private companion object {
        fun pairs(text: String?): List<Pair<String, String>> =
            text.orEmpty().split('&').filter { it.isNotEmpty() }.map {
                val parts = it.split('=', limit = 2)
                URLDecoder.decode(parts[0], Charsets.UTF_8) to URLDecoder.decode(parts.getOrElse(1) { "" }, Charsets.UTF_8)
            }

        fun decodeForm(text: String?): Map<String, String> = pairs(text).toMap()
    }
}

/** A canned response. */
data class FakeResponse(
    val status: Int = 200,
    val body: String = "",
    val contentType: String = "application/xml",
    val delayMillis: Long = 0,
)

/**
 * HTTP server on localhost that records requests and answers from a queue of canned responses (or with 200 and an
 * empty envelope when the queue is empty).
 */
class FakeServer : AutoCloseable {
    private val server: HttpServer = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    private val responses = ArrayDeque<FakeResponse>()
    val requests = CopyOnWriteArrayList<RecordedRequest>()

    init {
        server.createContext("/") { exchange -> handle(exchange) }
        server.executor = null
        server.start()
    }

    val baseUrl: String get() = "http://127.0.0.1:${server.address.port}/core/v2/rest"

    val lastRequest: RecordedRequest get() = requests.last()

    fun enqueue(response: FakeResponse): FakeServer {
        synchronized(responses) { responses.addLast(response) }
        return this
    }

    fun enqueue(
        body: String,
        status: Int = 200,
    ): FakeServer = enqueue(FakeResponse(status, body))

    private fun handle(exchange: HttpExchange) {
        exchange.use {
            val path = it.requestURI.rawPath.removePrefix("/core/v2/rest/")
            val body = it.requestBody.readAllBytes().toString(Charsets.UTF_8)
            requests.add(RecordedRequest(it.requestMethod, path, it.requestURI.rawQuery, it.requestHeaders.toMap(), body))
            val response = synchronized(responses) { responses.removeFirstOrNull() } ?: FakeResponse(body = Xml.envelope())
            if (response.delayMillis > 0) {
                Thread.sleep(response.delayMillis)
            }
            val bytes = response.body.toByteArray(Charsets.UTF_8)
            it.responseHeaders.add("Content-Type", response.contentType)
            if (response.status == 204 || bytes.isEmpty()) {
                it.sendResponseHeaders(response.status, -1)
            } else {
                it.sendResponseHeaders(response.status, bytes.size.toLong())
                it.responseBody.write(bytes)
            }
        }
    }

    override fun close() {
        server.stop(0)
    }
}
