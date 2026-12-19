package com.example.data.ai

import org.json.JSONArray
import org.json.JSONObject

/**
 * Google's Gemini generateContent protocol.
 *
 * Gemini calls tools with `functionCall` parts and expects a `functionResponse` part whose name
 * matches the called function. It does not always send a call id, so the adapter synthesizes a
 * stable one for the orchestration loop while preserving any thought signature the API returned.
 */
object GeminiProtocol {

    const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/"
    const val DEFAULT_MODEL = "gemini-3.5-flash-lite"

    fun generateContentUrl(model: String): String {
        val cleanModel = model.trim().removePrefix("models/").ifBlank { DEFAULT_MODEL }
        val encodedModel = android.net.Uri.encode(cleanModel)
        return "$BASE_URL$encodedModel:generateContent"
    }

    fun modelsUrl(): String =
        "https://generativelanguage.googleapis.com/v1beta/models?pageSize=100"

    /** Google accepts the key as a header; never put a long-lived credential in the URL. */
    fun authHeaders(apiKey: String): Map<String, String> =
        mapOf("x-goog-api-key" to apiKey.trim())

    fun buildGenerateContentRequest(request: AiRequest, includeTools: Boolean): JSONObject = JSONObject().apply {
        put(
            "contents",
            serializeContents(
                request.messages,
                compatibility = request.toolMode == AiToolMode.COMPATIBILITY
            )
        )
        if (request.systemInstruction.isNotBlank()) {
            put(
                "systemInstruction",
                JSONObject().put(
                    "parts",
                    JSONArray().put(JSONObject().put("text", request.systemInstruction))
                )
            )
        }
        put(
            "generationConfig",
            JSONObject().apply {
                // Non-finite/out-of-range values are dropped or clamped (15-008).
                request.generation.temperature.takeIf { it.isFinite() }?.let {
                    put("temperature", it.coerceIn(0.0, 2.0))
                }
                request.generation.topP.takeIf { it.isFinite() }?.let {
                    put("topP", it.coerceIn(0.0, 1.0))
                }
                request.generation.maxOutputTokens?.takeIf { it > 0 }?.let {
                    put("maxOutputTokens", it)
                }
            }
        )
        if (includeTools && request.tools.isNotEmpty()) {
            put("tools", JSONArray().put(JSONObject().put("functionDeclarations", serializeTools(request.tools))))
        }
    }

    /**
     * Gemini's function-calling schema is an OpenAPI subset and rejects fields such as
     * additionalProperties and default. The app still validates those for other providers, so
     * only the provider copy is sanitized.
     */
    fun sanitizeSchema(node: JSONObject): JSONObject = JSONObject().apply {
        val keys = node.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            if (key == "additionalProperties" || key == "default") continue
            val value = node.opt(key)
            put(
                key,
                when (value) {
                    is JSONObject -> sanitizeSchema(value)
                    is JSONArray -> JSONArray().apply {
                        for (i in 0 until value.length()) {
                            val item = value.opt(i)
                            put(if (item is JSONObject) sanitizeSchema(item) else item)
                        }
                    }
                    else -> value
                }
            )
        }
    }

    fun serializeContents(
        messages: List<AiMessage>,
        compatibility: Boolean = false
    ): JSONArray {
        data class Turn(val role: String, val parts: MutableList<JSONObject>)

        val turns = mutableListOf<Turn>()
        fun append(role: String, part: JSONObject) {
            val last = turns.lastOrNull()
            if (last != null && last.role == role) {
                last.parts.add(part)
            } else {
                turns.add(Turn(role, mutableListOf(part)))
            }
        }

        for (message in messages) {
            when (message.role) {
                AiRole.SYSTEM -> Unit
                AiRole.USER -> append("user", JSONObject().put("text", message.text))
                AiRole.ASSISTANT -> {
                    if (compatibility) {
                        // The text protocol has no functionCall parts. Keep the model's own JSON
                        // envelope in the transcript so it can see what it asked for, without
                        // creating a native call Gemini would demand a thought signature for.
                        // Pure compatibility text already is that envelope; mixed native turns
                        // need it appended so their calls are not dropped (15-007).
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
                        val text = when {
                            message.text.isBlank() -> envelope
                            envelope.isBlank() -> message.text
                            AiCompatibilityProtocol.looksLikeToolRequest(message.text) -> message.text
                            else -> message.text + "\n" + envelope
                        }
                        if (text.isNotBlank()) append("model", JSONObject().put("text", text))
                    } else {
                        if (message.text.isNotBlank()) {
                            append("model", JSONObject().put("text", message.text))
                        }
                        message.toolCalls.forEach { call ->
                            val part = JSONObject().put(
                                "functionCall",
                                JSONObject().apply {
                                    put("name", call.name)
                                    put(
                                        "args",
                                        // Malformed arguments are flagged, not silently {} (15-005).
                                        runCatching { JSONObject(call.argumentsJson) }
                                            .getOrElse {
                                                JSONObject().put("_invalid_arguments", call.argumentsJson)
                                            }
                                    )
                                }
                            )
                            call.providerData["thoughtSignature"]?.let {
                                part.put("thoughtSignature", it)
                            }
                            append("model", part)
                        }
                        if (message.text.isBlank() && message.toolCalls.isEmpty()) {
                            append("model", JSONObject().put("text", ""))
                        }
                    }
                }
                AiRole.TOOL -> {
                    if (compatibility) {
                        if (message.toolResults.isNotEmpty()) {
                            append(
                                "user",
                                JSONObject().put(
                                    "text",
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
                                    }.toString() +
                                        "\nUse these results to answer the athlete. Do not " +
                                        "mention the tool protocol."
                                )
                            )
                        }
                    } else {
                        message.toolResults.forEach { result ->
                            append(
                                "user",
                                JSONObject().put(
                                    "functionResponse",
                                    JSONObject().apply {
                                        put("name", result.name)
                                        put(
                                            "response",
                                            runCatching { JSONObject(result.contentJson) }
                                                .getOrElse {
                                                    JSONObject().put("result", result.contentJson)
                                                }
                                        )
                                    }
                                )
                            )
                        }
                    }
                }
            }
        }

        // Gemini requires the first content to be a user turn (15-002); stored history can
        // start with the seeded model welcome, so leading model turns are dropped.
        while (turns.isNotEmpty() && turns.first().role != "user") {
            turns.removeAt(0)
        }

        return JSONArray().apply {
            turns.forEach { turn ->
                put(
                    JSONObject().apply {
                        put("role", turn.role)
                        put("parts", JSONArray().apply { turn.parts.forEach { put(it) } })
                    }
                )
            }
        }
    }

    fun serializeTools(tools: List<AiToolDefinition>): JSONArray = JSONArray().apply {
        tools.forEach { tool ->
            put(
                JSONObject().apply {
                    put("name", tool.name)
                    put("description", tool.description)
                    put(
                        "parameters",
                        sanitizeSchema(
                            runCatching { JSONObject(tool.inputSchemaJson) }
                                .getOrElse { JSONObject().put("type", "object") }
                        )
                    )
                }
            )
        }
    }

    fun parseGenerateContentResponse(json: JSONObject): AiResponse {
        // Error envelopes and prompt blocks can arrive inside HTTP 200 (15-004); surface
        // them typed instead of a generic "no candidates" parse failure.
        json.optJSONObject("error")?.let { error ->
            val kind = when (error.optInt("code", 0)) {
                401 -> AiErrorKind.AUTHENTICATION
                403 -> AiErrorKind.PERMISSION
                404 -> AiErrorKind.MODEL_NOT_FOUND
                429 -> AiErrorKind.RATE_LIMIT
                in 500..599 -> AiErrorKind.SERVER
                else -> AiErrorKind.INVALID_REQUEST
            }
            val safe = AiHttp.sanitizeErrorMessage(
                error.optString("message").ifBlank { error.optString("status") }
            )
            throw AiException(kind, safe.ifBlank { "The AI provider returned an error." })
        }
        val promptFeedback = json.optJSONObject("promptFeedback")
        val blockReason = promptFeedback?.optString("blockReason").orEmpty()
        if (blockReason.isNotBlank() && blockReason != "BLOCK_REASON_UNSPECIFIED") {
            val detail = AiHttp.sanitizeErrorMessage(promptFeedback?.optString("blockReasonMessage").orEmpty())
            throw AiException(
                AiErrorKind.INVALID_REQUEST,
                if (detail.isNotBlank()) {
                    "The provider blocked this prompt ($blockReason): $detail"
                } else {
                    "The provider blocked this prompt ($blockReason). Try rephrasing the request."
                }
            )
        }
        val candidate = json.optJSONArray("candidates")?.optJSONObject(0)
            ?: throw AiException(AiErrorKind.PARSE, "The AI provider returned no candidates.")
        val parts = candidate.optJSONObject("content")?.optJSONArray("parts")
            ?: throw AiException(AiErrorKind.PARSE, "The AI provider returned no content parts.")
        val text = StringBuilder()
        val calls = mutableListOf<AiToolCall>()
        for (i in 0 until parts.length()) {
            val part = parts.optJSONObject(i) ?: continue
            part.optString("text").takeIf { it.isNotBlank() }?.let {
                if (text.isNotEmpty()) text.append('\n')
                text.append(it)
            }
            val functionCall = part.optJSONObject("functionCall") ?: continue
            val name = functionCall.optString("name").trim()
            if (name.isBlank()) continue
            val providerData = mutableMapOf<String, String>()
            part.optString("thoughtSignature").takeIf { it.isNotBlank() }?.let {
                providerData["thoughtSignature"] = it
            }
            calls.add(
                AiToolCall(
                    id = "gemini_call_${i + 1}",
                    name = name,
                    argumentsJson = OpenAiProtocol.normalizeArguments(functionCall.opt("args")),
                    providerData = providerData
                )
            )
        }
        val rawFinish = candidate.optString("finishReason", "")
        val finish = when (rawFinish) {
            "STOP" -> if (calls.isEmpty()) AiFinishReason.COMPLETE else AiFinishReason.TOOL_CALLS
            "MAX_TOKENS" -> AiFinishReason.LENGTH
            "SAFETY", "RECITATION", "BLOCKLIST", "PROHIBITED_CONTENT", "SPII",
            "IMAGE_SAFETY", "IMAGE_PROHIBITED_CONTENT", "IMAGE_RECITATION" ->
                AiFinishReason.CONTENT_FILTER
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
            model = json.optString("modelVersion")
        )
    }

    fun parseModelList(json: JSONObject): List<AiModelDescriptor> {
        val modelsArray = json.optJSONArray("models") ?: return emptyList()
        val parsed = mutableListOf<AiModelDescriptor>()
        for (i in 0 until modelsArray.length()) {
            val item = modelsArray.optJSONObject(i) ?: continue
            val name = item.optString("name").removePrefix("models/").trim()
            if (name.isBlank()) continue
            val methods = item.optJSONArray("supportedGenerationMethods")
            val canGenerate = methods == null ||
                (0 until methods.length()).any { methods.optString(it) == "generateContent" }
            if (!canGenerate) continue
            val lower = name.lowercase()
            if (!lower.contains("gemini") && !lower.contains("gemma")) continue
            parsed.add(
                AiModelDescriptor(
                    id = name,
                    displayName = item.optString("displayName").ifBlank { name },
                    description = item.optString("description"),
                    capabilities = AiModelCapabilities(
                        nativeToolCalling = if (lower.contains("gemma")) {
                            // Gemma models have historically exposed generateContent without
                            // function calling. The adapter still tries native first and falls
                            // back, but the selector should not promise it.
                            AiCapability.UNKNOWN
                        } else {
                            AiCapability.SUPPORTED
                        }
                    ),
                    isLive = true
                )
            )
        }
        return parsed.sortedWith(
            compareByDescending<AiModelDescriptor> { it.id == DEFAULT_MODEL }
                .thenBy { it.displayName.lowercase() }
        )
    }

    fun curatedModels(): List<AiModelDescriptor> = listOf(
        AiModelDescriptor("gemini-3.5-flash-lite", "Gemini 3.5 Flash Lite (Default)", "Fast and cost-efficient."),
        AiModelDescriptor("gemini-3.5-flash", "Gemini 3.5 Flash", "High speed and strong accuracy."),
        AiModelDescriptor("gemini-3.1-pro-preview", "Gemini 3.1 Pro Preview", "Advanced reasoning."),
        AiModelDescriptor("gemini-2.5-flash", "Gemini 2.5 Flash", "Fast multimodal model."),
        AiModelDescriptor("gemini-2.5-pro", "Gemini 2.5 Pro", "Deep reasoning."),
        AiModelDescriptor("gemini-2.5-flash-lite", "Gemini 2.5 Flash Lite", "Low latency."),
        AiModelDescriptor("gemma-2-27b-it", "Gemma 2 27B IT", "Instruction-tuned open model."),
        AiModelDescriptor("gemma-2-9b-it", "Gemma 2 9B IT", "Instruction-tuned open model."),
        AiModelDescriptor("gemma-2-2b-it", "Gemma 2 2B IT", "Lightweight open model.")
    )
}
