package com.promptforge.android.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class StitchZipParserTest {
    private fun makeZip(entries: List<Pair<String, ByteArray>>): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            for ((name, bytes) in entries) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(bytes)
                zos.closeEntry()
            }
        }
        return baos.toByteArray()
    }

    @Test
    fun rejectsPathTraversalAndReservedDeviceNames() {
        assertTrue(StitchZipParser.sanitizeZipEntryPath("../evil.html").isFailure)
        assertTrue(StitchZipParser.sanitizeZipEntryPath("screens/../../evil.html").isFailure)
        assertTrue(StitchZipParser.sanitizeZipEntryPath("C:\\Windows\\win.ini").isFailure)
        assertTrue(StitchZipParser.sanitizeZipEntryPath("/etc/passwd").isFailure)
        assertTrue(StitchZipParser.sanitizeZipEntryPath("screens/CON.html").isFailure)
        assertTrue(StitchZipParser.sanitizeZipEntryPath("screens/code.html:ads").isFailure)

        assertEquals(
            "stitch/home_screen/code.html",
            StitchZipParser.sanitizeZipEntryPath("stitch\\home_screen\\code.html").getOrThrow(),
        )

        val badZip = makeZip(listOf("../escape/code.html" to "<html></html>".encodeToByteArray()))
        assertTrue(StitchZipParser.parseStitchZipBytes("bad.zip", badZip).isFailure)
    }

    @Test
    fun rejectsExcessiveEntryCount() {
        val entries = (0..StitchZipParser.MAX_ARCHIVE_ENTRIES).map { idx ->
            "dir/f_$idx.css" to "body{color:#0F0C1B}".encodeToByteArray()
        }
        val zipBytes = makeZip(entries)
        val result = StitchZipParser.parseStitchZipBytes("many.zip", zipBytes)
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message?.contains("entry count") == true)
    }

    @Test
    fun parsesValidStitchArchiveInMemory() {
        val html = """
            <!doctype html><html><head><title>PromptForge — Main Shell</title>
            <style>
            :root {
                --bg-base: #0F0C1B;
                --accent: #A855F7;
                font-family: "Space Grotesk", sans-serif;
                border-radius: 10px;
                gap: 12px;
            }
            </style>
            </head><body><section aria-label="Input Deck"><h1>Input Deck</h1></section></body></html>
        """.trimIndent().encodeToByteArray()
        val pngStub = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47)

        val zipBytes = makeZip(
            listOf(
                "export/main_shell/code.html" to html,
                "export/main_shell/screen.png" to pngStub,
            ),
        )
        val summary = StitchZipParser.parseStitchZipBytes("export.zip", zipBytes).getOrThrow()

        assertEquals(1, summary.screens.size)
        assertEquals("Main Shell", summary.screens[0].title)
        assertTrue(summary.screens[0].hasScreenshot)
        assertTrue(summary.screens[0].highlights.contains("Input Deck"))
        assertTrue(summary.hexColors.any { it.hex == "#0F0C1B" && it.tokenName == "bg-base" })
        assertTrue(summary.hexColors.any { it.hex == "#A855F7" && it.tokenName == "accent" })
        assertTrue(summary.fonts.any { it == "Space Grotesk" })
        assertTrue(summary.radii.contains("10px"))
        assertTrue(summary.spacing.contains("12px"))
        assertTrue(summary.designMd.contains("Main Shell"))
    }

    @Test
    fun parsesSingleLineInlineCssAndRealWorkspaceStitchArchiveIfPresent() {
        val oneLineHtml = """<!doctype html><html><head><title>PromptForge — Single Line</title><style>:root { --bg-base: #0F0C1B; font-family: "Space Grotesk", sans-serif; border-radius: 10px; gap: 12px; }</style></head><body><h1>Header</h1></body></html>"""
            .encodeToByteArray()
        val inlineSummary = StitchZipParser.parseStitchZipBytes(
            "inline.zip",
            makeZip(listOf("export/single/code.html" to oneLineHtml)),
        ).getOrThrow()
        assertTrue(inlineSummary.fonts.contains("Space Grotesk"))

        val realArchive = java.io.File("../stitch_promptforge_custom_title_bar.zip")
        if (realArchive.exists()) {
            val realSummary = StitchZipParser.parseStitchZipBytes(
                realArchive.name,
                realArchive.readBytes(),
            ).getOrThrow()
            assertTrue(realSummary.screens.isNotEmpty())
            assertTrue(realSummary.hexColors.isNotEmpty())
            assertTrue(realSummary.designMd.contains("# Design Specification"))
        }
    }
}
