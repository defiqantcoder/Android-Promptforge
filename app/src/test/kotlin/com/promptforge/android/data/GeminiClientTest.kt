package com.promptforge.android.data

import com.promptforge.android.domain.ComplexityTier
import com.promptforge.android.domain.ProjectContext
import com.promptforge.android.domain.StitchPromptsRequest
import com.promptforge.android.domain.TargetPlatform
import java.io.ByteArrayInputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class GeminiClientTest {
    @Test
    fun redactsApiKeysAndQueryTokensInErrors() {
        val fakeKey = "AIzaSyFakeTestSecret1234567890"
        val raw = "request failed with key=$fakeKey and header $fakeKey and other AIzaSyOtherKey999"
        val cleaned = GeminiClient.sanitizeErrorText(raw, fakeKey)
        assertFalse(cleaned.contains(fakeKey))
        assertFalse(cleaned.contains("AIza"))
        assertTrue(cleaned.contains("[REDACTED]"))
    }

    @Test
    fun modelConstantUsesSupportedExplicitEndpoint() {
        assertEquals("gemini-3.5-flash-lite", GeminiClient.GEMINI_MODEL)
        assertFalse(GeminiClient.GEMINI_ENDPOINT.contains("gemini-2.5-flash"))
        assertTrue(GeminiClient.GEMINI_ENDPOINT.endsWith("/models/${GeminiClient.GEMINI_MODEL}:generateContent"))
    }

    @Test
    fun schemasIncludeAllRequiredFields() {
        val expandSchema = GeminiClient.expandFieldResponseSchema()
        val expandReqArray = expandSchema.getJSONArray("required")
        val expandReq = (0 until expandReqArray.length()).map { expandReqArray.getString(it) }
        assertTrue(expandReq.containsAll(listOf("expanded_text", "context_used", "trade_offs")))

        val bpSchema = GeminiClient.blueprintsResponseSchema()
        val bpReqArray = bpSchema.getJSONArray("required")
        val bpReq = (0 until bpReqArray.length()).map { bpReqArray.getString(it) }
        assertTrue(
            bpReq.containsAll(
                listOf("specMd", "planMd", "tasksMd", "agentsMd", "stitchGlobalPrompt", "stitchScreenPrompts"),
            ),
        )
    }

    @Test
    fun backoffRespectsRetryAfterAndCap() {
        assertEquals(2000L, GeminiClient.computeBackoffDelayMs(0, "2"))
        assertEquals(GeminiClient.MAX_BACKOFF_MS, GeminiClient.computeBackoffDelayMs(0, "120"))
        assertTrue(GeminiClient.computeBackoffDelayMs(2, null) <= GeminiClient.MAX_BACKOFF_MS)
    }

    @Test
    fun formatContextBlockIncludesAllMandatoryContextFields() {
        val ctx = ProjectContext(
            appName = "PromptForge",
            appIdea = "Mobile blueprint studio",
            targetPlatform = TargetPlatform.ANDROID,
            primaryLanguage = "Kotlin",
            secondaryLanguage = "Rust",
            complexityTier = ComplexityTier.PRO,
            authSecurity = "Android Keystore",
        )
        val formatted = GeminiClient.formatContextBlock(ctx)
        assertTrue(formatted.contains("targetPlatform: Android"))
        assertTrue(formatted.contains("primaryLanguage: Kotlin"))
        assertTrue(formatted.contains("secondaryLanguage: Rust"))
        assertTrue(formatted.contains("complexityTier: Pro"))
    }

    @Test
    fun parsesStructuredExpandAndBlueprintJsonPayloads() {
        val expandRaw = """
            ```json
            {
              "expanded_text": "Use Android Keystore AES-256-GCM.",
              "context_used": ["Target OS: Android", "Primary: Kotlin"],
              "trade_offs": ["Hardware-backed key isolation"]
            }
            ```
        """.trimIndent()

        val stripped = GeminiClient.stripCodeFences(expandRaw)
        val parsedExpand = GeminiClient.parseExpandSchemaPayload(stripped)
        assertEquals(2, parsedExpand.contextUsed.size)
        assertEquals(1, parsedExpand.tradeOffs.size)

        val bpRaw = """
            {
              "specMd": "# Spec",
              "planMd": "# Plan",
              "tasksMd": "# Tasks",
              "agentsMd": "# Agents",
              "stitchGlobalPrompt": "Purple Glass",
              "stitchScreenPrompts": ["Main — Shell"]
            }
        """.trimIndent()
        val bundle = PromptForgeJson.decodeBlueprintBundle(bpRaw)
        assertEquals("# Spec", bundle.specMd)
        assertEquals(1, bundle.stitchScreenPrompts.size)
    }

    @Test
    fun stitchPromptsSchemaAndPayloadIncludeScreensAndMenus() {
        val schema = GeminiClient.stitchPromptsResponseSchema()
        val reqArr = schema.getJSONArray("required")
        val req = (0 until reqArr.length()).map { reqArr.getString(it) }
        assertTrue(req.containsAll(listOf("stitchGlobalPrompt", "stitchScreenPrompts")))

        val ctx = ProjectContext(
            appName = "TaskFlow",
            appIdea = "Collaborative sprint board",
            targetPlatform = TargetPlatform.ANDROID,
            primaryLanguage = "Kotlin",
            complexityTier = ComplexityTier.BALANCED,
            authSecurity = "Android Keystore",
        )
        val prompt = GeminiClient.buildEnhanceStitchUserPrompt(
            StitchPromptsRequest(
                context = ctx,
                customDescription = "Include a slide-out filter drawer and quick-add FAB menu.",
                existingGlobalPrompt = "Dark glass theme",
                existingScreenPrompts = listOf("Board Screen — Kanban columns"),
            ),
        )
        assertTrue(prompt.contains("EVERY screen"))
        assertTrue(prompt.contains("menu"))
        assertTrue(prompt.contains("slide-out filter drawer"))
        assertTrue(prompt.contains("Dark glass theme"))
        assertTrue(prompt.contains("Board Screen — Kanban columns"))

        val parsed = GeminiClient.parseStitchPromptsPayload(
            """
            {
              "stitchGlobalPrompt": "Theme: #0F0C1B Purple Glass",
              "stitchScreenPrompts": [
                "Home Screen — Primary feed",
                "Overflow Menu — Quick actions"
              ]
            }
            """.trimIndent(),
        )
        assertEquals("Theme: #0F0C1B Purple Glass", parsed.stitchGlobalPrompt)
        assertEquals(2, parsed.stitchScreenPrompts.size)
    }

    @Test
    fun boundedBodyReaderReturnsTextWithinLimit() {
        val text = "{\"ok\":true,\"msg\":\"héllo\"}"
        val read = GeminiClient.readBoundedBody(ByteArrayInputStream(text.encodeToByteArray()), 1024L)
        assertEquals(text, read)
    }

    @Test
    fun boundedBodyReaderRejectsOversizedResponses() {
        val oversized = ByteArray(4096) { 'a'.code.toByte() }
        try {
            GeminiClient.readBoundedBody(ByteArrayInputStream(oversized), 1024L)
            fail("Expected ResponseTooLargeException")
        } catch (expected: GeminiClient.ResponseTooLargeException) {
            val mapped = GeminiClient.mapNetworkError(expected, "AIzaSyFakeTestSecret1234567890")
            assertTrue(mapped.contains("unexpectedly large"))
        }
    }

    @Test
    fun redirectStatusesAreReportedAndNotRetried() {
        val mapped = GeminiClient.mapHttpStatus(302, "AIzaSyFakeTestSecret1234567890")
        assertTrue(mapped.contains("redirect"))
        assertFalse(mapped.contains("AIza"))
        assertFalse(GeminiClient.isRetryableStatus(302))
    }
}
