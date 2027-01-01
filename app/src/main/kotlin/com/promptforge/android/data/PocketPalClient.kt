package com.promptforge.android.data

import com.promptforge.android.domain.BlueprintBundle
import com.promptforge.android.domain.ExpandFieldRequest
import com.promptforge.android.domain.ExpandFieldResponse
import com.promptforge.android.domain.ProjectContext
import com.promptforge.android.domain.StitchPromptsRequest
import com.promptforge.android.domain.StitchPromptsResponse
import java.io.IOException
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URI
import java.net.URL
import java.net.UnknownHostException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Shared contract for AI blueprint & field-expansion backends (Gemini API and PocketPal AI).
 */
interface AiBlueprintClient {
    suspend fun expandField(request: ExpandFieldRequest): Result<ExpandFieldResponse>
    suspend fun generateBlueprints(context: ProjectContext): Result<BlueprintBundle>
    suspend fun enhanceStitchPrompts(request: StitchPromptsRequest): Result<StitchPromptsResponse>
}

/**
 * Client for PocketPal AI's OpenAI-compatible local HTTP server.
 *
 * Docs: https://github.com/a-ghorbani/pocketpal-ai/blob/main/docs/local-api-server.md
 * - `GET /v1/models` returns the currently loaded model.
 * - `POST /v1/chat/completions` accepts OpenAI chat messages with `max_tokens` capped at 2048.
 * - Optional bearer token is read exclusively via [tokenProvider] (backed by Android Keystore).
 */
class PocketPalClient(
    private val baseUrlProvider: () -> String,
    private val modelProvider: () -> String = { "" },
    private val tokenProvider: () -> String? = { null },
) : AiBlueprintClient {

    override suspend fun expandField(request: ExpandFieldRequest): Result<ExpandFieldResponse> =
        withContext(Dispatchers.IO) {
            val fieldName = request.fieldName.trim()
            if (fieldName.isEmpty()) {
                return@withContext Result.failure(
                    IllegalArgumentException("Target field name is required for AI expansion."),
                )
            }

            val systemPrompt = buildString {
                append("You are PromptForge, a concise software architecture assistant. ")
                append("Respond ONLY with valid JSON (no markdown fences, no commentary) containing keys: ")
                append("expanded_text (string), context_used (array of strings), trade_offs (array of strings).")
            }

            val userPrompt = buildString {
                append("Expand or improve ONLY the requested field using the project context below.\n")
                append("Adapt your suggestion to targetPlatform, primaryLanguage, secondaryLanguage, and complexityTier.\n\n")
                append(GeminiClient.formatContextBlock(request.context))
                append("\n\nTarget Field: $fieldName\n")
                append("Current Value: ${request.currentValue.trim()}\n")
            }

            val rawResult = callChatCompletions(
                systemPrompt = systemPrompt,
                userPrompt = userPrompt,
                temperature = 0.35,
                maxTokens = EXPAND_MAX_TOKENS,
                readTimeoutMs = EXPAND_TIMEOUT_MS,
            )

            rawResult.fold(
                onSuccess = { rawJson ->
                    val parsed = runCatching {
                        GeminiClient.parseExpandSchemaPayload(rawJson)
                    }.getOrElse {
                        return@withContext Result.failure(
                            IllegalStateException("PocketPal AI returned malformed JSON for field expansion. Try again or use a larger model."),
                        )
                    }

                    val expanded = parsed.expandedText.trim()
                    if (expanded.isEmpty()) {
                        return@withContext Result.failure(
                            IllegalStateException("PocketPal AI returned an empty field expansion."),
                        )
                    }

                    val contextUsed = parsed.contextUsed
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .ifEmpty { GeminiClient.defaultContextTags(request.context) }

                    val tradeOffs = parsed.tradeOffs
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }

                    Result.success(
                        ExpandFieldResponse(
                            fieldName = fieldName,
                            expandedText = expanded,
                            contextUsed = contextUsed,
                            tradeOffs = tradeOffs,
                        ),
                    )
                },
                onFailure = { Result.failure(it) },
            )
        }

    override suspend fun generateBlueprints(context: ProjectContext): Result<BlueprintBundle> =
        withContext(Dispatchers.IO) {
            if (context.appName.trim().isEmpty()) {
                return@withContext Result.failure(
                    IllegalArgumentException("Please enter an Application Name before generating blueprints."),
                )
            }

            val systemPrompt = buildString {
                append("You are PromptForge, a principal software architect. ")
                append("Respond ONLY with valid JSON (no markdown fences, no extra prose) containing these exact keys: ")
                append("specMd (string), planMd (string), tasksMd (string), agentsMd (string), ")
                append("stitchGlobalPrompt (string), stitchScreenPrompts (array of strings).")
            }

            val userPrompt = buildString {
                append("Generate a concise, cohesive AI-ready blueprint suite tailored strictly to ")
                append("targetPlatform, primaryLanguage, secondaryLanguage, and complexityTier.\n")
                append("Include a compact stack Pros/Cons table in planMd, platform storage/auth rules in specMd and AGENTS.md, ")
                append("and Markdown checkboxes in tasksMd.\n")
                append(GeminiClient.buildStitchBlueprintInstructions())
                append("\nKeep responses concise enough to fit within 2048 tokens.\n\n")
                append(GeminiClient.formatContextBlock(context))
            }

            val rawResult = callChatCompletions(
                systemPrompt = systemPrompt,
                userPrompt = userPrompt,
                temperature = 0.30,
                maxTokens = BLUEPRINTS_MAX_TOKENS,
                readTimeoutMs = BLUEPRINTS_TIMEOUT_MS,
            )

            rawResult.fold(
                onSuccess = { rawJson ->
                    val bundle = runCatching {
                        PromptForgeJson.decodeBlueprintBundle(rawJson)
                    }.getOrElse {
                        return@withContext Result.failure(
                            IllegalStateException(
                                "PocketPal AI returned malformed blueprint JSON. Try again or use a larger instruction-tuned model.",
                            ),
                        )
                    }

                    if (
                        bundle.specMd.isBlank() ||
                        bundle.planMd.isBlank() ||
                        bundle.tasksMd.isBlank() ||
                        bundle.agentsMd.isBlank()
                    ) {
                        return@withContext Result.failure(
                            IllegalStateException("PocketPal AI returned an incomplete blueprint suite. Please try again."),
                        )
                    }

                    Result.success(bundle)
                },
                onFailure = { Result.failure(it) },
            )
        }

    override suspend fun enhanceStitchPrompts(request: StitchPromptsRequest): Result<StitchPromptsResponse> =
        withContext(Dispatchers.IO) {
            if (request.context.appName.trim().isEmpty()) {
                return@withContext Result.failure(
                    IllegalArgumentException("Please enter an Application Name before enhancing Stitch prompts."),
                )
            }

            val systemPrompt = buildString {
                append("You are PromptForge Stitch Studio, a principal UI/UX systems architect for Google Stitch. ")
                append("Respond ONLY with valid JSON (no markdown fences, no commentary) containing these exact keys: ")
                append("stitchGlobalPrompt (string), stitchScreenPrompts (array of strings).")
            }

            val userPrompt = GeminiClient.buildEnhanceStitchUserPrompt(request)

            val rawResult = callChatCompletions(
                systemPrompt = systemPrompt,
                userPrompt = userPrompt,
                temperature = 0.35,
                maxTokens = BLUEPRINTS_MAX_TOKENS,
                readTimeoutMs = BLUEPRINTS_TIMEOUT_MS,
            )

            rawResult.fold(
                onSuccess = { rawJson ->
                    val parsed = runCatching {
                        GeminiClient.parseStitchPromptsPayload(rawJson)
                    }.getOrElse {
                        return@withContext Result.failure(
                            IllegalStateException(
                                "PocketPal AI returned malformed Stitch prompt JSON. Try again or use a larger model.",
                            ),
                        )
                    }

                    if (parsed.stitchGlobalPrompt.isBlank() || parsed.stitchScreenPrompts.isEmpty()) {
                        return@withContext Result.failure(
                            IllegalStateException("PocketPal AI returned incomplete Stitch prompts. Please try again."),
                        )
                    }

                    Result.success(parsed)
                },
                onFailure = { Result.failure(it) },
            )
        }

    suspend fun testConnection(rawBaseUrl: String = baseUrlProvider()): Result<String> =
        withContext(Dispatchers.IO) {
            val baseUrl = normalizeBaseUrl(rawBaseUrl).getOrElse { return@withContext Result.failure(it) }
            val token = tokenProvider()?.trim().orEmpty()
            var connection: HttpURLConnection? = null
            try {
                val modelsUrl = "$baseUrl/v1/models"
                connection = (URL(modelsUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    instanceFollowRedirects = false
                    connectTimeout = TEST_TIMEOUT_MS
                    readTimeout = TEST_TIMEOUT_MS
                    setRequestProperty("Accept", "application/json")
                    if (token.isNotEmpty()) {
                        setRequestProperty("Authorization", "Bearer $token")
                    }
                }

                val statusCode = connection.responseCode
                if (statusCode in 200..299) {
                    val body = GeminiClient.readBoundedBody(connection.inputStream, MAX_RESPONSE_BYTES)
                    val modelId = extractLoadedModelId(body) ?: "PocketPal AI connected"
                    return@withContext Result.success(modelId)
                }
                return@withContext Result.failure(IllegalStateException(mapHttpStatus(statusCode, token)))
            } catch (ce: CancellationException) {
                throw ce
            } catch (err: IOException) {
                return@withContext Result.failure(IllegalStateException(mapNetworkError(err, token)))
            } catch (_: Exception) {
                return@withContext Result.failure(
                    IllegalStateException(sanitizeToken("Could not reach PocketPal AI local server.", token)),
                )
            } finally {
                connection?.disconnect()
            }
        }

    private suspend fun callChatCompletions(
        systemPrompt: String,
        userPrompt: String,
        temperature: Double,
        maxTokens: Int,
        readTimeoutMs: Int,
    ): Result<String> {
        val baseUrl = normalizeBaseUrl(baseUrlProvider()).getOrElse { return Result.failure(it) }
        val model = modelProvider().trim().ifEmpty { null }
        val token = tokenProvider()?.trim().orEmpty()

        val payload = buildChatCompletionPayload(
            systemPrompt = systemPrompt,
            userPrompt = userPrompt,
            temperature = temperature,
            maxTokens = maxTokens,
            model = model,
        )
        val bodyBytes = payload.toString().encodeToByteArray()

        var connection: HttpURLConnection? = null
        try {
            val endpoint = "$baseUrl/v1/chat/completions"
            connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                instanceFollowRedirects = false
                connectTimeout = CONNECT_TIMEOUT_MS
                this.readTimeout = readTimeoutMs
                doInput = true
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "application/json")
                if (token.isNotEmpty()) {
                    setRequestProperty("Authorization", "Bearer $token")
                }
                setFixedLengthStreamingMode(bodyBytes.size)
            }

            connection.outputStream.use { out ->
                out.write(bodyBytes)
                out.flush()
            }

            val statusCode = connection.responseCode
            if (statusCode in 200..299) {
                val responseBody = GeminiClient.readBoundedBody(connection.inputStream, MAX_RESPONSE_BYTES)
                val extracted = runCatching {
                    extractChatCompletionText(responseBody)
                }.getOrElse {
                    return Result.failure(
                        IllegalStateException(
                            sanitizeToken("PocketPal AI returned an unreadable response format.", token),
                        ),
                    )
                }

                if (extracted == null) {
                    return Result.failure(
                        IllegalStateException(
                            sanitizeToken("PocketPal AI returned an empty response. Ensure a model is loaded and try again.", token),
                        ),
                    )
                }

                return Result.success(GeminiClient.stripCodeFences(extracted))
            }

            return Result.failure(IllegalStateException(mapHttpStatus(statusCode, token)))
        } catch (ce: CancellationException) {
            throw ce
        } catch (err: IOException) {
            return Result.failure(IllegalStateException(mapNetworkError(err, token)))
        } catch (_: Exception) {
            return Result.failure(
                IllegalStateException(sanitizeToken("A network error occurred while contacting PocketPal AI.", token)),
            )
        } finally {
            connection?.disconnect()
        }
    }

    companion object {
        const val DEFAULT_BASE_URL = "http://127.0.0.1:8080"
        const val MAX_POCKETPAL_TOKENS = 2048
        private const val EXPAND_MAX_TOKENS = 1024
        private const val BLUEPRINTS_MAX_TOKENS = 2048

        private const val CONNECT_TIMEOUT_MS = 10_000
        private const val TEST_TIMEOUT_MS = 6_000
        private const val EXPAND_TIMEOUT_MS = 90_000
        private const val BLUEPRINTS_TIMEOUT_MS = 120_000
        private const val MAX_RESPONSE_BYTES: Long = 4L * 1024L * 1024L

        fun normalizeBaseUrl(raw: String): Result<String> {
            var trimmed = raw.trim()
            if (trimmed.isEmpty()) {
                return Result.failure(
                    IllegalArgumentException("Enter the PocketPal AI local server URL (for example $DEFAULT_BASE_URL)."),
                )
            }
            while (trimmed.endsWith('/')) {
                trimmed = trimmed.dropLast(1)
            }
            when {
                trimmed.endsWith("/v1/chat/completions", ignoreCase = true) ->
                    trimmed = trimmed.dropLast("/v1/chat/completions".length)
                trimmed.endsWith("/v1/models", ignoreCase = true) ->
                    trimmed = trimmed.dropLast("/v1/models".length)
                trimmed.endsWith("/v1", ignoreCase = true) ->
                    trimmed = trimmed.dropLast("/v1".length)
            }
            while (trimmed.endsWith('/')) {
                trimmed = trimmed.dropLast(1)
            }

            val parsed = runCatching { URI(trimmed) }.getOrNull()
                ?: return Result.failure(
                    IllegalArgumentException("Invalid PocketPal AI server URL. Use http://127.0.0.1:<port>."),
                )
            val scheme = parsed.scheme?.lowercase()
            if (scheme != "http" && scheme != "https") {
                return Result.failure(
                    IllegalArgumentException("PocketPal AI server URL must start with http:// or https://."),
                )
            }
            if (parsed.host.isNullOrBlank()) {
                return Result.failure(
                    IllegalArgumentException("PocketPal AI server URL is missing a valid host."),
                )
            }
            return Result.success(trimmed)
        }

        internal fun buildChatCompletionPayload(
            systemPrompt: String,
            userPrompt: String,
            temperature: Double,
            maxTokens: Int,
            model: String?,
        ): JSONObject = JSONObject().apply {
            if (!model.isNullOrBlank()) {
                put("model", model.trim())
            }
            put(
                "messages",
                JSONArray()
                    .put(
                        JSONObject()
                            .put("role", "system")
                            .put("content", systemPrompt),
                    )
                    .put(
                        JSONObject()
                            .put("role", "user")
                            .put("content", userPrompt),
                    ),
            )
            put("temperature", temperature)
            put("max_tokens", maxTokens.coerceIn(1, MAX_POCKETPAL_TOKENS))
            put("stream", false)
            put("chat_template_kwargs", JSONObject().put("enable_thinking", false))
        }

        internal fun extractChatCompletionText(responseBody: String): String? {
            val root = JSONObject(responseBody)
            val choices = root.optJSONArray("choices") ?: return null
            if (choices.length() == 0) return null
            val message = choices.optJSONObject(0)?.optJSONObject("message") ?: return null
            val content = message.optString("content", "").takeIf { it.isNotBlank() }
            return content
        }

        internal fun extractLoadedModelId(responseBody: String): String? {
            val root = JSONObject(responseBody)
            val data = root.optJSONArray("data") ?: return null
            if (data.length() == 0) return null
            return data.optJSONObject(0)?.optString("id", "")?.takeIf { it.isNotBlank() }
        }

        fun sanitizeToken(raw: String, token: String): String {
            val redacted = if (token.isNotEmpty()) {
                raw.replace(token, "[REDACTED]")
            } else {
                raw
            }
            return GeminiClient.sanitizeErrorText(redacted, "")
        }

        fun mapNetworkError(err: IOException, token: String): String {
            val message = when (err) {
                is GeminiClient.ResponseTooLargeException ->
                    "PocketPal AI returned an unexpectedly large response. Try again or lower max tokens."
                is SocketTimeoutException ->
                    "PocketPal AI timed out while generating. On-device models can take longer; try again or pick a smaller model."
                is UnknownHostException, is ConnectException ->
                    "Could not reach PocketPal AI local server. Open PocketPal AI → Settings → Local API server, load a model, and disable Auto Offload/Load."
                else ->
                    "A network error occurred while contacting PocketPal AI."
            }
            return sanitizeToken(message, token)
        }

        fun mapHttpStatus(statusCode: Int, token: String): String {
            val message = when (statusCode) {
                HttpURLConnection.HTTP_UNAUTHORIZED, HttpURLConnection.HTTP_FORBIDDEN ->
                    "PocketPal AI rejected the bearer token. Update or remove it in Settings."
                HttpURLConnection.HTTP_NOT_FOUND ->
                    "PocketPal AI endpoint not found. Check the Server Base URL in Settings."
                HttpURLConnection.HTTP_BAD_REQUEST ->
                    "PocketPal AI rejected the request payload. Check your model settings and try again."
                HttpURLConnection.HTTP_UNAVAILABLE ->
                    "No model is loaded in PocketPal AI (503). Load a model and turn off Auto Offload/Load."
                in 300..399 ->
                    "PocketPal AI server responded with a redirect ($statusCode). Use the server's direct URL in Settings."
                in 500..599 ->
                    "PocketPal AI server returned an internal error ($statusCode)."
                else ->
                    "PocketPal AI returned an unexpected status ($statusCode)."
            }
            return sanitizeToken(message, token)
        }
    }
}
