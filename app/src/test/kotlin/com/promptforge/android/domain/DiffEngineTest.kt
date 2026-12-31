package com.promptforge.android.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DiffEngineTest {
    private val baseContext = ProjectContext(
        appName = "PromptForge",
        appIdea = "Android blueprint workstation",
        targetPlatform = TargetPlatform.ANDROID,
        primaryLanguage = "Kotlin",
        secondaryLanguage = "Rust",
        complexityTier = ComplexityTier.BALANCED,
        authSecurity = "Encrypt API key in Android Keystore.",
    )

    @Test
    fun applyAcceptDiff_commitsSuggestedValueAndClearsPendingDiff() {
        val pending = mapOf(
            ExpandableField.AUTH_SECURITY to FieldDiff(
                suggestedValue = "Use AES-256-GCM inside AndroidKeyStore with noBackupFilesDir.",
                previousValue = baseContext.authSecurity,
                contextUsed = listOf("Target OS: Android", "Primary: Kotlin"),
                tradeOffs = listOf("Hardware-backed secret vault"),
            ),
        )

        val result = DiffEngine.applyAcceptDiff(baseContext, pending, ExpandableField.AUTH_SECURITY)
        assertTrue(result.applied)
        assertEquals(
            "Use AES-256-GCM inside AndroidKeyStore with noBackupFilesDir.",
            result.nextContext.authSecurity,
        )
        assertFalse(result.nextDiffs.containsKey(ExpandableField.AUTH_SECURITY))
    }

    @Test
    fun applyAcceptDiff_stackRecommendationExtractsPrimaryAndSecondaryLanguages() {
        val pending = mapOf(
            ExpandableField.STACK_RECOMMENDATION to FieldDiff(
                suggestedValue = "Use Kotlin for Jetpack Compose UI paired with Rust via JNI for zero-copy parsing.",
                previousValue = "Python",
                contextUsed = listOf("Target OS: Android"),
                tradeOffs = listOf("Native UI + fast core"),
            ),
        )

        val initial = baseContext.copy(primaryLanguage = "Python", secondaryLanguage = null)
        val result = DiffEngine.applyAcceptDiff(initial, pending, ExpandableField.STACK_RECOMMENDATION)
        assertTrue(result.applied)
        assertEquals("Kotlin", result.nextContext.primaryLanguage)
        assertEquals("Rust", result.nextContext.secondaryLanguage)
    }

    @Test
    fun applyRevertDiff_restoresPreviousValueAndClearsPendingDiff() {
        val modified = baseContext.copy(authSecurity = "Temporary edited text")
        val pending = mapOf(
            ExpandableField.AUTH_SECURITY to FieldDiff(
                suggestedValue = "AI suggested text",
                previousValue = baseContext.authSecurity,
                contextUsed = listOf("Target OS: Android"),
                tradeOffs = emptyList(),
            ),
        )

        val result = DiffEngine.applyRevertDiff(modified, pending, ExpandableField.AUTH_SECURITY)
        assertEquals(baseContext.authSecurity, result.nextContext.authSecurity)
        assertFalse(result.nextDiffs.containsKey(ExpandableField.AUTH_SECURITY))
    }

    @Test
    fun applySectionReplacement_replacesOnlyExactRangeEvenOnDuplicateLines() {
        val doc = "## Notes\n- Shared bullet\n\n## Details\n- Shared bullet\n"
        val targetText = "- Shared bullet"
        val secondStart = doc.lastIndexOf(targetText)
        val secondEnd = secondStart + targetText.length

        val res = DiffEngine.applySectionReplacement(
            fullContent = doc,
            target = EnhanceSelectionTarget(
                text = targetText,
                startIndex = secondStart,
                endIndex = secondEnd,
            ),
            replacement = "- Enhanced second bullet",
        )

        assertNull(res.error)
        assertEquals(
            "## Notes\n- Shared bullet\n\n## Details\n- Enhanced second bullet\n",
            res.content,
        )
    }

    @Test
    fun applySectionReplacement_refusesAmbiguousDuplicateTextWithoutExplicitRange() {
        val doc = "- Shared bullet\n- Shared bullet\n"
        val res = DiffEngine.applySectionReplacement(
            fullContent = doc,
            target = EnhanceSelectionTarget(text = "- Shared bullet"),
            replacement = "- New",
        )
        assertNotNull(res.error)
        assertEquals(doc, res.content)
    }

    @Test
    fun applySectionReplacement_rejectsPartialRange() {
        val doc = "## Notes\n- Bullet\n"
        val res = DiffEngine.applySectionReplacement(
            fullContent = doc,
            target = EnhanceSelectionTarget(text = "- Bullet", startIndex = 9, endIndex = null),
            replacement = "- Updated",
        )
        assertNotNull(res.error)
        assertEquals(doc, res.content)
    }

    @Test
    fun syncStitchScreensIntoTasks_appendsAndReplacesManifestCleanly() {
        val summary = StitchZipSummary(
            zipName = "export.zip",
            designMd = "# Design",
            screens = listOf(
                StitchScreenManifestItem(
                    slug = "home",
                    title = "Input Deck",
                    htmlPath = "home/code.html",
                    hasScreenshot = true,
                    highlights = listOf("Platform Switcher", "Stack Card"),
                ),
            ),
        )
        val synced = StackMetadata.syncStitchScreensIntoTasks("# Tasks\n- [x] Init", summary)
        assertTrue(synced.contains("## Stitch UI Screen Manifest (export.zip)"))
        assertTrue(synced.contains("Port **Input Deck** (`home/code.html`)"))

        // Re-syncing replaces old manifest rather than duplicating it
        val resynced = StackMetadata.syncStitchScreensIntoTasks(synced, summary)
        assertEquals(synced, resynced)
    }
}
