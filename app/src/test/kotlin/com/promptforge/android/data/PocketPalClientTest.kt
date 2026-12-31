package com.promptforge.android.data

import com.promptforge.android.domain.AiProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PocketPalClientTest {

    @Test
    fun aiProviderRoundTripsById() {
        assertEquals(AiProvider.GEMINI, AiProvider.fromId("gemini"))
        assertEquals(AiProvider.POCKETPAL, AiProvider.fromId("pocketpal"))
        assertEquals(AiProvider.GEMINI, AiProvider.fromId(null))
        assertEquals(AiProvider.GEMINI, AiProvider.fromId("unknown"))
    }

    @Test
    fun normalizeBaseUrlStripsPathsAndTrailingSlashes() {
        assertEquals(
            "http://127.0.0.1:8080",
            PocketPalClient.normalizeBaseUrl("http://127.0.0.1:8080/").getOrThrow(),
        )
        assertEquals(
            "http://127.0.0.1:8080",
            PocketPalClient.normalizeBaseUrl("http://127.0.0.1:8080/v1").getOrThrow(),
        )
        assertEquals(
            "http://localhost:9000",
            PocketPalClient.normalizeBaseUrl("http://localhost:9000/v1/chat/completions/").getOrThrow(),
        )
        assertEquals(
            "https://pocketpal.local:8443",
            PocketPalClient.normalizeBaseUrl("https://pocketpal.local:8443/v1/models").getOrThrow(),
        )
    }

    @Test
    fun normalizeBaseUrlRejectsInvalidUrls() {
        assertTrue(PocketPalClient.normalizeBaseUrl("").isFailure)
        assertTrue(PocketPalClient.normalizeBaseUrl("127.0.0.1:8080").isFailure)
        assertTrue(PocketPalClient.normalizeBaseUrl("ftp://127.0.0.1:8080").isFailure)
        assertTrue(PocketPalClient.normalizeBaseUrl("http://").isFailure)
    }

    @Test
    fun buildChatCompletionPayloadCapsMaxTokensAndDisablesThinking() {
        val payload = PocketPalClient.buildChatCompletionPayload(
            systemPrompt = "Return JSON only.",
            userPrompt = "Generate spec.",
            temperature = 0.30,
            maxTokens = 4096,
            model = "Qwen3-4B-Q4_K_M",
        )

        assertEquals("Qwen3-4B-Q4_K_M", payload.getString("model"))
        assertEquals(PocketPalClient.MAX_POCKETPAL_TOKENS, payload.getInt("max_tokens"))
        assertFalse(payload.getBoolean("stream"))
        assertFalse(payload.getJSONObject("chat_template_kwargs").getBoolean("enable_thinking"))

        val messages = payload.getJSONArray("messages")
        assertEquals(2, messages.length())
        assertEquals("system", messages.getJSONObject(0).getString("role"))
        assertEquals("user", messages.getJSONObject(1).getString("role"))
    }

    @Test
    fun buildChatCompletionPayloadOmitsBlankModel() {
        val payload = PocketPalClient.buildChatCompletionPayload(
            systemPrompt = "sys",
            userPrompt = "usr",
            temperature = 0.35,
            maxTokens = 1024,
            model = "   ",
        )
        assertFalse(payload.has("model"))
    }

    @Test
    fun extractChatCompletionTextAndLoadedModel() {
        val completion = """
            {
              "choices": [
                {
                  "message": {
                    "role": "assistant",
                    "content": "```json\n{\"expanded_text\":\"ok\",\"context_used\":[],\"trade_offs\":[]}\n```"
                  }
                }
              ]
            }
        """.trimIndent()
        val raw = PocketPalClient.extractChatCompletionText(completion)
        val stripped = GeminiClient.stripCodeFences(raw.orEmpty())
        val parsed = GeminiClient.parseExpandSchemaPayload(stripped)
        assertEquals("ok", parsed.expandedText)

        assertNull(PocketPalClient.extractChatCompletionText("""{"choices":[]}"""))
        assertNull(
            PocketPalClient.extractChatCompletionText(
                """{"choices":[{"message":{"content":"   "},"finish_reason":"length"}]}""",
            ),
        )

        val modelsBody = """{"data":[{"id":"gemma-3-4b-it-Q4_K_M"}]}"""
        assertEquals("gemma-3-4b-it-Q4_K_M", PocketPalClient.extractLoadedModelId(modelsBody))
    }

    @Test
    fun sanitizeTokenRedactsBearerToken() {
        val token = "pp_local_secret_token_98765"
        val cleaned = PocketPalClient.sanitizeToken("Auth failed for $token", token)
        assertFalse(cleaned.contains(token))
        assertTrue(cleaned.contains("[REDACTED]"))
    }
}
