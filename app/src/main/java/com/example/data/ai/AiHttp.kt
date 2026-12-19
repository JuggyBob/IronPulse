package com.example.data.ai

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONObject
import java.io.EOFException
import java.io.IOException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.ProtocolException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException

/**
 * The single HTTP entry point for every provider adapter.
 *
 * It never logs headers or bodies. Responses are capped before parsing, and errors are reduced to a
 * short, sanitized message so a gateway echo cannot leak another user's prompt into the UI.
 */
internal object AiHttp {

    private const val MAX_RESPONSE_BYTES = 4 * 1024 * 1024
    private const val MAX_ERROR_CHARS = 320
    private const val MAX_RETRY_AFTER_SECONDS = 300

    private val toolUnsupportedPhrases = listOf(
        "not supported", "unsupported", "does not support", "doesn't support", "not support",
        "no support", "not available", "not permitted", "not allowed", "not implemented",
        "unknown", "unrecognized", "invalid", "tool_choice", "tool choice", "function calling"
    )

    // RFC 9110 HTTP-date forms; delta-seconds (the common Retry-After form) is handled before these.
    private val httpDateFormats = listOf(
        "EEE, dd MMM yyyy HH:mm:ss zzz",
        "EEEE, dd-MMM-yy HH:mm:ss zzz",
        "EEE MMM d HH:mm:ss yyyy"
    )

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(45, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        // Overall deadline (14-003): per-read timeouts reset on every chunk, so a slow-drip
        // response could otherwise hold discovery/tests forever. 120 s stays generous for slow
        // providers (the engine already bounds generation attempts well below this).
        .callTimeout(120, TimeUnit.SECONDS)
        // Retries are owned by AiConversationEngine so attempt counts stay predictable across
        // providers. Letting OkHttp retry as well multiplies waits and hides the real failure.
        .retryOnConnectionFailure(false)
        .build()

    /**
     * No provider legitimately redirects a generation request. Refusing every redirect prevents
     * Authorization/x-api-key headers and prompt bodies from being forwarded to another origin.
     */
    private val noRedirectClient: OkHttpClient = client.newBuilder()
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    suspend fun postJson(
        url: String,
        headers: Map<String, String>,
        body: JSONObject,
        provider: AiProviderId
    ): JSONObject = withContext(Dispatchers.IO) {
        execute(
            request = Request.Builder()
                .url(url)
                .post(body.toString().toRequestBody(jsonMediaType))
                .apply { headers.forEach { (name, value) -> header(name, value) } }
                .build(),
            provider = provider
        )
    }

    suspend fun getJson(
        url: String,
        headers: Map<String, String>,
        provider: AiProviderId
    ): JSONObject = withContext(Dispatchers.IO) {
        execute(
            request = Request.Builder()
                .url(url)
                .get()
                .apply { headers.forEach { (name, value) -> header(name, value) } }
                .build(),
            provider = provider
        )
    }

    private suspend fun execute(request: Request, provider: AiProviderId): JSONObject =
        suspendCancellableCoroutine { cont ->
            val call = noRedirectClient.newCall(request)
            // Link coroutine cancellation/timeout to the socket (14-002): without this, blocking
            // execute() keeps running after the caller gave up and the engine retries in parallel.
            // Registered on the continuation: Job completion handlers do not reliably fire for
            // withContext children on every dispatch path.
            cont.invokeOnCancellation { call.cancel() }
            try {
                val result = call.execute().use { response ->
                // request() buffers up to the cap and returns false at EOF. Unlike
                // readByteArray(n), it does not demand exactly n bytes, so a normal short response
                // cannot throw EOFException. If the cap is reached, refuse the body unread.
                val source = response.body?.source()
                val bytes = if (source == null) {
                    ByteArray(0)
                } else {
                    if (source.request((MAX_RESPONSE_BYTES + 1).toLong())) {
                        throw AiException(
                            AiErrorKind.PARSE,
                            "The AI provider returned an oversized response."
                        )
                    }
                    source.readByteArray()
                }
                val raw = bytes.toString(Charsets.UTF_8)
                if (!response.isSuccessful) {
                    if (response.code in 300..399) {
                        throw AiException(
                            AiErrorKind.CONFIGURATION,
                            "The endpoint redirected the request. For safety IronPulse does not follow " +
                                "redirects for a custom endpoint; use the final base URL instead."
                        )
                    }
                    throw mapHttpError(
                        response.code,
                        raw,
                        retryAfterSeconds = parseRetryAfterSeconds(response.header("Retry-After"))
                    )
                }
                if (raw.isBlank()) {
                    throw AiException(AiErrorKind.PARSE, "The AI provider returned an empty response.")
                }
                try {
                    JSONObject(raw)
                } catch (e: Exception) {
                    throw AiException(
                        AiErrorKind.PARSE,
                        "The AI provider returned a response the app could not read.",
                        cause = e
                    )
                }
                }
                if (cont.isActive) cont.resume(result)
            } catch (e: CancellationException) {
                // Continuation already cancelled; nothing to resume.
            } catch (e: AiException) {
                if (cont.isActive) cont.resumeWithException(e)
            } catch (e: IOException) {
                if (cont.isActive) cont.resumeWithException(mapIOException(e))
            }
        }

    /**
     * Keeps the user-facing message aligned with the actual transport failure. HTTP status and
     * authentication failures are handled by [mapHttpError]; this method only classifies
     * I/O-level failures.
     */
    internal fun mapIOException(e: IOException): AiException = when (e) {
        is UnknownHostException -> AiException(
            AiErrorKind.NETWORK,
            "Could not resolve the AI provider's host. Check the endpoint host name and the device's DNS.",
            cause = e
        )
        is ConnectException, is NoRouteToHostException -> AiException(
            AiErrorKind.NETWORK,
            "Could not connect to the AI provider. The endpoint refused the connection or is unreachable.",
            cause = e
        )
        is SSLException -> AiException(
            AiErrorKind.NETWORK,
            "The secure connection to the AI provider failed. Check the endpoint certificate and the device clock.",
            cause = e
        )
        is SocketTimeoutException, is InterruptedIOException -> AiException(
            AiErrorKind.TIMEOUT,
            "The AI provider did not answer in time. Check the connection and try again.",
            cause = e
        )
        is EOFException -> AiException(
            AiErrorKind.PARSE,
            "The AI provider closed the response before it was complete.",
            cause = e
        )
        is ProtocolException -> AiException(
            AiErrorKind.PARSE,
            "The AI provider sent an invalid HTTP response.",
            cause = e
        )
        is SocketException -> AiException(
            AiErrorKind.NETWORK,
            "The connection to the AI provider was interrupted. Try again.",
            cause = e
        )
        else -> AiException(
            AiErrorKind.NETWORK,
            "The network request to the AI provider failed. Check the connection and the endpoint URL.",
            cause = e
        )
    }

    private fun mapHttpError(code: Int, rawBody: String, retryAfterSeconds: Int? = null): AiException {
        val providerMessage = extractErrorMessage(rawBody)
        val safeSuffix = providerMessage
            .takeIf { it.isNotBlank() }
            ?.take(MAX_ERROR_CHARS)
            ?.let { ": $it" }
            .orEmpty()
        return when (code) {
            401 -> AiException(AiErrorKind.AUTHENTICATION, "The AI provider rejected the API key.$safeSuffix")
            403 -> AiException(AiErrorKind.PERMISSION, "The API key is not allowed to use this model.$safeSuffix")
            404 -> AiException(AiErrorKind.MODEL_NOT_FOUND, "The selected model or endpoint was not found.$safeSuffix")
            408 -> AiException(AiErrorKind.TIMEOUT, "The AI provider timed out.$safeSuffix")
            409 -> AiException(AiErrorKind.INVALID_REQUEST, "The AI provider rejected the request.$safeSuffix")
            422 -> AiException(AiErrorKind.INVALID_REQUEST, "The AI provider could not process the request.$safeSuffix")
            429 -> AiException(AiErrorKind.RATE_LIMIT, "The AI provider is rate limiting requests. Wait a moment and try again.$safeSuffix", retryAfterSeconds = retryAfterSeconds)
            in 500..599 -> AiException(AiErrorKind.SERVER, "The AI provider is temporarily unavailable (HTTP $code).$safeSuffix", retryAfterSeconds = retryAfterSeconds)
            else -> AiException(AiErrorKind.INVALID_REQUEST, "The AI provider rejected the request (HTTP $code).$safeSuffix")
        }
    }

    /**
     * Pulls only the provider's human message out of an error envelope. The raw body is never
     * returned, because it can echo the prompt or contain account data.
     */
    internal fun extractErrorMessage(rawBody: String): String {
        if (rawBody.isBlank()) return ""
        return runCatching {
            val json = JSONObject(rawBody)
            val error = json.opt("error")
            when (error) {
                is JSONObject -> error.optString("message").ifBlank { error.optString("type") }
                is String -> error
                else -> json.optString("message")
            }
        }.getOrDefault("").let { sanitizeErrorMessage(it) }
    }

    /**
     * Reduces provider-supplied error text to a single safe line (14-005): control characters and
     * markup are removed, whitespace is collapsed, credential-shaped tokens are redacted, and the
     * result is capped. Ordinary wording is preserved so diagnostics and the tool-fallback
     * heuristic in [isToolUnsupportedError] keep working.
     */
    internal fun sanitizeErrorMessage(raw: String): String {
        val withoutControls = buildString(raw.length) {
            raw.forEach { append(if (it.isISOControl()) ' ' else it) }
        }
        return withoutControls
            .replace(Regex("<[^>]*>"), " ")
            .replace(Regex("(https?://)[^\\s/@]+:[^\\s/@]+@", RegexOption.IGNORE_CASE), "$1[redacted]@")
            .replace(Regex("\\bBearer\\s+\\S+", RegexOption.IGNORE_CASE), "Bearer [redacted]")
            .replace(
                Regex("(api[_-]?key|x-api-key|x-goog-api-key|authorization)(\\s*[:=]\\s*)\\S+", RegexOption.IGNORE_CASE),
                "$1$2[redacted]"
            )
            .replace(Regex("sk-[A-Za-z0-9_-]{8,}"), "[redacted]")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(MAX_ERROR_CHARS)
    }

    /** Parses Retry-After (delta-seconds or HTTP-date), capped (14-004). Null when absent/invalid. */
    internal fun parseRetryAfterSeconds(header: String?, nowEpochMillis: Long = System.currentTimeMillis()): Int? {
        val value = header?.trim().orEmpty()
        if (value.isEmpty()) return null
        value.toLongOrNull()?.takeIf { it >= 0 }?.let { return it.coerceAtMost(MAX_RETRY_AFTER_SECONDS.toLong()).toInt() }
        val retryAtEpochMillis = httpDateFormats.firstNotNullOfOrNull { pattern ->
            runCatching {
                SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("GMT")
                    isLenient = false
                }.parse(value)?.time
            }.getOrNull()
        } ?: return null
        val seconds = (retryAtEpochMillis - nowEpochMillis + 999L) / 1000L
        return seconds.toInt().coerceIn(0, MAX_RETRY_AFTER_SECONDS)
    }

    internal fun isToolUnsupportedError(error: AiException): Boolean {
        // Some providers reject the tools field with 403/404 rather than 400 (14-008); those kinds
        // count too, but a tool/function mention plus a negative phrase is still required so a
        // plain auth/model error naming no tools does not trigger the fallback.
        if (error.kind != AiErrorKind.INVALID_REQUEST &&
            error.kind != AiErrorKind.PERMISSION &&
            error.kind != AiErrorKind.MODEL_NOT_FOUND
        ) return false
        val message = error.message.lowercase()
        val mentionsTools = message.contains("tool") || message.contains("function")
        return mentionsTools && toolUnsupportedPhrases.any { message.contains(it) }
    }
}
