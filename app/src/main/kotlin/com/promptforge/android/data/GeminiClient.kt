package com.promptforge.android.data

import com.promptforge.android.domain.BlueprintBundle
import com.promptforge.android.domain.ExpandFieldRequest
import com.promptforge.android.domain.ExpandFieldResponse
import com.promptforge.android.domain.ProjectContext
import com.promptforge.android.domain.StitchPromptsRequest
import com.promptforge.android.domain.StitchPromptsResponse
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import javax.net.ssl.HttpsURLConnection
import kotlin.math.min
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class GeminiClient(
    private val apiKeyProvider: ApiKeyProvider,
) : AiBlueprintClient {
    override suspend fun expandField(request: ExpandFieldRequest): Result<ExpandFieldResponse> =
        withContext(Dispatchers.IO) {
            val fieldName = request.fieldName.trim()
            if (fieldName.isEmpty()) {
                return@withContext Result.failure(
                    IllegalArgumentException("Target field name is required for AI expansion."),
                )
            }

            val prompt = buildString {
                append("You are PromptForge, a concise software architecture assistant.\n")
                append("Given the full project context below, expand or improve ONLY the requested field.\n")
                append("Adapt your suggestion specifically to targetPlatform, primaryLanguage, secondaryLanguage, and complexityTier.\n\n")
                append(formatContextBlock(request.context))
                append("\n\nTarget Field: $fieldName\n")
                append("Current Value: ${request.currentValue.trim()}\n\n")
                append("Return strict JSON with:\n")
                append("- expanded_text: concrete improved text for this field\n")
                append("- context_used: short labels of the project context applied\n")
                append("- trade_offs: 1 to 3 concise trade-off notes for this recommendation")
            }

            val rawResult = callGeminiStructured(
                prompt = prompt,
                temperature = 0.35,
                responseSchema = expandFieldResponseSchema(),
                readTimeoutMs = EXPAND_TIMEOUT_MS,
            )

            rawResult.fold(
                onSuccess = { rawJson ->
                    val parsed = runCatching {
                        parseExpandSchemaPayload(rawJson)
                    }.getOrElse {
                        return@withContext Result.failure(
                            IllegalStateException("Gemini returned malformed JSON for field expansion. Please try again."),
                        )
                    }

                    val expanded = parsed.expandedText.trim()
                    if (expanded.isEmpty()) {
                        return@withContext Result.failure(
                            IllegalStateException("Gemini returned an empty field expansion."),
                        )
                    }

                    val contextUsed = parsed.contextUsed
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .ifEmpty { defaultContextTags(request.context) }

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

            val prompt = buildString {
                append("You are PromptForge, a principal software architect.\n")
                append("Generate a complete, cohesive AI-ready blueprint suite tailored strictly to ")
                append("targetPlatform, primaryLanguage, secondaryLanguage, and complexityTier.\n")
                append("Include a concise stack Pros/Cons trade-off table inside planMd, platform-adapted ")
                append("storage/auth/IPC/packaging rules in specMd and AGENTS.md, and actionable phases in tasksMd.\n")
                append(buildStitchBlueprintInstructions())
                append("\n\n")
                append(formatContextBlock(context))
            }

            val rawResult = callGeminiStructured(
                prompt = prompt,
                temperature = 0.30,
                responseSchema = blueprintsResponseSchema(),
                readTimeoutMs = BLUEPRINTS_TIMEOUT_MS,
            )

            rawResult.fold(
                onSuccess = { rawJson ->
                    val bundle = runCatching {
                        PromptForgeJson.decodeBlueprintBundle(rawJson)
                    }.getOrElse {
                        return@withContext Result.failure(
                            IllegalStateException(
                                "Gemini returned malformed blueprint JSON. Try regenerating with a clearer prompt.",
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
                            IllegalStateException("Gemini returned an incomplete blueprint suite. Please try again."),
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

            val prompt = buildEnhanceStitchUserPrompt(request)

            val rawResult = callGeminiStructured(
                prompt = prompt,
                temperature = 0.35,
                responseSchema = stitchPromptsResponseSchema(),
                readTimeoutMs = BLUEPRINTS_TIMEOUT_MS,
            )

            rawResult.fold(
                onSuccess = { rawJson ->
                    val parsed = runCatching {
                        parseStitchPromptsPayload(rawJson)
                    }.getOrElse {
                        return@withContext Result.failure(
                            IllegalStateException("Gemini returned malformed Stitch prompt JSON. Please try again."),
                        )
                    }

                    if (parsed.stitchGlobalPrompt.isBlank() || parsed.stitchScreenPrompts.isEmpty()) {
                        return@withContext Result.failure(
                            IllegalStateException("Gemini returned incomplete Stitch prompts. Please try again."),
                        )
                    }

                    Result.success(parsed)
                },
                onFailure = { Result.failure(it) },
            )
        }

    private suspend fun callGeminiStructured(
        prompt: String,
        temperature: Double,
        responseSchema: JSONObject,
        readTimeoutMs: Int,
    ): Result<String> {
        val apiKey = apiKeyProvider.loadApiKey().getOrElse { return Result.failure(it) }

        val requestPayload = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", prompt)),
                    ),
                ),
            )
            put(
                "generationConfig",
                JSONObject().apply {
                    put("temperature", temperature)
                    put("responseMimeType", "application/json")
                    put("responseSchema", responseSchema)
                },
            )
        }
        val bodyBytes = requestPayload.toString().encodeToByteArray()

        for (attempt in 0..MAX_RETRIES) {
            var connection: HttpsURLConnection? = null
            try {
                connection = (URL(GEMINI_ENDPOINT).openConnection() as HttpsURLConnection).apply {
                    requestMethod = "POST"
                    instanceFollowRedirects = false
                    connectTimeout = CONNECT_TIMEOUT_MS
                    this.readTimeout = readTimeoutMs
                    doInput = true
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("x-goog-api-key", apiKey)
                    setFixedLengthStreamingMode(bodyBytes.size)
                }

                connection.outputStream.use { out ->
                    out.write(bodyBytes)
                    out.flush()
                }

                val statusCode = connection.responseCode
                if (statusCode in 200..299) {
                    val responseBody = readBoundedBody(connection.inputStream, MAX_RESPONSE_BYTES)
                    val candidateText = runCatching {
                        extractCandidateText(responseBody)
                    }.getOrElse {
                        return Result.failure(
                            IllegalStateException(
                                sanitizeErrorText("Gemini returned an unreadable response format.", apiKey),
                            ),
                        )
                    }

                    if (candidateText == null) {
                        return Result.failure(
                            IllegalStateException(
                                sanitizeErrorText("Gemini returned an empty response. Please try again.", apiKey),
                            ),
                        )
                    }

                    return Result.success(stripCodeFences(candidateText))
                }

                if (isRetryableStatus(statusCode) && attempt < MAX_RETRIES) {
                    val retryAfter = connection.getHeaderField("Retry-After")
                    delay(computeBackoffDelayMs(attempt, retryAfter))
                    continue
                }

                return Result.failure(IllegalStateException(mapHttpStatus(statusCode, apiKey)))
            } catch (err: IOException) {
                val isTransient = err is SocketTimeoutException || err is ConnectException
                if (isTransient && attempt < MAX_RETRIES) {
                    delay(computeBackoffDelayMs(attempt, null))
                    continue
                }
                return Result.failure(IllegalStateException(mapNetworkError(err, apiKey)))
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                return Result.failure(
                    IllegalStateException(
                        sanitizeErrorText("A network error occurred while contacting Gemini. Please try again.", apiKey),
                    ),
                )
            } finally {
                connection?.disconnect()
            }
        }

        return Result.failure(
            IllegalStateException(
                sanitizeErrorText("Gemini request failed after retries. Please try again.", apiKey),
            ),
        )
    }

    internal data class ExpandSchemaPayload(
        val expandedText: String,
        val contextUsed: List<String> = emptyList(),
        val tradeOffs: List<String> = emptyList(),
    )

    companion object {
        const val GEMINI_MODEL = "gemini-3.5-flash-lite"
        internal const val GEMINI_ENDPOINT =
            "https://generativelanguage.googleapis.com/v1beta/models/$GEMINI_MODEL:generateContent"

        private const val CONNECT_TIMEOUT_MS = 15_000
        private const val EXPAND_TIMEOUT_MS = 35_000
        private const val BLUEPRINTS_TIMEOUT_MS = 65_000

        private const val MAX_RETRIES = 3
        private const val BASE_BACKOFF_MS = 750L
        const val MAX_BACKOFF_MS = 8_000L
        internal const val MAX_RESPONSE_BYTES: Long = 8L * 1024L * 1024L

        private val AIZA_KEY_REGEX = Regex("""AIza[A-Za-z0-9_\-]*""")
        private val QUERY_KEY_REGEX = Regex("""(?i)(key=)[^&\s"']+""")

        internal fun parseExpandSchemaPayload(rawJson: String): ExpandSchemaPayload {
            val obj = JSONObject(rawJson)
            val expandedText = obj.getString("expanded_text")
            val ctxArr = obj.optJSONArray("context_used")
            val tradeArr = obj.optJSONArray("trade_offs")
            return ExpandSchemaPayload(
                expandedText = expandedText,
                contextUsed = buildList {
                    if (ctxArr != null) {
                        for (i in 0 until ctxArr.length()) {
                            if (!ctxArr.isNull(i)) add(ctxArr.getString(i))
                        }
                    }
                },
                tradeOffs = buildList {
                    if (tradeArr != null) {
                        for (i in 0 until tradeArr.length()) {
                            if (!tradeArr.isNull(i)) add(tradeArr.getString(i))
                        }
                    }
                },
            )
        }

        internal fun extractCandidateText(responseBody: String): String? {
            val root = JSONObject(responseBody)
            val candidates = root.optJSONArray("candidates") ?: return null
            if (candidates.length() == 0) return null
            val content = candidates.optJSONObject(0)?.optJSONObject("content") ?: return null
            val parts = content.optJSONArray("parts") ?: return null
            for (i in 0 until parts.length()) {
                val text = parts.optJSONObject(i)?.optString("text", "")?.takeIf { it.isNotBlank() }
                if (text != null) return text
            }
            return null
        }

        fun sanitizeErrorText(raw: String, apiKey: String): String {
            var sanitized = if (apiKey.isNotEmpty()) {
                raw.replace(apiKey, "[REDACTED]")
            } else {
                raw
            }
            sanitized = AIZA_KEY_REGEX.replace(sanitized, "[REDACTED]")
            sanitized = QUERY_KEY_REGEX.replace(sanitized) { match -> "${match.groupValues[1]}[REDACTED]" }

            val trimmed = sanitized.trim()
            return if (trimmed.length > 240) {
                trimmed.take(240) + "..."
            } else {
                trimmed
            }
        }

        /** Thrown when a remote server returns more data than the in-memory safety budget allows. */
        class ResponseTooLargeException(limitBytes: Long) :
            IOException("Response exceeded the ${limitBytes / (1024L * 1024L)} MB safety limit.")

        /**
         * Reads an HTTP response body as UTF-8 while enforcing a hard byte cap so a misbehaving or
         * malicious endpoint cannot exhaust app memory.
         */
        internal fun readBoundedBody(input: InputStream, maxBytes: Long): String = input.use { stream ->
            val out = ByteArrayOutputStream(16 * 1024)
            val buffer = ByteArray(8 * 1024)
            var total = 0L
            while (true) {
                val read = stream.read(buffer)
                if (read < 0) break
                total += read
                if (total > maxBytes) throw ResponseTooLargeException(maxBytes)
                out.write(buffer, 0, read)
            }
            out.toByteArray().toString(Charsets.UTF_8)
        }

        fun mapNetworkError(err: IOException, apiKey: String): String {
            val message = when (err) {
                is ResponseTooLargeException ->
                    "Gemini returned an unexpectedly large response. Please try again."
                is SocketTimeoutException ->
                    "Gemini request timed out. Please check your connection and try again."
                is UnknownHostException, is ConnectException ->
                    "Could not connect to the Gemini API. Verify your internet connection and retry."
                else ->
                    "A network error occurred while contacting Gemini. Please try again."
            }
            return sanitizeErrorText(message, apiKey)
        }

        fun mapHttpStatus(statusCode: Int, apiKey: String): String {
            val message = when (statusCode) {
                HttpURLConnection.HTTP_BAD_REQUEST ->
                    "Gemini rejected the request payload. Check your inputs and try again."
                HttpURLConnection.HTTP_UNAUTHORIZED, HttpURLConnection.HTTP_FORBIDDEN ->
                    "Gemini API key was rejected or lacks permission. Update it in Settings."
                HttpURLConnection.HTTP_NOT_FOUND ->
                    "The configured Gemini model endpoint was not found."
                429 ->
                    "Gemini rate limit reached after retries. Wait a moment and try again."
                in 300..399 ->
                    "Gemini responded with an unexpected redirect ($statusCode); request was not followed."
                in 500..599 ->
                    "Gemini service is temporarily unavailable. Please try again shortly."
                else ->
                    "Gemini returned an unexpected status ($statusCode)."
            }
            return sanitizeErrorText(message, apiKey)
        }

        fun isRetryableStatus(statusCode: Int): Boolean =
            statusCode == 429 ||
                statusCode == HttpURLConnection.HTTP_CLIENT_TIMEOUT ||
                statusCode == HttpURLConnection.HTTP_BAD_GATEWAY ||
                statusCode == HttpURLConnection.HTTP_UNAVAILABLE ||
                statusCode == HttpURLConnection.HTTP_GATEWAY_TIMEOUT

        fun computeBackoffDelayMs(attempt: Int, retryAfterHeader: String?): Long {
            val parsedSecs = retryAfterHeader?.trim()?.toLongOrNull()
            if (parsedSecs != null && parsedSecs >= 0L) {
                val clamped = min(parsedSecs.coerceAtMost(MAX_BACKOFF_MS / 1000L + 1L) * 1000L, MAX_BACKOFF_MS)
                return clamped.coerceAtLeast(250L)
            }
            val shift = attempt.coerceIn(0, 5)
            val exp = BASE_BACKOFF_MS * (1L shl shift)
            val jitter = ((attempt.toLong() + 1L) * 137L) % 300L
            return min(exp + jitter, MAX_BACKOFF_MS)
        }

        fun stripCodeFences(raw: String): String {
            val trimmed = raw.trim()
            if (!trimmed.startsWith("```")) return trimmed
            val afterOpen = trimmed.removePrefix("```")
            val newlineIdx = afterOpen.indexOf('\n')
            val afterLang = if (newlineIdx >= 0) afterOpen.substring(newlineIdx + 1) else afterOpen
            return afterLang.trim().removeSuffix("```").trim()
        }

        fun defaultContextTags(ctx: ProjectContext): List<String> = buildList {
            add("Target OS: ${ctx.targetPlatform.label}")
            add("Primary: ${ctx.primaryLanguage.trim()}")
            ctx.secondaryLanguage
                ?.trim()
                ?.takeIf { it.isNotEmpty() && !it.equals("None", ignoreCase = true) }
                ?.let { add("Secondary: $it") }
            add("Tier: ${ctx.complexityTier.label}")
        }

        fun formatContextBlock(ctx: ProjectContext): String {
            val secondary = ctx.secondaryLanguage?.trim()?.takeIf { it.isNotEmpty() } ?: "None"
            val extra = ctx.extraNotes?.trim()?.takeIf { it.isNotEmpty() } ?: "None"
            return buildString {
                append("Application Name: ${ctx.appName.trim()}\n")
                append("App Idea: ${ctx.appIdea.trim()}\n")
                append("targetPlatform: ${ctx.targetPlatform.label}\n")
                append("primaryLanguage: ${ctx.primaryLanguage.trim()}\n")
                append("secondaryLanguage: $secondary\n")
                append("complexityTier: ${ctx.complexityTier.label}\n")
                append("Authentication & Security: ${ctx.authSecurity.trim()}\n")
                append("Extra Notes: $extra")
            }
        }

        fun expandFieldResponseSchema(): JSONObject = JSONObject().apply {
            put("type", "OBJECT")
            put(
                "properties",
                JSONObject().apply {
                    put(
                        "expanded_text",
                        JSONObject().apply {
                            put("type", "STRING")
                            put("description", "Improved, concrete text for the requested field tailored to the project context.")
                        },
                    )
                    put(
                        "context_used",
                        JSONObject().apply {
                            put("type", "ARRAY")
                            put("items", JSONObject().put("type", "STRING"))
                            put("description", "Short tags listing the exact form context values used (targetPlatform, primaryLanguage, secondaryLanguage, complexityTier).")
                        },
                    )
                    put(
                        "trade_offs",
                        JSONObject().apply {
                            put("type", "ARRAY")
                            put("items", JSONObject().put("type", "STRING"))
                            put("description", "Concise architectural trade-offs or notes relevant to the expanded text.")
                        },
                    )
                },
            )
            put(
                "required",
                JSONArray()
                    .put("expanded_text")
                    .put("context_used")
                    .put("trade_offs"),
            )
        }

        fun blueprintsResponseSchema(): JSONObject = JSONObject().apply {
            put("type", "OBJECT")
            put(
                "properties",
                JSONObject().apply {
                    put(
                        "specMd",
                        JSONObject().apply {
                            put("type", "STRING")
                            put("description", "Complete spec.md technical specification adapted to targetPlatform and complexityTier.")
                        },
                    )
                    put(
                        "planMd",
                        JSONObject().apply {
                            put("type", "STRING")
                            put("description", "Complete plan.md implementation plan including a Markdown stack Pros/Cons trade-off table.")
                        },
                    )
                    put(
                        "tasksMd",
                        JSONObject().apply {
                            put("type", "STRING")
                            put("description", "Complete tasks.md phased execution checklist using Markdown checkboxes.")
                        },
                    )
                    put(
                        "agentsMd",
                        JSONObject().apply {
                            put("type", "STRING")
                            put("description", "Complete AGENTS.md coding-agent rules, security boundaries, and verification commands.")
                        },
                    )
                    put(
                        "stitchGlobalPrompt",
                        JSONObject().apply {
                            put("type", "STRING")
                            put(
                                "description",
                                "Detailed Global Aesthetic Token Prompt for Google Stitch specifying exact color hexes, surface/elevation hierarchy, border treatments, typography scale, corner radii, spacing grid, and navigation chrome.",
                            )
                        },
                    )
                    put(
                        "stitchScreenPrompts",
                        JSONObject().apply {
                            put("type", "ARRAY")
                            put("items", JSONObject().put("type", "STRING"))
                            put(
                                "description",
                                "Comprehensive list of detailed Google Stitch prompts covering EVERY screen, sub-screen, navigation menu, drawer/rail, overflow/context menu, modal sheet, and settings/dialog needed for the app, formatted as 'Screen or Menu Title — Detailed multi-part Stitch prompt'.",
                            )
                        },
                    )
                },
            )
            put(
                "required",
                JSONArray()
                    .put("specMd")
                    .put("planMd")
                    .put("tasksMd")
                    .put("agentsMd")
                    .put("stitchGlobalPrompt")
                    .put("stitchScreenPrompts"),
            )
        }

        internal fun buildStitchBlueprintInstructions(): String = buildString {
            append("For stitchGlobalPrompt: define exact background/surface/accent/status color hexes, ")
            append("glass/card border treatments, typography scale (display, UI, monospace), corner radii, ")
            append("spacing grid, icon style, and platform-native navigation chrome.\n")
            append("For stitchScreenPrompts: generate a comprehensive, detailed prompt for EVERY screen AND ")
            append("every menu needed for this app (including onboarding/auth, main screens, detail/editor views, ")
            append("navigation bar/drawer/rail, top bar & overflow/context menus, action sheets/modals, and settings/help dialogs). ")
            append("Format each item as 'Screen or Menu Title — Detailed prompt' specifying layout zones, ")
            append("exact UI controls & menu items, visual hierarchy, and empty/loading/error states.")
        }

        internal fun buildEnhanceStitchUserPrompt(request: StitchPromptsRequest): String = buildString {
            append("You are PromptForge Stitch Studio, a principal UI/UX systems architect for Google Stitch.\n")
            append("Flesh out and upgrade the Stitch prompt suite so it is production-ready, highly detailed, ")
            append("and covers EVERY screen, sub-screen, navigation menu, drawer/rail, overflow/context menu, ")
            append("modal bottom sheet, and settings/dialog needed for the application.\n\n")
            append(buildStitchBlueprintInstructions())
            append("\n\n")
            append(formatContextBlock(request.context))
            val custom = request.customDescription.trim()
            if (custom.isNotEmpty()) {
                append("\n\nUser's Custom Stitch Direction (MUST incorporate and expand):\n")
                append(custom)
            }
            val existingGlobal = request.existingGlobalPrompt.trim()
            if (existingGlobal.isNotEmpty()) {
                append("\n\nCurrent Global Aesthetic Token Prompt (refine & enrich):\n")
                append(existingGlobal)
            }
            if (request.existingScreenPrompts.isNotEmpty()) {
                append("\n\nCurrent Screen & Menu Prompts (enrich existing ones and add any missing screens or menus):\n")
                request.existingScreenPrompts.forEachIndexed { idx, item ->
                    append("${idx + 1}. $item\n")
                }
            }
        }

        internal fun stitchPromptsResponseSchema(): JSONObject = JSONObject().apply {
            put("type", "OBJECT")
            put(
                "properties",
                JSONObject().apply {
                    put(
                        "stitchGlobalPrompt",
                        JSONObject().apply {
                            put("type", "STRING")
                            put(
                                "description",
                                "Detailed Global Aesthetic Token Prompt for Google Stitch specifying exact color hexes, surface/elevation hierarchy, border treatments, typography scale, corner radii, spacing grid, and navigation chrome.",
                            )
                        },
                    )
                    put(
                        "stitchScreenPrompts",
                        JSONObject().apply {
                            put("type", "ARRAY")
                            put("items", JSONObject().put("type", "STRING"))
                            put(
                                "description",
                                "Comprehensive list of detailed Google Stitch prompts covering every screen and every menu needed for the app, formatted as 'Screen or Menu Title — Detailed Stitch prompt'.",
                            )
                        },
                    )
                },
            )
            put(
                "required",
                JSONArray()
                    .put("stitchGlobalPrompt")
                    .put("stitchScreenPrompts"),
            )
        }

        internal fun parseStitchPromptsPayload(rawJson: String): StitchPromptsResponse {
            val obj = JSONObject(rawJson)
            val globalPrompt = obj.getString("stitchGlobalPrompt").trim()
            val arr = obj.optJSONArray("stitchScreenPrompts")
            val screenPrompts = buildList {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        if (!arr.isNull(i)) {
                            val item = arr.getString(i).trim()
                            if (item.isNotEmpty()) add(item)
                        }
                    }
                }
            }
            return StitchPromptsResponse(
                stitchGlobalPrompt = globalPrompt,
                stitchScreenPrompts = screenPrompts,
            )
        }
    }
}
