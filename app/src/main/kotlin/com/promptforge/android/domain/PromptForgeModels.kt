package com.promptforge.android.domain

enum class TargetPlatform(val label: String) {
    ANDROID("Android"),
    WEB_APP("Web App"),
    WINDOWS("Windows"),
    UBUNTU("Ubuntu"),
    ;

    val displayPlatform: String
        get() = if (this == WINDOWS) "Windows 11" else label

    companion object {
        fun fromLabel(raw: String): TargetPlatform =
            entries.firstOrNull { it.label.equals(raw.trim(), ignoreCase = true) } ?: ANDROID
    }
}

enum class ComplexityTier(val label: String) {
    SIMPLE("Simple"),
    BALANCED("Balanced"),
    PRO("Pro"),
    ;

    companion object {
        fun fromLabel(raw: String): ComplexityTier =
            entries.firstOrNull { it.label.equals(raw.trim(), ignoreCase = true) } ?: BALANCED
    }
}

enum class BlueprintTab(
    val id: String,
    val fileName: String,
    val tabLabel: String,
    val isMarkdownFile: Boolean = true,
) {
    SPEC("spec", "spec.md", "spec.md"),
    PLAN("plan", "plan.md", "plan.md"),
    TASKS("tasks", "tasks.md", "tasks.md"),
    AGENTS("agents", "AGENTS.md", "AGENTS.md"),
    DESIGN("design", "design.md", "design.md"),
    STITCH("stitch", "stitch-prompt.txt", "Stitch Studio", isMarkdownFile = false),
    ;

    companion object {
        val FILE_TABS: List<BlueprintTab> = entries.filter { it.isMarkdownFile }
    }
}

enum class MobileWorkspacePane(val label: String) {
    INPUT_DECK("Input Deck"),
    BLUEPRINTS("Blueprints"),
    STITCH_STUDIO("Stitch Studio"),
}

enum class ExpandableField(val wireName: String, val displayLabel: String) {
    APP_NAME("appName", "Application Name"),
    APP_IDEA("appIdea", "App Idea"),
    AUTH_SECURITY("authSecurity", "Authentication & Security"),
    STACK_RECOMMENDATION("stackRecommendation", "Stack Recommendation"),
}

enum class ThemePreset(val id: String, val displayName: String, val swatchHex: Long) {
    PURPLE_GLASS("purple-glass", "Purple Glass", 0xFFA855F7),
    OBSIDIAN_MINT("obsidian-mint", "Obsidian Mint", 0xFF34D399),
    MIDNIGHT("midnight", "Midnight", 0xFF60A5FA),
    ;

    companion object {
        fun fromId(id: String?): ThemePreset =
            entries.firstOrNull { it.id == id } ?: PURPLE_GLASS
    }
}

enum class TooltipMode(val id: String, val label: String) {
    BEGINNER("beginner", "Beginner"),
    SHORT("short", "Short"),
    ;

    fun toggled(): TooltipMode = if (this == BEGINNER) SHORT else BEGINNER

    companion object {
        fun fromId(id: String?): TooltipMode =
            entries.firstOrNull { it.id == id } ?: BEGINNER
    }
}

enum class AiProvider(val id: String, val label: String, val shortLabel: String) {
    GEMINI("gemini", "Gemini API", "Gemini"),
    POCKETPAL("pocketpal", "PocketPal AI", "PocketPal"),
    ;

    companion object {
        fun fromId(id: String?): AiProvider =
            entries.firstOrNull { it.id == id } ?: GEMINI
    }
}

data class ProjectContext(
    val appName: String,
    val appIdea: String,
    val targetPlatform: TargetPlatform,
    val primaryLanguage: String,
    val secondaryLanguage: String? = null,
    val complexityTier: ComplexityTier,
    val authSecurity: String,
    val extraNotes: String? = null,
) {
    val shortStackLabel: String
        get() {
            val primaryShort = primaryLanguage.substringBefore(" ").trim()
            val sec = secondaryLanguage?.trim()?.takeIf { it.isNotEmpty() && !it.equals("None", ignoreCase = true) }
            return if (sec != null) {
                "$primaryShort + ${sec.substringBefore(" ").trim()}"
            } else {
                primaryShort
            }
        }
}

data class ExpandFieldRequest(
    val fieldName: String,
    val currentValue: String,
    val context: ProjectContext,
)

data class ExpandFieldResponse(
    val fieldName: String = "",
    val expandedText: String,
    val contextUsed: List<String> = emptyList(),
    val tradeOffs: List<String> = emptyList(),
)

data class FieldDiff(
    val suggestedValue: String,
    val previousValue: String,
    val contextUsed: List<String>,
    val tradeOffs: List<String>,
    val rationale: String? = null,
)

data class StitchPromptsRequest(
    val context: ProjectContext,
    val customDescription: String = "",
    val existingGlobalPrompt: String = "",
    val existingScreenPrompts: List<String> = emptyList(),
)

data class StitchPromptsResponse(
    val stitchGlobalPrompt: String,
    val stitchScreenPrompts: List<String>,
)

data class BlueprintBundle(
    val specMd: String,
    val planMd: String,
    val tasksMd: String,
    val agentsMd: String,
    val designMd: String? = null,
    val stitchGlobalPrompt: String,
    val stitchScreenPrompts: List<String> = emptyList(),
) {
    fun getMarkdownForTab(tab: BlueprintTab): String = when (tab) {
        BlueprintTab.SPEC -> specMd
        BlueprintTab.PLAN -> planMd
        BlueprintTab.TASKS -> tasksMd
        BlueprintTab.AGENTS -> agentsMd
        BlueprintTab.DESIGN -> designMd?.takeIf { it.isNotBlank() } ?: StackMetadata.DEFAULT_DESIGN_MD
        BlueprintTab.STITCH -> buildList {
            add(stitchGlobalPrompt)
            addAll(stitchScreenPrompts)
        }.joinToString("\n\n---\n\n")
    }

    fun withUpdatedTab(tab: BlueprintTab, nextContent: String): BlueprintBundle = when (tab) {
        BlueprintTab.SPEC -> copy(specMd = nextContent)
        BlueprintTab.PLAN -> copy(planMd = nextContent)
        BlueprintTab.TASKS -> copy(tasksMd = nextContent)
        BlueprintTab.AGENTS -> copy(agentsMd = nextContent)
        BlueprintTab.DESIGN -> copy(designMd = nextContent)
        BlueprintTab.STITCH -> this
    }

    fun formatStitchPromptFile(): String = buildString {
        append("# Global Aesthetic Token Prompt\n\n")
        append(stitchGlobalPrompt.trim())
        append('\n')
        if (stitchScreenPrompts.isNotEmpty()) {
            append("\n# Per-Screen Prompts\n")
            stitchScreenPrompts.forEachIndexed { idx, prompt ->
                append("\n## Screen ${idx + 1}\n${prompt.trim()}\n")
            }
        }
    }
}

data class StitchColorToken(
    val hex: String,
    val tokenName: String? = null,
    val occurrences: Int,
)

data class StitchScreenManifestItem(
    val slug: String,
    val title: String,
    val htmlPath: String,
    val hasScreenshot: Boolean,
    val highlights: List<String> = emptyList(),
)

data class StitchZipSummary(
    val zipName: String,
    val designMd: String,
    val hexColors: List<StitchColorToken> = emptyList(),
    val fonts: List<String> = emptyList(),
    val radii: List<String> = emptyList(),
    val spacing: List<String> = emptyList(),
    val screens: List<StitchScreenManifestItem> = emptyList(),
)

data class SavedProjectDraft(
    val id: String,
    val name: String,
    val updatedAtMs: Long,
    val outputFolder: String? = null,
    val context: ProjectContext,
    val blueprints: BlueprintBundle,
    val stitchSummary: StitchZipSummary? = null,
)

data class SaveDraftInput(
    val id: String? = null,
    val outputFolder: String? = null,
    val context: ProjectContext,
    val blueprints: BlueprintBundle,
    val stitchSummary: StitchZipSummary? = null,
)

data class SaveBlueprintsResult(
    val folderDisplayPath: String,
    val files: List<String>,
)

data class WorkspaceSnapshot(
    val context: ProjectContext,
    val blueprints: BlueprintBundle,
)
