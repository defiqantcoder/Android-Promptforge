package com.promptforge.android.data

import android.content.Context
import com.promptforge.android.domain.SaveDraftInput
import com.promptforge.android.domain.SavedProjectDraft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicLong

/**
 * Crash-safe offline store persisting up to 20 project drafts in internal storage (`drafts_v1.json`)
 * with automatic `.bak` backup recovery and corrupt file quarantine.
 */
class DraftStore(
    private val storeDir: File,
) {
    constructor(context: Context) : this(context.applicationContext.filesDir)

    private val mutex = Mutex()

    suspend fun listDrafts(): List<SavedProjectDraft> = mutex.withLock {
        withContext(Dispatchers.IO) {
            loadDraftsBlocking()
        }
    }

    suspend fun saveDraft(input: SaveDraftInput): Result<List<SavedProjectDraft>> = mutex.withLock {
        withContext(Dispatchers.IO) {
            upsertDraftBlocking(input)
        }
    }

    suspend fun deleteDraft(draftId: String): Result<List<SavedProjectDraft>> = mutex.withLock {
        withContext(Dispatchers.IO) {
            deleteDraftBlocking(draftId)
        }
    }

    internal fun loadDraftsBlocking(): List<SavedProjectDraft> {
        val primary = File(storeDir, DRAFTS_FILE_NAME)
        val backup = File(storeDir, DRAFTS_BACKUP_NAME)

        if (primary.exists()) {
            val primaryResult = readBoundedDrafts(primary)
            val loaded = primaryResult.getOrNull()
            if (loaded != null) {
                return normalizeAndCapDrafts(loaded)
            }
            val corrupt = File(storeDir, DRAFTS_CORRUPT_NAME)
            corrupt.delete()
            primary.renameTo(corrupt)
        }

        if (backup.exists()) {
            readBoundedDrafts(backup).onSuccess { list ->
                val normalized = normalizeAndCapDrafts(list)
                writeDraftsBlocking(normalized)
                return normalized
            }
        }

        return emptyList()
    }

    internal fun upsertDraftBlocking(input: SaveDraftInput): Result<List<SavedProjectDraft>> {
        val drafts = loadDraftsBlocking().toMutableList()
        val cleanName = input.context.appName.trim().take(80).ifEmpty { "Untitled Blueprint" }
        val slugId = sanitizeFolderName(cleanName)
        val draftId = input.id?.trim()?.takeIf { it.isNotEmpty() }?.let(::sanitizeFolderName) ?: slugId

        val entry = SavedProjectDraft(
            id = draftId,
            name = cleanName,
            updatedAtMs = System.currentTimeMillis(),
            outputFolder = input.outputFolder?.trim()?.takeIf { it.isNotEmpty() },
            context = input.context,
            blueprints = input.blueprints,
            stitchSummary = input.stitchSummary,
        )

        drafts.removeAll { it.id == draftId }
        drafts.add(0, entry)
        val capped = normalizeAndCapDrafts(drafts)
        return writeDraftsBlocking(capped).map { capped }
    }

    internal fun deleteDraftBlocking(draftId: String): Result<List<SavedProjectDraft>> {
        val targetId = draftId.trim()
        val next = loadDraftsBlocking().filterNot { it.id == targetId }
        return writeDraftsBlocking(next).map { next }
    }

    internal fun writeDraftsBlocking(drafts: List<SavedProjectDraft>): Result<Unit> {
        if (!storeDir.exists() && !storeDir.mkdirs()) {
            return Result.failure(IllegalStateException("Could not initialize local PromptForge draft store directory."))
        }
        val primary = File(storeDir, DRAFTS_FILE_NAME)
        val backup = File(storeDir, DRAFTS_BACKUP_NAME)

        val bytes = runCatching {
            PromptForgeJson.encodeDraftStoreEnvelope(drafts.take(MAX_SAVED_DRAFTS)).encodeToByteArray()
        }.getOrElse {
            return Result.failure(IllegalStateException("Failed to serialize project draft store."))
        }

        if (primary.exists() && readBoundedDrafts(primary).isSuccess) {
            try {
                primary.copyTo(backup, overwrite = true)
            } catch (_: Exception) {
                // Non-fatal backup copy failure
            }
        }

        return atomicWriteBytes(primary, bytes, allowOverwrite = true)
    }

    private fun readBoundedDrafts(file: File): Result<List<SavedProjectDraft>> {
        if (!file.exists() || !file.isFile) {
            return Result.failure(IllegalStateException("Draft store missing."))
        }
        if (file.length() > MAX_DRAFT_STORE_BYTES) {
            return Result.failure(IllegalStateException("Draft store exceeded 16 MB safety cap."))
        }
        return runCatching {
            PromptForgeJson.decodeDraftList(file.readText(Charsets.UTF_8))
        }
    }

    private fun normalizeAndCapDrafts(drafts: List<SavedProjectDraft>): List<SavedProjectDraft> {
        val seen = HashSet<String>(drafts.size)
        return drafts
            .filter { it.id.isNotBlank() }
            .sortedByDescending { it.updatedAtMs }
            .filter { seen.add(it.id) }
            .take(MAX_SAVED_DRAFTS)
    }

    companion object {
        const val MAX_SAVED_DRAFTS = 20
        private const val MAX_DRAFT_STORE_BYTES = 16L * 1024L * 1024L
        const val DRAFTS_FILE_NAME = "drafts_v1.json"
        const val DRAFTS_BACKUP_NAME = "drafts_v1.json.bak"
        const val DRAFTS_CORRUPT_NAME = "drafts_v1.corrupt.json"

        private val TEMP_SEQ = AtomicLong(1L)
        private val RESERVED_NAMES = setOf(
            "CON", "PRN", "AUX", "NUL",
            "COM1", "COM2", "COM3", "COM4", "COM5", "COM6", "COM7", "COM8", "COM9",
            "LPT1", "LPT2", "LPT3", "LPT4", "LPT5", "LPT6", "LPT7", "LPT8", "LPT9",
        )

        fun sanitizeFolderName(appName: String): String {
            val slug = buildString {
                for (ch in appName.trim().lowercase()) {
                    when {
                        ch in 'a'..'z' || ch in '0'..'9' || ch == '-' || ch == '_' -> append(ch)
                        ch.isWhitespace() -> append('-')
                        else -> append('_')
                    }
                }
            }.trim { it == '-' || it == '_' || it == '.' || it.isWhitespace() }

            return when {
                slug.isEmpty() -> "promptforge-project"
                slug.substringBefore('.').uppercase() in RESERVED_NAMES -> "pf-$slug"
                else -> slug.take(64)
            }
        }

        fun atomicWriteBytes(
            dest: File,
            contents: ByteArray,
            allowOverwrite: Boolean,
        ): Result<Unit> {
            val fileLabel = dest.name.ifEmpty { "file" }
            if (!allowOverwrite && dest.exists()) {
                return Result.failure(
                    IllegalStateException(
                        "`$fileLabel` already exists in the destination folder. Enable 'Overwrite existing files' to replace it.",
                    ),
                )
            }
            val parent = dest.parentFile ?: return Result.failure(
                IllegalArgumentException("Destination path for `$fileLabel` has no parent folder."),
            )
            if (!parent.exists() && !parent.mkdirs()) {
                return Result.failure(IllegalStateException("Could not create destination folder on disk."))
            }

            val seq = TEMP_SEQ.getAndIncrement()
            val tmpFile = File(parent, ".${fileLabel}.pf-$seq.tmp")
            return try {
                FileOutputStream(tmpFile).use { fos ->
                    fos.write(contents)
                    fos.fd.sync()
                }
                if (!allowOverwrite && dest.exists()) {
                    tmpFile.delete()
                    return Result.failure(
                        IllegalStateException(
                            "`$fileLabel` already exists in the destination folder. Enable 'Overwrite existing files' to replace it.",
                        ),
                    )
                }
                if (!tmpFile.renameTo(dest)) {
                    if (allowOverwrite && dest.exists()) {
                        dest.delete()
                    }
                    if (!tmpFile.renameTo(dest)) {
                        return Result.failure(
                            IllegalStateException("Failed to atomically replace `$fileLabel`."),
                        )
                    }
                }
                Result.success(Unit)
            } catch (_: Exception) {
                Result.failure(IllegalStateException("Failed writing `$fileLabel` to storage."))
            } finally {
                if (tmpFile.exists()) {
                    tmpFile.delete()
                }
            }
        }
    }
}
