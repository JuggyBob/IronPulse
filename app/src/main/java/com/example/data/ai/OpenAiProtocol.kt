package com.example.data.ai

import org.json.JSONArray
import org.json.JSONObject

/**
 * The OpenAI chat-completions protocol.
 *
 * OpenAI, OpenRouter, xAI and a custom compatible endpoint all speak a variant of this shape. The
 * differences that matter (base URL, auth header, provider headers, model metadata) stay in their
 * adapters; the message/tool conversion is shared here so a tool cannot work on one provider and
 * silently disappear on another.
 */
object OpenAiProtocol {

    fun buildChatRequest(request: AiRequest, includeTools: Boolean): JSONObject = JSONObject().apply {
        put("model", request.model)
        // systemInstruction is the source of truth and must lead the list (15-001): many
        // compatible endpoints only honour a head system message, and an in-list SYSTEM
        // message must not suppress a differing instruction. It is inserted at index 0.
        val serialized = serializeMessages(
            if (request.systemInstruction.isNotBlank()) {
                request.messages.filter { it.role != AiRole.SYSTEM }
            } else {
                request.messages
            },
            compatibility = request.toolMode == AiToolMode.COMPATIBILITY
        )
        put(
            "messages",
            JSONArray().apply {
                if (request.systemInstruction.isNotBlank()) {
                    put(JSONObject().put("role", "system").put("content", request.systemInstruction))
                }
                for (index in 0 until serialized.length()) put(serialized.opt(index))
            }
        )
        // Non-finite or out-of-range generation values are dropped/clamped (15-008) instead
        // of failing the whole request; production defaults are already in range.
        request.generation.temperature.takeIf { it.isFinite() }?.let {
            put("temperature", it.coerceIn(0.0, 2.0))
        }
        request.generation.topP.takeIf { it.isFinite() }?.let {
            put("top_p", it.coerceIn(0.0, 1.0))
        }
        request.generation.maxOutputTokens?.takeIf { it > 0 }?.let { put("max_tokens", it) }
        if (includeTools && request.tools.isNotEmpty()) {
            put("tools", serializeTools(request.tools))
            put("tool_choice", "auto")
        }
    }

    fun serializeMessages(
        messages: List<AiMessage>,
        compatibility: Boolean = false
    ): JSONArray {
        val array = JSONArray()
        for (message in messages) {
            when (message.role) {
                AiRole.SYSTEM -> array.put(
                    JSONObject().put("role", "system").put("content", message.text)
                )
                AiRole.USER -> array.put(
                    JSONObject().put("role", "user").put("content", message.text)
                )
                AiRole.ASSISTANT -> {
                    val obj = JSONObject().put("role", "assistant")
                    if (compatibility) {
                        val envelope = if (message.toolCalls.isEmpty()) "" else
                            JSONObject().put(
                                "tool_calls",
                                JSONArray().apply {
                                    message.toolCalls.forEach { call ->
                                        put(
                                            JSONObject().apply {
                                                put("name", call.name)
                                                put("arguments", compatEnvelopeArguments(call.argumentsJson))
                                            }
                                        )
                                    }
                                }
                            ).toString()
                        // Pure compatibility text already is the envelope; mixed native turns
                        // need it appended so their calls are not dropped (15-007).
                        val text = when {
                            message.text.isBlank() -> envelope
                            envelope.isBlank() -> message.text
                            AiCompatibilityProtocol.looksLikeToolRequest(message.text) -> message.text
                            else -> message.text + "\n" + envelope
                        }
                        obj.put("content", text)
                    } else {
                        if (message.text.isBlank()) {
                            obj.put("content", JSONObject.NULL)
                        } else {
                            obj.put("content", message.text)
                        }
                        if (message.toolCalls.isNotEmpty()) {
                            obj.put("tool_calls", JSONArray().apply {
                                message.toolCalls.forEach { call ->
                                    put(
                                        JSONObject().apply {
                                            put("id", call.id)
                                            put("type", "function")
                                            put(
                                                "function",
                                                JSONObject().apply {
                                                    put("name", call.name)
                                                    put("arguments", replayArgumentsJson(call.argumentsJson))
                                                }
                                            )
                                        }
                                    )
                                }
                            })
                        }
                    }
                    array.put(obj)
                }
                AiRole.TOOL -> {
                    if (compatibility) {
                        if (message.toolResults.isNotEmpty()) {
                            array.put(
                                JSONObject().put(
                                    "role",
                                    "user"
                                ).put(
                                    "content",
                                    "TOOL RESULTS (JSON): " + JSONArray().apply {
                                        message.toolResults.forEach { result ->
                                            put(
                                                JSONObject().apply {
                                                    put("name", result.name)
                                                    put("call_id", result.callId)
                                                    put("is_error", result.isError)
                                                    put(
                                                        "result",
                                                        runCatching { JSONObject(result.contentJson) }
                                                            .getOrElse { result.contentJson }
                                                    )
                                                }
                                            )
                                        }
                                    }.toString()
                                )
                            )
                        }
                    } else {
                        message.toolResults.forEach { result ->
                            array.put(
                                JSONObject().apply {
                                    put("role", "tool")
                                    put("tool_call_id", result.callId)
                                    put("content", result.contentJson)
                                }
                            )
                        }
                        if (message.toolResults.isEmpty() && message.text.isNotBlank()) {
                            array.put(JSONObject().put("role", "tool").put("content", message.text))
                        }
                    }
                }
            }
        }
        return array
    }

    fun serializeTools(tools: List<AiToolDefinition>): JSONArray = JSONArray().apply {
        tools.forEach { tool ->
            put(
                JSONObject().apply {
                    put("type", "function")
                    put(
                        "function",
                        JSONObject().apply {
                            put("name", tool.name)
                            put("description", tool.description)
                            put("parameters", runCatching { JSONObject(tool.inputSchemaJson) }
                                .getOrElse { JSONObject().put("type", "object") })
                        }
                    )
                }
            )
        }
    }

    fun parseChatResponse(json: JSONObject): AiResponse {
        // Error envelopes can arrive inside HTTP 200; surface them typed (15-004) instead of
        // collapsing them into a generic empty/parse failure.
        json.opt("error")?.takeIf { it != JSONObject.NULL }?.let { error ->
            val errorObject = error as? JSONObject
            val safe = AiHttp.sanitizeErrorMessage(
                when (error) {
                    is JSONObject -> error.optString("message").ifBlank { error.optString("type") }
                    is String -> error
                    else -> ""
                }
            )
            val typeAndCode = ((errorObject?.optString("type") ?: "") + " " +
                (errorObject?.optString("code") ?: "")).lowercase()
            val kind = when {
                "rate" in typeAndCode || "429" in typeAndCode -> AiErrorKind.RATE_LIMIT
                "authentication" in typeAndCode || "unauthorized" in typeAndCode ||
                    "401" in typeAndCode -> AiErrorKind.AUTHENTICATION
                "permission" in typeAndCode || "403" in typeAndCode -> AiErrorKind.PERMISSION
                "not_found" in typeAndCode || "404" in typeAndCode -> AiErrorKind.MODEL_NOT_FOUND
                "server" in typeAndCode || "500" in typeAndCode || "502" in typeAndCode ||
                    "503" in typeAndCode -> AiErrorKind.SERVER
                else -> AiErrorKind.INVALID_REQUEST
            }
            throw AiException(kind, safe.ifBlank { "The AI provider returned an error." })
        }
        val choice = json.optJSONArray("choices")?.optJSONObject(0)
            ?: throw AiException(AiErrorKind.PARSE, "The AI provider returned no completion choices.")
        val message = choice.optJSONObject("message") ?: JSONObject()
        val text = extractContent(message)
        val refusal = extractRefusal(message)
        val calls = mutableListOf<AiToolCall>()

        val toolCalls = message.optJSONArray("tool_calls")
        if (toolCalls != null) {
            for (i in 0 until toolCalls.length()) {
                val call = toolCalls.optJSONObject(i) ?: continue
                val function = call.optJSONObject("function") ?: continue
                val name = function.optString("name").trim()
                if (name.isBlank()) continue
                val id = call.optString("id").ifBlank { "call_${i + 1}" }
                calls.add(
                    AiToolCall(
                        id = id,
                        name = name,
                        argumentsJson = normalizeArguments(function.opt("arguments")),
                        providerData = mapOf("provider" to AiProviderId.OPENAI.storageKey)
                    )
                )
            }
        }

        // The pre-2023 single function_call shape still appears on small compatible servers.
        val legacyCall = message.optJSONObject("function_call")
        if (calls.isEmpty() && legacyCall != null) {
            val name = legacyCall.optString("name").trim()
            if (name.isNotBlank()) {
                calls.add(
                    AiToolCall(
                        id = "call_legacy_1",
                        name = name,
                        argumentsJson = normalizeArguments(legacyCall.opt("arguments")),
                        providerData = mapOf("legacyFunctionCall" to "true")
                    )
                )
            }
        }

        val rawFinish = choice.optString("finish_reason", "")
        val finish = when (rawFinish.lowercase()) {
            "tool_calls", "function_call" -> AiFinishReason.TOOL_CALLS
            "stop" -> if (calls.isEmpty()) AiFinishReason.COMPLETE else AiFinishReason.TOOL_CALLS
            "length", "max_tokens" -> AiFinishReason.LENGTH
            "content_filter" -> AiFinishReason.CONTENT_FILTER
            else -> if (calls.isEmpty()) AiFinishReason.UNKNOWN else AiFinishReason.TOOL_CALLS
        }
        if (refusal.isNotBlank() && text.isBlank() && calls.isEmpty()) {
            val safe = AiHttp.sanitizeErrorMessage(refusal)
            throw AiException(
                AiErrorKind.INVALID_REQUEST,
                safe.ifBlank { "The AI provider refused this request." }
            )
        }
        if (finish == AiFinishReason.CONTENT_FILTER && text.isBlank() && calls.isEmpty()) {
            throw AiException(
                AiErrorKind.INVALID_REQUEST,
                "The AI provider filtered this response for safety. Try rephrasing the request."
            )
        }
        return AiResponse(
            text = text,
            toolCalls = calls,
            finishReason = finish,
            rawFinishReason = rawFinish,
            model = json.optString("model")
        )
    }

    private fun extractContent(message: JSONObject): String {
        val content = message.opt("content")
        return when (content) {
            is String -> content
            is JSONArray -> buildString {
                for (i in 0 until content.length()) {
                    val part = content.optJSONObject(i) ?: continue
                    val text = part.optString("text")
                    if (text.isNotBlank()) {
                        if (isNotEmpty()) append('\n')
                        append(text)
                    }
                }
            }
            else -> ""
        }
    }

    private fun extractRefusal(message: JSONObject): String {
        val refusal = StringBuilder(message.optString("refusal"))
        val content = message.optJSONArray("content") ?: return refusal.toString()
        for (i in 0 until content.length()) {
            val part = content.optJSONObject(i) ?: continue
            if (part.optString("type") == "refusal") {
                val value = part.optString("refusal")
                if (value.isNotBlank()) {
                    if (refusal.isNotEmpty()) refusal.append('\n')
                    refusal.append(value)
                }
            }
        }
        return refusal.toString()
    }

    /** Arguments value for a synthesized compatibility envelope (15-005): the parsed object
     *  when valid, otherwise the model's original text so it stays visible in the transcript. */
    fun compatEnvelopeArguments(raw: String): Any =
        runCatching { JSONObject(raw) }.getOrElse { raw }

    /** Valid JSON-object string for native replay (15-005/15-006): valid objects pass through
     *  verbatim; malformed values are flagged explicitly instead of bricking the replay on
     *  strict providers or silently becoming {}. Parse-time handling is unchanged. */
    fun replayArgumentsJson(raw: String): String =
        if (runCatching { JSONObject(raw) }.isSuccess) raw
        else JSONObject().put("_invalid_arguments", raw).toString()

    fun normalizeArguments(raw: Any?): String = when (raw) {
        null, JSONObject.NULL -> "{}"
        is JSONObject -> raw.toString()
        is String -> raw.trim().ifBlank { "{}" }
        else -> raw.toString()
    }

    /** Parses a model catalog in the OpenAI `{data:[{id:...}]}` shape. */
    fun parseModelList(json: JSONObject, provider: AiProviderId): List<AiModelDescriptor> {
        val data = json.optJSONArray("data") ?: return emptyList()
        val models = mutableListOf<AiModelDescriptor>()
        for (i in 0 until data.length()) {
            val item = data.optJSONObject(i) ?: continue
            val id = item.optString("id").trim()
            if (id.isBlank()) continue
            val supported = item.optJSONArray("supported_parameters")
            val nativeTools = when {
                supported == null -> AiCapability.UNKNOWN
                (0 until supported.length()).any { supported.optString(it).equals("tools", true) } ->
                    AiCapability.SUPPORTED
                else -> AiCapability.UNSUPPORTED
            }
            models.add(
                AiModelDescriptor(
                    id = id,
                    displayName = item.optString("name").ifBlank { id },
                    description = item.optString("description"),
                    capabilities = AiModelCapabilities(
                        nativeToolCalling = nativeTools,
                        contextWindowTokens = item.optInt("context_length", 0).takeIf { it > 0 }
                    ),
                    isLive = true
                )
            )
        }
        return models.sortedBy { it.id.lowercase() }
    }
}
