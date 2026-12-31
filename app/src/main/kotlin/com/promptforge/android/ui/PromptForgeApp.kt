package com.promptforge.android.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.promptforge.android.data.BlueprintExporter
import com.promptforge.android.data.DraftStore
import com.promptforge.android.domain.AiProvider
import com.promptforge.android.domain.BlueprintTab
import com.promptforge.android.domain.ComplexityTier
import com.promptforge.android.domain.EnhanceSelectionTarget
import com.promptforge.android.domain.ExpandableField
import com.promptforge.android.domain.MobileWorkspacePane
import com.promptforge.android.domain.SaveBlueprintsResult
import com.promptforge.android.domain.SavedProjectDraft
import com.promptforge.android.domain.TargetPlatform
import com.promptforge.android.domain.ThemePreset
import com.promptforge.android.domain.TooltipMode
import com.promptforge.android.ui.components.BlueprintConsolePane
import com.promptforge.android.ui.components.ComplexityTierDialog
import com.promptforge.android.ui.components.ExportBlueprintsDialog
import com.promptforge.android.ui.components.InfoTooltip
import com.promptforge.android.ui.components.InputDeckPane
import com.promptforge.android.ui.components.OnboardingDialog
import com.promptforge.android.ui.components.RecentDraftsDialog
import com.promptforge.android.ui.components.SettingsDialog
import com.promptforge.android.ui.components.SparkSolidIcon
import com.promptforge.android.ui.components.StatusBannerBar
import com.promptforge.android.ui.components.StitchStudioPane
import com.promptforge.android.ui.components.TopBarCallbacks
import com.promptforge.android.ui.components.TopWorkspaceBar
import com.promptforge.android.ui.components.WorkflowHelpDialog
import com.promptforge.android.ui.theme.LocalPromptForgePalette
import com.promptforge.android.ui.theme.PromptForgeTheme

@Composable
fun PromptForgeApp(
    viewModel: PromptForgeViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var pendingZipFileSelection by remember { mutableStateOf<List<String>?>(null) }

    val stitchZipPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.importStitchZip(uri)
        }
    }

    val folderTreePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { treeUri ->
        if (treeUri != null) {
            viewModel.onOutputFolderSelected(treeUri)
        }
    }

    val zipSaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip"),
    ) { destUri ->
        val selected = pendingZipFileSelection
        pendingZipFileSelection = null
        if (destUri != null) {
            viewModel.exportBlueprintsZip(destUri, selected)
        }
    }

    fun copyToClipboard(text: String, label: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
            viewModel.notify("Copied $label to clipboard.")
        } else {
            viewModel.notify("Could not access clipboard.", BannerKind.ERROR)
        }
    }

    fun launchZipExport(selectedFiles: List<String>?) {
        pendingZipFileSelection = selectedFiles
        val slug = DraftStore.sanitizeFolderName(state.context.appName)
        zipSaveLauncher.launch("$slug-blueprints.zip")
    }

    fun launchStitchZipImport() {
        stitchZipPicker.launch(
            arrayOf(
                "application/zip",
                "application/x-zip-compressed",
                "application/octet-stream",
            ),
        )
    }

    PromptForgeTheme(
        themePreset = state.themePreset,
        glassBlurEnabled = state.glassBlurEnabled,
        tooltipMode = state.tooltipMode,
    ) {
        PromptForgeWorkstationContent(
            state = state,
            onCopyText = ::copyToClipboard,
            onShareText = { title, body -> BlueprintExporter.shareText(context, title, body) },
            onPickWorkspaceFolder = { folderTreePicker.launch(null) },
            onPickStitchZip = ::launchStitchZipImport,
            onLaunchZipExport = ::launchZipExport,
            onSelectMobilePane = viewModel::selectMobilePane,
            onSelectTab = viewModel::selectTab,
            onSetTooltipMode = viewModel::setTooltipMode,
            onToggleTooltipMode = viewModel::toggleTooltipMode,
            onUpdateAppName = viewModel::updateAppName,
            onUpdateAppIdea = viewModel::updateAppIdea,
            onUpdateTargetPlatform = viewModel::updateTargetPlatform,
            onUpdatePrimaryLanguage = viewModel::updatePrimaryLanguage,
            onUpdateSecondaryLanguage = viewModel::updateSecondaryLanguage,
            onUpdateAuthSecurity = viewModel::updateAuthSecurity,
            onUpdateComplexityTier = viewModel::updateComplexityTier,
            onExpandField = viewModel::expandField,
            onAcceptDiff = viewModel::acceptDiff,
            onRevertDiff = viewModel::revertDiff,
            onEditMarkdown = viewModel::editMarkdown,
            onGenerateAll = viewModel::generateAll,
            onEnhanceSection = viewModel::enhanceActiveTabSection,
            onUpdateStitchCustomDescription = viewModel::updateStitchCustomDescription,
            onFleshOutStitchDescription = viewModel::fleshOutStitchDescription,
            onEnhanceStitchPrompts = viewModel::enhanceStitchPrompts,
            onToggleRawMarkdown = viewModel::toggleRawMarkdown,
            onToggleSplitOutput = viewModel::toggleSplitOutput,
            onToggleCompare = viewModel::toggleCompareMode,
            onUndo = viewModel::undo,
            onRedo = viewModel::redo,
            onFormatVariables = viewModel::formatVariables,
            onResetWorkspace = viewModel::resetWorkspace,
            onDismissBanner = viewModel::dismissBanner,
            onSetSettingsOpen = viewModel::setSettingsOpen,
            onSetTierHelpOpen = viewModel::setTierHelpOpen,
            onSetExportModalOpen = viewModel::setExportModalOpen,
            onSetDraftsModalOpen = viewModel::setDraftsModalOpen,
            onSetWorkflowHelpOpen = viewModel::setWorkflowHelpOpen,
            onDismissOnboarding = viewModel::dismissOnboarding,
            onChangeTheme = viewModel::setThemePreset,
            onToggleGlassBlur = viewModel::toggleGlassBlur,
            onSetAiProvider = viewModel::setAiProvider,
            onSaveApiKey = viewModel::saveApiKey,
            onRemoveApiKey = viewModel::removeApiKey,
            onSavePocketPalConfig = viewModel::savePocketPalConfig,
            onRemovePocketPalToken = viewModel::removePocketPalToken,
            onTestPocketPalConnection = viewModel::testPocketPalConnection,
            onSaveToFolder = viewModel::saveBlueprintsToFolder,
            onLoadDraft = viewModel::loadDraft,
            onDeleteDraft = viewModel::deleteDraft,
        )
    }
}

@Composable
fun PromptForgeWorkstationContent(
    state: PromptForgeUiState,
    onCopyText: (String, String) -> Unit,
    onShareText: (String, String) -> Unit,
    onPickWorkspaceFolder: () -> Unit,
    onPickStitchZip: () -> Unit,
    onLaunchZipExport: (List<String>?) -> Unit,
    onSelectMobilePane: (MobileWorkspacePane) -> Unit,
    onSelectTab: (BlueprintTab) -> Unit,
    onSetTooltipMode: (TooltipMode) -> Unit,
    onToggleTooltipMode: () -> Unit,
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
    onEditMarkdown: (BlueprintTab, String) -> Unit,
    onGenerateAll: () -> Unit,
    onEnhanceSection: (EnhanceSelectionTarget) -> Unit,
    onUpdateStitchCustomDescription: (String) -> Unit = {},
    onFleshOutStitchDescription: () -> Unit = {},
    onEnhanceStitchPrompts: () -> Unit = {},
    onToggleRawMarkdown: () -> Unit,
    onToggleSplitOutput: () -> Unit,
    onToggleCompare: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onFormatVariables: () -> Unit,
    onResetWorkspace: () -> Unit,
    onDismissBanner: () -> Unit,
    onSetSettingsOpen: (Boolean) -> Unit,
    onSetTierHelpOpen: (Boolean) -> Unit,
    onSetExportModalOpen: (Boolean) -> Unit,
    onSetDraftsModalOpen: (Boolean) -> Unit,
    onSetWorkflowHelpOpen: (Boolean) -> Unit,
    onDismissOnboarding: () -> Unit,
    onChangeTheme: (ThemePreset) -> Unit,
    onToggleGlassBlur: () -> Unit,
    onSetAiProvider: (AiProvider) -> Unit = {},
    onSaveApiKey: (String, (Result<Unit>) -> Unit) -> Unit,
    onRemoveApiKey: ((Result<Unit>) -> Unit) -> Unit,
    onSavePocketPalConfig: (String, String, String?, (Result<Unit>) -> Unit) -> Unit = { _, _, _, _ -> },
    onRemovePocketPalToken: ((Result<Unit>) -> Unit) -> Unit = {},
    onTestPocketPalConnection: (String, (Result<String>) -> Unit) -> Unit = { _, _ -> },
    onSaveToFolder: (List<String>, Boolean, Boolean, (Result<SaveBlueprintsResult>) -> Unit) -> Unit,
    onLoadDraft: (SavedProjectDraft) -> Unit,
    onDeleteDraft: (String) -> Unit,
) {
    val palette = LocalPromptForgePalette.current

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.darkBackground)
            .imePadding(),
    ) {
        val isWideScreen = maxWidth >= 840.dp

        val topBarCallbacks = TopBarCallbacks(
            onNewIdea = onResetWorkspace,
            onPickWorkspaceFolder = onPickWorkspaceFolder,
            onOpenExportModal = { onSetExportModalOpen(true) },
            onQuickExportZip = { onLaunchZipExport(null) },
            onImportStitchZip = onPickStitchZip,
            onOpenDraftsModal = { onSetDraftsModalOpen(true) },
            onUndo = onUndo,
            onRedo = onRedo,
            onFormatVariables = onFormatVariables,
            onGenerateAll = onGenerateAll,
            onRegenerateActiveTab = { onEnhanceSection(EnhanceSelectionTarget("")) },
            onToggleCompare = onToggleCompare,
            onCopyActiveMarkdown = {
                val tab = state.activeTab
                onCopyText(state.blueprints.getMarkdownForTab(tab), tab.fileName)
            },
            onCopyStitchPrompt = {
                val combined = (listOf(state.blueprints.stitchGlobalPrompt) + state.blueprints.stitchScreenPrompts)
                    .joinToString("\n\n---\n\n")
                onCopyText(combined, "Stitch UI prompts")
            },
            onToggleRawMarkdown = onToggleRawMarkdown,
            onToggleSplitOutput = onToggleSplitOutput,
            onToggleTooltipMode = onToggleTooltipMode,
            onOpenSettings = { onSetSettingsOpen(true) },
            onOpenWorkflowHelp = { onSetWorkflowHelpOpen(true) },
        )

        Column(modifier = Modifier.fillMaxSize()) {
            TopWorkspaceBar(
                hasApiKey = state.keyConnected,
                aiProvider = state.aiProvider,
                workspaceName = state.workspaceDisplayName,
                draftCount = state.savedDrafts.size,
                canUndo = state.canUndo,
                canRedo = state.canRedo,
                isRawMarkdown = state.isRawMarkdown,
                isSplitOutput = state.isSplitOutput,
                isCompareMode = state.isCompareMode,
                isWideScreen = isWideScreen,
                tooltipMode = state.tooltipMode,
                callbacks = topBarCallbacks,
            )

            state.banner?.let { banner ->
                StatusBannerBar(
                    text = banner.text,
                    isError = banner.kind == BannerKind.ERROR,
                    onDismiss = onDismissBanner,
                )
            }

            if (isWideScreen) {
                // Split-Pane Tablet / Foldable / Landscape Workstation
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                ) {
                    if (state.isSplitOutput) {
                        InputDeckPane(
                            context = state.context,
                            pendingDiffs = state.pendingDiffs,
                            isGenerating = state.isGenerating,
                            expandingField = state.expandingField,
                            tooltipMode = state.tooltipMode,
                            onSetTooltipMode = onSetTooltipMode,
                            onUpdateAppName = onUpdateAppName,
                            onUpdateAppIdea = onUpdateAppIdea,
                            onUpdateTargetPlatform = onUpdateTargetPlatform,
                            onUpdatePrimaryLanguage = onUpdatePrimaryLanguage,
                            onUpdateSecondaryLanguage = onUpdateSecondaryLanguage,
                            onUpdateAuthSecurity = onUpdateAuthSecurity,
                            onUpdateComplexityTier = onUpdateComplexityTier,
                            onExpandField = onExpandField,
                            onAcceptDiff = onAcceptDiff,
                            onRevertDiff = onRevertDiff,
                            onOpenTierHelp = { onSetTierHelpOpen(true) },
                            onGenerateAll = onGenerateAll,
                            modifier = Modifier
                                .weight(5f)
                                .fillMaxHeight(),
                        )

                        Spacer(
                            modifier = Modifier
                                .width(1.dp)
                                .fillMaxHeight()
                                .background(palette.darkOutlineVariant),
                        )
                    }

                    BlueprintConsolePane(
                        activeTab = state.activeTab,
                        blueprints = state.blueprints,
                        previousBlueprints = state.previousBlueprints,
                        context = state.context,
                        stitchSummary = state.stitchSummary,
                        isGenerating = state.isGenerating,
                        isEnhancing = state.expandingField != null,
                        isParsingZip = state.isParsingZip,
                        isRawMarkdown = state.isRawMarkdown,
                        isCompareMode = state.isCompareMode,
                        showStitchTab = true,
                        stitchCustomDescription = state.stitchCustomDescription,
                        isEnhancingStitch = state.isEnhancingStitch,
                        isFleshingOutStitchDescription = state.isFleshingOutStitchDescription,
                        onUpdateStitchCustomDescription = onUpdateStitchCustomDescription,
                        onFleshOutStitchDescription = onFleshOutStitchDescription,
                        onEnhanceStitchPrompts = onEnhanceStitchPrompts,
                        onSelectTab = onSelectTab,
                        onEditMarkdown = onEditMarkdown,
                        onRegenerateAll = onGenerateAll,
                        onEnhanceSection = onEnhanceSection,
                        onToggleRawMarkdown = onToggleRawMarkdown,
                        onToggleCompare = onToggleCompare,
                        onCopyMarkdown = onCopyText,
                        onShareMarkdown = onShareText,
                        onOpenExportModal = { onSetExportModalOpen(true) },
                        onPickStitchZip = onPickStitchZip,
                        modifier = Modifier
                            .weight(if (state.isSplitOutput) 7f else 12f)
                            .fillMaxHeight(),
                    )
                }
            } else {
                // Compact Phone Workstation + Purple Glass Bottom Navigation Bar
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    when (state.mobilePane) {
                        MobileWorkspacePane.INPUT_DECK -> {
                            InputDeckPane(
                                context = state.context,
                                pendingDiffs = state.pendingDiffs,
                                isGenerating = state.isGenerating,
                                expandingField = state.expandingField,
                                tooltipMode = state.tooltipMode,
                                onSetTooltipMode = onSetTooltipMode,
                                onUpdateAppName = onUpdateAppName,
                                onUpdateAppIdea = onUpdateAppIdea,
                                onUpdateTargetPlatform = onUpdateTargetPlatform,
                                onUpdatePrimaryLanguage = onUpdatePrimaryLanguage,
                                onUpdateSecondaryLanguage = onUpdateSecondaryLanguage,
                                onUpdateAuthSecurity = onUpdateAuthSecurity,
                                onUpdateComplexityTier = onUpdateComplexityTier,
                                onExpandField = onExpandField,
                                onAcceptDiff = onAcceptDiff,
                                onRevertDiff = onRevertDiff,
                                onOpenTierHelp = { onSetTierHelpOpen(true) },
                                onGenerateAll = onGenerateAll,
                            )
                        }

                        MobileWorkspacePane.BLUEPRINTS -> {
                            BlueprintConsolePane(
                                activeTab = if (state.activeTab == BlueprintTab.STITCH) BlueprintTab.SPEC else state.activeTab,
                                blueprints = state.blueprints,
                                previousBlueprints = state.previousBlueprints,
                                context = state.context,
                                stitchSummary = state.stitchSummary,
                                isGenerating = state.isGenerating,
                                isEnhancing = state.expandingField != null,
                                isParsingZip = state.isParsingZip,
                                isRawMarkdown = state.isRawMarkdown,
                                isCompareMode = state.isCompareMode,
                                showStitchTab = false,
                                onSelectTab = onSelectTab,
                                onEditMarkdown = onEditMarkdown,
                                onRegenerateAll = onGenerateAll,
                                onEnhanceSection = onEnhanceSection,
                                onToggleRawMarkdown = onToggleRawMarkdown,
                                onToggleCompare = onToggleCompare,
                                onCopyMarkdown = onCopyText,
                                onShareMarkdown = onShareText,
                                onOpenExportModal = { onSetExportModalOpen(true) },
                                onPickStitchZip = onPickStitchZip,
                            )
                        }

                        MobileWorkspacePane.STITCH_STUDIO -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(palette.darkBackground)
                                    .padding(12.dp),
                            ) {
                                StitchStudioPane(
                                    globalPrompt = state.blueprints.stitchGlobalPrompt,
                                    screenPrompts = state.blueprints.stitchScreenPrompts,
                                    customDescription = state.stitchCustomDescription,
                                    importSummary = state.stitchSummary,
                                    isParsingZip = state.isParsingZip,
                                    isEnhancingStitch = state.isEnhancingStitch,
                                    isFleshingOutStitchDescription = state.isFleshingOutStitchDescription,
                                    onUpdateCustomDescription = onUpdateStitchCustomDescription,
                                    onFleshOutCustomDescription = onFleshOutStitchDescription,
                                    onEnhanceStitchPrompts = onEnhanceStitchPrompts,
                                    onPickStitchZip = onPickStitchZip,
                                    onCopyText = onCopyText,
                                    onOpenDesignTab = { onSelectTab(BlueprintTab.DESIGN) },
                                    onOpenTasksTab = { onSelectTab(BlueprintTab.TASKS) },
                                )
                            }
                        }
                    }
                }

                MobileBottomNavBar(
                    selectedPane = state.mobilePane,
                    pendingDiffCount = state.pendingDiffs.size,
                    hasSyncedStitch = state.stitchSummary != null,
                    onSelectPane = onSelectMobilePane,
                )
            }
        }

        // Dialogs & Sheets
        if (state.onboardingOpen) {
            OnboardingDialog(
                hasApiKey = state.keyConnected,
                defaultFolderLabel = state.savedTreeLabel,
                onSaveApiKey = onSaveApiKey,
                onPickFolder = onPickWorkspaceFolder,
                onDismiss = onDismissOnboarding,
            )
        }

        if (state.settingsOpen) {
            SettingsDialog(
                hasApiKey = state.keyConnected,
                aiProvider = state.aiProvider,
                pocketPalBaseUrl = state.pocketPalBaseUrl,
                pocketPalModel = state.pocketPalModel,
                pocketPalTokenConfigured = state.pocketPalTokenConfigured,
                isTestingPocketPal = state.isTestingPocketPal,
                themePreset = state.themePreset,
                glassBlurEnabled = state.glassBlurEnabled,
                tooltipMode = state.tooltipMode,
                onChangeTheme = onChangeTheme,
                onToggleGlassBlur = onToggleGlassBlur,
                onSetTooltipMode = onSetTooltipMode,
                onSetAiProvider = onSetAiProvider,
                onSaveApiKey = onSaveApiKey,
                onRemoveApiKey = onRemoveApiKey,
                onSavePocketPalConfig = onSavePocketPalConfig,
                onRemovePocketPalToken = onRemovePocketPalToken,
                onTestPocketPalConnection = onTestPocketPalConnection,
                onDismiss = { onSetSettingsOpen(false) },
            )
        }

        if (state.tierHelpOpen) {
            ComplexityTierDialog(
                currentTier = state.context.complexityTier,
                onSelectTier = onUpdateComplexityTier,
                onDismiss = { onSetTierHelpOpen(false) },
            )
        }

        if (state.exportModalOpen) {
            ExportBlueprintsDialog(
                appName = state.context.appName,
                bundle = state.blueprints,
                savedFolderLabel = state.savedTreeLabel,
                lastExportResult = state.lastExportResult,
                onBrowseFolder = onPickWorkspaceFolder,
                onSaveToFolder = onSaveToFolder,
                onExportZip = { selectedFiles -> onLaunchZipExport(selectedFiles) },
                onShareCombined = { combined ->
                    onShareText("${state.context.appName} Blueprints", combined)
                },
                onDismiss = { onSetExportModalOpen(false) },
            )
        }

        if (state.draftsModalOpen) {
            RecentDraftsDialog(
                drafts = state.savedDrafts,
                activeDraftId = state.activeDraftId,
                onLoadDraft = onLoadDraft,
                onDeleteDraft = onDeleteDraft,
                onDismiss = { onSetDraftsModalOpen(false) },
            )
        }

        if (state.workflowHelpOpen) {
            WorkflowHelpDialog(onDismiss = { onSetWorkflowHelpOpen(false) })
        }
    }
}

@Composable
private fun MobileBottomNavBar(
    selectedPane: MobileWorkspacePane,
    pendingDiffCount: Int,
    hasSyncedStitch: Boolean,
    onSelectPane: (MobileWorkspacePane) -> Unit,
) {
    val palette = LocalPromptForgePalette.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.darkSurface)
            .navigationBarsPadding(),
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(palette.subtleBorder),
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            MobileWorkspacePane.entries.forEach { pane ->
                val selected = pane == selectedPane
                val tip = when (pane) {
                    MobileWorkspacePane.INPUT_DECK -> "Configure app idea, platform, stack & AI Spark fields"
                    MobileWorkspacePane.BLUEPRINTS -> "View & edit spec.md, plan.md, tasks.md, AGENTS.md & design.md"
                    MobileWorkspacePane.STITCH_STUDIO -> "Bundle Google Stitch prompts & import Stitch .zip archives"
                }

                Box(modifier = Modifier.weight(1f)) {
                    InfoTooltip(text = tip) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) palette.grapeHover else Color.Transparent)
                                .border(
                                    1.dp,
                                    if (selected) palette.electricViolet else Color.Transparent,
                                    RoundedCornerShape(10.dp),
                                )
                                .clickable(role = Role.Tab) { onSelectPane(pane) }
                                .padding(horizontal = 8.dp),
                        ) {
                            if (pane == MobileWorkspacePane.STITCH_STUDIO) {
                                SparkSolidIcon(
                                    tint = if (selected) palette.darkPrimary else palette.darkOnSurfaceVariant,
                                    size = 12.dp,
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                            }
                            Text(
                                text = pane.label,
                                color = if (selected) Color.White else palette.darkOnSurfaceVariant,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1,
                            )

                            if (pane == MobileWorkspacePane.INPUT_DECK && pendingDiffCount > 0) {
                                Spacer(modifier = Modifier.width(5.dp))
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(palette.mintStatus),
                                )
                            } else if (pane == MobileWorkspacePane.STITCH_STUDIO && hasSyncedStitch) {
                                Spacer(modifier = Modifier.width(5.dp))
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
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 892)
@Composable
fun PromptForgePhonePreview() {
    PromptForgeTheme {
        PromptForgeWorkstationContent(
            state = PromptForgeUiState(keyConnected = true, onboardingOpen = false),
            onCopyText = { _, _ -> },
            onShareText = { _, _ -> },
            onPickWorkspaceFolder = {},
            onPickStitchZip = {},
            onLaunchZipExport = {},
            onSelectMobilePane = {},
            onSelectTab = {},
            onSetTooltipMode = {},
            onToggleTooltipMode = {},
            onUpdateAppName = {},
            onUpdateAppIdea = {},
            onUpdateTargetPlatform = {},
            onUpdatePrimaryLanguage = {},
            onUpdateSecondaryLanguage = {},
            onUpdateAuthSecurity = {},
            onUpdateComplexityTier = {},
            onExpandField = { _, _ -> },
            onAcceptDiff = {},
            onRevertDiff = {},
            onEditMarkdown = { _, _ -> },
            onGenerateAll = {},
            onEnhanceSection = {},
            onToggleRawMarkdown = {},
            onToggleSplitOutput = {},
            onToggleCompare = {},
            onUndo = {},
            onRedo = {},
            onFormatVariables = {},
            onResetWorkspace = {},
            onDismissBanner = {},
            onSetSettingsOpen = {},
            onSetTierHelpOpen = {},
            onSetExportModalOpen = {},
            onSetDraftsModalOpen = {},
            onSetWorkflowHelpOpen = {},
            onDismissOnboarding = {},
            onChangeTheme = {},
            onToggleGlassBlur = {},
            onSaveApiKey = { _, _ -> },
            onRemoveApiKey = {},
            onSaveToFolder = { _, _, _, _ -> },
            onLoadDraft = {},
            onDeleteDraft = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 1080, heightDp = 760)
@Composable
fun PromptForgeTabletPreview() {
    PromptForgeTheme {
        PromptForgeWorkstationContent(
            state = PromptForgeUiState(keyConnected = true, onboardingOpen = false),
            onCopyText = { _, _ -> },
            onShareText = { _, _ -> },
            onPickWorkspaceFolder = {},
            onPickStitchZip = {},
            onLaunchZipExport = {},
            onSelectMobilePane = {},
            onSelectTab = {},
            onSetTooltipMode = {},
            onToggleTooltipMode = {},
            onUpdateAppName = {},
            onUpdateAppIdea = {},
            onUpdateTargetPlatform = {},
            onUpdatePrimaryLanguage = {},
            onUpdateSecondaryLanguage = {},
            onUpdateAuthSecurity = {},
            onUpdateComplexityTier = {},
            onExpandField = { _, _ -> },
            onAcceptDiff = {},
            onRevertDiff = {},
            onEditMarkdown = { _, _ -> },
            onGenerateAll = {},
            onEnhanceSection = {},
            onToggleRawMarkdown = {},
            onToggleSplitOutput = {},
            onToggleCompare = {},
            onUndo = {},
            onRedo = {},
            onFormatVariables = {},
            onResetWorkspace = {},
            onDismissBanner = {},
            onSetSettingsOpen = {},
            onSetTierHelpOpen = {},
            onSetExportModalOpen = {},
            onSetDraftsModalOpen = {},
            onSetWorkflowHelpOpen = {},
            onDismissOnboarding = {},
            onChangeTheme = {},
            onToggleGlassBlur = {},
            onSaveApiKey = { _, _ -> },
            onRemoveApiKey = {},
            onSaveToFolder = { _, _, _, _ -> },
            onLoadDraft = {},
            onDeleteDraft = {},
        )
    }
}
