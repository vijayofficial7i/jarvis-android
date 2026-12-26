package com.jarvis.assistant.ai.online

import com.jarvis.assistant.core.domain.interfaces.*
import com.jarvis.assistant.core.domain.model.*
import com.jarvis.assistant.core.domain.validation.InputSanitizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.util.UUID

class HttpOnlineAiClient(
    private val logger: JarvisLogger
) : OnlineAiClient {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    override suspend fun testConnection(
        config: OnlineProviderConfig,
        apiKey: String?
    ): OnlineCompletionResult {
        return generateResponse(
            OnlineCompletionRequest(
                systemPrompt = "Reply with exactly: JARVIS ONLINE OK",
                history = emptyList(),
                userPrompt = "Ping",
                availableTools = emptyList(),
                config = config,
                apiKey = apiKey
            )
        )
    }

    override suspend fun generateResponse(
        request: OnlineCompletionRequest
    ): OnlineCompletionResult = withContext(Dispatchers.IO) {
        val config = request.config
        if (!InputSanitizer.isValidBaseUrl(config.baseUrl)) {
            return@withContext OnlineCompletionResult.Failure(
                errorKind = AiErrorKind.VALIDATION_ERROR,
                userMessage = "Invalid provider Base URL. Use HTTPS (or local LAN http://127.0.0.1 / 192.168.x.x)."
            )
        }

        val requiresKey = config.providerType != OnlineProviderType.CUSTOM_OPENAI_COMPATIBLE
        val apiKey = request.apiKey?.trim().orEmpty()
        if (requiresKey && apiKey.isEmpty()) {
            return@withContext OnlineCompletionResult.Failure(
                errorKind = AiErrorKind.AUTH_ERROR,
                userMessage = "No API key configured for ${config.providerType.displayName}. Add your free-tier key in AI Model Settings."
            )
        }

        try {
            when (config.providerType) {
                OnlineProviderType.GEMINI -> callGemini(request, apiKey)
                else -> callOpenAiCompatible(request, apiKey)
            }
        } catch (e: SocketTimeoutException) {
            logger.warn(TAG, "Provider timeout: ${e.message}")
            OnlineCompletionResult.Failure(
                errorKind = AiErrorKind.TIMEOUT,
                userMessage = "${config.providerType.displayName} timed out. Check your connection or switch to Offline Mode."
            )
        } catch (e: IOException) {
            logger.warn(TAG, "Network IO failure: ${e.message}")
            OnlineCompletionResult.Failure(
                errorKind = AiErrorKind.OFFLINE,
                userMessage = "Unable to reach ${config.providerType.displayName}. Verify internet access or switch to Offline Mode."
            )
        } catch (e: Exception) {
            logger.error(TAG, "Unexpected provider error: ${e.message}", e)
            OnlineCompletionResult.Failure(
                errorKind = AiErrorKind.SERVER_ERROR,
                userMessage = "Online provider error: ${InputSanitizer.redactSecrets(e.message ?: "Unknown error")}"
            )
        }
    }

    private fun callGemini(request: OnlineCompletionRequest, apiKey: String): OnlineCompletionResult {
        val base = request.config.baseUrl.trimEnd('/')
        val model = request.config.modelId.trim()
        val endpoint = "$base/models/$model:generateContent"

        val bodyObj = buildJsonObject {
            putJsonObject("systemInstruction") {
                putJsonArray("parts") {
                    addJsonObject { put("text", request.systemPrompt) }
                }
            }
            putJsonArray("contents") {
                request.history.takeLast(10).forEach { msg ->
                    val role = if (msg.role == MessageRole.USER) "user" else "model"
                    addJsonObject {
                        put("role", role)
                        putJsonArray("parts") {
                            addJsonObject { put("text", msg.content) }
                        }
                    }
                }
                addJsonObject {
                    put("role", "user")
                    putJsonArray("parts") {
                        addJsonObject { put("text", request.userPrompt) }
                    }
                }
            }
            if (request.availableTools.isNotEmpty()) {
                putJsonArray("tools") {
                    addJsonObject {
                        putJsonArray("functionDeclarations") {
                            request.availableTools.forEach { tool ->
                                addJsonObject {
                                    put("name", tool.name)
                                    put("description", tool.description)
                                    putJsonObject("parameters") {
                                        put("type", "OBJECT")
                                        putJsonObject("properties") {
                                            tool.parameters.forEach { param ->
                                                putJsonObject(param.name) {
                                                    put("type", "STRING")
                                                    put("description", param.description)
                                                }
                                            }
                                        }
                                        val reqList = tool.parameters.filter { it.required }.map { it.name }
                                        if (reqList.isNotEmpty()) {
                                            putJsonArray("required") {
                                                reqList.forEach { add(JsonPrimitive(it)) }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        val response = executeHttpPost(
            urlString = endpoint,
            headers = mapOf(
                "Content-Type" to "application/json",
                "x-goog-api-key" to apiKey
            ),
            jsonBody = bodyObj.toString()
        )

        if (response.statusCode !in 200..299) {
            return mapHttpFailure(request.config.providerType.displayName, response.statusCode, response.body)
        }

        val root = json.parseToJsonElement(response.body).jsonObject
        val parts = root["candidates"]?.jsonArray?.firstOrNull()
            ?.jsonObject?.get("content")?.jsonObject?.get("parts")?.jsonArray
            ?: return OnlineCompletionResult.Failure(
                AiErrorKind.SERVER_ERROR,
                "Gemini returned an empty response."
            )

        val textParts = mutableListOf<String>()
        val toolCalls = mutableListOf<ToolCallRequest>()

        parts.forEach { partElement ->
            val part = partElement.jsonObject
            part["text"]?.jsonPrimitive?.contentOrNull?.let { textParts.add(it) }
            part["functionCall"]?.jsonObject?.let { fc ->
                val name = fc["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val argsMap = fc["args"]?.jsonObject?.mapValues { (_, v) ->
                    v.jsonPrimitive.contentOrNull ?: v.toString()
                }.orEmpty()
                if (name.isNotBlank()) {
                    toolCalls.add(ToolCallRequest(UUID.randomUUID().toString(), name, argsMap))
                }
            }
        }

        return OnlineCompletionResult.TextResponse(
            text = textParts.joinToString("\n").trim(),
            providerLabel = request.config.providerType.displayName,
            modelLabel = model,
            toolCalls = toolCalls
        )
    }

    private fun callOpenAiCompatible(
        request: OnlineCompletionRequest,
        apiKey: String
    ): OnlineCompletionResult {
        val base = request.config.baseUrl.trimEnd('/')
        val model = request.config.modelId.trim()
        val endpoint = "$base/chat/completions"

        val bodyObj = buildJsonObject {
            put("model", model)
            putJsonArray("messages") {
                addJsonObject {
                    put("role", "system")
                    put("content", request.systemPrompt)
                }
                request.history.takeLast(10).forEach { msg ->
                    val role = if (msg.role == MessageRole.USER) "user" else "assistant"
                    addJsonObject {
                        put("role", role)
                        put("content", msg.content)
                    }
                }
                addJsonObject {
                    put("role", "user")
                    put("content", request.userPrompt)
                }
            }
            if (request.availableTools.isNotEmpty()) {
                putJsonArray("tools") {
                    request.availableTools.forEach { tool ->
                        addJsonObject {
                            put("type", "function")
                            putJsonObject("function") {
                                put("name", tool.name)
                                put("description", tool.description)
                                putJsonObject("parameters") {
                                    put("type", "object")
                                    putJsonObject("properties") {
                                        tool.parameters.forEach { param ->
                                            putJsonObject(param.name) {
                                                put("type", "string")
                                                put("description", param.description)
                                            }
                                        }
                                    }
                                    val reqList = tool.parameters.filter { it.required }.map { it.name }
                                    if (reqList.isNotEmpty()) {
                                        putJsonArray("required") {
                                            reqList.forEach { add(JsonPrimitive(it)) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        val headers = mutableMapOf("Content-Type" to "application/json")
        if (apiKey.isNotBlank()) {
            headers["Authorization"] = "Bearer $apiKey"
        }

        val response = executeHttpPost(endpoint, headers, bodyObj.toString())
        if (response.statusCode !in 200..299) {
            return mapHttpFailure(request.config.providerType.displayName, response.statusCode, response.body)
        }

        val root = json.parseToJsonElement(response.body).jsonObject
        val msg = root["choices"]?.jsonArray?.firstOrNull()?.jsonObject?.get("message")?.jsonObject
            ?: return OnlineCompletionResult.Failure(
                AiErrorKind.SERVER_ERROR,
                "${request.config.providerType.displayName} returned no message choices."
            )

        val content = msg["content"]?.jsonPrimitive?.contentOrNull.orEmpty().trim()
        val toolCalls = mutableListOf<ToolCallRequest>()
        msg["tool_calls"]?.jsonArray?.forEach { tcElement ->
            val tc = tcElement.jsonObject
            val id = tc["id"]?.jsonPrimitive?.contentOrNull ?: UUID.randomUUID().toString()
            val fn = tc["function"]?.jsonObject ?: return@forEach
            val name = fn["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val rawArgs = fn["arguments"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val argsMap = if (rawArgs.isNotBlank()) {
                runCatching {
                    json.parseToJsonElement(rawArgs).jsonObject.mapValues { (_, v) ->
                        v.jsonPrimitive.contentOrNull ?: v.toString()
                    }
                }.getOrDefault(emptyMap())
            } else {
                emptyMap()
            }
            if (name.isNotBlank()) {
                toolCalls.add(ToolCallRequest(id, name, argsMap))
            }
        }

        return OnlineCompletionResult.TextResponse(
            text = content,
            providerLabel = request.config.providerType.displayName,
            modelLabel = model,
            toolCalls = toolCalls
        )
    }

    private fun mapHttpFailure(provider: String, code: Int, body: String): OnlineCompletionResult.Failure {
        val safeSnippet = InputSanitizer.redactSecrets(body).take(220)
        return when (code) {
            401, 403 -> OnlineCompletionResult.Failure(
                errorKind = AiErrorKind.AUTH_ERROR,
                userMessage = "$provider rejected your API key (HTTP $code). Verify or update the key in AI Model Settings.",
                technicalDetail = safeSnippet
            )
            402 -> OnlineCompletionResult.Failure(
                errorKind = AiErrorKind.RATE_LIMITED,
                userMessage = "$provider requires credits or free quota was exhausted (HTTP 402). Switching to offline mode.",
                technicalDetail = safeSnippet
            )
            429 -> OnlineCompletionResult.Failure(
                errorKind = AiErrorKind.RATE_LIMITED,
                userMessage = "$provider rate limit reached (HTTP 429). Wait briefly or use Offline Mode.",
                technicalDetail = safeSnippet
            )
            400, 404 -> OnlineCompletionResult.Failure(
                errorKind = AiErrorKind.MODEL_UNAVAILABLE,
                userMessage = "$provider rejected the selected model or request format (HTTP $code).",
                technicalDetail = safeSnippet
            )
            else -> OnlineCompletionResult.Failure(
                errorKind = AiErrorKind.SERVER_ERROR,
                userMessage = "$provider returned HTTP $code.",
                technicalDetail = safeSnippet
            )
        }
    }

    private data class HttpResponse(val statusCode: Int, val body: String)

    private fun executeHttpPost(
        urlString: String,
        headers: Map<String, String>,
        jsonBody: String
    ): HttpResponse {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 30_000
            doInput = true
            doOutput = true
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        return try {
            conn.outputStream.use { it.write(jsonBody.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            HttpResponse(code, body)
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        private const val TAG = "HttpOnlineAiClient"
    }
}
