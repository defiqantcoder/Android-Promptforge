package com.promptforge.android.data

import com.promptforge.android.domain.BlueprintBundle
import com.promptforge.android.domain.ComplexityTier
import com.promptforge.android.domain.ProjectContext
import com.promptforge.android.domain.SavedProjectDraft
import com.promptforge.android.domain.StitchColorToken
import com.promptforge.android.domain.StitchScreenManifestItem
import com.promptforge.android.domain.StitchZipSummary
import com.promptforge.android.domain.TargetPlatform
import org.json.JSONArray
import org.json.JSONObject

/**
 * Lightweight, zero-bloat JSON mapper built on Android's native `org.json` package.
 * Preserves 100% schema compatibility with the PromptForge desktop draft store and Gemini structured outputs.
 */
object PromptForgeJson {

    private fun JSONObject.optNullableString(key: String): String? {
        if (!has(key) || isNull(key)) return null
        return getString(key)
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return buildList(length()) {
            for (i in 0 until length()) {
                if (!isNull(i)) add(getString(i))
            }
        }
    }

    private fun List<String>.toJsonArray(): JSONArray = JSONArray().also { arr ->
        forEach { arr.put(it) }
    }

    fun decodeBlueprintBundle(rawJson: String): BlueprintBundle =
        decodeBlueprintBundle(JSONObject(rawJson))

    fun decodeBlueprintBundle(obj: JSONObject): BlueprintBundle = BlueprintBundle(
        specMd = obj.getString("specMd"),
        planMd = obj.getString("planMd"),
        tasksMd = obj.getString("tasksMd"),
        agentsMd = obj.getString("agentsMd"),
        designMd = obj.optNullableString("designMd"),
        stitchGlobalPrompt = obj.getString("stitchGlobalPrompt"),
        stitchScreenPrompts = obj.optJSONArray("stitchScreenPrompts").toStringList(),
    )

    fun encodeBlueprintBundle(bundle: BlueprintBundle): JSONObject = JSONObject().apply {
        put("specMd", bundle.specMd)
        put("planMd", bundle.planMd)
        put("tasksMd", bundle.tasksMd)
        put("agentsMd", bundle.agentsMd)
        if (bundle.designMd != null) put("designMd", bundle.designMd) else put("designMd", JSONObject.NULL)
        put("stitchGlobalPrompt", bundle.stitchGlobalPrompt)
        put("stitchScreenPrompts", bundle.stitchScreenPrompts.toJsonArray())
    }

    fun encodeProjectContext(ctx: ProjectContext): JSONObject = JSONObject().apply {
        put("appName", ctx.appName)
        put("appIdea", ctx.appIdea)
        put("targetPlatform", ctx.targetPlatform.label)
        put("primaryLanguage", ctx.primaryLanguage)
        if (ctx.secondaryLanguage != null) put("secondaryLanguage", ctx.secondaryLanguage) else put("secondaryLanguage", JSONObject.NULL)
        put("complexityTier", ctx.complexityTier.label)
        put("authSecurity", ctx.authSecurity)
        if (ctx.extraNotes != null) put("extraNotes", ctx.extraNotes) else put("extraNotes", JSONObject.NULL)
    }

    fun decodeProjectContext(obj: JSONObject): ProjectContext = ProjectContext(
        appName = obj.optString("appName", ""),
        appIdea = obj.optString("appIdea", ""),
        targetPlatform = TargetPlatform.fromLabel(obj.optString("targetPlatform", "Android")),
        primaryLanguage = obj.optString("primaryLanguage", "Kotlin"),
        secondaryLanguage = obj.optNullableString("secondaryLanguage"),
        complexityTier = ComplexityTier.fromLabel(obj.optString("complexityTier", "Balanced")),
        authSecurity = obj.optString("authSecurity", ""),
        extraNotes = obj.optNullableString("extraNotes"),
    )

    fun encodeStitchSummary(summary: StitchZipSummary): JSONObject = JSONObject().apply {
        put("zipName", summary.zipName)
        put("designMd", summary.designMd)
        put(
            "hexColors",
            JSONArray().also { arr ->
                summary.hexColors.forEach { tok ->
                    arr.put(
                        JSONObject().apply {
                            put("hex", tok.hex)
                            if (tok.tokenName != null) put("tokenName", tok.tokenName) else put("tokenName", JSONObject.NULL)
                            put("occurrences", tok.occurrences)
                        },
                    )
                }
            },
        )
        put("fonts", summary.fonts.toJsonArray())
        put("radii", summary.radii.toJsonArray())
        put("spacing", summary.spacing.toJsonArray())
        put(
            "screens",
            JSONArray().also { arr ->
                summary.screens.forEach { screen ->
                    arr.put(
                        JSONObject().apply {
                            put("slug", screen.slug)
                            put("title", screen.title)
                            put("htmlPath", screen.htmlPath)
                            put("hasScreenshot", screen.hasScreenshot)
                            put("highlights", screen.highlights.toJsonArray())
                        },
                    )
                }
            },
        )
    }

    fun decodeStitchSummary(obj: JSONObject): StitchZipSummary {
        val colorsArr = obj.optJSONArray("hexColors")
        val colors = buildList {
            if (colorsArr != null) {
                for (i in 0 until colorsArr.length()) {
                    val c = colorsArr.getJSONObject(i)
                    add(
                        StitchColorToken(
                            hex = c.getString("hex"),
                            tokenName = c.optNullableString("tokenName"),
                            occurrences = c.optInt("occurrences", 1),
                        ),
                    )
                }
            }
        }
        val screensArr = obj.optJSONArray("screens")
        val screens = buildList {
            if (screensArr != null) {
                for (i in 0 until screensArr.length()) {
                    val s = screensArr.getJSONObject(i)
                    add(
                        StitchScreenManifestItem(
                            slug = s.optString("slug", ""),
                            title = s.optString("title", "Screen"),
                            htmlPath = s.optString("htmlPath", ""),
                            hasScreenshot = s.optBoolean("hasScreenshot", false),
                            highlights = s.optJSONArray("highlights").toStringList(),
                        ),
                    )
                }
            }
        }
        return StitchZipSummary(
            zipName = obj.optString("zipName", "stitch-export.zip"),
            designMd = obj.optString("designMd", ""),
            hexColors = colors,
            fonts = obj.optJSONArray("fonts").toStringList(),
            radii = obj.optJSONArray("radii").toStringList(),
            spacing = obj.optJSONArray("spacing").toStringList(),
            screens = screens,
        )
    }

    fun encodeDraftStoreEnvelope(drafts: List<SavedProjectDraft>): String {
        val root = JSONObject().apply {
            put("version", 1)
            put(
                "drafts",
                JSONArray().also { arr ->
                    drafts.forEach { draft ->
                        arr.put(
                            JSONObject().apply {
                                put("id", draft.id)
                                put("name", draft.name)
                                put("updatedAtMs", draft.updatedAtMs)
                                if (draft.outputFolder != null) put("outputFolder", draft.outputFolder) else put("outputFolder", JSONObject.NULL)
                                put("context", encodeProjectContext(draft.context))
                                put("blueprints", encodeBlueprintBundle(draft.blueprints))
                                if (draft.stitchSummary != null) {
                                    put("stitchSummary", encodeStitchSummary(draft.stitchSummary))
                                } else {
                                    put("stitchSummary", JSONObject.NULL)
                                }
                            },
                        )
                    }
                },
            )
        }
        return root.toString(2)
    }

    fun decodeDraftList(rawJson: String): List<SavedProjectDraft> {
        val trimmed = rawJson.trim()
        val array = if (trimmed.startsWith("[")) {
            JSONArray(trimmed)
        } else {
            JSONObject(trimmed).getJSONArray("drafts")
        }
        return buildList(array.length()) {
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                val stitchObj = if (!item.isNull("stitchSummary")) item.optJSONObject("stitchSummary") else null
                add(
                    SavedProjectDraft(
                        id = item.getString("id"),
                        name = item.optString("name", "Untitled Blueprint"),
                        updatedAtMs = item.optLong("updatedAtMs", 0L),
                        outputFolder = item.optNullableString("outputFolder"),
                        context = decodeProjectContext(item.getJSONObject("context")),
                        blueprints = decodeBlueprintBundle(item.getJSONObject("blueprints")),
                        stitchSummary = stitchObj?.let(::decodeStitchSummary),
                    ),
                )
            }
        }
    }
}
