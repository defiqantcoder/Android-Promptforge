package com.promptforge.android.data

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import com.promptforge.android.domain.StitchColorToken
import com.promptforge.android.domain.StitchScreenManifestItem
import com.promptforge.android.domain.StitchZipSummary
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.TreeMap
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Pure in-memory Google Stitch `.zip` parser (Hard Rule #4: zero temporary files written to disk).
 *
 * Enforces strict archive size, entry count, path traversal, compression ratio, and cumulative
 * uncompressed memory limits so 8 GB RAM laptops and mobile devices remain lean and safe.
 */
object StitchZipParser {
    const val MAX_ZIP_BYTES: Long = 48L * 1024L * 1024L
    const val MAX_ARCHIVE_ENTRIES: Int = 512
    const val MAX_TEXT_ENTRY_BYTES: Long = 2L * 1024L * 1024L
    const val MAX_TOTAL_UNCOMPRESSED_TEXT_BYTES: Long = 16L * 1024L * 1024L
    const val MAX_TOTAL_DECLARED_ARCHIVE_BYTES: Long = 128L * 1024L * 1024L
    const val MAX_COMPRESSION_RATIO: Long = 120L
    const val MAX_ENTRY_PATH_DEPTH: Int = 12
    const val MAX_ENTRY_PATH_LEN: Int = 240

    private val RESERVED_DEVICE_NAMES = setOf(
        "CON", "PRN", "AUX", "NUL",
        "COM1", "COM2", "COM3", "COM4", "COM5", "COM6", "COM7", "COM8", "COM9",
        "LPT1", "LPT2", "LPT3", "LPT4", "LPT5", "LPT6", "LPT7", "LPT8", "LPT9",
    )

    private val GENERIC_CSS_COLOR_PROPS = setOf(
        "color", "background", "background-color", "border", "border-color",
        "fill", "stroke", "stop-color", "outline",
    )

    private val GENERIC_FONT_FAMILIES = setOf(
        "sans-serif", "serif", "monospace", "system-ui", "ui-sans-serif",
        "ui-monospace", "ui-serif", "inherit", "initial", "unset",
        "-apple-system", "blinkmacsystemfont", "cursive", "fantasy",
        "emoji", "math", "fangsong", "material symbols outlined",
        "material symbols rounded", "material symbols sharp", "material icons",
    )

    suspend fun parseFromUri(
        contentResolver: ContentResolver,
        uri: Uri,
        fallbackFileName: String? = null,
    ): Result<StitchZipSummary> = withContext(Dispatchers.IO) {
        val resolvedName = resolveDisplayName(contentResolver, uri)
            ?: fallbackFileName
            ?: "stitch-export.zip"

        val bytesResult = runCatching {
            contentResolver.openInputStream(uri)?.use { input ->
                val out = ByteArrayOutputStream(64 * 1024)
                val buffer = ByteArray(16 * 1024)
                var total = 0L
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_ZIP_BYTES) {
                        return@withContext Result.failure(
                            IllegalArgumentException("Stitch .zip archive exceeds the 48 MB in-memory safety limit."),
                        )
                    }
                    out.write(buffer, 0, read)
                }
                out.toByteArray()
            } ?: return@withContext Result.failure(
                IllegalArgumentException("Could not open the selected Stitch .zip archive."),
            )
        }

        val bytes = bytesResult.getOrElse {
            return@withContext Result.failure(
                IllegalStateException("Failed to read the Stitch .zip archive into memory."),
            )
        }

        parseStitchZipBytes(resolvedName, bytes)
    }

    private fun resolveDisplayName(contentResolver: ContentResolver, uri: Uri): String? =
        runCatching {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx)?.takeIf { it.isNotBlank() } else null
                } else {
                    null
                }
            }
        }.getOrNull()

    fun sanitizeZipEntryPath(raw: String): Result<String> {
        if (raw.isEmpty() || raw.length > MAX_ENTRY_PATH_LEN) {
            return Result.failure(
                IllegalArgumentException("Rejected Stitch .zip archive: an entry path is empty or exceeds 240 characters."),
            )
        }
        if (raw.any { it.code < 0x20 }) {
            return Result.failure(
                IllegalArgumentException("Rejected Stitch .zip archive: an entry path contains control or NUL characters."),
            )
        }
        if (raw.startsWith('/') || raw.startsWith('\\') || raw.contains(':')) {
            return Result.failure(
                IllegalArgumentException("Rejected Stitch .zip archive: absolute, drive-prefixed, or stream paths are not allowed."),
            )
        }

        val unified = raw.replace('\\', '/')
        val cleanSegments = mutableListOf<String>()
        for (seg in unified.split('/')) {
            if (seg.isEmpty() || seg == ".") continue
            if (seg == "..") {
                return Result.failure(
                    IllegalArgumentException("Rejected Stitch .zip archive: unsafe path-traversal entry (`..`) detected."),
                )
            }
            val stem = seg.substringBefore('.')
            if (stem.uppercase() in RESERVED_DEVICE_NAMES) {
                return Result.failure(
                    IllegalArgumentException("Rejected Stitch .zip archive: entry uses a reserved device name."),
                )
            }
            cleanSegments.add(seg)
        }

        if (cleanSegments.isEmpty()) {
            return Result.failure(
                IllegalArgumentException("Rejected Stitch .zip archive: malformed empty entry path."),
            )
        }
        if (cleanSegments.size > MAX_ENTRY_PATH_DEPTH) {
            return Result.failure(
                IllegalArgumentException("Rejected Stitch .zip archive: folder nesting exceeds safety limit."),
            )
        }

        return Result.success(cleanSegments.joinToString("/"))
    }

    fun parseStitchZipBytes(zipName: String, bytes: ByteArray): Result<StitchZipSummary> {
        if (bytes.isEmpty()) {
            return Result.failure(IllegalArgumentException("The selected Stitch .zip archive is empty."))
        }
        if (bytes.size.toLong() > MAX_ZIP_BYTES) {
            return Result.failure(
                IllegalArgumentException("Stitch .zip archive exceeds the 48 MB in-memory safety limit."),
            )
        }
        // Check ZIP local header magic PK\x03\x04 or empty archive PK\x05\x06
        if (bytes.size < 4 || bytes[0] != 'P'.code.toByte() || bytes[1] != 'K'.code.toByte()) {
            return Result.failure(
                IllegalArgumentException("Invalid or corrupted .zip file. Please select a valid Google Stitch export archive."),
            )
        }

        var entryCount = 0
        var totalDeclaredBytes = 0L
        var totalDecompressedTextBytes = 0L
        val imageDirs = sortedSetOf<String>()
        val htmlEntries = mutableListOf<Pair<String, String>>()
        val styleAndDocTexts = mutableListOf<Pair<String, String>>()

        try {
            ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
                val readBuf = ByteArray(8 * 1024)
                while (true) {
                    val entry: ZipEntry = zis.nextEntry ?: break
                    entryCount++
                    if (entryCount > MAX_ARCHIVE_ENTRIES) {
                        return Result.failure(
                            IllegalArgumentException(
                                "Rejected Stitch .zip archive: entry count exceeds the $MAX_ARCHIVE_ENTRIES entry safety limit.",
                            ),
                        )
                    }

                    if (entry.isDirectory) {
                        val trimmedDir = entry.name.trimEnd('/', '\\')
                        if (trimmedDir.isNotEmpty()) {
                            val dirErr = sanitizeZipEntryPath(trimmedDir).exceptionOrNull()
                            if (dirErr != null) {
                                return Result.failure(dirErr)
                            }
                        }
                        zis.closeEntry()
                        continue
                    }

                    val safePath = sanitizeZipEntryPath(entry.name).getOrElse { return Result.failure(it) }
                    if (safePath.startsWith("__MACOSX/") || safePath.endsWith(".DS_Store")) {
                        zis.closeEntry()
                        continue
                    }

                    val declaredUncompressed = entry.size
                    val compressedSize = entry.compressedSize
                    if (declaredUncompressed > 0) {
                        totalDeclaredBytes = (totalDeclaredBytes + declaredUncompressed).coerceAtLeast(totalDeclaredBytes)
                        if (totalDeclaredBytes > MAX_TOTAL_DECLARED_ARCHIVE_BYTES) {
                            return Result.failure(
                                IllegalArgumentException("Rejected Stitch .zip archive: total uncompressed size exceeds 128 MB limit."),
                            )
                        }
                        if (
                            declaredUncompressed > 64 * 1024 &&
                            compressedSize > 0 &&
                            (declaredUncompressed / compressedSize) > MAX_COMPRESSION_RATIO
                        ) {
                            return Result.failure(
                                IllegalArgumentException("Rejected Stitch .zip archive: suspicious compression ratio detected."),
                            )
                        }
                    }

                    val lower = safePath.lowercase()
                    if (
                        lower.endsWith(".png") ||
                        lower.endsWith(".jpg") ||
                        lower.endsWith(".jpeg") ||
                        lower.endsWith(".webp")
                    ) {
                        val parent = safePath.substringBeforeLast('/', missingDelimiterValue = "")
                        imageDirs.add(parent)
                        zis.closeEntry()
                        continue
                    }

                    val isHtml = lower.endsWith(".html") || lower.endsWith(".htm")
                    val isTokenText = lower.endsWith(".css") ||
                        lower.endsWith(".md") ||
                        lower.endsWith(".json") ||
                        lower.endsWith(".yaml") ||
                        lower.endsWith(".yml")

                    if (!isHtml && !isTokenText) {
                        zis.closeEntry()
                        continue
                    }

                    if (declaredUncompressed > MAX_TEXT_ENTRY_BYTES) {
                        return Result.failure(
                            IllegalArgumentException(
                                "Rejected Stitch .zip archive: `$safePath` exceeds the 2 MB single-file text limit.",
                            ),
                        )
                    }

                    val initialCap = if (declaredUncompressed > 0) {
                        declaredUncompressed.coerceAtMost(64 * 1024).toInt()
                    } else {
                        16 * 1024
                    }
                    val entryOut = ByteArrayOutputStream(initialCap)
                    var entryBytesRead = 0L
                    while (true) {
                        val n = zis.read(readBuf)
                        if (n <= 0) break
                        entryBytesRead += n
                        if (entryBytesRead > MAX_TEXT_ENTRY_BYTES) {
                            return Result.failure(
                                IllegalArgumentException(
                                    "Rejected Stitch .zip archive: `$safePath` decompressed beyond the 2 MB limit.",
                                ),
                            )
                        }
                        totalDecompressedTextBytes += n
                        if (totalDecompressedTextBytes > MAX_TOTAL_UNCOMPRESSED_TEXT_BYTES) {
                            return Result.failure(
                                IllegalArgumentException(
                                    "Rejected Stitch .zip archive: cumulative text exceeds the 16 MB in-memory budget.",
                                ),
                            )
                        }
                        entryOut.write(readBuf, 0, n)
                    }
                    zis.closeEntry()

                    val content = entryOut.toByteArray().toString(Charsets.UTF_8)
                    if (isHtml) {
                        htmlEntries.add(safePath to content)
                    } else {
                        styleAndDocTexts.add(safePath to content)
                    }
                }
            }
        } catch (e: Exception) {
            return Result.failure(
                IllegalArgumentException(
                    "Invalid or corrupted .zip file. Please select a valid Google Stitch export archive.",
                ),
            )
        }

        if (entryCount == 0 || (htmlEntries.isEmpty() && styleAndDocTexts.isEmpty())) {
            return Result.failure(
                IllegalArgumentException(
                    "No Stitch HTML screens, CSS stylesheets, or design token files were found in this .zip.",
                ),
            )
        }

        val colorCounts = HashMap<String, Int>()
        val colorNames = HashMap<String, String>()
        val fontSeen = HashSet<String>()
        val fonts = mutableListOf<String>()
        val radiiMap = TreeMap<DimensionKey, String>()
        val spacingMap = TreeMap<DimensionKey, String>()
        var embeddedDesignDoc: String? = null

        for ((path, text) in styleAndDocTexts) {
            collectHexColors(text, colorCounts, colorNames)
            collectFonts(text, fontSeen, fonts)
            collectRadiiAndSpacing(text, radiiMap, spacingMap)
            if (embeddedDesignDoc == null && path.lowercase().endsWith(".md")) {
                embeddedDesignDoc = text
            }
        }

        val screens = mutableListOf<StitchScreenManifestItem>()
        for ((path, html) in htmlEntries) {
            collectHexColors(html, colorCounts, colorNames)
            collectFonts(html, fontSeen, fonts)
            collectRadiiAndSpacing(html, radiiMap, spacingMap)

            val lowerPath = path.lowercase()
            if (lowerPath.contains("/components/") || lowerPath.startsWith("components/")) {
                continue
            }

            val lastSlash = path.lastIndexOf('/')
            val parentDir = if (lastSlash >= 0) path.substring(0, lastSlash) else ""
            val filePart = if (lastSlash >= 0) path.substring(lastSlash + 1) else path
            val folderSlug = parentDir
                .substringAfterLast('/')
                .takeIf { it.isNotEmpty() }
                ?: filePart.removeSuffix(".html").removeSuffix(".htm")

            val title = extractScreenTitle(html, folderSlug)
            val highlights = extractScreenHighlights(html)
            val hasScreenshot = parentDir in imageDirs

            screens.add(
                StitchScreenManifestItem(
                    slug = folderSlug,
                    title = title,
                    htmlPath = path,
                    hasScreenshot = hasScreenshot,
                    highlights = highlights,
                ),
            )
        }

        val hexColors = colorCounts.entries
            .map { (hex, count) ->
                StitchColorToken(
                    hex = hex,
                    tokenName = colorNames[hex],
                    occurrences = count,
                )
            }
            .sortedWith(
                compareByDescending<StitchColorToken> { it.tokenName != null }
                    .thenByDescending { it.occurrences }
                    .thenBy { it.hex },
            )

        val radii = radiiMap.values.toList()
        val spacing = spacingMap.values.toList()
        val safeZipLabel = File(zipName).name.takeIf { it.isNotBlank() } ?: "stitch-export.zip"

        val designMd = buildDesignMarkdown(
            zipName = safeZipLabel,
            colors = hexColors,
            fonts = fonts,
            radii = radii,
            spacing = spacing,
            screens = screens,
            embeddedNotes = embeddedDesignDoc,
        )

        return Result.success(
            StitchZipSummary(
                zipName = safeZipLabel,
                designMd = designMd,
                hexColors = hexColors,
                fonts = fonts,
                radii = radii,
                spacing = spacing,
                screens = screens,
            ),
        )
    }

    private data class DimensionKey(
        val sortWeight: Long,
        val token: String,
    ) : Comparable<DimensionKey> {
        override fun compareTo(other: DimensionKey): Int {
            val cmp = sortWeight.compareTo(other.sortWeight)
            return if (cmp != 0) cmp else token.compareTo(other.token)
        }
    }

    private fun Char.isAsciiHex(): Boolean =
        this in '0'..'9' || this in 'a'..'f' || this in 'A'..'F'

    private fun Char.isAsciiIdent(): Boolean =
        this in '0'..'9' || this in 'a'..'z' || this in 'A'..'Z' || this == '_' || this == '-'

    private fun normalizeHex(raw: String): String? = when (raw.length) {
        6 -> if (raw.all { it.isAsciiHex() }) "#${raw.uppercase()}" else null
        8 -> if (raw.all { it.isAsciiHex() }) {
            val upper = raw.uppercase()
            if (upper.endsWith("FF")) "#${upper.substring(0, 6)}" else "#$upper"
        } else {
            null
        }
        3 -> if (raw.all { it.isAsciiHex() }) {
            buildString(7) {
                append('#')
                for (ch in raw) {
                    val u = ch.uppercaseChar()
                    append(u)
                    append(u)
                }
            }
        } else {
            null
        }
        else -> null
    }

    private fun extractLineTokenName(line: String): String? {
        val trimmed = line.trim()
        val colonIdx = trimmed.indexOf(':')
        if (colonIdx <= 0) return null
        val left = trimmed.substring(0, colonIdx).trim().trim('\'', '"', ',')
        if (left.isEmpty() || left.length > 42) return null
        val clean = left.removePrefix("--")
        if (clean.isEmpty() || clean.lowercase() in GENERIC_CSS_COLOR_PROPS) return null
        return if (clean.all { it.isAsciiIdent() }) clean else null
    }

    private fun collectHexColors(
        text: String,
        counts: MutableMap<String, Int>,
        names: MutableMap<String, String>,
    ) {
        for (line in text.lineSequence()) {
            val maybeToken = extractLineTokenName(line)
            var i = 0
            while (i < line.length) {
                if (line[i] == '#') {
                    val prevOk = i == 0 || !line[i - 1].isAsciiIdent()
                    val start = i + 1
                    var end = start
                    while (end < line.length && line[end].isAsciiHex() && (end - start) < 9) {
                        end++
                    }
                    val len = end - start
                    val nextOk = end == line.length || !line[end].isLetterOrDigit()
                    if (prevOk && nextOk && (len == 3 || len == 6 || len == 8)) {
                        normalizeHex(line.substring(start, end))?.let { norm ->
                            counts[norm] = (counts[norm] ?: 0) + 1
                            if (maybeToken != null && !names.containsKey(norm)) {
                                names[norm] = maybeToken
                            }
                        }
                    }
                    i = maxOf(end, i + 1)
                } else {
                    i++
                }
            }
        }
    }

    private fun pushCleanFont(raw: String, seen: MutableSet<String>, ordered: MutableList<String>) {
        val cleaned = raw.trim().trim('"', '\'', '[', ']', ';').trim()
        if (cleaned.length !in 2..40) return
        if (
            cleaned.startsWith("var(") ||
            cleaned.contains('{') ||
            cleaned.contains('}') ||
            cleaned.contains(':') ||
            cleaned.contains('/')
        ) {
            return
        }
        if (!cleaned.all { it.isLetterOrDigit() || it == ' ' || it == '-' || it == '_' }) return
        val key = cleaned.lowercase()
        if (key in GENERIC_FONT_FAMILIES) return
        if (seen.add(key)) {
            ordered.add(cleaned)
        }
    }

    private fun collectFonts(text: String, seen: MutableSet<String>, ordered: MutableList<String>) {
        var cursor = 0
        while (true) {
            val pos = text.indexOf("family=", cursor)
            if (pos < 0) break
            val afterStart = pos + 7
            var end = afterStart
            while (
                end < text.length &&
                text[end] != ':' &&
                text[end] != '&' &&
                text[end] != '"' &&
                text[end] != '\'' &&
                !text[end].isWhitespace()
            ) {
                end++
            }
            val fam = text.substring(afterStart, end).replace("+", " ").replace("%20", " ")
            pushCleanFont(fam, seen, ordered)
            cursor = end
        }

        for (rawLine in text.lineSequence()) {
            for (clause in rawLine.split(';', '{', '}')) {
                val trimmed = clause.trim()
                val lower = trimmed.lowercase()
                val isFontDecl = lower.startsWith("font-family:") ||
                    lower.startsWith("--font-") ||
                    lower.startsWith("fontfamily:") ||
                    (lower.contains("fontfamily") && trimmed.contains(':')) ||
                    (
                        (
                            lower.startsWith("'headline'") ||
                                lower.startsWith("'body'") ||
                                lower.startsWith("'mono'") ||
                                lower.startsWith("'title'") ||
                                lower.startsWith("\"headline\"") ||
                                lower.startsWith("\"body\"") ||
                                lower.startsWith("\"mono\"")
                            ) &&
                            trimmed.contains('[')
                        )

                if (!isFontDecl) continue
                val colon = trimmed.indexOf(':')
                if (colon >= 0) {
                    val rhs = trimmed.substring(colon + 1).trim().trimEnd(';', ',')
                    for (part in rhs.split(',')) {
                        pushCleanFont(part, seen, ordered)
                    }
                }
            }
        }
    }

    private fun isValidDimensionToken(value: String): Boolean {
        val v = value.trim()
        if (v.isEmpty() || v.length > 16 || v == "0" || v == "0px") return false
        for (suffix in listOf("px", "rem", "em", "%")) {
            if (v.endsWith(suffix)) {
                val num = v.removeSuffix(suffix)
                return num.isNotEmpty() && num.all { it.isDigit() || it == '.' }
            }
        }
        return false
    }

    private fun dimensionSortWeight(value: String): Long {
        val numeric = value.takeWhile { it.isDigit() || it == '.' }.toDoubleOrNull() ?: 99_999.0
        return when {
            value.endsWith("rem") || value.endsWith("em") -> (numeric * 1600.0).toLong()
            value.endsWith("%") -> (numeric * 10000.0).toLong()
            else -> (numeric * 100.0).toLong()
        }
    }

    private enum class BlockMode { NONE, RADIUS, SPACING }

    private fun collectRadiiAndSpacing(
        text: String,
        radii: TreeMap<DimensionKey, String>,
        spacing: TreeMap<DimensionKey, String>,
    ) {
        var mode = BlockMode.NONE
        for (line in text.lineSequence()) {
            val trimmed = line.trim()
            val lower = trimmed.lowercase()

            if (
                lower.startsWith("rounded:") ||
                lower.startsWith("borderradius:") ||
                lower.startsWith("borderradius :")
            ) {
                mode = BlockMode.RADIUS
                continue
            } else if (lower.startsWith("spacing:")) {
                mode = BlockMode.SPACING
                continue
            } else if (
                trimmed.endsWith('}') ||
                (mode != BlockMode.NONE && !line.startsWith(' ') && !line.startsWith('\t') && trimmed.isNotEmpty())
            ) {
                mode = BlockMode.NONE
            }

            val isRadius = mode == BlockMode.RADIUS ||
                lower.startsWith("border-radius:") ||
                lower.startsWith("--radius-")
            val isSpacing = mode == BlockMode.SPACING ||
                lower.startsWith("--spacing-") ||
                lower.startsWith("--gutter-") ||
                lower.startsWith("gap:") ||
                lower.startsWith("padding:")

            if (!isRadius && !isSpacing) continue

            val colon = trimmed.indexOf(':')
            if (colon >= 0) {
                val rhs = trimmed.substring(colon + 1).trim().trimEnd(';', ',').trim('\'', '"')
                for (rawTok in rhs.split(Regex("""\s+"""))) {
                    val clean = rawTok.trim('\'', '"', ',')
                    if (isValidDimensionToken(clean)) {
                        val key = DimensionKey(dimensionSortWeight(clean), clean)
                        if (isRadius) {
                            radii.putIfAbsent(key, clean)
                        } else {
                            spacing.putIfAbsent(key, clean)
                        }
                    }
                }
            }
        }
    }

    private fun humanizeSlug(slug: String): String =
        slug.split('_', '-', '.')
            .filter { it.isNotEmpty() }
            .joinToString(" ") { word ->
                when (word.lowercase()) {
                    "ui" -> "UI"
                    "ai" -> "AI"
                    "api" -> "API"
                    "zip" -> "ZIP"
                    "md" -> "MD"
                    "os" -> "OS"
                    "ipc" -> "IPC"
                    else -> word.replaceFirstChar { it.uppercaseChar() }
                }
            }

    private fun decodeBasicEntities(raw: String): String =
        raw.replace("&amp;", "&")
            .replace("&mdash;", "—")
            .replace("&ndash;", "–")
            .replace("&rarr;", "→")
            .replace("&bull;", "•")
            .replace("&#39;", "'")
            .replace("&quot;", "\"")

    private fun stripHtmlTags(fragment: String): String {
        val sb = StringBuilder(fragment.length)
        var inTag = false
        for (ch in fragment) {
            when (ch) {
                '<' -> inTag = true
                '>' -> inTag = false
                else -> if (!inTag) sb.append(ch)
            }
        }
        return sb.toString().trim().split(Regex("""\s+""")).filter { it.isNotEmpty() }.joinToString(" ")
    }

    private fun extractTagInner(html: String, tag: String): String? {
        val lower = html.lowercase()
        val openPat = "<$tag"
        val closePat = "</$tag>"
        val startTag = lower.indexOf(openPat)
        if (startTag < 0) return null
        val gtIdx = html.indexOf('>', startTag)
        if (gtIdx < 0) return null
        val afterOpen = gtIdx + 1
        val closePos = lower.indexOf(closePat, afterOpen)
        if (closePos < 0) return null
        val decoded = decodeBasicEntities(stripHtmlTags(html.substring(afterOpen, closePos)))
        return decoded.takeIf { it.isNotBlank() }
    }

    private fun extractScreenTitle(html: String, fallbackSlug: String): String {
        extractTagInner(html, "title")?.let { rawTitle ->
            if (rawTitle.contains('—')) {
                val rest = rawTitle.substringAfter('—').trim()
                if (rest.isNotEmpty()) return rest
            }
            if (rawTitle.contains(" - ")) {
                val rest = rawTitle.substringAfter(" - ").trim()
                if (rest.isNotEmpty()) return rest
            }
            return rawTitle
        }
        extractTagInner(html, "h1")?.let { return it }
        return humanizeSlug(fallbackSlug)
    }

    private fun extractScreenHighlights(html: String): List<String> {
        val seen = HashSet<String>()
        val items = mutableListOf<String>()

        var cursor = 0
        while (true) {
            val pos = html.indexOf("aria-label=\"", cursor)
            if (pos < 0) break
            val start = pos + 12
            val end = html.indexOf('"', start)
            if (end < 0) break
            val label = decodeBasicEntities(html.substring(start, end).trim())
            if (label.length in 3..64 && seen.add(label.lowercase())) {
                items.add(label)
                if (items.size >= 5) return items
            }
            cursor = end + 1
        }

        val lower = html.lowercase()
        for (tag in listOf("h1", "h2", "h3")) {
            val openPat = "<$tag"
            val closePat = "</$tag>"
            var tagCursor = 0
            while (true) {
                val absStart = lower.indexOf(openPat, tagCursor)
                if (absStart < 0) break
                val gt = html.indexOf('>', absStart)
                if (gt < 0) break
                val contentStart = gt + 1
                val contentEnd = lower.indexOf(closePat, contentStart)
                if (contentEnd < 0) break
                val clean = decodeBasicEntities(stripHtmlTags(html.substring(contentStart, contentEnd)))
                if (clean.length in 3..64 && seen.add(clean.lowercase())) {
                    items.add(clean)
                    if (items.size >= 5) return items
                }
                tagCursor = contentEnd + closePat.length
            }
        }

        return items
    }

    private fun buildDesignMarkdown(
        zipName: String,
        colors: List<StitchColorToken>,
        fonts: List<String>,
        radii: List<String>,
        spacing: List<String>,
        screens: List<StitchScreenManifestItem>,
        embeddedNotes: String?,
    ): String = buildString(4096) {
        append("# Design Specification (`design.md`)\n\n")
        append("> Auto-generated in memory from Stitch export `$zipName` (zero temp files).\n\n")

        append("## 1. Extracted Color Palette\n\n")
        if (colors.isEmpty()) {
            append("- No explicit hex color tokens detected in archive.\n\n")
        } else {
            append("| Hex | Token / Semantic Role | References |\n")
            append("| :--- | :--- | :---: |\n")
            for (c in colors.take(18)) {
                val role = c.tokenName ?: "surface / accent"
                append("| `${c.hex}` | `$role` | ${c.occurrences} |\n")
            }
            append('\n')
        }

        append("## 2. Typography & Font Stack\n\n")
        if (fonts.isEmpty()) {
            append("- System UI default stack (`Roboto`, `system-ui`, `sans-serif`)\n\n")
        } else {
            fonts.forEachIndexed { idx, font ->
                val role = when (idx) {
                    0 -> "Primary / Display"
                    1 -> "Body / UI Controls"
                    2 -> "Monospace / Code & Tokens"
                    else -> "Supporting Family"
                }
                append("- **$font** — $role\n")
            }
            append('\n')
        }

        append("## 3. Shape Radii & Spacing Scale\n\n")
        if (radii.isEmpty()) {
            append("- **Border Radii:** Default platform radii\n")
        } else {
            val list = radii.take(10).joinToString(", ") { "`$it`" }
            append("- **Border Radii:** $list\n")
        }
        if (spacing.isEmpty()) {
            append("- **Spacing Scale:** Standard 4dp/8dp grid\n\n")
        } else {
            val list = spacing.take(12).joinToString(", ") { "`$it`" }
            append("- **Spacing Scale:** $list\n\n")
        }

        append("## 4. Screen Manifest (${screens.size} Detected)\n\n")
        if (screens.isEmpty()) {
            append("- No HTML screen templates found in archive.\n")
        } else {
            screens.forEachIndexed { idx, screen ->
                val previewTag = if (screen.hasScreenshot) " *(includes `screen.png` reference)*" else ""
                val num = (idx + 1).toString().padStart(2, '0')
                append("### $num. ${screen.title}$previewTag\n- **Source:** `${screen.htmlPath}`\n")
                if (screen.highlights.isNotEmpty()) {
                    append("- **Detected Sections:** ${screen.highlights.joinToString(" • ")}\n")
                }
                append('\n')
            }
        }

        embeddedNotes?.let { note ->
            val firstPara = note.lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith("---") && !it.startsWith('#') && !it.startsWith("```") }
                .take(3)
                .joinToString(" ")
            if (firstPara.isNotBlank()) {
                append("## 5. Embedded Design System Notes\n\n")
                append(firstPara.trim())
                append('\n')
            }
        }
    }
}
