package com.promptforge.android.data

import com.promptforge.android.domain.BlueprintBundle
import com.promptforge.android.domain.ComplexityTier
import com.promptforge.android.domain.ProjectContext
import com.promptforge.android.domain.SaveDraftInput
import com.promptforge.android.domain.TargetPlatform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipInputStream

class DraftStoreTest {
    private fun sampleContext(name: String) = ProjectContext(
        appName = name,
        appIdea = "Offline-capable Android blueprint studio",
        targetPlatform = TargetPlatform.ANDROID,
        primaryLanguage = "Kotlin",
        secondaryLanguage = null,
        complexityTier = ComplexityTier.BALANCED,
        authSecurity = "Android Keystore",
    )

    private fun sampleBundle() = BlueprintBundle(
        specMd = "# Spec",
        planMd = "# Plan",
        tasksMd = "# Tasks",
        agentsMd = "# Agents",
        designMd = "# Design",
        stitchGlobalPrompt = "Purple Glass",
        stitchScreenPrompts = listOf("Main — Shell"),
    )

    @Test
    fun atomicWriteRespectsOverwriteAndLeavesNoTempFiles() {
        val dir = Files.createTempDirectory("pf_android_atomic_test").toFile()
        try {
            val target = File(dir, "spec.md")
            assertTrue(DraftStore.atomicWriteBytes(target, "v1".encodeToByteArray(), allowOverwrite = false).isSuccess)
            assertEquals("v1", target.readText())

            assertTrue(DraftStore.atomicWriteBytes(target, "v2".encodeToByteArray(), allowOverwrite = false).isFailure)
            assertEquals("v1", target.readText())

            assertTrue(DraftStore.atomicWriteBytes(target, "v2".encodeToByteArray(), allowOverwrite = true).isSuccess)
            assertEquals("v2", target.readText())

            val leftovers = dir.listFiles()?.filter { it.name.endsWith(".tmp") }.orEmpty()
            assertTrue(leftovers.isEmpty())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun draftStoreCapsAt20AndRecoversFromCorruptPrimary() {
        val dir = Files.createTempDirectory("pf_android_drafts_test").toFile()
        try {
            val store = DraftStore(dir)
            for (i in 0 until 25) {
                val saved = store.upsertDraftBlocking(
                    SaveDraftInput(
                        id = "proj-$i",
                        outputFolder = null,
                        context = sampleContext("Project $i"),
                        blueprints = sampleBundle(),
                    ),
                ).getOrThrow()
                assertTrue(saved.size <= DraftStore.MAX_SAVED_DRAFTS)
            }

            val loaded = store.loadDraftsBlocking()
            assertEquals(DraftStore.MAX_SAVED_DRAFTS, loaded.size)

            // Corrupt primary file and verify .bak offline recovery
            File(dir, DraftStore.DRAFTS_FILE_NAME).writeText("{corrupt-json")
            val recovered = store.loadDraftsBlocking()
            assertEquals(DraftStore.MAX_SAVED_DRAFTS, recovered.size)
            assertTrue(File(dir, DraftStore.DRAFTS_CORRUPT_NAME).exists())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun blueprintExporterPackagesSelectedFilesIntoValidZip() {
        val zipBytes = BlueprintExporter.buildBlueprintsZipBytes(
            bundle = sampleBundle(),
            selectedFiles = listOf("spec.md", "AGENTS.md", "stitch-prompt.txt"),
        ).getOrThrow()

        val entryNames = mutableListOf<String>()
        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                entryNames.add(entry.name)
                zis.closeEntry()
            }
        }
        assertEquals(listOf("spec.md", "AGENTS.md", "stitch-prompt.txt"), entryNames)
    }
}
