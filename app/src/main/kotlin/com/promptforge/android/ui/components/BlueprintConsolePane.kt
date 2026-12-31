package com.promptforge.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.promptforge.android.domain.BlueprintBundle
import com.promptforge.android.domain.BlueprintTab
import com.promptforge.android.domain.EnhanceSelectionTarget
import com.promptforge.android.domain.ProjectContext
import com.promptforge.android.domain.StitchZipSummary
import com.promptforge.android.ui.theme.LocalPromptForgePalette
import com.promptforge.android.ui.theme.PromptForgeMonoFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BlueprintConsolePane(
    activeTab: BlueprintTab,
    blueprints: BlueprintBundle,
    previousBlueprints: BlueprintBundle?,
    context: ProjectContext,
    stitchSummary: StitchZipSummary?,
    isGenerating: Boolean,
    isEnhancing: Boolean,
    isParsingZip: Boolean,
    isRawMarkdown: Boolean,
    isCompareMode: Boolean,
    showStitchTab: Boolean,
    stitchCustomDescription: String = "",
    isEnhancingStitch: Boolean = false,
    isFleshingOutStitchDescription: Boolean = false,
    onUpdateStitchCustomDescription: (String) -> Unit = {},
    onFleshOutStitchDescription: () -> Unit = {},
    onEnhanceStitchPrompts: () -> Unit = {},
    onSelectTab: (BlueprintTab) -> Unit,
    onEditMarkdown: (BlueprintTab, String) -> Unit,
    onRegenerateAll: () -> Unit,
    onEnhanceSection: (EnhanceSelectionTarget) -> Unit,
    onToggleRawMarkdown: () -> Unit,
    onToggleCompare: () -> Unit,
    onCopyMarkdown: (String, String) -> Unit,
    onShareMarkdown: (String, String) -> Unit,
    onOpenExportModal: () -> Unit,
    onPickStitchZip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPromptForgePalette.current
    val effectiveTab = if (!showStitchTab && activeTab == BlueprintTab.STITCH) {
        BlueprintTab.SPEC
    } else {
        activeTab
    }

    val activeMarkdown = blueprints.getMarkdownForTab(effectiveTab)
    val previousMarkdown = if (effectiveTab.isMarkdownFile && previousBlueprints != null) {
        previousBlueprints.getMarkdownForTab(effectiveTab)
    } else {
        null
    }

    val editorState = rememberTextFieldState(initialText = activeMarkdown)
    val latestActiveMarkdown by rememberUpdatedState(activeMarkdown)
    val latestEffectiveTab by rememberUpdatedState(effectiveTab)
    val latestOnEditMarkdown by rememberUpdatedState(onEditMarkdown)

    LaunchedEffect(activeMarkdown, effectiveTab) {
        if (editorState.text.toString() != activeMarkdown) {
            editorState.setTextAndPlaceCursorAtEnd(activeMarkdown)
        }
    }
    LaunchedEffect(editorState) {
        snapshotFlow { editorState.text.toString() }.collect { currentText ->
            if (currentText != latestActiveMarkdown) {
                latestOnEditMarkdown(latestEffectiveTab, currentText)
            }
        }
    }

    val currentEditorText = editorState.text.toString()
    val selMin = editorState.selection.min.coerceIn(0, currentEditorText.length)
    val selMax = editorState.selection.max.coerceIn(0, currentEditorText.length)
    val selectedSnippet = if (isRawMarkdown && selMax > selMin) {
        currentEditorText.substring(selMin, selMax)
    } else {
        ""
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxSize()
            .background(palette.darkBackground)
            .padding(14.dp),
    ) {
        // File Tabs Row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
        ) {
            BlueprintTab.FILE_TABS.forEach { tab ->
                val selected = effectiveTab == tab
                val hasDesignSync = tab == BlueprintTab.DESIGN && stitchSummary != null
                InfoTooltip(
                    text = "View ${tab.fileName}",
                    beginnerTitle = tab.fileName,
                    beginnerText = "Inspect, copy, enhance with AI, or directly edit ${tab.fileName}.",
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .height(32.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (selected) palette.grapeHover else Color.Transparent)
                            .border(
                                1.dp,
                                if (selected) palette.darkOutlineVariant else Color.Transparent,
                                RoundedCornerShape(7.dp),
                            )
                            .clickable(role = Role.Tab) { onSelectTab(tab) }
                            .padding(horizontal = 11.dp),
                    ) {
                        Text(
                            text = tab.tabLabel,
                            color = if (selected) palette.darkOnSurface else palette.darkOnSurfaceVariant,
                            fontFamily = PromptForgeMonoFamily,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        )
                        if (hasDesignSync) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(palette.mintStatus),
                            )
                        }
                    }
                }
            }

            if (showStitchTab) {
                val selected = effectiveTab == BlueprintTab.STITCH
                InfoTooltip(
                    text = "Open Stitch Studio prompt bundler & in-memory ZIP importer",
                    beginnerTitle = "Stitch Studio",
                    beginnerText = "Copy sequential Google Stitch prompts or import a completed Stitch .zip export in memory to auto-generate design.md.",
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .height(32.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (selected) palette.grapeHover else Color.Transparent)
                            .border(
                                1.dp,
                                if (selected) palette.darkOutlineVariant else Color.Transparent,
                                RoundedCornerShape(7.dp),
                            )
                            .clickable(role = Role.Tab) { onSelectTab(BlueprintTab.STITCH) }
                            .padding(horizontal = 11.dp),
                    ) {
                        SparkSolidIcon(tint = palette.darkPrimary, size = 12.dp)
                        Text(
                            text = "Stitch Studio",
                            color = if (selected) palette.darkOnSurface else palette.darkPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }

        // Action Toolbar Row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
        ) {
            ToolbarChipButton(
                label = "Regenerate",
                tooltip = "Regenerate full blueprint suite from Input Deck",
                enabled = !isGenerating,
                icon = { RefreshCycleIcon(tint = palette.darkOnSurfaceVariant, size = 13.dp) },
                onClick = onRegenerateAll,
            )

            if (effectiveTab.isMarkdownFile) {
                val enhanceLabel = when {
                    isEnhancing -> "Enhancing..."
                    selectedSnippet.isNotBlank() -> "Enhance Selection"
                    else -> "Enhance Tab"
                }
                ToolbarChipButton(
                    label = enhanceLabel,
                    tooltip = if (selectedSnippet.isNotBlank()) {
                        "Enhance highlighted Markdown section via Gemini"
                    } else {
                        "Enhance or regenerate ${effectiveTab.fileName} via Gemini"
                    },
                    enabled = !isEnhancing,
                    highlighted = selectedSnippet.isNotBlank(),
                    icon = { SparkSolidIcon(tint = palette.darkPrimary, size = 12.dp) },
                    onClick = {
                        val target = if (selectedSnippet.isNotBlank()) {
                            EnhanceSelectionTarget(
                                text = selectedSnippet,
                                startIndex = selMin,
                                endIndex = selMax,
                            )
                        } else {
                            EnhanceSelectionTarget(text = "")
                        }
                        onEnhanceSection(target)
                    },
                )

                ToolbarChipButton(
                    label = if (isRawMarkdown) "Line Preview" else "Raw Edit",
                    tooltip = "Toggle between line-numbered preview and editable Raw Markdown",
                    highlighted = isRawMarkdown,
                    onClick = onToggleRawMarkdown,
                )

                ToolbarChipButton(
                    label = if (isCompareMode) "Exit Compare" else "Compare",
                    tooltip = "Compare ${effectiveTab.fileName} with its previous version",
                    highlighted = isCompareMode,
                    onClick = onToggleCompare,
                )
            }

            ToolbarChipButton(
                label = "Copy",
                tooltip = "Copy ${effectiveTab.fileName} to Android clipboard",
                icon = { CopySheetsIcon(tint = palette.darkOnSurfaceVariant, size = 13.dp) },
                onClick = { onCopyMarkdown(activeMarkdown, effectiveTab.fileName) },
            )

            ToolbarChipButton(
                label = "Share",
                tooltip = "Share ${effectiveTab.fileName} via Android Share Sheet",
                onClick = { onShareMarkdown(effectiveTab.fileName, activeMarkdown) },
            )

            ToolbarChipButton(
                label = "Export / Save",
                tooltip = "Save blueprint files to an Android folder or export as .zip",
                accented = true,
                icon = { SaveDiskIcon(tint = palette.darkOnSurface, size = 13.dp) },
                onClick = onOpenExportModal,
            )
        }

        // Main Console Content Area
        if (effectiveTab == BlueprintTab.STITCH) {
            StitchStudioPane(
                globalPrompt = blueprints.stitchGlobalPrompt,
                screenPrompts = blueprints.stitchScreenPrompts,
                customDescription = stitchCustomDescription,
                importSummary = stitchSummary,
                isParsingZip = isParsingZip,
                isEnhancingStitch = isEnhancingStitch,
                isFleshingOutStitchDescription = isFleshingOutStitchDescription,
                onUpdateCustomDescription = onUpdateStitchCustomDescription,
                onFleshOutCustomDescription = onFleshOutStitchDescription,
                onEnhanceStitchPrompts = onEnhanceStitchPrompts,
                onPickStitchZip = onPickStitchZip,
                onCopyText = onCopyMarkdown,
                onOpenDesignTab = { onSelectTab(BlueprintTab.DESIGN) },
                onOpenTasksTab = { onSelectTab(BlueprintTab.TASKS) },
                modifier = Modifier.weight(1f),
            )
        } else {
            val lines = remember(activeMarkdown) { activeMarkdown.split(Regex("""\r?\n""")) }

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.darkBackground)
                    .border(1.dp, palette.darkOutlineVariant, RoundedCornerShape(12.dp))
                    .padding(12.dp),
            ) {
                // File Header Metadata Strip
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = effectiveTab.fileName,
                        color = palette.darkPrimary,
                        fontFamily = PromptForgeMonoFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.align(Alignment.CenterVertically),
                    )
                    StatusPillBadge(
                        label = "Synced • ${lines.size} lines",
                        textColor = palette.mintStatus,
                        bgColor = palette.darkSurfaceContainer,
                    )
                    if (effectiveTab == BlueprintTab.DESIGN && stitchSummary != null) {
                        StatusPillBadge(
                            label = "${stitchSummary.zipName} • ${stitchSummary.screens.size} screens",
                            textColor = palette.mintStatus,
                            bgColor = palette.mintStatus.copy(alpha = 0.12f),
                            borderColor = palette.mintStatus.copy(alpha = 0.30f),
                        )
                    }
                    if (isRawMarkdown) {
                        StatusPillBadge(
                            label = if (selectedSnippet.isNotBlank()) {
                                "Raw Markdown • ${selectedSnippet.length} chars selected"
                            } else {
                                "Raw Markdown"
                            },
                            textColor = palette.darkPrimary,
                            bgColor = palette.grapeHover,
                            borderColor = palette.electricViolet.copy(alpha = 0.40f),
                        )
                    }
                    if (isCompareMode) {
                        StatusPillBadge(
                            label = "Compare View",
                            textColor = palette.amberWarning,
                            bgColor = palette.amberWarning.copy(alpha = 0.12f),
                            borderColor = palette.amberWarning.copy(alpha = 0.40f),
                        )
                    }
                }

                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(palette.darkOutlineVariant),
                )

                // Compare / Raw Editor / Line-Numbered Preview
                if (isCompareMode && previousMarkdown != null) {
                    BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        if (maxWidth >= 560.dp) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                VersionCompareCard(
                                    heading = "Previous Version",
                                    headingColor = palette.amberWarning,
                                    borderColor = palette.darkOutlineVariant,
                                    markdown = previousMarkdown,
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                )
                                VersionCompareCard(
                                    heading = "Current Version",
                                    headingColor = palette.mintStatus,
                                    borderColor = palette.mintStatus.copy(alpha = 0.42f),
                                    markdown = activeMarkdown,
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                )
                            }
                        } else {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                VersionCompareCard(
                                    heading = "Previous Version",
                                    headingColor = palette.amberWarning,
                                    borderColor = palette.darkOutlineVariant,
                                    markdown = previousMarkdown,
                                    modifier = Modifier.weight(1f).fillMaxWidth(),
                                )
                                VersionCompareCard(
                                    heading = "Current Version",
                                    headingColor = palette.mintStatus,
                                    borderColor = palette.mintStatus.copy(alpha = 0.42f),
                                    markdown = activeMarkdown,
                                    modifier = Modifier.weight(1f).fillMaxWidth(),
                                )
                            }
                        }
                    }
                } else if (isRawMarkdown) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.darkSurface)
                            .border(1.dp, palette.darkOutlineVariant, RoundedCornerShape(8.dp))
                            .padding(12.dp),
                    ) {
                        BasicTextField(
                            state = editorState,
                            cursorBrush = SolidColor(palette.electricViolet),
                            textStyle = TextStyle(
                                color = palette.darkOnSurface,
                                fontFamily = PromptForgeMonoFamily,
                                fontSize = 12.5.sp,
                                lineHeight = 19.sp,
                            ),
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                        )
                    }
                } else {
                    SelectionContainer(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            itemsIndexed(lines) { idx, line ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = (idx + 1).toString().padStart(2, '0'),
                                        color = palette.darkOutline,
                                        fontFamily = PromptForgeMonoFamily,
                                        fontSize = 11.5.sp,
                                        lineHeight = 18.sp,
                                        modifier = Modifier.width(24.dp),
                                    )
                                    val isHeading = line.startsWith("# ") ||
                                        line.startsWith("## ") ||
                                        line.startsWith("### ")
                                    val lineColor = when {
                                        line.startsWith("# ") -> palette.darkOnSurface
                                        line.startsWith("## ") || line.startsWith("### ") -> palette.darkPrimary
                                        line.contains("Android Keystore") ||
                                            line.contains("Windows Credential Manager") ||
                                            line.contains("keyring") ||
                                            line.contains("[x]") ||
                                            line.contains("zero temp files") -> palette.mintStatus
                                        else -> palette.darkOnSurfaceVariant
                                    }
                                    Text(
                                        text = line.ifEmpty { " " },
                                        color = lineColor,
                                        fontFamily = PromptForgeMonoFamily,
                                        fontSize = 12.sp,
                                        fontWeight = if (isHeading) FontWeight.Bold else FontWeight.Normal,
                                        lineHeight = 18.sp,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Metadata Footer
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            val stitchNote = stitchSummary?.let { " • ${it.screens.size} Stitch screens synced" }.orEmpty()
            Text(
                text = "${context.targetPlatform.displayPlatform} • ${context.shortStackLabel} • ${context.complexityTier.label} Tier$stitchNote",
                color = palette.darkOutline,
                fontFamily = PromptForgeMonoFamily,
                fontSize = 11.sp,
            )
        }
    }
}

@Composable
private fun ToolbarChipButton(
    label: String,
    tooltip: String,
    enabled: Boolean = true,
    highlighted: Boolean = false,
    accented: Boolean = false,
    icon: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    val palette = LocalPromptForgePalette.current
    val bg = when {
        accented -> palette.grapeHover
        highlighted -> palette.electricViolet.copy(alpha = 0.22f)
        else -> palette.darkSurfaceLow
    }
    val border = when {
        accented || highlighted -> palette.electricViolet
        else -> palette.darkOutlineVariant
    }

    InfoTooltip(text = tooltip) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier
                .height(31.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(bg.copy(alpha = if (enabled) 1f else 0.5f))
                .border(1.dp, border, RoundedCornerShape(7.dp))
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .padding(horizontal = 10.dp),
        ) {
            icon?.invoke()
            Text(
                text = label,
                color = if (accented || highlighted) palette.darkOnSurface else palette.darkOnSurfaceVariant,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun StatusPillBadge(
    label: String,
    textColor: Color,
    bgColor: Color,
    borderColor: Color? = null,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bgColor)
            .then(
                if (borderColor != null) {
                    Modifier.border(1.dp, borderColor, RoundedCornerShape(999.dp))
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 9.dp, vertical = 3.dp),
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun VersionCompareCard(
    heading: String,
    headingColor: Color,
    borderColor: Color,
    markdown: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPromptForgePalette.current
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(palette.darkSurface)
            .border(1.dp, borderColor, RoundedCornerShape(8.dp))
            .padding(10.dp),
    ) {
        Text(
            text = heading,
            color = headingColor,
            fontFamily = PromptForgeMonoFamily,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
        )
        SelectionContainer(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Text(
                text = markdown,
                color = palette.darkOnSurface,
                fontFamily = PromptForgeMonoFamily,
                fontSize = 11.5.sp,
                lineHeight = 17.sp,
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
            )
        }
    }
}
