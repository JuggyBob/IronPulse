package com.example.data.ai

import org.json.JSONArray
import org.json.JSONObject

/**
 * Anthropic's Messages API.
 *
 * Anthropic is not OpenAI with different field names: tool calls are content blocks (`tool_use`),
 * results are `tool_result` blocks inside a user message, and `max_tokens` is mandatory. Treating
 * its response as an OpenAI `tool_calls` array would lose the block ids and break the next turn.
 */
object AnthropicProtocol {

    const val API_VERSION = "2023-06-01"
    const val DEFAULT_MAX_TOKENS = 4096

    fun buildMessagesRequest(request: AiRequest, includeTools: Boolean): JSONObject = JSONObject().apply {
        put("model", request.model)
        // max_tokens is mandatory here. Non-positive values fall back to the default (15-008);
        // a catalog-derived limit needs model caps on AiRequest, outside this protocol object.
        val catalogMax = request.modelMaxOutputTokens?.takeIf { it > 0 }
        val wantedMax = request.generation.maxOutputTokens?.takeIf { it > 0 } ?: catalogMax ?: DEFAULT_MAX_TOKENS
        put("max_tokens", if (catalogMax != null) minOf(wantedMax, catalogMax) else wantedMax)
        // Non-finite/out-of-range values are dropped or clamped (15-008).
        request.generation.temperature.takeIf { it.isFinite() }?.let {
            put("temperature", it.coerceIn(0.0, 1.0))
        }
        request.generation.topP.takeIf { it.isFinite() }?.let {
            put("top_p", it.coerceIn(0.0, 1.0))
        }
        if (request.systemInstruction.isNotBlank()) put("system", request.systemInstruction)
        put(
            "messages",
            serializeMessages(
                request.messages,
                compatibility = request.toolMode == AiToolMode.COMPATIBILITY
            )
        )
        if (includeTools && request.tools.isNotEmpty()) {
            put("tools", serializeTools(request.tools))
        }
    }

    fun serializeMessages(
        messages: List<AiMessage>,
        compatibility: Boolean = false
    ): JSONArray {
        data class Pending(val role: String, val blocks: MutableList<JSONObject>)

        val pending = mutableListOf<Pending>()
        fun append(role: String, block: JSONObject) {
            val last = pending.lastOrNull()
            if (last != null && last.role == role) {
                last.blocks.add(block)
            } else {
                pending.add(Pending(role, mutableListOf(block)))
            }
        }

        for (message in messages) {
            when (message.role) {
                AiRole.SYSTEM -> Unit
                AiRole.USER -> append("user", textBlock(message.text))
                AiRole.ASSISTANT -> {
                    if (compatibility) {
                        val envelope = if (message.toolCalls.isEmpty()) "" else
                            JSONObject().put(
                                "tool_calls",
                                JSONArray().apply {
                                    message.toolCalls.forEach { call ->
                                        put(
                                            JSONObject().apply {
                                                put("name", call.name)
                                                put(
                                                    "arguments",
                                                    OpenAiProtocol.compatEnvelopeArguments(call.argumentsJson)
                                                )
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
                        if (text.isNotBlank()) append("assistant", textBlock(text))
                    } else {
                        if (message.text.isNotBlank()) append("assistant", textBlock(message.text))
                        message.toolCalls.forEach { call ->
                            append(
                                "assistant",
                                JSONObject().apply {
                                    put("type", "tool_use")
                                    put("id", call.id)
                                    put("name", call.name)
                                    // Malformed arguments are flagged, not silently {} (15-005).
                                    put("input", runCatching { JSONObject(call.argumentsJson) }
                                        .getOrElse {
                                            JSONObject().put("_invalid_arguments", call.argumentsJson)
                                        })
                                }
                            )
                        }
                        // An assistant turn that is only a tool call still needs a message entry.
                        if (message.text.isBlank() && message.toolCalls.isEmpty()) {
                            append("assistant", textBlock(""))
                        }
                    }
                }
                AiRole.TOOL -> {
                    if (compatibility) {
                        if (message.toolResults.isNotEmpty()) {
                            append(
                                "user",
                                textBlock(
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
                            append(
                                "user",
                                JSONObject().apply {
                                    put("type", "tool_result")
                                    put("tool_use_id", result.callId)
                                    put("content", result.contentJson)
                                    if (result.isError) put("is_error", true)
                                }
                            )
                        }
                    }
                }
            }
        }

        // Anthropic requires the first message to be a user turn (15-002); stored history
        // can start with the seeded assistant welcome, so leading assistant turns drop.
        while (pending.isNotEmpty() && pending.first().role != "user") {
            pending.removeAt(0)
        }

        return JSONArray().apply {
            pending.forEach { turn ->
                put(
                    JSONObject().apply {
                        put("role", turn.role)
                        put("content", JSONArray().apply { turn.blocks.forEach { put(it) } })
                    }
                )
            }
        }
    }

    private fun textBlock(text: String): JSONObject =
        JSONObject().put("type", "text").put("text", text)

    fun serializeTools(tools: List<AiToolDefinition>): JSONArray = JSONArray().apply {
        tools.forEach { tool ->
            put(
                JSONObject().apply {
                    put("name", tool.name)
                    put("description", tool.description)
                    put(
                        "input_schema",
                        runCatching { JSONObject(tool.inputSchemaJson) }
                            .getOrElse { JSONObject().put("type", "object") }
                    )
                }
            )
        }
    }

    fun parseMessagesResponse(json: JSONObject): AiResponse {
        // Error envelopes can arrive inside HTTP 200 (15-004); surface them typed instead
        // of a generic "no content blocks" parse failure.
        json.optJSONObject("error")?.let { error ->
            val type = error.optString("type").lowercase()
            val kind = when {
                "authentication" in type -> AiErrorKind.AUTHENTICATION
                "permission" in type -> AiErrorKind.PERMISSION
                "rate_limit" in type -> AiErrorKind.RATE_LIMIT
                "not_found" in type -> AiErrorKind.MODEL_NOT_FOUND
                "overloaded" in type || "api_error" in type || "server" in type -> AiErrorKind.SERVER
                else -> AiErrorKind.INVALID_REQUEST
            }
            val safe = AiHttp.sanitizeErrorMessage(error.optString("message"))
            throw AiException(kind, safe.ifBlank { "The AI provider returned an error." })
        }
        if (json.optString("type") == "error") {
            val safe = AiHttp.sanitizeErrorMessage(json.optString("message"))
            throw AiException(
                AiErrorKind.INVALID_REQUEST,
                safe.ifBlank { "The AI provider returned an error." }
            )
        }
        val content = json.optJSONArray("content")
            ?: throw AiException(AiErrorKind.PARSE, "The AI provider returned no content blocks.")
        val text = StringBuilder()
        val calls = mutableListOf<AiToolCall>()
        for (i in 0 until content.length()) {
            val block = content.optJSONObject(i) ?: continue
            when (block.optString("type")) {
                "text" -> {
                    val value = block.optString("text")
                    if (value.isNotBlank()) {
                        if (text.isNotEmpty()) text.append('\n')
                        text.append(value)
                    }
                }
                "tool_use" -> {
                    val name = block.optString("name").trim()
                    if (name.isBlank()) continue
                    val input = block.opt("input")
                    calls.add(
                        AiToolCall(
                            id = block.optString("id").ifBlank { "toolu_${i + 1}" },
                            name = name,
                            argumentsJson = OpenAiProtocol.normalizeArguments(input)
                        )
                    )
                }
            }
        }
        val rawFinish = json.optString("stop_reason", "")
        val finish = when (rawFinish) {
            "tool_use" -> AiFinishReason.TOOL_CALLS
            "end_turn", "stop_sequence" -> AiFinishReason.COMPLETE
            "max_tokens" -> AiFinishReason.LENGTH
            "refusal" -> AiFinishReason.CONTENT_FILTER
            else -> if (calls.isEmpty()) AiFinishReason.UNKNOWN else AiFinishReason.TOOL_CALLS
        }
        if (finish == AiFinishReason.CONTENT_FILTER && text.isEmpty() && calls.isEmpty()) {
            throw AiException(
                AiErrorKind.INVALID_REQUEST,
                "The AI provider filtered this response for safety. Try rephrasing the request."
            )
        }
        return AiResponse(
            text = text.toString(),
            toolCalls = calls,
            finishReason = finish,
            rawFinishReason = rawFinish,
            model = json.optString("model")
        )
    }

    fun parseModelList(json: JSONObject): List<AiModelDescriptor> {
        val data = json.optJSONArray("data") ?: return emptyList()
        val models = mutableListOf<AiModelDescriptor>()
        for (i in 0 until data.length()) {
            val item = data.optJSONObject(i) ?: continue
            val id = item.optString("id").trim()
            if (id.isBlank()) continue
            models.add(
                AiModelDescriptor(
                    id = id,
                    displayName = item.optString("display_name").ifBlank { id },
                    capabilities = AiModelCapabilities(
                        nativeToolCalling = AiCapability.SUPPORTED,
                        contextWindowTokens = item.optInt("context_window", 0).takeIf { it > 0 },
                        maxOutputTokens = item.optInt("max_output_tokens", 0).takeIf { it > 0 }
                    ),
                    isLive = true
                )
            )
        }
        return models.sortedBy { it.id.lowercase() }
    }
}
