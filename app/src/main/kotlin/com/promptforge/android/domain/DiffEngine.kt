package com.promptforge.android.domain

data class EnhanceSelectionTarget(
    val text: String,
    /** Exclusive end offset `[startIndex, endIndex)` inside the source Markdown string. */
    val startIndex: Int? = null,
    val endIndex: Int? = null,
)

data class DiffAcceptResult(
    val nextContext: ProjectContext,
    val nextDiffs: Map<ExpandableField, FieldDiff>,
    val applied: Boolean,
)

data class DiffRevertResult(
    val nextContext: ProjectContext,
    val nextDiffs: Map<ExpandableField, FieldDiff>,
)

data class SectionReplacementResult(
    val content: String,
    val error: String? = null,
)

object DiffEngine {
    fun applyAcceptDiff(
        context: ProjectContext,
        pendingDiffs: Map<ExpandableField, FieldDiff>,
        fieldName: ExpandableField,
    ): DiffAcceptResult {
        val diff = pendingDiffs[fieldName]
            ?: return DiffAcceptResult(context, pendingDiffs, applied = false)

        val nextContext = when (fieldName) {
            ExpandableField.STACK_RECOMMENDATION -> {
                val parsed = StackMetadata.extractMentionedLanguages(diff.suggestedValue)
                val nextPrimary = parsed.primary ?: context.primaryLanguage
                val nextSecondary = if (parsed.secondary != null && parsed.secondary != nextPrimary) {
                    parsed.secondary
                } else {
                    context.secondaryLanguage
                }
                context.copy(
                    extraNotes = diff.suggestedValue,
                    primaryLanguage = nextPrimary,
                    secondaryLanguage = nextSecondary,
                )
            }
            ExpandableField.APP_NAME -> context.copy(appName = diff.suggestedValue)
            ExpandableField.APP_IDEA -> context.copy(appIdea = diff.suggestedValue)
            ExpandableField.AUTH_SECURITY -> context.copy(authSecurity = diff.suggestedValue)
        }

        val nextDiffs = pendingDiffs.toMutableMap().apply { remove(fieldName) }
        return DiffAcceptResult(
            nextContext = nextContext,
            nextDiffs = nextDiffs,
            applied = true,
        )
    }

    fun applyRevertDiff(
        context: ProjectContext,
        pendingDiffs: Map<ExpandableField, FieldDiff>,
        fieldName: ExpandableField,
    ): DiffRevertResult {
        val diff = pendingDiffs[fieldName]
        val nextContext = if (diff != null && fieldName != ExpandableField.STACK_RECOMMENDATION) {
            when (fieldName) {
                ExpandableField.APP_NAME -> context.copy(appName = diff.previousValue)
                ExpandableField.APP_IDEA -> context.copy(appIdea = diff.previousValue)
                ExpandableField.AUTH_SECURITY -> context.copy(authSecurity = diff.previousValue)
                ExpandableField.STACK_RECOMMENDATION -> context
            }
        } else {
            context
        }

        val nextDiffs = pendingDiffs.toMutableMap().apply { remove(fieldName) }
        return DiffRevertResult(
            nextContext = nextContext,
            nextDiffs = nextDiffs,
        )
    }

    fun applySectionReplacement(
        fullContent: String,
        target: EnhanceSelectionTarget,
        replacement: String,
    ): SectionReplacementResult {
        val trimmed = target.text.trim()
        if (trimmed.isEmpty()) {
            return SectionReplacementResult(content = replacement)
        }

        val start = target.startIndex
        val end = target.endIndex
        if ((start != null) != (end != null)) {
            return SectionReplacementResult(
                content = fullContent,
                error = "Invalid selection range. Re-select the section and try again.",
            )
        }
        if (start != null && end != null) {
            return if (
                start >= 0 &&
                end > start &&
                end <= fullContent.length &&
                fullContent.substring(start, end) == target.text
            ) {
                SectionReplacementResult(
                    content = fullContent.substring(0, start) + replacement + fullContent.substring(end),
                )
            } else {
                SectionReplacementResult(
                    content = fullContent,
                    error = "Document changed while enhancing selection. Re-select the section and try again.",
                )
            }
        }

        val exactNeedle = if (fullContent.contains(target.text)) target.text else trimmed
        val firstIdx = fullContent.indexOf(exactNeedle)
        if (firstIdx == -1) {
            return SectionReplacementResult(
                content = fullContent,
                error = "Could not locate the selected section in the document. Switch to Raw Markdown mode to select an exact range.",
            )
        }

        val secondIdx = fullContent.indexOf(exactNeedle, firstIdx + 1)
        if (secondIdx != -1) {
            return SectionReplacementResult(
                content = fullContent,
                error = "Selected text appears multiple times in this file. Switch to Raw Markdown mode to enhance the exact range.",
            )
        }

        return SectionReplacementResult(
            content = fullContent.substring(0, firstIdx) +
                replacement +
                fullContent.substring(firstIdx + exactNeedle.length),
        )
    }
}
