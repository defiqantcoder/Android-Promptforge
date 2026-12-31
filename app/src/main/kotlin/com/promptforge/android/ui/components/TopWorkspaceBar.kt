package com.promptforge.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.promptforge.android.domain.AiProvider
import com.promptforge.android.domain.TooltipMode
import com.promptforge.android.ui.theme.LocalPromptForgePalette
import com.promptforge.android.ui.theme.PromptForgeMonoFamily

data class TopBarCallbacks(
    val onNewIdea: () -> Unit,
    val onPickWorkspaceFolder: () -> Unit,
    val onOpenExportModal: () -> Unit,
    val onQuickExportZip: () -> Unit,
    val onImportStitchZip: () -> Unit,
    val onOpenDraftsModal: () -> Unit,
    val onUndo: () -> Unit,
    val onRedo: () -> Unit,
    val onFormatVariables: () -> Unit,
    val onGenerateAll: () -> Unit,
    val onRegenerateActiveTab: () -> Unit,
    val onToggleCompare: () -> Unit,
    val onCopyActiveMarkdown: () -> Unit,
    val onCopyStitchPrompt: () -> Unit,
    val onToggleRawMarkdown: () -> Unit,
    val onToggleSplitOutput: () -> Unit,
    val onToggleTooltipMode: () -> Unit,
    val onOpenSettings: () -> Unit,
    val onOpenWorkflowHelp: () -> Unit,
)

@Composable
fun TopWorkspaceBar(
    hasApiKey: Boolean,
    aiProvider: AiProvider = AiProvider.GEMINI,
    workspaceName: String,
    draftCount: Int,
    canUndo: Boolean,
    canRedo: Boolean,
    isRawMarkdown: Boolean,
    isSplitOutput: Boolean,
    isCompareMode: Boolean,
    isWideScreen: Boolean,
    tooltipMode: TooltipMode,
    callbacks: TopBarCallbacks,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPromptForgePalette.current
    var menuOpen by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.headerGlowBrush)
            .statusBarsPadding(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 12.dp),
        ) {
            // Left: Brand Spark + Workspace Pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                BrandSparkIcon(size = 20.dp)
                Text(
                    text = "PromptForge",
                    color = palette.darkOnSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )

                InfoTooltip(
                    text = "Select default blueprint export folder",
                    beginnerTitle = "Workspace Output Folder",
                    beginnerText = "Tap to choose an Android folder where PromptForge writes spec.md, plan.md, tasks.md, AGENTS.md, and design.md.",
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .widthIn(max = 155.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .border(1.dp, palette.subtleBorder, RoundedCornerShape(999.dp))
                            .clickable(role = Role.Button, onClick = callbacks.onPickWorkspaceFolder)
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                    ) {
                        FolderSimpleIcon(tint = palette.darkPrimary, size = 12.dp)
                        Text(
                            text = workspaceName,
                            color = palette.darkOnSurfaceVariant,
                            fontFamily = PromptForgeMonoFamily,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Right: Undo/Redo, API Vault Status Pill, Settings, Overflow Menu
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                InfoTooltip(
                    text = "Undo last workspace or blueprint edit",
                    beginnerTitle = "Undo",
                    beginnerText = "Steps back through your last 20 Input Deck or Markdown blueprint changes.",
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .clickable(enabled = canUndo, role = Role.Button, onClick = callbacks.onUndo)
                            .semantics { contentDescription = "Undo" },
                    ) {
                        UndoArrowIcon(
                            tint = if (canUndo) palette.darkOnSurfaceVariant else palette.darkOutline.copy(alpha = 0.35f),
                            size = 15.dp,
                        )
                    }
                }

                InfoTooltip(
                    text = "Redo previously undone edit",
                    beginnerTitle = "Redo",
                    beginnerText = "Restores a change you just undid.",
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .clickable(enabled = canRedo, role = Role.Button, onClick = callbacks.onRedo)
                            .semantics { contentDescription = "Redo" },
                    ) {
                        RedoArrowIcon(
                            tint = if (canRedo) palette.darkOnSurfaceVariant else palette.darkOutline.copy(alpha = 0.35f),
                            size = 15.dp,
                        )
                    }
                }

                val isPocketPal = aiProvider == AiProvider.POCKETPAL
                val isReady = isPocketPal || hasApiKey
                InfoTooltip(
                    text = when {
                        isPocketPal -> "Using local PocketPal AI server"
                        hasApiKey -> "Gemini API Key Connected (Android Keystore)"
                        else -> "No Gemini API key stored — tap to configure"
                    },
                    beginnerTitle = if (isPocketPal) "PocketPal AI (On-Device)" else "Android Keystore API Vault",
                    beginnerText = when {
                        isPocketPal -> "Requests are sent to your local PocketPal AI server instead of Gemini. Tap to configure URL, model, or switch providers."
                        hasApiKey -> "Your Gemini API key is encrypted inside Android Keystore. Tap to replace it or switch to PocketPal AI."
                        else -> "Tap to save your Gemini API key in Android Keystore or switch to local PocketPal AI."
                    },
                ) {
                    val statusColor = if (isReady) palette.mintStatus else palette.amberWarning
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(statusColor.copy(alpha = 0.10f))
                            .border(1.dp, statusColor.copy(alpha = 0.28f), RoundedCornerShape(999.dp))
                            .clickable(role = Role.Button, onClick = callbacks.onOpenSettings)
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(statusColor),
                        )
                        Text(
                            text = when {
                                isPocketPal -> "PocketPal"
                                hasApiKey -> "API"
                                else -> "API Key"
                            },
                            color = if (isReady) palette.darkOnSurface else palette.amberWarning,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }

                InfoTooltip(
                    text = "Settings, Themes & API Key Vault",
                    beginnerTitle = "Settings",
                    beginnerText = "Switch between Purple Glass, Obsidian Mint, and Midnight themes, toggle Glass Blur, or manage your Android Keystore API key.",
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .clickable(role = Role.Button, onClick = callbacks.onOpenSettings)
                            .semantics { contentDescription = "Settings" },
                    ) {
                        SettingsGearIcon(tint = palette.darkOnSurfaceVariant, size = 16.dp)
                    }
                }

                Box {
                    InfoTooltip(
                        text = "File, Blueprints & View actions",
                        beginnerTitle = "Workstation Menu",
                        beginnerText = "Access New Idea, Local Drafts (up to 20), Stitch .zip Import, Export/Save, Version Compare, and Raw Markdown options.",
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .clickable(role = Role.Button) { menuOpen = true }
                                .semantics { contentDescription = "More actions" },
                        ) {
                            Text(
                                text = "⋮",
                                color = palette.darkOnSurface,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                        containerColor = palette.darkSurfaceContainer,
                    ) {
                        MenuRow("New Blueprint Idea") {
                            menuOpen = false
                            callbacks.onNewIdea()
                        }
                        MenuRow("Local Drafts ($draftCount/20)...") {
                            menuOpen = false
                            callbacks.onOpenDraftsModal()
                        }
                        MenuRow("Export & Save Blueprints...") {
                            menuOpen = false
                            callbacks.onOpenExportModal()
                        }
                        MenuRow("Export All as ZIP...") {
                            menuOpen = false
                            callbacks.onQuickExportZip()
                        }
                        MenuRow("Import Stitch .zip...") {
                            menuOpen = false
                            callbacks.onImportStitchZip()
                        }

                        HorizontalDivider(color = palette.subtleBorder)

                        MenuRow("Generate All Blueprints") {
                            menuOpen = false
                            callbacks.onGenerateAll()
                        }
                        MenuRow("Regenerate Active Tab") {
                            menuOpen = false
                            callbacks.onRegenerateActiveTab()
                        }
                        MenuRow(
                            if (isCompareMode) "Exit Version Compare" else "Compare with Previous Version",
                        ) {
                            menuOpen = false
                            callbacks.onToggleCompare()
                        }
                        MenuRow("Format Variables & Trim") {
                            menuOpen = false
                            callbacks.onFormatVariables()
                        }

                        HorizontalDivider(color = palette.subtleBorder)

                        MenuRow(
                            if (isRawMarkdown) "Line-Numbered Preview" else "Raw Markdown Editor",
                        ) {
                            menuOpen = false
                            callbacks.onToggleRawMarkdown()
                        }
                        if (isWideScreen) {
                            MenuRow(
                                if (isSplitOutput) "Focus Blueprint Console" else "Show Split Input Deck",
                            ) {
                                menuOpen = false
                                callbacks.onToggleSplitOutput()
                            }
                        }
                        MenuRow("Copy Active Tab Markdown") {
                            menuOpen = false
                            callbacks.onCopyActiveMarkdown()
                        }
                        MenuRow("Copy Stitch UI Sequence") {
                            menuOpen = false
                            callbacks.onCopyStitchPrompt()
                        }
                        MenuRow(
                            "Tooltips: ${if (tooltipMode == TooltipMode.BEGINNER) "Beginner → Short" else "Short → Beginner"}",
                        ) {
                            menuOpen = false
                            callbacks.onToggleTooltipMode()
                        }
                        MenuRow("Workflow Guide & About") {
                            menuOpen = false
                            callbacks.onOpenWorkflowHelp()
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
    }
}

@Composable
private fun MenuRow(
    title: String,
    onClick: () -> Unit,
) {
    val palette = LocalPromptForgePalette.current
    DropdownMenuItem(
        text = {
            Text(
                text = title,
                color = palette.darkOnSurface,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
        },
        onClick = onClick,
    )
}

@Composable
fun StatusBannerBar(
    text: String,
    isError: Boolean,
    onDismiss: () -> Unit,
) {
    val palette = LocalPromptForgePalette.current
    val bgColor = if (isError) palette.darkErrorContainer.copy(alpha = 0.36f) else palette.grapeHover
    val borderColor = if (isError) palette.darkErrorContainer else palette.darkOutlineVariant
    val textColor = if (isError) palette.darkError else palette.mintStatus

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .background(bgColor)
            .padding(horizontal = 14.dp, vertical = 7.dp),
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 12.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(10.dp))
        InfoTooltip(text = "Dismiss status banner") {
            Text(
                text = "Dismiss",
                color = textColor,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .clickable(role = Role.Button, onClick = onDismiss)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
            )
        }
    }
    Spacer(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(borderColor),
    )
}
