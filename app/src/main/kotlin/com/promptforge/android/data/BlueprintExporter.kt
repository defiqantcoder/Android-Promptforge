package com.promptforge.android.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.promptforge.android.domain.AiProvider
import com.promptforge.android.domain.BlueprintBundle
import com.promptforge.android.domain.SaveBlueprintsResult
import com.promptforge.android.domain.ThemePreset
import com.promptforge.android.domain.TooltipMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object BlueprintExporter {
    val ALLOWED_EXPORT_FILES = setOf(
        "spec.md",
        "plan.md",
        "tasks.md",
        "AGENTS.md",
        "design.md",
        "stitch-prompt.txt",
    )

    fun buildExportableEntries(
        bundle: BlueprintBundle,
        selectedFiles: List<String>? = null,
    ): Result<List<Pair<String, String>>> {
        val allAvailable = buildList {
            add("spec.md" to bundle.specMd)
            add("plan.md" to bundle.planMd)
            add("tasks.md" to bundle.tasksMd)
            add("AGENTS.md" to bundle.agentsMd)
            bundle.designMd?.takeIf { it.isNotBlank() }?.let { design ->
                add("design.md" to design)
            }
            add("stitch-prompt.txt" to bundle.formatStitchPromptFile())
        }

        if (selectedFiles == null) {
            return Result.success(allAvailable)
        }

        val chosen = HashSet<String>()
        for (raw in selectedFiles) {
            val trimmed = raw.trim()
            if (trimmed !in ALLOWED_EXPORT_FILES) {
                return Result.failure(IllegalArgumentException("Unsupported export filename `$trimmed`."))
            }
            chosen.add(trimmed)
        }

        val filtered = allAvailable.filter { (name, _) -> name in chosen }
        if (filtered.isEmpty()) {
            return Result.failure(IllegalArgumentException("Select at least one blueprint file to export."))
        }
        return Result.success(filtered)
    }

    fun buildBlueprintsZipBytes(
        bundle: BlueprintBundle,
        selectedFiles: List<String>? = null,
    ): Result<ByteArray> {
        val entries = buildExportableEntries(bundle, selectedFiles).getOrElse { return Result.failure(it) }
        return runCatching {
            val baos = ByteArrayOutputStream(16 * 1024)
            writeZipEntriesToStream(baos, entries)
            baos.toByteArray()
        }.fold(
            onSuccess = { Result.success(it) },
            onFailure = { Result.failure(IllegalStateException("Failed to package blueprint ZIP archive.")) },
        )
    }

    private fun writeZipEntriesToStream(
        outputStream: OutputStream,
        entries: List<Pair<String, String>>,
    ) {
        ZipOutputStream(outputStream).use { zos ->
            zos.setLevel(Deflater.DEFAULT_COMPRESSION)
            for ((name, content) in entries) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.encodeToByteArray())
                zos.closeEntry()
            }
            zos.finish()
        }
    }

    suspend fun exportZipToUri(
        context: Context,
        destUri: Uri,
        bundle: BlueprintBundle,
        selectedFiles: List<String>? = null,
    ): Result<String> = withContext(Dispatchers.IO) {
        val entries = buildExportableEntries(bundle, selectedFiles).getOrElse {
            return@withContext Result.failure(it)
        }
        runCatching {
            context.contentResolver.openOutputStream(destUri, "wt")?.use { out ->
                writeZipEntriesToStream(out, entries)
                out.flush()
            } ?: error("Could not open destination URI")
        }.fold(
            onSuccess = {
                val label = DocumentFile.fromSingleUri(context, destUri)?.name ?: "blueprints.zip"
                Result.success(label)
            },
            onFailure = {
                Result.failure(IllegalStateException("Failed to write blueprint .zip archive to selected location."))
            },
        )
    }

    suspend fun saveToDocumentTree(
        context: Context,
        treeUri: Uri,
        appName: String,
        bundle: BlueprintBundle,
        selectedFiles: List<String>? = null,
        createSubfolder: Boolean = true,
        overwriteExisting: Boolean = true,
    ): Result<SaveBlueprintsResult> = withContext(Dispatchers.IO) {
        val entries = buildExportableEntries(bundle, selectedFiles).getOrElse {
            return@withContext Result.failure(it)
        }

        val rootDir = DocumentFile.fromTreeUri(context, treeUri)
            ?: return@withContext Result.failure(
                IllegalStateException("Selected output folder is unavailable. Please re-select a folder."),
            )

        val slug = DraftStore.sanitizeFolderName(appName)
        val targetDir: DocumentFile = if (createSubfolder) {
            rootDir.findFile(slug)?.takeIf { it.isDirectory }
                ?: rootDir.createDirectory(slug)
                ?: return@withContext Result.failure(
                    IllegalStateException("Could not create subfolder `$slug` inside selected directory."),
                )
        } else {
            rootDir
        }

        if (!overwriteExisting) {
            for ((fileName, _) in entries) {
                if (targetDir.findFile(fileName) != null) {
                    return@withContext Result.failure(
                        IllegalStateException(
                            "`$fileName` already exists in `${targetDir.name ?: slug}`. Enable 'Overwrite existing files' to replace it.",
                        ),
                    )
                }
            }
        }

        val writtenFiles = mutableListOf<String>()
        for ((fileName, content) in entries) {
            val mimeType = if (fileName.endsWith(".md")) "text/markdown" else "text/plain"
            val existing = targetDir.findFile(fileName)
            val docFile = if (existing != null) {
                existing
            } else {
                targetDir.createFile(mimeType, fileName)
                    ?: return@withContext Result.failure(
                        IllegalStateException("Could not create `$fileName` in selected folder."),
                    )
            }

            val writeOk = runCatching {
                context.contentResolver.openOutputStream(docFile.uri, "wt")?.use { out ->
                    out.write(content.encodeToByteArray())
                    out.flush()
                } ?: error("Null output stream")
            }.isSuccess

            if (!writeOk) {
                return@withContext Result.failure(
                    IllegalStateException("Failed writing `$fileName` to selected folder."),
                )
            }
            writtenFiles.add(fileName)
        }

        val rootName = rootDir.name ?: "Workspace"
        val displayFolder = if (createSubfolder) "$rootName/$slug" else rootName
        Result.success(
            SaveBlueprintsResult(
                folderDisplayPath = displayFolder,
                files = writtenFiles,
            ),
        )
    }

    fun shareText(context: Context, title: String, content: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, content)
        }
        val chooser = Intent.createChooser(sendIntent, "Share $title").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}

/**
 * Non-sensitive UI preferences store.
 * Note: The Gemini API key is NEVER stored here — it lives exclusively in [ApiKeyVault].
 */
class AppPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var themePreset: ThemePreset
        get() = ThemePreset.fromId(prefs.getString(KEY_THEME, ThemePreset.PURPLE_GLASS.id))
        set(value) = prefs.edit().putString(KEY_THEME, value.id).apply()

    var glassBlurEnabled: Boolean
        get() = prefs.getBoolean(KEY_GLASS_BLUR, true)
        set(value) = prefs.edit().putBoolean(KEY_GLASS_BLUR, value).apply()

    var tooltipMode: TooltipMode
        get() = TooltipMode.fromId(prefs.getString(KEY_TOOLTIP_MODE, TooltipMode.BEGINNER.id))
        set(value) = prefs.edit().putString(KEY_TOOLTIP_MODE, value.id).apply()

    var onboarded: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDED, false)
        set(value) = prefs.edit().putBoolean(KEY_ONBOARDED, value).apply()

    var savedTreeUri: String?
        get() = prefs.getString(KEY_TREE_URI, null)?.takeIf { it.isNotBlank() }
        set(value) = prefs.edit().putString(KEY_TREE_URI, value).apply()

    var savedTreeLabel: String?
        get() = prefs.getString(KEY_TREE_LABEL, null)?.takeIf { it.isNotBlank() }
        set(value) = prefs.edit().putString(KEY_TREE_LABEL, value).apply()

    var aiProvider: AiProvider
        get() = AiProvider.fromId(prefs.getString(KEY_AI_PROVIDER, AiProvider.GEMINI.id))
        set(value) = prefs.edit().putString(KEY_AI_PROVIDER, value.id).apply()

    var pocketPalBaseUrl: String
        get() = prefs.getString(KEY_POCKETPAL_BASE_URL, PocketPalClient.DEFAULT_BASE_URL)
            ?.takeIf { it.isNotBlank() }
            ?: PocketPalClient.DEFAULT_BASE_URL
        set(value) = prefs.edit().putString(KEY_POCKETPAL_BASE_URL, value.trim()).apply()

    var pocketPalModel: String
        get() = prefs.getString(KEY_POCKETPAL_MODEL, "")?.trim().orEmpty()
        set(value) = prefs.edit().putString(KEY_POCKETPAL_MODEL, value.trim()).apply()

    companion object {
        private const val PREFS_NAME = "promptforge_ui_prefs_v1"
        private const val KEY_THEME = "theme_preset"
        private const val KEY_GLASS_BLUR = "glass_blur_enabled"
        private const val KEY_TOOLTIP_MODE = "tooltip_mode"
        private const val KEY_ONBOARDED = "onboarded"
        private const val KEY_TREE_URI = "saved_tree_uri"
        private const val KEY_TREE_LABEL = "saved_tree_label"
        private const val KEY_AI_PROVIDER = "ai_provider"
        private const val KEY_POCKETPAL_BASE_URL = "pocketpal_base_url"
        private const val KEY_POCKETPAL_MODEL = "pocketpal_model"
    }
}
