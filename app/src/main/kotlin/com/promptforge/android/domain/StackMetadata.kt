package com.promptforge.android.domain

data class LanguageOption(
    val name: String,
    val badge: String,
    val badgeBgHex: Long,
    val badgeBorderHex: Long,
    val badgeTextHex: Long,
    val shortDesc: String,
    val beginnerDesc: String,
    val pros: List<String>,
    val cons: List<String>,
)

data class PlatformDeltaInfo(
    val title: String,
    val deltas: String,
    val beginnerNote: String,
)

data class StackTradeOffs(
    val pros: List<String>,
    val cons: List<String>,
)

data class ExtractedLanguages(
    val primary: String?,
    val secondary: String?,
)

data class TierOptionInfo(
    val tier: ComplexityTier,
    val badge: String,
    val description: String,
    val shortTip: String,
    val beginnerTip: String,
    val summary: String,
    val bullets: List<String>,
)

object StackMetadata {
    val LANGUAGE_OPTIONS: List<LanguageOption> = listOf(
        LanguageOption(
            name = "Rust",
            badge = "RS",
            badgeBgHex = 0x29F97316,
            badgeBorderHex = 0x57F97316,
            badgeTextHex = 0xFFFB923C,
            shortDesc = "Memory-safe native performance with minimal RAM.",
            beginnerDesc = "Fast, secure systems language that produces tiny apps—ideal for tight RAM budgets, though harder to learn at first.",
            pros = listOf("Tiny binary & low RAM", "Memory-safe async I/O", "Native FFI & crypto speed"),
            cons = listOf("Slower compile times", "Steeper lifetime curve"),
        ),
        LanguageOption(
            name = "Python",
            badge = "PY",
            badgeBgHex = 0x24EAB308,
            badgeBorderHex = 0x52EAB308,
            badgeTextHex = 0xFFFACC15,
            shortDesc = "Rapid prototyping & rich AI/data ecosystem.",
            beginnerDesc = "Easy-to-read language packed with AI and automation libraries, though packaged apps use more RAM.",
            pros = listOf("Rapid prototyping speed", "Rich AI & data ecosystem", "Readable team code"),
            cons = listOf("Higher runtime RAM usage", "Heavier app packaging"),
        ),
        LanguageOption(
            name = "TypeScript / React",
            badge = "TS",
            badgeBgHex = 0x2438BDF8,
            badgeBorderHex = 0x4D38BDF8,
            badgeTextHex = 0xFF7DD3FC,
            shortDesc = "Type-safe modern UI with component reuse.",
            beginnerDesc = "Adds safety checks to JavaScript so building interactive screens and forms catches bugs before you run the app.",
            pros = listOf("Fast UI iteration", "Strong typed contracts", "Huge component ecosystem"),
            cons = listOf("Requires bundle discipline", "WebView overhead vs native"),
        ),
        LanguageOption(
            name = "Kotlin",
            badge = "KT",
            badgeBgHex = 0x29A855F7,
            badgeBorderHex = 0x57A855F7,
            badgeTextHex = 0xFFC084FC,
            shortDesc = "Modern null-safe JVM & first-class Android.",
            beginnerDesc = "Google's preferred language for Android apps—concise, null-safe, and built for Jetpack Compose & Coroutines.",
            pros = listOf("First-class Android SDK", "Null-safe concise syntax", "Coroutines for async I/O"),
            cons = listOf("JVM memory footprint", "Less ideal for tiny CLI tools"),
        ),
        LanguageOption(
            name = "C# / .NET",
            badge = "C#",
            badgeBgHex = 0x296366F1,
            badgeBorderHex = 0x576366F1,
            badgeTextHex = 0xFF818CF8,
            shortDesc = "Mature desktop/enterprise tooling & fast async runtime.",
            beginnerDesc = "Microsoft's flagship app language with strong desktop integration and visual tools, though builds are larger than Rust.",
            pros = listOf("Mature tooling", "Strong async/await runtime", "High IDE productivity"),
            cons = listOf("Larger self-contained build", "Heavier than native Rust"),
        ),
    )

    val NONE_LANGUAGE_OPTION = LanguageOption(
        name = "None",
        badge = "—",
        badgeBgHex = 0x0DFFFFFF,
        badgeBorderHex = 0x2EA78BFA,
        badgeTextHex = 0xFF8479A6,
        shortDesc = "Single-language stack only.",
        beginnerDesc = "Skip adding a second language if your app can run cleanly with just the primary stack.",
        pros = emptyList(),
        cons = emptyList(),
    )

    val SECONDARY_LANGUAGE_OPTIONS: List<LanguageOption> = LANGUAGE_OPTIONS + NONE_LANGUAGE_OPTION

    val PLATFORM_DELTAS: Map<TargetPlatform, PlatformDeltaInfo> = mapOf(
        TargetPlatform.ANDROID to PlatformDeltaInfo(
            title = "Android Blueprint Deltas",
            deltas = "Scoped Storage • Keystore • APK/AAB",
            beginnerNote = "Adapts specs for mobile permissions, Android Keystore secret encryption, and Play-ready APK/AAB packaging.",
        ),
        TargetPlatform.WEB_APP to PlatformDeltaInfo(
            title = "Web App Blueprint Deltas",
            deltas = "IndexedDB • OAuth/JWT • Static/Edge",
            beginnerNote = "Configures browser-safe storage, token-based server auth, and lightweight static or edge deployment rules.",
        ),
        TargetPlatform.WINDOWS to PlatformDeltaInfo(
            title = "Windows Blueprint Deltas",
            deltas = "AppData • Credential Manager • MSIX/EXE",
            beginnerNote = "Targets Windows 11 with encrypted Credential Manager API key storage, native dialogs, and slim EXE/MSIX bundles.",
        ),
        TargetPlatform.UBUNTU to PlatformDeltaInfo(
            title = "Ubuntu Blueprint Deltas",
            deltas = "XDG paths • Secret Service • .deb/AppImage",
            beginnerNote = "Follows Linux XDG folders, GNOME/Secret Service keyring storage, and .deb or AppImage desktop packaging.",
        ),
    )

    val TIER_OPTIONS: List<TierOptionInfo> = listOf(
        TierOptionInfo(
            tier = ComplexityTier.SIMPLE,
            badge = "Fast Prototype",
            description = "Bulleted specs & defaults.",
            shortTip = "Concise checklists & sensible defaults.",
            beginnerTip = "Best for quick prototypes. Uses plain language and skips advanced architecture diagrams.",
            summary = "Short, plain-language checklists with sensible defaults.",
            bullets = listOf(
                "Bulleted requirements & minimal jargon",
                "Single-pass architecture overview",
                "Ideal for weekend tools & MVPs",
            ),
        ),
        TierOptionInfo(
            tier = ComplexityTier.BALANCED,
            badge = "Recommended",
            description = "Full 4-file suite + architecture.",
            shortTip = "Structured 4-file blueprints with trade-offs.",
            beginnerTip = "Recommended default. Generates complete specs, plans, tasks, and guardrails without overwhelming jargon.",
            summary = "Complete 4-file suite with stack trade-offs and clear milestones.",
            bullets = listOf(
                "Full spec.md, plan.md, tasks.md & AGENTS.md",
                "Includes Pros/Cons trade-off matrix",
                "Best balance of depth & readability",
            ),
        ),
        TierOptionInfo(
            tier = ComplexityTier.PRO,
            badge = "Principal Spec",
            description = "Contracts & strict test gates.",
            shortTip = "Deep schemas, edge cases & test plans.",
            beginnerTip = "For experienced teams. Adds strict API contracts, security threat notes, and thorough test checklists.",
            summary = "Production-grade API contracts, threat notes & strict test gates.",
            bullets = listOf(
                "Explicit serialization & state contracts",
                "Security boundary & error-mapping rules",
                "Thorough verification & edge-case checklists",
            ),
        ),
    )

    fun findLanguageOption(name: String?): LanguageOption {
        if (name.isNullOrBlank() || name.equals("None", ignoreCase = true)) {
            return NONE_LANGUAGE_OPTION
        }
        val normalized = name.trim().lowercase()
        LANGUAGE_OPTIONS.firstOrNull { it.name.lowercase() == normalized }?.let { return it }
        return when {
            normalized.startsWith("rust") -> LANGUAGE_OPTIONS[0]
            normalized.startsWith("python") -> LANGUAGE_OPTIONS[1]
            normalized.startsWith("typescript") || normalized.startsWith("react") -> LANGUAGE_OPTIONS[2]
            normalized.startsWith("kotlin") -> LANGUAGE_OPTIONS[3]
            normalized.startsWith("c#") || normalized.startsWith("csharp") || normalized.contains(".net") -> LANGUAGE_OPTIONS[4]
            else -> LANGUAGE_OPTIONS[3]
        }
    }

    private val LANGUAGE_PATTERNS: List<Pair<Regex, String>> = listOf(
        Regex("""\brust\b""", RegexOption.IGNORE_CASE) to "Rust",
        Regex("""\bpython\b""", RegexOption.IGNORE_CASE) to "Python",
        Regex("""\btypescript\b|\breact\b""", RegexOption.IGNORE_CASE) to "TypeScript / React",
        Regex("""\bkotlin\b""", RegexOption.IGNORE_CASE) to "Kotlin",
        Regex("""c#|\.net\b""", RegexOption.IGNORE_CASE) to "C# / .NET",
    )

    fun extractMentionedLanguages(text: String): ExtractedLanguages {
        val matches = LANGUAGE_PATTERNS.mapNotNull { (regex, langName) ->
            regex.find(text)?.let { matchResult -> matchResult.range.first to langName }
        }.sortedBy { it.first }
        return ExtractedLanguages(
            primary = matches.getOrNull(0)?.second,
            secondary = matches.getOrNull(1)?.second,
        )
    }

    fun getStackTradeOffs(primary: String, secondary: String?): StackTradeOffs {
        val base = findLanguageOption(primary)
        if (secondary.isNullOrBlank() || secondary.equals("None", ignoreCase = true)) {
            return StackTradeOffs(pros = base.pros, cons = base.cons)
        }
        val extra = findLanguageOption(secondary)
        if (extra.name == "None" || extra.name == base.name) {
            return StackTradeOffs(pros = base.pros, cons = base.cons)
        }
        val pros = buildList {
            base.pros.getOrNull(0)?.let(::add)
            base.pros.getOrNull(1)?.let(::add)
            extra.pros.getOrNull(0)?.let(::add)
        }
        val cons = buildList {
            base.cons.getOrNull(0)?.let(::add)
            (extra.cons.getOrNull(1) ?: base.cons.getOrNull(1))?.let(::add)
        }
        return StackTradeOffs(pros = pros, cons = cons)
    }

    const val DEFAULT_AUTH_SECURITY: String =
        "Encrypt Gemini API keys inside Android Keystore (AES-256-GCM) with zero plaintext secrets written to disk or exposed to UI state."

    const val DEFAULT_DESIGN_MD: String = """# Design Specification (`design.md`)

> Import a completed Google Stitch `.zip` archive in **Stitch Studio** to replace this template with exact extracted hex swatches, font stacks, radii, spacing tokens, and detected screen manifests.

## 1. Baseline Purple Glass Palette
| Hex | Token / Semantic Role |
| :--- | :--- |
| `#0F0C1B` | `dark-background` / Primary obsidian-violet canvas |
| `#2D214A` | `grape-hover` / Interactive grape-glass highlight |
| `#A855F7` | `electric-violet` / Primary CTA & focus accent |
| `#34D399` | `mint-status` / Connected vault & diff-accept pill |

## 2. Typography & Font Stack
- **Space Grotesk** — Primary / Display
- **Geist** — Body / UI Controls
- **Space Mono** — Monospace / Code & Tokens"""

    val INITIAL_CONTEXT = ProjectContext(
        appName = "PromptForge",
        appIdea = "A lightweight native Android workstation that transforms plain-language app ideas into structured AI-ready blueprints and Google Stitch UI prompts.",
        targetPlatform = TargetPlatform.ANDROID,
        primaryLanguage = "Kotlin",
        secondaryLanguage = null,
        complexityTier = ComplexityTier.BALANCED,
        authSecurity = DEFAULT_AUTH_SECURITY,
    )

    val DEFAULT_BLUEPRINTS = BlueprintBundle(
        specMd = """# PromptForge — Technical Specification (Android)

## 1. Core Architecture & Mobile Runtime
- Host shell: Native Kotlin + Jetpack Compose Material 3 (Purple Glass adaptive workstation)
- Async core: Kotlin Coroutines (`Dispatchers.IO`) handling Scoped Storage SAF export & in-memory ZIP parsing
- State engine: Unidirectional `StateFlow` ViewModel with 20-step Undo/Redo & AI diff review

## 2. Authentication & Secret Storage
- Gemini API keys encrypted exclusively via hardware-backed Android Keystore (`AES/GCM/NoPadding`)
- Zero plaintext `.env` or unencrypted secret caches written to app storage

## 3. Deliverable Artifacts
- Generates `spec.md`, `plan.md`, `tasks.md`, `AGENTS.md`, `design.md`, and `stitch-prompt.txt`
- In-memory Stitch `.zip` importer syncs extracted `design.md` tokens directly""",
        planMd = """# Phase 1: Android Keystore Vault & Gemini Client
- Implement `setApiKey`, `hasApiKey`, and `deleteApiKey` backed by Android Keystore AES-GCM.
- Route Gemini requests with structured JSON schemas, exponential backoff, and sanitized errors.

# Phase 2: Adaptive Compose Workstation & AI Spark
- Wire Input Deck state to live Markdown blueprint preview with inline diff accept/revert.

# Phase 3: Stitch Studio In-Memory ZIP Importer
- Parse Stitch `.zip` exports in memory via `ZipInputStream` with zero temp files.""",
        tasksMd = """# Execution Checklist
- [x] Configure Purple Glass Compose tokens & adaptive mobile/tablet layout
- [x] Build 4-Way Target Platform Switcher & Stack Trade-Off Card
- [ ] Generate full blueprint suite via Gemini structured output
- [ ] Import Stitch `.zip` archive to sync `design.md` & screen tasks""",
        agentsMd = """# AGENTS.md — Coding Agent Guardrails
- Never persist plaintext API keys to disk; always encrypt via `ApiKeyVault` backed by Android Keystore.
- Keep all UI components aligned to Purple Glass semantic tokens (`#0F0C1B`).
- Run `./gradlew testDebugUnitTest assembleDebug` inside `android/` after changes.""",
        designMd = DEFAULT_DESIGN_MD,
        stitchGlobalPrompt = "Theme: #0F0C1B Purple Glass dark mode • Background: #0A0714 deep obsidian-plum canvas with subtle radial violet ambient glow • Surfaces: #17122B translucent grape-glass cards (alpha 0.72) with 1px #A855F7 (30% alpha) hairline borders and 12dp–16dp corner radii • Accents: #A855F7 electric violet primary CTA gradient, #D8B4FE lavender highlights, #34D399 mint verified/connected badges, #F87171 coral error states • Typography: Space Grotesk / Geist for display & UI labels, Space Mono for code, tokens, and telemetry badges • Layout: 16dp outer gutters, 12dp card spacing, crisp 44dp+ touch targets.",
        stitchScreenPrompts = listOf(
            "Top Workspace Bar & Overflow Menu — Slim 56dp top app bar on #120E24 translucent surface with 1px bottom violet border. Left: geometric purple spark logo + active project slug pill + SAF folder indicator. Right: mint Android Keystore status dot, Undo/Redo icon buttons, Drafts history button, and a 3-dot Overflow Menu containing Quick Export ZIP, New Draft, Workflow Guide, and Settings.",
            "Navigation Menu & Bottom Bar / Rail — Adaptive navigation shell: compact phones show a 3-item bottom navigation bar (Input Deck, Blueprints, Stitch Studio) with active #A855F7 pill indicator; tablets/desktops show a collapsible side rail or split-pane header with quick jumps to spec.md, plan.md, tasks.md, AGENTS.md, design.md, and Stitch Studio.",
            "Onboarding / First-Run Welcome Sheet — Centered glassmorphic modal sheet with a 3-step setup checklist: (1) Select AI provider (Gemini API or local PocketPal AI) and enter masked key/URL stored in Android Keystore, (2) Choose a Storage Access Framework export folder, (3) Launch Workstation CTA button. Include skip/dismiss action and security reassurance badge.",
            "Input Deck & Stack Trade-Offs Screen — Scrollable configuration screen with Tooltip Mode toggle (Beginner/Short) at top. Include Application Name, App Idea, and Auth/Security fields with inline AI Spark buttons that open green/red inline Diff Review cards (Accept / Revert). Add 4-way Target Platform segmented switcher (Android, Web App, Windows, Ubuntu), Primary/Secondary language dropdowns, Stack Pros/Cons comparison matrix, Complexity Tier selector, and full-width Generate Blueprints CTA.",
            "Blueprint Console & Tab Action Menu — Split or full-screen Markdown studio with horizontal scrollable file tabs (spec.md, plan.md, tasks.md, AGENTS.md, design.md, Stitch Studio). Top action bar includes Raw/Preview toggle, Compare Diff toggle, AI Enhance Selection/Document button, Copy, Share, and Export menu. Show live monospace line/character telemetry footer and empty/loading shimmer states.",
            "Stitch Studio & Prompt Bundler Screen — Two-zone studio: (1) Prompt Bundler with AI Enhance button, optional Custom Stitch Direction text box + AI Flesh Out button, Copy All Sequence CTA, Global Aesthetic Token Prompt card, and expandable accordion of numbered per-screen & per-menu prompts with individual copy buttons; (2) In-Memory Stitch ZIP Importer dropzone displaying extracted color swatches, font families, radii/spacing chips, and detected screen manifest.",
            "Saved Drafts & History Modal Menu — Bottom sheet or dialog listing offline saved project drafts with app name, target platform pill, timestamp, and screen count. Include search/filter bar, Load Draft action, Duplicate, and Delete with confirmation.",
            "Settings & Keystore Security Dialog — Tabbed or sectioned modal for Theme Preset switcher (Purple Glass, Obsidian Mint, Midnight), Glass Blur toggle, AI Provider selector (Gemini API Key encrypted via AES/GCM/NoPadding vs PocketPal AI local URL + model + Test Connection button), and Export Folder management.",
        ),
    )

    private const val STITCH_TASKS_HEADER = "## Stitch UI Screen Manifest"

    fun syncStitchScreensIntoTasks(existingTasksMd: String, summary: StitchZipSummary): String {
        val headerIdx = existingTasksMd.indexOf(STITCH_TASKS_HEADER)
        val base = if (headerIdx >= 0) {
            existingTasksMd.substring(0, headerIdx).trimEnd()
        } else {
            existingTasksMd.trimEnd()
        }
        if (summary.screens.isEmpty()) {
            return base
        }
        val lines = summary.screens.joinToString("\n") { screen ->
            val detail = if (screen.highlights.isNotEmpty()) {
                " — ${screen.highlights.take(2).joinToString(", ")}"
            } else {
                ""
            }
            "- [ ] Port **${screen.title}** (`${screen.htmlPath}`)$detail"
        }
        return "$base\n\n$STITCH_TASKS_HEADER (${summary.zipName})\n$lines"
    }

    fun syncStitchScreensIntoPrompts(
        existingPrompts: List<String>,
        summary: StitchZipSummary,
    ): List<String> {
        if (summary.screens.isEmpty()) return existingPrompts
        return summary.screens.map { screen ->
            val landmarks = if (screen.highlights.isNotEmpty()) {
                "Key sections: ${screen.highlights.joinToString(" • ")}."
            } else {
                "Port layout and tokens faithfully into native UI components."
            }
            "${screen.title} — Source: ${screen.htmlPath}. $landmarks"
        }
    }
}
