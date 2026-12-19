package com.example

import com.example.data.ai.AiErrorKind
import com.example.data.ai.AiException
import com.example.data.ai.AiHttp
import com.example.data.ai.AiProviderId
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.EOFException
import java.io.IOException
import java.net.ConnectException
import java.net.InetSocketAddress
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLHandshakeException

/**
 * Regression coverage for the shared provider HTTP layer.
 *
 * 5.1.0 read every response with an exact-length Okio call, which threw EOFException for every
 * normal short provider response and surfaced as "Could not reach provider". These tests exercise
 * real local HTTP responses and the I/O error classifier so that regression cannot return.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AiHttpTest {

    @Test
    fun `a short successful response is read without EOF`() = withServer(
        status = 200,
        body = """{"ok":true,"text":"hello"}"""
    ) { url ->
        val response = post(url)
        assertEquals(true, response.getBoolean("ok"))
        assertEquals("hello", response.getString("text"))
    }

    @Test
    fun `HTTP 401 is an authentication failure with the provider message`() {
        val error = assertError(401, """{"error":{"message":"invalid api key"}}""")
        assertEquals(AiErrorKind.AUTHENTICATION, error.kind)
        assertTrue(error.message.contains("rejected the API key"))
        assertTrue(error.message.contains("invalid api key"))
    }

    @Test
    fun `HTTP 400 is an invalid request not a network failure`() {
        val error = assertError(400, """{"error":{"message":"bad model parameter"}}""")
        assertEquals(AiErrorKind.INVALID_REQUEST, error.kind)
        assertTrue(error.message.contains("bad model parameter"))
    }

    @Test
    fun `HTTP 404 is a model or endpoint failure`() {
        val error = assertError(404, """{"error":{"message":"model not found"}}""")
        assertEquals(AiErrorKind.MODEL_NOT_FOUND, error.kind)
    }

    @Test
    fun `HTTP 429 is rate limiting`() {
        val error = assertError(429, """{"error":{"message":"quota exceeded"}}""")
        assertEquals(AiErrorKind.RATE_LIMIT, error.kind)
        assertTrue(error.message.contains("quota exceeded"))
    }

    @Test
    fun `HTTP 500 is a provider-side failure`() {
        val error = assertError(500, """{"error":{"message":"upstream unavailable"}}""")
        assertEquals(AiErrorKind.SERVER, error.kind)
        assertTrue(error.message.contains("HTTP 500"))
    }

    // ------------------------------------------------------------ 14-010 / 40-006

    @Test
    fun `a redirect is refused and never followed with credentials attached`() {
        val captured = mutableListOf<CapturedRequest>()
        var capturedError: AiException? = null
        withServer(
            status = 302,
            body = "",
            captured = captured,
            responseHeaders = mapOf("Location" to "http://127.0.0.1:9/elsewhere")
        ) { url ->
            try {
                runBlocking {
                    AiHttp.postJson(
                        url = url,
                        headers = mapOf("Authorization" to "Bearer secret-key"),
                        body = JSONObject("""{"model":"test"}"""),
                        provider = AiProviderId.GOOGLE
                    )
                }
                fail("Expected the redirect to be refused")
            } catch (e: AiException) {
                capturedError = e
            }
        }
        assertEquals(AiErrorKind.CONFIGURATION, capturedError?.kind)
        assertTrue(capturedError?.message.orEmpty().contains("redirected"))
        assertEquals(1, captured.size)
        assertEquals("/v1/chat/completions", captured.single().path)
    }

    @Test
    fun `the outgoing request carries the caller's headers and JSON body`() {
        val captured = mutableListOf<CapturedRequest>()
        withServer(status = 200, body = """{"ok":true}""", captured = captured) { url ->
            runBlocking {
                AiHttp.postJson(
                    url = url,
                    headers = mapOf(
                        "Authorization" to "Bearer test-key-123",
                        "x-api-key" to "test-key-123",
                        "X-Extra" to "extra-value"
                    ),
                    body = JSONObject("""{"model":"test-model","prompt":"hello doctor"}"""),
                    provider = AiProviderId.ANTHROPIC
                )
            }
        }
        val request = captured.single()
        assertEquals("POST", request.method)
        assertEquals("/v1/chat/completions", request.path)
        assertEquals("Bearer test-key-123", request.headers["authorization"])
        assertEquals("test-key-123", request.headers["x-api-key"])
        assertEquals("extra-value", request.headers["x-extra"])
        assertTrue(request.headers["content-type"].orEmpty().contains("application/json"))
        assertTrue(request.body.contains("\"model\":\"test-model\""))
        assertTrue(request.body.contains("hello doctor"))
    }

    @Test
    fun `getJson sends a GET with headers and parses the reply`() {
        val captured = mutableListOf<CapturedRequest>()
        var result: JSONObject? = null
        withServer(status = 200, body = """{"data":[{"id":"m1"}]}""", captured = captured) { url ->
            result = runBlocking {
                AiHttp.getJson(url = url, headers = mapOf("Authorization" to "Bearer test-key-123"), provider = AiProviderId.OPENAI)
            }
        }
        assertEquals("m1", result!!.getJSONArray("data").getJSONObject(0).getString("id"))
        assertEquals("GET", captured.single().method)
        assertEquals("Bearer test-key-123", captured.single().headers["authorization"])
    }

    @Test
    fun `getJson maps a 404 to a model-not-found failure`() {
        var capturedError: AiException? = null
        withServer(status = 404, body = """{"error":{"message":"no such deployment"}}""") { url ->
            try {
                runBlocking { AiHttp.getJson(url = url, headers = emptyMap(), provider = AiProviderId.OPENAI) }
                fail("Expected AiException for HTTP 404")
            } catch (e: AiException) { capturedError = e }
        }
        assertEquals(AiErrorKind.MODEL_NOT_FOUND, capturedError?.kind)
    }

    @Test
    fun `a blank successful body is an empty-response parse failure`() {
        val error = assertError(200, "   ")
        assertEquals(AiErrorKind.PARSE, error.kind)
        assertTrue(error.message.contains("empty response"))
    }

    @Test
    fun `HTTP 403 408 409 and 422 map to their dedicated kinds`() {
        assertEquals(AiErrorKind.PERMISSION, assertError(403, """{"error":{"message":"forbidden"}}""").kind)
        assertEquals(AiErrorKind.TIMEOUT, assertError(408, """{"error":{"message":"too slow"}}""").kind)
        assertEquals(AiErrorKind.INVALID_REQUEST, assertError(409, """{"error":{"message":"conflict"}}""").kind)
        assertEquals(AiErrorKind.INVALID_REQUEST, assertError(422, """{"error":{"message":"unprocessable"}}""").kind)
    }

    @Test
    fun `HTTP 429 carries the Retry-After seconds`() {
        val error = assertError(429, """{"error":{"message":"quota exceeded"}}""", responseHeaders = mapOf("Retry-After" to "7"))
        assertEquals(AiErrorKind.RATE_LIMIT, error.kind)
        assertEquals(7, error.retryAfterSeconds)
    }

    @Test
    fun `HTTP 429 Retry-After is capped at five minutes`() {
        val error = assertError(429, """{"error":{"message":"quota exceeded"}}""", responseHeaders = mapOf("Retry-After" to "99999"))
        assertEquals(300, error.retryAfterSeconds)
    }

    @Test
    fun `Retry-After parses delta seconds and caps oversized values`() {
        assertEquals(0, AiHttp.parseRetryAfterSeconds("0"))
        assertEquals(120, AiHttp.parseRetryAfterSeconds("120"))
        assertEquals(120, AiHttp.parseRetryAfterSeconds(" 120 "))
        assertEquals(300, AiHttp.parseRetryAfterSeconds("99999"))
        assertNull(AiHttp.parseRetryAfterSeconds(null))
        assertNull(AiHttp.parseRetryAfterSeconds(""))
        assertNull(AiHttp.parseRetryAfterSeconds("soon"))
        assertNull(AiHttp.parseRetryAfterSeconds("-5"))
    }

    @Test
    fun `Retry-After parses an HTTP date against the supplied now`() {
        // Wed, 01 Jan 2025 00:00:00 GMT is epoch 1735689600000 ms.
        val midnight = 1_735_689_600_000L
        assertEquals(120, AiHttp.parseRetryAfterSeconds("Wed, 01 Jan 2025 00:02:00 GMT", nowEpochMillis = midnight))
        assertEquals(0, AiHttp.parseRetryAfterSeconds("Wed, 01 Jan 2025 00:00:00 GMT", nowEpochMillis = midnight + 60_000L))
        assertEquals(300, AiHttp.parseRetryAfterSeconds("Wed, 01 Jan 2025 01:00:00 GMT", nowEpochMillis = midnight))
    }

    @Test
    fun `sanitizeErrorMessage redacts credential-shaped tokens`() {
        val bearer = AiHttp.sanitizeErrorMessage("failed with Bearer abc123secret")
        assertFalse(bearer.contains("abc123secret"))
        assertTrue(bearer.contains("Bearer [redacted]"))
        val apiKey = AiHttp.sanitizeErrorMessage("bad api_key=FAKEsupersecret1 value")
        assertFalse(apiKey.contains("FAKEsupersecret1"))
        assertTrue(apiKey.contains("[redacted]"))
        val header = AiHttp.sanitizeErrorMessage("Authorization: tokenvalue99 rejected")
        assertFalse(header.contains("tokenvalue99"))
        assertTrue(header.contains("[redacted]"))
        val skKey = AiHttp.sanitizeErrorMessage("key sk-12345678abcd was refused")
        assertFalse(skKey.contains("12345678abcd"))
        assertTrue(skKey.contains("[redacted]"))
        val url = AiHttp.sanitizeErrorMessage("see https://user:hunter2@example.test/v1")
        assertFalse(url.contains("hunter2"))
        assertTrue(url.contains("[redacted]@"))
    }

    @Test
    fun `sanitizeErrorMessage strips markup and controls and caps length`() {
        val cleaned = AiHttp.sanitizeErrorMessage("bad <b>thing</b>\nnext\u0001line")
        assertFalse(cleaned.contains("<b>"))
        assertFalse(cleaned.any { it.isISOControl() })
        assertTrue(cleaned.contains("thing"))
        assertTrue(cleaned.contains("next line"))
        assertEquals(320, AiHttp.sanitizeErrorMessage("x".repeat(500)).length)
    }

    @Test
    fun `a provider error echoing a credential never reaches the UI message`() {
        val error = assertError(400, """{"error":{"message":"Bearer topsecretvalue refused"}}""")
        assertEquals(AiErrorKind.INVALID_REQUEST, error.kind)
        assertFalse(error.message.contains("topsecretvalue"))
        assertTrue(error.message.contains("[redacted]"))
    }

    @Test
    fun `tool-unsupported detection widens to permission and model-not-found kinds`() {
        assertTrue(AiHttp.isToolUnsupportedError(AiException(AiErrorKind.PERMISSION, "tools are not supported for this model")))
        assertTrue(AiHttp.isToolUnsupportedError(AiException(AiErrorKind.MODEL_NOT_FOUND, "function calling is not available here")))
        assertTrue(AiHttp.isToolUnsupportedError(AiException(AiErrorKind.INVALID_REQUEST, "tool_choice is unsupported")))
        assertFalse(AiHttp.isToolUnsupportedError(AiException(AiErrorKind.PERMISSION, "The API key is not allowed to use this model")))
        assertFalse(AiHttp.isToolUnsupportedError(AiException(AiErrorKind.AUTHENTICATION, "tools are not supported")))
        assertFalse(AiHttp.isToolUnsupportedError(AiException(AiErrorKind.SERVER, "tools are not supported")))
        assertFalse(AiHttp.isToolUnsupportedError(AiException(AiErrorKind.INVALID_REQUEST, "tools are great")))
    }

    @Test
    fun `cancelling the coroutine closes the in-flight call`() = runBlocking {
        val requestStarted = CountDownLatch(1)
        val releaseServer = CountDownLatch(1)
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.setExecutor(Executors.newCachedThreadPool())
        server.createContext("/") { exchange ->
            try {
                // Hold the response until the test releases it: a client that ignores
                // cancellation stays blocked here indefinitely.
                requestStarted.countDown()
                releaseServer.await(15, TimeUnit.SECONDS)
                val bytes = """{"ok":true}""".toByteArray(Charsets.UTF_8)
                exchange.responseHeaders.add("Content-Type", "application/json")
                exchange.sendResponseHeaders(200, bytes.size.toLong())
                exchange.responseBody.use { it.write(bytes) }
            } catch (e: Exception) {
                // The client socket was closed underneath us; nothing to record.
            } finally {
                exchange.close()
            }
        }
        server.start()
        try {
            val url = "http://127.0.0.1:" + server.address.port + "/v1/chat/completions"
            val deferred = async(Dispatchers.IO) {
                AiHttp.postJson(
                    url = url,
                    headers = mapOf("Authorization" to "Bearer test-key"),
                    body = JSONObject("""{"model":"test"}"""),
                    provider = AiProviderId.GOOGLE
                )
            }
            assertTrue("server never saw the request", requestStarted.await(15, TimeUnit.SECONDS))
            deferred.cancel()
            // The server has not released its response yet, so the await can only complete
            // promptly if cancellation closed the underlying call.
            val outcome = withTimeoutOrNull(15_000L) { runCatching { deferred.await() } }
            assertNotNull("cancellation did not unblock the in-flight call", outcome)
            assertTrue(outcome!!.exceptionOrNull() is CancellationException)
        } finally {
            releaseServer.countDown()
            server.stop(0)
        }
    }
    @Test
    fun `malformed success body is a parse failure`() {
        val error = assertError(200, """{"ok":""")
        assertEquals(AiErrorKind.PARSE, error.kind)
    }

    @Test
    fun `an oversized response is rejected before parsing`() {
        val error = assertError(200, "x".repeat(4 * 1024 * 1024 + 1))
        assertEquals(AiErrorKind.PARSE, error.kind)
        assertTrue(error.message.contains("oversized"))
    }

    @Test
    fun `EOF while reading is a parse failure not a connection failure`() {
        val error = AiHttp.mapIOException(EOFException("short body"))
        assertEquals(AiErrorKind.PARSE, error.kind)
        assertTrue(error.message.contains("before it was complete"))
    }

    @Test
    fun `DNS failures are described as host resolution failures`() {
        val error = AiHttp.mapIOException(UnknownHostException("api.example.invalid"))
        assertEquals(AiErrorKind.NETWORK, error.kind)
        assertTrue(error.message.contains("resolve"))
        assertTrue(error.message.contains("DNS"))
    }

    @Test
    fun `connection failures are described as connection failures`() {
        val error = AiHttp.mapIOException(ConnectException("refused"))
        assertEquals(AiErrorKind.NETWORK, error.kind)
        assertTrue(error.message.contains("connect"))
    }

    @Test
    fun `TLS failures are not described as internet loss`() {
        val error = AiHttp.mapIOException(SSLHandshakeException("bad certificate"))
        assertEquals(AiErrorKind.NETWORK, error.kind)
        assertTrue(error.message.contains("secure connection"))
        assertTrue(error.message.contains("certificate"))
    }

    @Test
    fun `socket timeouts keep the timeout kind`() {
        val error = AiHttp.mapIOException(SocketTimeoutException("read timed out"))
        assertEquals(AiErrorKind.TIMEOUT, error.kind)
    }

    @Test
    fun `generic IO failures remain network failures`() {
        val error = AiHttp.mapIOException(IOException("socket closed"))
        assertEquals(AiErrorKind.NETWORK, error.kind)
    }

    private fun post(url: String): JSONObject = runBlocking {
        AiHttp.postJson(
            url = url,
            headers = emptyMap(),
            body = JSONObject("""{"model":"test"}"""),
            provider = AiProviderId.GOOGLE
        )
    }

    private data class CapturedRequest(
        val method: String,
        val path: String,
        val headers: Map<String, String>,
        val body: String
    )

    private fun assertError(
        status: Int,
        body: String,
        responseHeaders: Map<String, String> = emptyMap()
    ): AiException {
        var captured: AiException? = null
        withServer(status, body, responseHeaders = responseHeaders) { url ->
            try {
                post(url)
                fail("Expected AiException for HTTP $status")
            } catch (e: AiException) {
                captured = e
            }
        }
        return captured ?: throw AssertionError("No AiException was thrown")
    }

    /**
     * Starts a one-shot local HTTP server. The server is always stopped; no credentials are sent or
     * logged because every test body is synthetic.
     */
    private fun withServer(
        status: Int,
        body: String,
        captured: MutableList<CapturedRequest>? = null,
        responseHeaders: Map<String, String> = emptyMap(),
        block: (String) -> Unit
    ) {
        val bytes = body.toByteArray(Charsets.UTF_8)
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange: HttpExchange ->
            try {
                captured?.add(
                    CapturedRequest(
                        method = exchange.requestMethod,
                        path = exchange.requestURI.path,
                        headers = exchange.requestHeaders.entries.associate { (name, values) ->
                            name.lowercase() to values.joinToString(", ")
                        },
                        body = exchange.requestBody.readBytes().toString(Charsets.UTF_8)
                    )
                )
                exchange.responseHeaders.add("Content-Type", "application/json")
                responseHeaders.forEach { (name, value) -> exchange.responseHeaders.add(name, value) }
                exchange.sendResponseHeaders(status, bytes.size.toLong())
                exchange.responseBody.use { it.write(bytes) }
            } finally {
                exchange.close()
            }
        }
        server.start()
        try {
            block("http://127.0.0.1:${server.address.port}/v1/chat/completions")
        } finally {
            server.stop(0)
        }
    }
}
