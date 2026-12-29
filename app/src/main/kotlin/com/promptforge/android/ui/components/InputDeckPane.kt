package com.promptforge.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.promptforge.android.domain.ComplexityTier
import com.promptforge.android.domain.ExpandableField
import com.promptforge.android.domain.FieldDiff
import com.promptforge.android.domain.LanguageOption
import com.promptforge.android.domain.ProjectContext
import com.promptforge.android.domain.StackMetadata
import com.promptforge.android.domain.TargetPlatform
import com.promptforge.android.domain.TooltipMode
import com.promptforge.android.ui.theme.LocalPromptForgePalette
import com.promptforge.android.ui.theme.PromptForgeMonoFamily

@Composable
fun InputDeckPane(
    context: ProjectContext,
    pendingDiffs: Map<ExpandableField, FieldDiff>,
    isGenerating: Boolean,
    expandingField: String?,
    tooltipMode: TooltipMode,
    onSetTooltipMode: (TooltipMode) -> Unit,
    onUpdateAppName: (String) -> Unit,
    onUpdateAppIdea: (String) -> Unit,
    onUpdateTargetPlatform: (TargetPlatform) -> Unit,
    onUpdatePrimaryLanguage: (String) -> Unit,
    onUpdateSecondaryLanguage: (String?) -> Unit,
    onUpdateAuthSecurity: (String) -> Unit,
    onUpdateComplexityTier: (ComplexityTier) -> Unit,
    onExpandField: (ExpandableField, String) -> Unit,
    onAcceptDiff: (ExpandableField) -> Unit,
    onRevertDiff: (ExpandableField) -> Unit,
    onOpenTierHelp: () -> Unit,
    onGenerateAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPromptForgePalette.current
    val anyExpanding = expandingField != null

    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
            .fillMaxSize()
            .background(palette.darkSurface)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        // Header + Tooltip Verbosity Switcher
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Input Deck",
                    color = palette.darkOnSurface,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Configure target stack, security rules, and blueprint depth.",
                    color = palette.darkOnSurfaceVariant,
                    fontSize = 12.sp,
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            InfoTooltip(
                text = "Toggle between Short pills and Beginner explanation cards.",
                beginnerTitle = "Tooltip Mode",
                beginnerText = "Beginner mode shows friendly plain-language explanations when you hover, long-press, or tap (?) on any control.",
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xCC0C0918))
                        .border(1.dp, palette.subtleBorder, RoundedCornerShape(999.dp))
                        .padding(2.dp),
                ) {
                    TooltipModeSegment(
                        label = "Beginner",
                        selected = tooltipMode == TooltipMode.BEGINNER,
                        onClick = { onSetTooltipMode(TooltipMode.BEGINNER) },
                    )
                    TooltipModeSegment(
                        label = "Short",
                        selected = tooltipMode == TooltipMode.SHORT,
                        onClick = { onSetTooltipMode(TooltipMode.SHORT) },
                    )
                }
            }
        }

        // 1. Application Name
        AiSparkField(
            label = "Application Name",
            hint = "Used for export folder & headers",
            tooltipShort = "Project title used in subfolder exports and spec headers.",
            tooltipBeginnerTitle = "Application Name",
            tooltipBeginnerText = "Pick a clear short name. PromptForge turns it into your export folder name and embeds it at the top of every blueprint file.",
            value = context.appName,
            placeholder = "e.g., PromptForge",
            multiline = false,
            context = context,
            pendingDiff = pendingDiffs[ExpandableField.APP_NAME],
            isExpanding = expandingField == ExpandableField.APP_NAME.wireName,
            disableSpark = anyExpanding && expandingField != ExpandableField.APP_NAME.wireName,
            onChange = onUpdateAppName,
            onSpark = { onExpandField(ExpandableField.APP_NAME, context.appName) },
            onAcceptDiff = { onAcceptDiff(ExpandableField.APP_NAME) },
            onRevertDiff = { onRevertDiff(ExpandableField.APP_NAME) },
        )

        // 2. Plain-Language App Idea
        AiSparkField(
            label = "App Idea",
            hint = "Plain-language goal",
            tooltipShort = "Describe what your app does in plain language.",
            tooltipBeginnerTitle = "Plain-Language Idea Expansion",
            tooltipBeginnerText = "Write a sentence or two about what you want to build—no jargon needed. Tap the spark button to let Gemini expand it into clear technical requirements.",
            value = context.appIdea,
            placeholder = "Describe your app in everyday language...",
            multiline = true,
            minHeightDp = 86,
            context = context,
            pendingDiff = pendingDiffs[ExpandableField.APP_IDEA],
            isExpanding = expandingField == ExpandableField.APP_IDEA.wireName,
            disableSpark = anyExpanding && expandingField != ExpandableField.APP_IDEA.wireName,
            onChange = onUpdateAppIdea,
            onSpark = { onExpandField(ExpandableField.APP_IDEA, context.appIdea) },
            onAcceptDiff = { onAcceptDiff(ExpandableField.APP_IDEA) },
            onRevertDiff = { onRevertDiff(ExpandableField.APP_IDEA) },
        )

        // 3. 4-Way Target Platform Switcher
        TargetPlatformSwitcherSection(
            selected = context.targetPlatform,
            onSelect = onUpdateTargetPlatform,
        )

        // 4. Language Stack Selector + Pros/Cons Matrix + Suggest Best Fit Spark
        LanguageStackSection(
            primaryLanguage = context.primaryLanguage,
            secondaryLanguage = context.secondaryLanguage,
            context = context,
            isSuggesting = expandingField == ExpandableField.STACK_RECOMMENDATION.wireName,
            disableSpark = anyExpanding && expandingField != ExpandableField.STACK_RECOMMENDATION.wireName,
            pendingSuggestion = pendingDiffs[ExpandableField.STACK_RECOMMENDATION],
            onChangePrimary = onUpdatePrimaryLanguage,
            onChangeSecondary = onUpdateSecondaryLanguage,
            onSuggestBestFit = {
                val secSuffix = context.secondaryLanguage?.let { " + $it" }.orEmpty()
                onExpandField(
                    ExpandableField.STACK_RECOMMENDATION,
                    "${context.primaryLanguage}$secSuffix",
                )
            },
            onAcceptSuggestion = { onAcceptDiff(ExpandableField.STACK_RECOMMENDATION) },
            onRevertSuggestion = { onRevertDiff(ExpandableField.STACK_RECOMMENDATION) },
        )

        // 5. Authentication & Security
        AiSparkField(
            label = "Authentication & Security",
            hint = "OS Vault Rules",
            tooltipShort = "Configures Android Keystore & platform secret encryption rules.",
            tooltipBeginnerTitle = "OS Secret Vault Rules",
            tooltipBeginnerText = "Keeps API keys encrypted inside Android Keystore (or target OS vault) instead of saving plaintext files. Tap the spark button to adapt these rules to your chosen OS and stack.",
            value = context.authSecurity,
            placeholder = "Describe how secrets and user auth should be protected...",
            multiline = true,
            minHeightDp = 90,
            context = context,
            pendingDiff = pendingDiffs[ExpandableField.AUTH_SECURITY],
            isExpanding = expandingField == ExpandableField.AUTH_SECURITY.wireName,
            disableSpark = anyExpanding && expandingField != ExpandableField.AUTH_SECURITY.wireName,
            onChange = onUpdateAuthSecurity,
            onSpark = { onExpandField(ExpandableField.AUTH_SECURITY, context.authSecurity) },
            onAcceptDiff = { onAcceptDiff(ExpandableField.AUTH_SECURITY) },
            onRevertDiff = { onRevertDiff(ExpandableField.AUTH_SECURITY) },
        )

        // 6. Complexity Tier Selector
        ComplexityTierSection(
            selected = context.complexityTier,
            onSelect = onUpdateComplexityTier,
            onOpenTierHelp = onOpenTierHelp,
        )

        // 7. Primary Generate All Blueprints CTA
        InfoTooltip(
            text = "Generate all 4 blueprints + Stitch UI prompts via Gemini.",
            beginnerTitle = "Generate Full Blueprint Suite",
            beginnerText = "Sends your entire Input Deck to Gemini using your Android Keystore API key and generates spec.md, plan.md, tasks.md, AGENTS.md, and Stitch UI prompts.",
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        brush = palette.primaryButtonBrush,
                        alpha = if (isGenerating) 0.55f else 1f,
                    )
                    .border(1.dp, Color(0x5CD8B4FE), RoundedCornerShape(10.dp))
                    .clickable(enabled = !isGenerating, role = Role.Button, onClick = onGenerateAll),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BoltIcon(tint = Color.White, size = 16.dp)
                    Text(
                        text = if (isGenerating) "Generating Blueprints..." else "Generate All Blueprints",
                        color = Color.White,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun TooltipModeSegment(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalPromptForgePalette.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) palette.grapeHover else Color.Transparent)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 4.dp),
    ) {
        Text(
            text = label,
            color = if (selected) palette.darkOnSurface else palette.darkOutline,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun AiSparkIconButton(
    fieldLabel: String,
    context: ProjectContext,
    loading: Boolean,
    disabled: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalPromptForgePalette.current
    val shortPrimary = context.primaryLanguage.substringBefore(" ")
    val enabled = !disabled && !loading

    InfoTooltip(
        text = "AI Auto-Fill $fieldLabel (${context.targetPlatform.label} • $shortPrimary)",
        beginnerTitle = "AI Auto-Fill: $fieldLabel",
        beginnerText = "Uses App Name + Target OS (${context.targetPlatform.label}) + Primary ($shortPrimary) + ${context.complexityTier.label} tier to suggest an improved value with inline Accept / Revert review.",
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(
                    brush = palette.sparkButtonBrush,
                    alpha = if (enabled) 1f else 0.45f,
                )
                .border(
                    1.dp,
                    palette.electricViolet.copy(alpha = if (loading) 0.85f else 0.48f),
                    RoundedCornerShape(8.dp),
                )
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .semantics { contentDescription = "AI Auto-Fill $fieldLabel" },
        ) {
            SparkSolidIcon(
                tint = if (loading) palette.mintStatus else Color(0xFFE9D5FF),
                size = 14.dp,
            )
        }
    }
}

@Composable
private fun AiSparkField(
    label: String,
    hint: String,
    tooltipShort: String,
    tooltipBeginnerTitle: String,
    tooltipBeginnerText: String,
    value: String,
    placeholder: String,
    multiline: Boolean,
    minHeightDp: Int = 44,
    context: ProjectContext,
    pendingDiff: FieldDiff?,
    isExpanding: Boolean,
    disableSpark: Boolean,
    onChange: (String) -> Unit,
    onSpark: () -> Unit,
    onAcceptDiff: () -> Unit,
    onRevertDiff: () -> Unit,
) {
    val palette = LocalPromptForgePalette.current
    val hasDiff = pendingDiff != null
    val borderColor = if (hasDiff) {
        palette.mintStatus.copy(alpha = 0.48f)
    } else {
        palette.subtleBorder
    }

    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = label,
                    color = palette.darkOnSurface,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                HelpInfoButton(
                    label = label,
                    shortText = tooltipShort,
                    beginnerTitle = tooltipBeginnerTitle,
                    beginnerText = tooltipBeginnerText,
                )
            }
            Text(
                text = hint,
                color = palette.darkOutline,
                fontSize = 11.sp,
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = minHeightDp.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(palette.inputGlassBg)
                .border(1.dp, borderColor, RoundedCornerShape(12.dp)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(if (multiline) Alignment.TopStart else Alignment.CenterStart)
                    .padding(start = 13.dp, end = 46.dp, top = 10.dp, bottom = 10.dp),
            ) {
                if (pendingDiff != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.mintStatus.copy(alpha = 0.16f))
                            .border(1.dp, palette.mintStatus.copy(alpha = 0.34f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 7.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = pendingDiff.suggestedValue,
                            color = Color(0xFFECFDF5),
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                        )
                    }
                } else {
                    val fieldState = rememberTextFieldState(initialText = value)
                    val latestValue by rememberUpdatedState(value)
                    val latestOnChange by rememberUpdatedState(onChange)

                    LaunchedEffect(value) {
                        if (fieldState.text.toString() != value) {
                            fieldState.setTextAndPlaceCursorAtEnd(value)
                        }
                    }
                    LaunchedEffect(fieldState) {
                        snapshotFlow { fieldState.text.toString() }.collect { currentText ->
                            if (currentText != latestValue) {
                                latestOnChange(currentText)
                            }
                        }
                    }

                    BasicTextField(
                        state = fieldState,
                        lineLimits = if (multiline) {
                            TextFieldLineLimits.MultiLine(minHeightInLines = 2)
                        } else {
                            TextFieldLineLimits.SingleLine
                        },
                        cursorBrush = SolidColor(palette.electricViolet),
                        textStyle = TextStyle(
                            color = palette.darkOnSurface,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        decorator = { innerTextField ->
                            if (fieldState.text.isEmpty()) {
                                Text(
                                    text = placeholder,
                                    color = palette.darkOutline,
                                    fontSize = 13.sp,
                                )
                            }
                            innerTextField()
                        },
                    )
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 7.dp, end = 8.dp),
            ) {
                AiSparkIconButton(
                    fieldLabel = label,
                    context = context,
                    loading = isExpanding,
                    disabled = disableSpark,
                    onClick = onSpark,
                )
            }
        }

        if (pendingDiff != null) {
            DiffReviewBar(
                diff = pendingDiff,
                onAccept = onAcceptDiff,
                onRevert = onRevertDiff,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DiffReviewBar(
    diff: FieldDiff,
    onAccept: () -> Unit,
    onRevert: () -> Unit,
) {
    val palette = LocalPromptForgePalette.current

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (diff.contextUsed.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                diff.contextUsed.take(4).forEach { tag ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.electricViolet.copy(alpha = 0.12f))
                            .border(1.dp, palette.subtleBorder, RoundedCornerShape(999.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = tag,
                            color = palette.darkPrimary,
                            fontFamily = PromptForgeMonoFamily,
                            fontSize = 10.sp,
                        )
                    }
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                InfoTooltip(text = "Accept Gemini's suggested value") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.mintStatus.copy(alpha = 0.15f))
                            .border(1.dp, palette.mintStatus.copy(alpha = 0.36f), RoundedCornerShape(999.dp))
                            .clickable(role = Role.Button, onClick = onAccept)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        CheckMarkIcon(tint = palette.mintStatus, size = 11.dp)
                        Text(
                            text = "Accept",
                            color = palette.mintStatus,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }

                InfoTooltip(text = "Revert to your previous value") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0x1FF43F5E))
                            .border(1.dp, Color(0x47F43F5E), RoundedCornerShape(999.dp))
                            .clickable(role = Role.Button, onClick = onRevert)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        UndoArrowIcon(tint = palette.roseDanger, size = 11.dp)
                        Text(
                            text = "Revert",
                            color = palette.roseDanger,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = diff.tradeOffs.firstOrNull() ?: diff.rationale ?: "AI suggestion ready",
                color = palette.darkOutline,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }

        if (diff.tradeOffs.size > 1) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                diff.tradeOffs.drop(1).take(2).forEach { note ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(palette.amberWarning),
                        )
                        Text(
                            text = note,
                            color = palette.darkOnSurfaceVariant,
                            fontSize = 11.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TargetPlatformSwitcherSection(
    selected: TargetPlatform,
    onSelect: (TargetPlatform) -> Unit,
) {
    val palette = LocalPromptForgePalette.current
    val activeDelta = StackMetadata.PLATFORM_DELTAS.getValue(selected)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Target Platform",
            color = palette.darkOnSurfaceVariant,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xD90C0918))
                .border(1.dp, palette.subtleBorder, RoundedCornerShape(12.dp))
                .padding(5.dp),
        ) {
            TargetPlatform.entries.forEach { platform ->
                val active = platform == selected
                val meta = StackMetadata.PLATFORM_DELTAS.getValue(platform)
                Box(modifier = Modifier.weight(1f)) {
                    InfoTooltip(
                        text = "${meta.title}: ${meta.deltas}",
                        beginnerTitle = meta.title,
                        beginnerText = "${meta.deltas}\n${meta.beginnerNote}",
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .then(
                                    if (active) {
                                        Modifier
                                            .background(palette.primaryButtonBrush)
                                            .border(1.dp, Color(0x73D8B4FE), RoundedCornerShape(8.dp))
                                    } else {
                                        Modifier.background(Color.Transparent)
                                    },
                                )
                                .clickable(role = Role.RadioButton) { onSelect(platform) }
                                .padding(horizontal = 4.dp),
                        ) {
                            PlatformGlyphIcon(
                                platform = platform,
                                tint = if (active) Color.White else palette.darkOnSurfaceVariant,
                                size = 13.dp,
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = platform.label,
                                color = if (active) Color.White else palette.darkOnSurfaceVariant,
                                fontSize = 11.5.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // Active Platform Deltas + Mint Micro-Hint
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.mintStatus.copy(alpha = 0.09f))
                    .border(1.dp, palette.mintStatus.copy(alpha = 0.24f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 11.dp, vertical = 4.dp),
            ) {
                SparkSolidIcon(tint = palette.mintStatus, size = 11.dp)
                Text(
                    text = "${activeDelta.deltas} • Auto-adapts rules",
                    color = palette.mintStatus,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun LanguageStackSection(
    primaryLanguage: String,
    secondaryLanguage: String?,
    context: ProjectContext,
    isSuggesting: Boolean,
    disableSpark: Boolean,
    pendingSuggestion: FieldDiff?,
    onChangePrimary: (String) -> Unit,
    onChangeSecondary: (String?) -> Unit,
    onSuggestBestFit: () -> Unit,
    onAcceptSuggestion: () -> Unit,
    onRevertSuggestion: () -> Unit,
) {
    val palette = LocalPromptForgePalette.current
    val primaryOpt = StackMetadata.findLanguageOption(primaryLanguage)
    val secondaryOpt = StackMetadata.findLanguageOption(secondaryLanguage)
    val tradeOffs = StackMetadata.getStackTradeOffs(primaryLanguage, secondaryLanguage)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            LanguageDropdownSelector(
                label = "Primary Language",
                selected = primaryOpt,
                options = StackMetadata.LANGUAGE_OPTIONS,
                onSelect = { onChangePrimary(it.name) },
                modifier = Modifier.weight(1f),
            )
            LanguageDropdownSelector(
                label = "Secondary Language",
                selected = secondaryOpt,
                options = StackMetadata.SECONDARY_LANGUAGE_OPTIONS,
                onSelect = { opt ->
                    onChangeSecondary(if (opt.name == "None") null else opt.name)
                },
                modifier = Modifier.weight(1f),
            )
        }

        // Stack Trade-Offs Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(palette.cardGlassBg)
                .border(1.dp, palette.subtleBorder, RoundedCornerShape(12.dp)),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.electricViolet.copy(alpha = 0.06f))
                    .padding(horizontal = 13.dp, vertical = 9.dp),
            ) {
                Text(
                    text = "Stack Trade-Offs",
                    color = palette.darkOnSurface,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )

                InfoTooltip(
                    text = "Ask Gemini for the best stack for ${context.targetPlatform.label}.",
                    beginnerTitle = "AI Stack Recommendation",
                    beginnerText = "Uses your App Name, Idea, and Target OS (${context.targetPlatform.label}) to recommend the best-fitting Primary and Secondary languages.",
                ) {
                    val enabled = !isSuggesting && !disableSpark
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                brush = palette.sparkButtonBrush,
                                alpha = if (enabled) 1f else 0.5f,
                            )
                            .border(1.dp, palette.electricViolet.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                            .clickable(enabled = enabled, role = Role.Button, onClick = onSuggestBestFit)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        SparkSolidIcon(tint = palette.darkPrimary, size = 11.dp)
                        Text(
                            text = if (isSuggesting) "Analyzing..." else "Suggest Best Fit",
                            color = palette.darkOnSurface,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }

            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(palette.subtleBorder),
            )

            // Two-column Pros & Cons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .padding(13.dp),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp),
                ) {
                    Text(
                        text = "PROS",
                        color = palette.mintStatus,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.6.sp,
                    )
                    tradeOffs.pros.forEach { pro ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(palette.mintStatus),
                            )
                            Text(
                                text = pro,
                                color = palette.darkOnSurfaceVariant,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(palette.subtleBorder),
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 10.dp),
                ) {
                    Text(
                        text = "CONS",
                        color = palette.amberWarning,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.6.sp,
                    )
                    tradeOffs.cons.forEach { con ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(palette.amberWarning),
                            )
                            Text(
                                text = con,
                                color = palette.darkOnSurfaceVariant,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                            )
                        }
                    }
                }
            }

            if (pendingSuggestion != null) {
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(palette.mintStatus.copy(alpha = 0.30f)),
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.mintStatus.copy(alpha = 0.08f))
                        .padding(13.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.mintStatus.copy(alpha = 0.16f))
                            .border(1.dp, palette.mintStatus.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 7.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = pendingSuggestion.suggestedValue,
                            color = Color(0xFFECFDF5),
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                        )
                    }
                    DiffReviewBar(
                        diff = pendingSuggestion,
                        onAccept = onAcceptSuggestion,
                        onRevert = onRevertSuggestion,
                    )
                }
            }
        }
    }
}

@Composable
private fun LanguageDropdownSelector(
    label: String,
    selected: LanguageOption,
    options: List<LanguageOption>,
    onSelect: (LanguageOption) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPromptForgePalette.current
    var expanded by remember { mutableStateOf(false) }

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                color = palette.darkOnSurfaceVariant,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
            )
            HelpInfoButton(
                label = label,
                shortText = selected.shortDesc,
                beginnerTitle = "$label: ${selected.name}",
                beginnerText = selected.beginnerDesc,
            )
        }

        Box {
            InfoTooltip(
                text = "${selected.name}: ${selected.shortDesc}",
                beginnerTitle = "$label: ${selected.name}",
                beginnerText = selected.beginnerDesc,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Color(0xCC0C0918))
                        .border(1.dp, palette.subtleBorder, RoundedCornerShape(9.dp))
                        .clickable(role = Role.DropdownList) { expanded = true }
                        .padding(horizontal = 10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        LanguageBadgePill(option = selected)
                        Text(
                            text = selected.name,
                            color = palette.darkOnSurface,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = "▾",
                        color = palette.darkOutline,
                        fontSize = 12.sp,
                    )
                }
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                containerColor = palette.darkSurfaceContainer,
            ) {
                options.forEach { opt ->
                    DropdownMenuItem(
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                LanguageBadgePill(option = opt)
                                Column {
                                    Text(
                                        text = opt.name,
                                        color = palette.darkOnSurface,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Text(
                                        text = opt.shortDesc,
                                        color = palette.darkOutline,
                                        fontSize = 10.5.sp,
                                    )
                                }
                            }
                        },
                        onClick = {
                            expanded = false
                            onSelect(opt)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun LanguageBadgePill(option: LanguageOption) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(Color(option.badgeBgHex))
            .border(1.dp, Color(option.badgeBorderHex), RoundedCornerShape(5.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(
            text = option.badge,
            color = Color(option.badgeTextHex),
            fontFamily = PromptForgeMonoFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun ComplexityTierSection(
    selected: ComplexityTier,
    onSelect: (ComplexityTier) -> Unit,
    onOpenTierHelp: () -> Unit,
) {
    val palette = LocalPromptForgePalette.current

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                text = "Complexity Tier",
                color = palette.darkOnSurfaceVariant,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
            HelpInfoButton(
                label = "Compare complexity tiers",
                shortText = "Compare Simple, Balanced, and Pro tiers",
                beginnerTitle = "Complexity Tiers",
                beginnerText = "Tap to compare how much architectural depth Gemini writes into your blueprints.",
                onClickOverride = onOpenTierHelp,
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            StackMetadata.TIER_OPTIONS.forEach { info ->
                val active = selected == info.tier
                Box(modifier = Modifier.weight(1f)) {
                    InfoTooltip(
                        text = info.shortTip,
                        beginnerTitle = "${info.tier.label} Complexity",
                        beginnerText = info.beginnerTip,
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (active) palette.darkSurfaceContainer else palette.darkSurfaceLow,
                                )
                                .border(
                                    1.dp,
                                    if (active) palette.electricViolet else palette.darkOutlineVariant,
                                    RoundedCornerShape(10.dp),
                                )
                                .clickable(role = Role.RadioButton) { onSelect(info.tier) }
                                .padding(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = info.tier.label,
                                    color = palette.darkOnSurface,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                if (active) {
                                    Text(
                                        text = "Active",
                                        color = palette.mintStatus,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                            Text(
                                text = info.description,
                                color = palette.darkOnSurfaceVariant,
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                            )
                        }
                    }
                }
            }
        }
    }
}
