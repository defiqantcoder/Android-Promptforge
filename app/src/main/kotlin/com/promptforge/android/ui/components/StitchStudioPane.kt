package com.promptforge.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.promptforge.android.domain.StitchZipSummary
import com.promptforge.android.ui.theme.LocalPromptForgePalette
import com.promptforge.android.ui.theme.PromptForgeMonoFamily
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StitchStudioPane(
    globalPrompt: String,
    screenPrompts: List<String>,
    customDescription: String = "",
    importSummary: StitchZipSummary?,
    isParsingZip: Boolean,
    isEnhancingStitch: Boolean = false,
    isFleshingOutStitchDescription: Boolean = false,
    onUpdateCustomDescription: (String) -> Unit = {},
    onFleshOutCustomDescription: () -> Unit = {},
    onEnhanceStitchPrompts: () -> Unit = {},
    onPickStitchZip: () -> Unit,
    onCopyText: (String, String) -> Unit,
    onOpenDesignTab: () -> Unit,
    onOpenTasksTab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPromptForgePalette.current
    val openRows = remember { mutableStateMapOf(0 to true) }
    var copiedId by remember { mutableStateOf<String?>(null) }
    var customSectionOpen by remember(customDescription.isNotBlank()) {
        mutableStateOf(customDescription.isNotBlank())
    }
    val aiBusy = isEnhancingStitch || isFleshingOutStitchDescription

    val descState = rememberTextFieldState(initialText = customDescription)
    val latestDesc by rememberUpdatedState(customDescription)
    val latestOnUpdateDesc by rememberUpdatedState(onUpdateCustomDescription)

    LaunchedEffect(customDescription) {
        if (descState.text.toString() != customDescription) {
            descState.setTextAndPlaceCursorAtEnd(customDescription)
        }
    }
    LaunchedEffect(descState) {
        snapshotFlow { descState.text.toString() }.collect { current ->
            if (current != latestDesc) {
                latestOnUpdateDesc(current)
            }
        }
    }

    LaunchedEffect(copiedId) {
        if (copiedId != null) {
            delay(1_400)
            copiedId = null
        }
    }

    val totalSequenceCount = 1 + screenPrompts.size

    Column(
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.darkBackground)
            .border(1.dp, palette.subtleBorder, RoundedCornerShape(12.dp))
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        // Section 1: Prompt Bundler
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Prompt Bundler",
                            color = palette.darkOnSurface,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(palette.electricViolet.copy(alpha = 0.14f))
                                .border(1.dp, palette.subtleBorder, RoundedCornerShape(999.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "Pipeline & Importer",
                                color = palette.darkPrimary,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                    Text(
                        text = "Copy global tokens and sequential screen & menu prompts into Google Stitch.",
                        color = palette.darkOutline,
                        fontSize = 11.5.sp,
                    )
                }

                InfoTooltip(
                    text = "AI Enhance all Stitch prompts for every screen & menu",
                    beginnerTitle = "AI Enhance Stitch Prompts",
                    beginnerText = "Uses your active AI provider to enrich the Global Token Prompt and generate detailed prompts for every screen, navigation menu, drawer, modal, and dialog needed for your app.",
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .height(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (aiBusy) palette.electricViolet.copy(alpha = 0.08f) else palette.grapeHover,
                            )
                            .border(
                                1.dp,
                                palette.electricViolet.copy(alpha = if (aiBusy) 0.22f else 0.50f),
                                RoundedCornerShape(8.dp),
                            )
                            .clickable(enabled = !aiBusy, role = Role.Button, onClick = onEnhanceStitchPrompts)
                            .padding(horizontal = 10.dp),
                    ) {
                        SparkSolidIcon(
                            tint = if (aiBusy) palette.darkOutline else palette.darkPrimary,
                            size = 12.dp,
                        )
                        Text(
                            text = if (isEnhancingStitch) "Enhancing..." else "AI Enhance",
                            color = if (aiBusy) palette.darkOutline else palette.darkOnSurface,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            // Optional User-Created Stitch Description + AI Flesh Out
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0x800A0714))
                    .border(1.dp, palette.subtleBorder, RoundedCornerShape(10.dp))
                    .padding(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { customSectionOpen = !customSectionOpen },
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = if (customSectionOpen) "▾" else "▸",
                            color = if (customSectionOpen) palette.darkPrimary else palette.darkOutline,
                            fontSize = 12.sp,
                        )
                        Text(
                            text = "Custom Stitch Description (Optional)",
                            color = palette.darkOnSurface,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.darkSurfaceContainer)
                            .border(1.dp, palette.subtleBorder, RoundedCornerShape(999.dp))
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = if (customDescription.isBlank()) "Optional" else "Active",
                            color = if (customDescription.isBlank()) palette.darkOutline else palette.mintStatus,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }

                if (customSectionOpen) {
                    Text(
                        text = "Add custom screens, menus, visual style notes, or layout rules to steer Stitch generation.",
                        color = palette.darkOutline,
                        fontSize = 11.sp,
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 76.dp, max = 160.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xA6080610))
                            .border(1.dp, palette.subtleBorder, RoundedCornerShape(8.dp))
                            .padding(10.dp),
                    ) {
                        if (descState.text.isEmpty()) {
                            Text(
                                text = "e.g., Include a slide-out filter drawer, bottom quick-action sheet, dark glass cards, and an onboarding tour...",
                                color = palette.darkOutline.copy(alpha = 0.72f),
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp,
                            )
                        }
                        BasicTextField(
                            state = descState,
                            textStyle = TextStyle(
                                color = palette.darkOnSurface,
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                            ),
                            cursorBrush = SolidColor(palette.darkPrimary),
                            lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 3, maxHeightInLines = 8),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (customDescription.isNotBlank()) {
                            Text(
                                text = "Clear",
                                color = palette.darkOutline,
                                fontSize = 11.sp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable(enabled = !aiBusy) { onUpdateCustomDescription("") }
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                            )
                        } else {
                            Spacer(modifier = Modifier.size(1.dp))
                        }

                        val canFleshOut = customDescription.isNotBlank() && !aiBusy
                        InfoTooltip(
                            text = "Expand your custom notes into a detailed UI/menu brief",
                            beginnerTitle = "AI Flesh Out Description",
                            beginnerText = "Turns your brief notes into a structured UI specification with screens, menus, components, and states before generating Stitch prompts.",
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier
                                    .height(30.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(
                                        if (canFleshOut) palette.electricViolet.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.04f),
                                    )
                                    .border(
                                        1.dp,
                                        if (canFleshOut) palette.electricViolet.copy(alpha = 0.45f) else palette.subtleBorder,
                                        RoundedCornerShape(7.dp),
                                    )
                                    .clickable(enabled = canFleshOut, role = Role.Button, onClick = onFleshOutCustomDescription)
                                    .padding(horizontal = 10.dp),
                            ) {
                                SparkSolidIcon(
                                    tint = if (canFleshOut) palette.darkPrimary else palette.darkOutline,
                                    size = 11.dp,
                                )
                                Text(
                                    text = if (isFleshingOutStitchDescription) "Fleshing Out..." else "AI Flesh Out",
                                    color = if (canFleshOut) palette.darkOnSurface else palette.darkOutline,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }

            InfoTooltip(
                text = "Copy Global Aesthetic Token Prompt + all screen prompts in order.",
                beginnerTitle = "Copy Full Stitch Sequence",
                beginnerText = "Copies your Global Aesthetic Token Prompt followed by every per-screen prompt so you can paste them into Google Stitch.",
            ) {
                val isSequenceCopied = copiedId == "full-sequence"
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(palette.primaryButtonBrush)
                        .border(1.dp, Color(0x66D8B4FE), RoundedCornerShape(9.dp))
                        .clickable(role = Role.Button) {
                            val combined = (listOf(globalPrompt) + screenPrompts).joinToString("\n\n---\n\n")
                            copiedId = "full-sequence"
                            onCopyText(combined, "sequence ($totalSequenceCount Stitch prompts)")
                        }
                        .padding(horizontal = 14.dp),
                ) {
                    if (isSequenceCopied) {
                        CheckMarkIcon(tint = Color.White, size = 13.dp)
                    } else {
                        CopySheetsIcon(tint = Color.White, size = 13.dp)
                    }
                    Spacer(modifier = Modifier.size(7.dp))
                    Text(
                        text = if (isSequenceCopied) {
                            "Copied Sequence ($totalSequenceCount Prompts)"
                        } else {
                            "Copy All Prompts in Sequence"
                        },
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            // Global Aesthetic Token Prompt Card
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.cardGlassBg)
                    .border(1.dp, palette.electricViolet.copy(alpha = 0.30f), RoundedCornerShape(10.dp))
                    .padding(13.dp),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = "Global Aesthetic Token Prompt",
                        color = palette.darkPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = globalPrompt,
                        color = palette.darkOnSurfaceVariant,
                        fontFamily = PromptForgeMonoFamily,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                    )
                }

                val isGlobalCopied = copiedId == "global-token"
                InfoTooltip(
                    text = "Copy Global Token Prompt",
                    beginnerTitle = "Global Design Tokens",
                    beginnerText = "Paste this first in Google Stitch to lock in the #0F0C1B Purple Glass colors, borders, and font stack across all screens.",
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(
                                if (isGlobalCopied) palette.mintStatus.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.05f),
                            )
                            .border(
                                1.dp,
                                if (isGlobalCopied) palette.mintStatus.copy(alpha = 0.35f) else palette.subtleBorder,
                                RoundedCornerShape(7.dp),
                            )
                            .clickable(role = Role.Button) {
                                copiedId = "global-token"
                                onCopyText(globalPrompt, "Global Token Prompt")
                            },
                    ) {
                        if (isGlobalCopied) {
                            CheckMarkIcon(tint = palette.mintStatus, size = 12.dp)
                        } else {
                            CopySheetsIcon(tint = palette.darkOnSurfaceVariant, size = 13.dp)
                        }
                    }
                }
            }

            // Expandable Per-Screen Prompts Accordion
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0x730A0714))
                    .border(1.dp, palette.subtleBorder, RoundedCornerShape(10.dp)),
            ) {
                screenPrompts.forEachIndexed { idx, promptText ->
                    val isOpen = openRows[idx] == true
                    val (title, body) = remember(promptText, idx) { splitPromptRow(promptText, idx) }
                    val rowKey = "screen-$idx"
                    val isRowCopied = copiedId == rowKey

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { openRows[idx] = !isOpen }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = if (isOpen) "▾" else "▸",
                                    color = if (isOpen) palette.darkPrimary else palette.darkOutline,
                                    fontSize = 13.sp,
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(palette.electricViolet.copy(alpha = 0.16f))
                                        .padding(horizontal = 6.dp, vertical = 1.dp),
                                ) {
                                    Text(
                                        text = (idx + 1).toString().padStart(2, '0'),
                                        color = palette.darkPrimary,
                                        fontFamily = PromptForgeMonoFamily,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                                Text(
                                    text = title,
                                    color = palette.darkOnSurface,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            InfoTooltip(text = "Copy Screen ${(idx + 1).toString().padStart(2, '0')} prompt") {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(
                                            if (isRowCopied) palette.mintStatus.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.05f),
                                        )
                                        .border(
                                            1.dp,
                                            if (isRowCopied) palette.mintStatus.copy(alpha = 0.35f) else palette.subtleBorder,
                                            RoundedCornerShape(7.dp),
                                        )
                                        .clickable(role = Role.Button) {
                                            copiedId = rowKey
                                            onCopyText(promptText, "$title prompt")
                                        },
                                ) {
                                    if (isRowCopied) {
                                        CheckMarkIcon(tint = palette.mintStatus, size = 11.dp)
                                    } else {
                                        CopySheetsIcon(tint = palette.darkOnSurfaceVariant, size = 12.dp)
                                    }
                                }
                            }
                        }

                        if (isOpen) {
                            Text(
                                text = body,
                                color = palette.darkOnSurfaceVariant,
                                fontFamily = PromptForgeMonoFamily,
                                fontSize = 11.sp,
                                lineHeight = 16.sp,
                                modifier = Modifier.padding(start = 34.dp, end = 12.dp, bottom = 11.dp),
                            )
                        }

                        if (idx < screenPrompts.lastIndex) {
                            Spacer(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(palette.subtleBorder),
                            )
                        }
                    }
                }
            }
        }

        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(palette.subtleBorder),
        )

        // Section 2: In-Memory Stitch ZIP to design.md Importer
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ZIP to design.md Importer",
                        color = palette.darkOnSurface,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Extract hex swatches, typography, radii, and screen manifests directly in memory.",
                        color = palette.darkOutline,
                        fontSize = 11.5.sp,
                    )
                }

                if (importSummary != null) {
                    InfoTooltip(
                        text = "Jump to generated design.md tab",
                        beginnerTitle = "Inspect Generated design.md",
                        beginnerText = "Opens design.md in the Blueprint Console to inspect or edit all extracted colors, fonts, radii, spacing, and screens.",
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(palette.grapeHover)
                                .border(1.dp, palette.electricViolet.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                                .clickable(role = Role.Button, onClick = onOpenDesignTab)
                                .padding(horizontal = 11.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = "Open design.md →",
                                color = palette.darkPrimary,
                                fontFamily = PromptForgeMonoFamily,
                                fontSize = 11.sp,
                            )
                        }
                    }
                }
            }

            // Importer Picker Card
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xA60C0918))
                    .border(1.5.dp, palette.electricViolet.copy(alpha = 0.48f), RoundedCornerShape(12.dp))
                    .clickable(enabled = !isParsingZip, role = Role.Button, onClick = onPickStitchZip)
                    .padding(horizontal = 18.dp, vertical = 20.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.electricViolet.copy(alpha = 0.16f))
                        .border(1.dp, palette.subtleBorder, RoundedCornerShape(10.dp)),
                ) {
                    UploadTrayIcon(tint = palette.darkPrimary, size = 18.dp)
                }

                Text(
                    text = if (isParsingZip) {
                        "Parsing Stitch .zip archive in memory..."
                    } else {
                        "Select completed Google Stitch .zip export"
                    },
                    color = palette.darkOnSurface,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )

                InfoTooltip(
                    text = "Choose a Stitch .zip file to parse in Kotlin memory",
                    beginnerTitle = "In-Memory Stitch Importer",
                    beginnerText = "Streams your Stitch .zip directly in memory via ZipInputStream—zero temporary files are ever extracted to storage.",
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .height(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.grapeHover)
                            .border(1.dp, palette.electricViolet.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                            .clickable(enabled = !isParsingZip, role = Role.Button, onClick = onPickStitchZip)
                            .padding(horizontal = 14.dp),
                    ) {
                        Text(
                            text = if (isParsingZip) "Parsing..." else "Browse Stitch ZIP...",
                            color = palette.darkOnSurface,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    ShieldVerifiedIcon(tint = palette.mintStatus, size = 13.dp)
                    Text(
                        text = "Parsed in memory — zero temp files",
                        color = palette.mintStatus,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }

            // Completed Import Summary Card
            if (importSummary != null) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.cardGlassBg)
                        .border(1.dp, palette.subtleBorder, RoundedCornerShape(12.dp))
                        .padding(14.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = importSummary.zipName,
                            color = palette.darkOnSurface,
                            fontFamily = PromptForgeMonoFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    InfoTooltip(text = "Tap to inspect synced checklist in tasks.md") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(palette.mintStatus.copy(alpha = 0.13f))
                                .border(1.dp, palette.mintStatus.copy(alpha = 0.34f), RoundedCornerShape(999.dp))
                                .clickable(role = Role.Button, onClick = onOpenTasksTab)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            CheckMarkIcon(tint = palette.mintStatus, size = 11.dp)
                            val screenWord = if (importSummary.screens.size == 1) "screen" else "screens"
                            Text(
                                text = "${importSummary.screens.size} $screenWord detected → synced to tasks.md & design.md",
                                color = palette.mintStatus,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    Spacer(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(palette.subtleBorder),
                    )

                    // Extracted Hex Swatches
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "EXTRACTED HEX SWATCHES",
                            color = palette.darkOutline,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.6.sp,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            importSummary.hexColors.take(8).forEach { swatch ->
                                val tip = if (swatch.tokenName != null) {
                                    "${swatch.tokenName} (${swatch.hex}) — tap to copy"
                                } else {
                                    "Tap to copy ${swatch.hex}"
                                }
                                InfoTooltip(text = tip) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(0x8C0A0714))
                                            .border(1.dp, palette.subtleBorder, RoundedCornerShape(6.dp))
                                            .clickable(role = Role.Button) {
                                                onCopyText(swatch.hex, swatch.hex)
                                            }
                                            .padding(horizontal = 7.dp, vertical = 4.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(parseHexColorSafe(swatch.hex))
                                                .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(3.dp)),
                                        )
                                        Text(
                                            text = swatch.hex,
                                            color = palette.darkOnSurfaceVariant,
                                            fontFamily = PromptForgeMonoFamily,
                                            fontSize = 10.5.sp,
                                        )
                                    }
                                }
                            }
                            if (importSummary.hexColors.size > 8) {
                                Text(
                                    text = "+${importSummary.hexColors.size - 8} more in design.md",
                                    color = palette.darkOutline,
                                    fontFamily = PromptForgeMonoFamily,
                                    fontSize = 10.5.sp,
                                    modifier = Modifier.align(Alignment.CenterVertically),
                                )
                            }
                        }
                    }

                    // Detected Font Stack
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "DETECTED FONT STACK",
                            color = palette.darkOutline,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.6.sp,
                        )
                        val fonts = importSummary.fonts.take(6).ifEmpty { listOf("System UI") }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            fonts.forEach { font ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(palette.electricViolet.copy(alpha = 0.12f))
                                        .border(1.dp, palette.subtleBorder, RoundedCornerShape(6.dp))
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                ) {
                                    Text(
                                        text = font,
                                        color = palette.darkPrimary,
                                        fontSize = 11.sp,
                                    )
                                }
                            }
                        }
                    }

                    // Screen Manifest & Radii / Spacing
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "DETECTED SCREEN MANIFEST",
                            color = palette.darkOutline,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.6.sp,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            importSummary.screens.take(6).forEachIndexed { idx, screen ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0x8C0A0714))
                                        .border(1.dp, palette.subtleBorder, RoundedCornerShape(6.dp))
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                ) {
                                    Text(
                                        text = (idx + 1).toString().padStart(2, '0'),
                                        color = palette.darkPrimary,
                                        fontFamily = PromptForgeMonoFamily,
                                        fontSize = 10.sp,
                                    )
                                    Text(
                                        text = screen.title,
                                        color = palette.darkOnSurfaceVariant,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    if (importSummary.radii.isNotEmpty() || importSummary.spacing.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "RADII & SPACING SCALE",
                                color = palette.darkOutline,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.6.sp,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                importSummary.radii.take(4).forEach { r ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(Color(0x8C0A0714))
                                            .border(1.dp, palette.subtleBorder, RoundedCornerShape(5.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            text = "r:$r",
                                            color = palette.darkOnSurfaceVariant,
                                            fontFamily = PromptForgeMonoFamily,
                                            fontSize = 10.5.sp,
                                        )
                                    }
                                }
                                importSummary.spacing.take(4).forEach { s ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(palette.mintStatus.copy(alpha = 0.10f))
                                            .border(1.dp, palette.mintStatus.copy(alpha = 0.25f), RoundedCornerShape(5.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            text = "sp:$s",
                                            color = palette.mintStatus,
                                            fontFamily = PromptForgeMonoFamily,
                                            fontSize = 10.5.sp,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun splitPromptRow(raw: String, index: Int): Pair<String, String> {
    val trimmed = raw.trim()
    val emSplit = trimmed.indexOf(" — ")
    if (emSplit in 1..72) {
        return trimmed.substring(0, emSplit).trim() to trimmed.substring(emSplit + 3).trim()
    }
    val colonSplit = trimmed.indexOf(": ")
    if (colonSplit in 1..64) {
        return trimmed.substring(0, colonSplit).trim() to trimmed.substring(colonSplit + 2).trim()
    }
    val fallbackTitle = "Screen ${(index + 1).toString().padStart(2, '0')} Prompt"
    return fallbackTitle to trimmed
}

private fun parseHexColorSafe(hex: String): Color =
    runCatching {
        Color(android.graphics.Color.parseColor(hex))
    }.getOrDefault(Color(0xFFA855F7))
