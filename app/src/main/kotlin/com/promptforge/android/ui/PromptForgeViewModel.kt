package com.promptforge.android.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.promptforge.android.data.AiBlueprintClient
import com.promptforge.android.data.ApiKeyVault
import com.promptforge.android.data.AppPreferences
import com.promptforge.android.data.BlueprintExporter
import com.promptforge.android.data.DraftStore
import com.promptforge.android.data.GeminiClient
import com.promptforge.android.data.PocketPalClient
import com.promptforge.android.data.StitchZipParser
import com.promptforge.android.domain.AiProvider
import com.promptforge.android.domain.BlueprintBundle
import com.promptforge.android.domain.BlueprintTab
import com.promptforge.android.domain.ComplexityTier
import com.promptforge.android.domain.DiffEngine
import com.promptforge.android.domain.EnhanceSelectionTarget
import com.promptforge.android.domain.ExpandFieldRequest
import com.promptforge.android.domain.ExpandableField
import com.promptforge.android.domain.FieldDiff
import com.promptforge.android.domain.MobileWorkspacePane
import com.promptforge.android.domain.ProjectContext
import com.promptforge.android.domain.SaveBlueprintsResult
import com.promptforge.android.domain.SaveDraftInput
import com.promptforge.android.domain.SavedProjectDraft
import com.promptforge.android.domain.StackMetadata
import com.promptforge.android.domain.StitchPromptsRequest
import com.promptforge.android.domain.StitchZipSummary
import com.promptforge.android.domain.TargetPlatform
import com.promptforge.android.domain.ThemePreset
import com.promptforge.android.domain.TooltipMode
import com.promptforge.android.domain.WorkspaceSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class BannerKind { INFO, ERROR }

data class UiBanner(
    val kind: BannerKind,
    val text: String,
    val id: Long = System.currentTimeMillis(),
)

data class PromptForgeUiState(
    val activeDraftId: String = "promptforge",
    val savedDrafts: List<SavedProjectDraft> = emptyList(),
    val draftsHydrated: Boolean = false,
    val context: ProjectContext = StackMetadata.INITIAL_CONTEXT,
    val blueprints: BlueprintBundle = StackMetadata.DEFAULT_BLUEPRINTS,
    val previousBlueprints: BlueprintBundle? = null,
    val stitchSummary: StitchZipSummary? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val activeTab: BlueprintTab = BlueprintTab.SPEC,
    val mobilePane: MobileWorkspacePane = MobileWorkspacePane.INPUT_DECK,
    val isRawMarkdown: Boolean = false,
    val isSplitOutput: Boolean = true,
    val isCompareMode: Boolean = false,
    val savedTreeUri: String? = null,
    val savedTreeLabel: String? = null,
    val keyConnected: Boolean = false,
    val aiProvider: AiProvider = AiProvider.GEMINI,
    val pocketPalBaseUrl: String = PocketPalClient.DEFAULT_BASE_URL,
    val pocketPalModel: String = "",
    val pocketPalTokenConfigured: Boolean = false,
    val isTestingPocketPal: Boolean = false,
    val themePreset: ThemePreset = ThemePreset.PURPLE_GLASS,
    val glassBlurEnabled: Boolean = true,
    val tooltipMode: TooltipMode = TooltipMode.BEGINNER,
    val onboardingOpen: Boolean = false,
    val settingsOpen: Boolean = false,
    val tierHelpOpen: Boolean = false,
    val exportModalOpen: Boolean = false,
    val draftsModalOpen: Boolean = false,
    val workflowHelpOpen: Boolean = false,
    val pendingDiffs: Map<ExpandableField, FieldDiff> = emptyMap(),
    val isGenerating: Boolean = false,
    val isParsingZip: Boolean = false,
    val expandingField: String? = null,
    val stitchCustomDescription: String = "",
    val isEnhancingStitch: Boolean = false,
    val isFleshingOutStitchDescription: Boolean = false,
    val banner: UiBanner? = null,
    val lastExportResult: SaveBlueprintsResult? = null,
    internal val undoStack: List<WorkspaceSnapshot> = emptyList(),
    internal val redoStack: List<WorkspaceSnapshot> = emptyList(),
    internal val userEditedSinceLaunch: Boolean = false,
    internal val folderSelectedSinceLaunch: Boolean = false,
) {
    val workspaceDisplayName: String
        get() = savedTreeLabel
            ?: context.appName.trim().lowercase().replace(Regex("""\s+"""), "-").ifEmpty { "core-agents" }
}

class PromptForgeViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val apiKeyVault = ApiKeyVault(appContext)
    private val geminiClient = GeminiClient(apiKeyVault)
    private val draftStore = DraftStore(appContext)
    private val preferences = AppPreferences(appContext)
    private val pocketPalClient = PocketPalClient(
        baseUrlProvider = { _uiState.value.pocketPalBaseUrl },
        modelProvider = { _uiState.value.pocketPalModel },
        tokenProvider = { apiKeyVault.loadPocketPalToken().getOrNull() },
    )

    private fun activeAiClient(): AiBlueprintClient = when (_uiState.value.aiProvider) {
        AiProvider.GEMINI -> geminiClient
        AiProvider.POCKETPAL -> pocketPalClient
    }

    private fun activeProviderName(): String = _uiState.value.aiProvider.shortLabel

    private var autosaveJob: Job? = null
    private var bannerDismissJob: Job? = null

    private val _uiState = MutableStateFlow(
        PromptForgeUiState(
            aiProvider = preferences.aiProvider,
            pocketPalBaseUrl = preferences.pocketPalBaseUrl,
            pocketPalModel = preferences.pocketPalModel,
            themePreset = preferences.themePreset,
            glassBlurEnabled = preferences.glassBlurEnabled,
            tooltipMode = preferences.tooltipMode,
            onboardingOpen = !preferences.onboarded,
            savedTreeUri = preferences.savedTreeUri,
            savedTreeLabel = preferences.savedTreeLabel,
        ),
    )
    val uiState: StateFlow<PromptForgeUiState> = _uiState.asStateFlow()

    init {
        hydrateVaultAndDrafts()
    }

    private fun hydrateVaultAndDrafts() {
        viewModelScope.launch {
            val (hasKey, hasPocketPalToken) = withContext(Dispatchers.IO) {
                apiKeyVault.hasApiKey() to apiKeyVault.hasPocketPalToken()
            }
            val drafts = draftStore.listDrafts()

            _uiState.update { state ->
                if (drafts.isNotEmpty() && !state.userEditedSinceLaunch) {
                    val latest = drafts.first()
                    state.copy(
                        keyConnected = hasKey,
                        pocketPalTokenConfigured = hasPocketPalToken,
                        savedDrafts = drafts,
                        draftsHydrated = true,
                        activeDraftId = latest.id,
                        context = latest.context,
                        blueprints = latest.blueprints,
                        stitchSummary = latest.stitchSummary,
                        savedTreeLabel = if (state.folderSelectedSinceLaunch) {
                            state.savedTreeLabel
                        } else {
                            latest.outputFolder ?: state.savedTreeLabel
                        },
                    )
                } else {
                    state.copy(
                        keyConnected = hasKey,
                        pocketPalTokenConfigured = hasPocketPalToken,
                        savedDrafts = drafts,
                        draftsHydrated = true,
                    )
                }
            }
        }
    }

    fun notify(text: String, kind: BannerKind = BannerKind.INFO) {
        val nextBanner = UiBanner(kind = kind, text = text)
        _uiState.update { it.copy(banner = nextBanner) }
        bannerDismissJob?.cancel()
        bannerDismissJob = viewModelScope.launch {
            delay(4_500)
            _uiState.update { state ->
                if (state.banner?.id == nextBanner.id) state.copy(banner = null) else state
            }
        }
    }

    fun dismissBanner() {
        bannerDismissJob?.cancel()
        _uiState.update { it.copy(banner = null) }
    }

    private fun pushUndoSnapshot(state: PromptForgeUiState): PromptForgeUiState {
        val snapshot = WorkspaceSnapshot(state.context, state.blueprints)
        val nextUndo = (state.undoStack + snapshot).takeLast(MAX_HISTORY)
        return state.copy(
            undoStack = nextUndo,
            redoStack = emptyList(),
            canUndo = nextUndo.isNotEmpty(),
            canRedo = false,
            userEditedSinceLaunch = true,
        )
    }

    private fun scheduleAutosave() {
        val snapshot = _uiState.value
        if (!snapshot.draftsHydrated || !snapshot.userEditedSinceLaunch) return
        autosaveJob?.cancel()
        autosaveJob = viewModelScope.launch {
            delay(900)
            val latest = _uiState.value
            draftStore.saveDraft(
                SaveDraftInput(
                    id = latest.activeDraftId,
                    outputFolder = latest.savedTreeLabel,
                    context = latest.context,
                    blueprints = latest.blueprints,
                    stitchSummary = latest.stitchSummary,
                ),
            ).onSuccess { updatedDrafts ->
                _uiState.update { it.copy(savedDrafts = updatedDrafts) }
            }
        }
    }

    private fun persistDraftImmediately(
        draftId: String,
        context: ProjectContext,
        blueprints: BlueprintBundle,
        stitchSummary: StitchZipSummary?,
        outputLabel: String?,
    ) {
        autosaveJob?.cancel()
        viewModelScope.launch {
            draftStore.saveDraft(
                SaveDraftInput(
                    id = draftId,
                    outputFolder = outputLabel,
                    context = context,
                    blueprints = blueprints,
                    stitchSummary = stitchSummary,
                ),
            ).onSuccess { updated ->
                _uiState.update { it.copy(savedDrafts = updated) }
            }
        }
    }

    // =========================================================================
    // Appearance & Preferences
    // =========================================================================

    fun setThemePreset(preset: ThemePreset) {
        preferences.themePreset = preset
        _uiState.update { it.copy(themePreset = preset) }
    }

    fun toggleGlassBlur() {
        val next = !_uiState.value.glassBlurEnabled
        preferences.glassBlurEnabled = next
        _uiState.update { it.copy(glassBlurEnabled = next) }
    }

    fun setTooltipMode(mode: TooltipMode) {
        preferences.tooltipMode = mode
        _uiState.update { it.copy(tooltipMode = mode) }
    }

    fun toggleTooltipMode() {
        val next = _uiState.value.tooltipMode.toggled()
        setTooltipMode(next)
        notify("Switched tooltips to ${next.label} mode.")
    }

    fun dismissOnboarding() {
        preferences.onboarded = true
        _uiState.update { it.copy(onboardingOpen = false) }
    }

    fun setSettingsOpen(open: Boolean) = _uiState.update { it.copy(settingsOpen = open) }
    fun setTierHelpOpen(open: Boolean) = _uiState.update { it.copy(tierHelpOpen = open) }
    fun setExportModalOpen(open: Boolean) = _uiState.update {
        it.copy(exportModalOpen = open, lastExportResult = if (open) it.lastExportResult else null)
    }
    fun setDraftsModalOpen(open: Boolean) = _uiState.update { it.copy(draftsModalOpen = open) }
    fun setWorkflowHelpOpen(open: Boolean) = _uiState.update { it.copy(workflowHelpOpen = open) }

    // =========================================================================
    // Android Keystore API Key Vault (Hard Rule #1: never keep raw key in state)
    // =========================================================================

    fun saveApiKey(rawInput: String, onFinished: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { apiKeyVault.setApiKey(rawInput) }
            result.fold(
                onSuccess = {
                    _uiState.update { it.copy(keyConnected = true) }
                    notify("Gemini API key encrypted in Android Keystore.")
                    onFinished(Result.success(Unit))
                },
                onFailure = { err ->
                    onFinished(Result.failure(err))
                },
            )
        }
    }

    fun removeApiKey(onFinished: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { apiKeyVault.deleteApiKey() }
            result.fold(
                onSuccess = {
                    _uiState.update { it.copy(keyConnected = false) }
                    notify("Gemini API key removed from Android Keystore.")
                    onFinished(Result.success(Unit))
                },
                onFailure = { err ->
                    onFinished(Result.failure(err))
                },
            )
        }
    }

    fun setAiProvider(provider: AiProvider) {
        preferences.aiProvider = provider
        _uiState.update { it.copy(aiProvider = provider) }
        notify("Switched AI provider to ${provider.label}.")
    }

    fun savePocketPalConfig(
        rawBaseUrl: String,
        model: String,
        optionalToken: String?,
        onFinished: (Result<Unit>) -> Unit = {},
    ) {
        val normalizedUrl = PocketPalClient.normalizeBaseUrl(rawBaseUrl).getOrElse { err ->
            onFinished(Result.failure(err))
            return
        }
        val cleanModel = model.trim()
        val tokenTrimmed = optionalToken?.trim()

        viewModelScope.launch {
            val tokenResult = if (!tokenTrimmed.isNullOrEmpty()) {
                withContext(Dispatchers.IO) { apiKeyVault.setPocketPalToken(tokenTrimmed) }
            } else {
                Result.success(Unit)
            }
            tokenResult.fold(
                onSuccess = {
                    preferences.pocketPalBaseUrl = normalizedUrl
                    preferences.pocketPalModel = cleanModel
                    _uiState.update { state ->
                        state.copy(
                            pocketPalBaseUrl = normalizedUrl,
                            pocketPalModel = cleanModel,
                            pocketPalTokenConfigured = if (!tokenTrimmed.isNullOrEmpty()) true else state.pocketPalTokenConfigured,
                        )
                    }
                    notify("Saved PocketPal AI local server settings.")
                    onFinished(Result.success(Unit))
                },
                onFailure = { err ->
                    onFinished(Result.failure(err))
                },
            )
        }
    }

    fun removePocketPalToken(onFinished: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { apiKeyVault.deletePocketPalToken() }
            result.fold(
                onSuccess = {
                    _uiState.update { it.copy(pocketPalTokenConfigured = false) }
                    notify("Removed PocketPal AI bearer token from Android Keystore.")
                    onFinished(Result.success(Unit))
                },
                onFailure = { err ->
                    onFinished(Result.failure(err))
                },
            )
        }
    }

    fun testPocketPalConnection(rawBaseUrl: String, onFinished: (Result<String>) -> Unit = {}) {
        if (_uiState.value.isTestingPocketPal) return
        _uiState.update { it.copy(isTestingPocketPal = true) }
        viewModelScope.launch {
            val result = pocketPalClient.testConnection(rawBaseUrl)
            _uiState.update { it.copy(isTestingPocketPal = false) }
            onFinished(result)
        }
    }

    // =========================================================================
    // Workspace Navigation & Context Editing
    // =========================================================================

    fun selectMobilePane(pane: MobileWorkspacePane) {
        _uiState.update { state ->
            val nextTab = when {
                pane == MobileWorkspacePane.STITCH_STUDIO -> BlueprintTab.STITCH
                pane == MobileWorkspacePane.BLUEPRINTS && state.activeTab == BlueprintTab.STITCH -> BlueprintTab.SPEC
                else -> state.activeTab
            }
            state.copy(mobilePane = pane, activeTab = nextTab)
        }
    }

    fun selectTab(tab: BlueprintTab) {
        _uiState.update { state ->
            val nextMobilePane = if (tab == BlueprintTab.STITCH) {
                MobileWorkspacePane.STITCH_STUDIO
            } else {
                MobileWorkspacePane.BLUEPRINTS
            }
            state.copy(activeTab = tab, mobilePane = nextMobilePane)
        }
    }

    fun toggleRawMarkdown() {
        _uiState.update { it.copy(isRawMarkdown = !it.isRawMarkdown) }
    }

    fun toggleSplitOutput() {
        _uiState.update { it.copy(isSplitOutput = !it.isSplitOutput) }
    }

    fun toggleCompareMode() {
        val state = _uiState.value
        if (state.previousBlueprints == null) {
            notify("Generate, enhance, or import a Stitch ZIP first to compare versions.")
            return
        }
        _uiState.update { it.copy(isCompareMode = !it.isCompareMode) }
    }

    fun updateContext(transform: (ProjectContext) -> ProjectContext) {
        _uiState.update { state ->
            val nextCtx = transform(state.context)
            if (nextCtx == state.context) return@update state
            pushUndoSnapshot(state).copy(context = nextCtx)
        }
        scheduleAutosave()
    }

    fun updateAppName(value: String) = updateContext { it.copy(appName = value) }
    fun updateAppIdea(value: String) = updateContext { it.copy(appIdea = value) }
    fun updateTargetPlatform(platform: TargetPlatform) = updateContext { it.copy(targetPlatform = platform) }
    fun updatePrimaryLanguage(language: String) = updateContext { it.copy(primaryLanguage = language) }
    fun updateSecondaryLanguage(language: String?) = updateContext { it.copy(secondaryLanguage = language) }
    fun updateAuthSecurity(value: String) = updateContext { it.copy(authSecurity = value) }
    fun updateComplexityTier(tier: ComplexityTier) = updateContext { it.copy(complexityTier = tier) }

    fun editMarkdown(tab: BlueprintTab, nextContent: String) {
        if (!tab.isMarkdownFile) return
        _uiState.update { state ->
            state.copy(
                blueprints = state.blueprints.withUpdatedTab(tab, nextContent),
                userEditedSinceLaunch = true,
            )
        }
        scheduleAutosave()
    }

    fun undo() {
        var didUndo = false
        _uiState.update { state ->
            val last = state.undoStack.lastOrNull() ?: return@update state
            didUndo = true
            val nextUndo = state.undoStack.dropLast(1)
            val currentSnapshot = WorkspaceSnapshot(state.context, state.blueprints)
            val nextRedo = (state.redoStack + currentSnapshot).takeLast(MAX_HISTORY)
            state.copy(
                context = last.context,
                blueprints = last.blueprints,
                undoStack = nextUndo,
                redoStack = nextRedo,
                canUndo = nextUndo.isNotEmpty(),
                canRedo = nextRedo.isNotEmpty(),
                userEditedSinceLaunch = true,
            )
        }
        if (didUndo) {
            notify("Undid last change.")
            scheduleAutosave()
        }
    }

    fun redo() {
        var didRedo = false
        _uiState.update { state ->
            val next = state.redoStack.lastOrNull() ?: return@update state
            didRedo = true
            val nextRedo = state.redoStack.dropLast(1)
            val currentSnapshot = WorkspaceSnapshot(state.context, state.blueprints)
            val nextUndo = (state.undoStack + currentSnapshot).takeLast(MAX_HISTORY)
            state.copy(
                context = next.context,
                blueprints = next.blueprints,
                undoStack = nextUndo,
                redoStack = nextRedo,
                canUndo = nextUndo.isNotEmpty(),
                canRedo = nextRedo.isNotEmpty(),
                userEditedSinceLaunch = true,
            )
        }
        if (didRedo) {
            notify("Redid change.")
            scheduleAutosave()
        }
    }

    fun formatVariables() {
        val wsRegex = Regex("""\s+""")
        _uiState.update { state ->
            pushUndoSnapshot(state).copy(
                context = state.context.copy(
                    appName = state.context.appName.trim().replace(wsRegex, " "),
                    appIdea = state.context.appIdea.trim().replace(wsRegex, " "),
                    authSecurity = state.context.authSecurity.trim().replace(wsRegex, " "),
                ),
                blueprints = state.blueprints.copy(
                    specMd = state.blueprints.specMd.trim(),
                    planMd = state.blueprints.planMd.trim(),
                    tasksMd = state.blueprints.tasksMd.trim(),
                    agentsMd = state.blueprints.agentsMd.trim(),
                    designMd = state.blueprints.designMd?.trim(),
                ),
            )
        }
        notify("Formatted workspace variables and Markdown whitespace.")
        scheduleAutosave()
    }

    fun resetWorkspace() {
        val freshId = "draft-${System.currentTimeMillis()}"
        _uiState.update { state ->
            pushUndoSnapshot(state).copy(
                activeDraftId = freshId,
                context = StackMetadata.INITIAL_CONTEXT,
                blueprints = StackMetadata.DEFAULT_BLUEPRINTS,
                stitchSummary = null,
                pendingDiffs = emptyMap(),
                isCompareMode = false,
                activeTab = BlueprintTab.SPEC,
                mobilePane = MobileWorkspacePane.INPUT_DECK,
            )
        }
        notify("Started a new blueprint draft (previous draft preserved in history).")
        scheduleAutosave()
    }

    // =========================================================================
    // Gemini AI Generation, Per-Field Spark & Section Enhancement
    // =========================================================================

    fun generateAll() {
        val current = _uiState.value
        if (current.isGenerating) return
        val providerLabel = activeProviderName()
        val client = activeAiClient()
        _uiState.update { it.copy(isGenerating = true, banner = null) }

        viewModelScope.launch {
            val result = client.generateBlueprints(current.context)
            result.fold(
                onSuccess = { generated ->
                    _uiState.update { state ->
                        val nextTasks = state.stitchSummary?.let { summary ->
                            StackMetadata.syncStitchScreensIntoTasks(generated.tasksMd, summary)
                        } ?: generated.tasksMd
                        val merged = generated.copy(
                            tasksMd = nextTasks,
                            designMd = generated.designMd ?: state.blueprints.designMd,
                        )
                        val nextTab = if (state.activeTab == BlueprintTab.STITCH) BlueprintTab.SPEC else state.activeTab
                        pushUndoSnapshot(state).copy(
                            isGenerating = false,
                            previousBlueprints = state.blueprints,
                            blueprints = merged,
                            activeTab = nextTab,
                            mobilePane = MobileWorkspacePane.BLUEPRINTS,
                        )
                    }
                    val latest = _uiState.value
                    persistDraftImmediately(
                        draftId = latest.activeDraftId,
                        context = latest.context,
                        blueprints = latest.blueprints,
                        stitchSummary = latest.stitchSummary,
                        outputLabel = latest.savedTreeLabel,
                    )
                    notify("Blueprints updated from $providerLabel and cached offline.")
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isGenerating = false) }
                    notify(err.message ?: "Failed to generate blueprints.", BannerKind.ERROR)
                },
            )
        }
    }

    fun expandField(field: ExpandableField, currentValue: String) {
        val state = _uiState.value
        if (state.expandingField != null) return
        val client = activeAiClient()
        _uiState.update { it.copy(expandingField = field.wireName, banner = null) }

        viewModelScope.launch {
            val result = client.expandField(
                ExpandFieldRequest(
                    fieldName = field.wireName,
                    currentValue = currentValue,
                    context = state.context,
                ),
            )
            result.fold(
                onSuccess = { response ->
                    val diff = FieldDiff(
                        suggestedValue = response.expandedText,
                        previousValue = currentValue,
                        contextUsed = response.contextUsed,
                        tradeOffs = response.tradeOffs,
                        rationale = response.tradeOffs.firstOrNull() ?: "AI suggestion ready",
                    )
                    _uiState.update { s ->
                        s.copy(
                            expandingField = null,
                            pendingDiffs = s.pendingDiffs + (field to diff),
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(expandingField = null) }
                    notify(err.message ?: "AI expansion failed.", BannerKind.ERROR)
                },
            )
        }
    }

    fun acceptDiff(field: ExpandableField) {
        var appliedContext: ProjectContext? = null
        _uiState.update { state ->
            val applied = DiffEngine.applyAcceptDiff(state.context, state.pendingDiffs, field)
            if (!applied.applied) return@update state
            appliedContext = applied.nextContext
            pushUndoSnapshot(state).copy(
                context = applied.nextContext,
                pendingDiffs = applied.nextDiffs,
            )
        }
        val nextContext = appliedContext ?: return
        val msg = if (field == ExpandableField.STACK_RECOMMENDATION) {
            val sec = nextContext.secondaryLanguage?.let { " + $it" }.orEmpty()
            "Applied AI stack recommendation (${nextContext.primaryLanguage}$sec)."
        } else {
            "Accepted AI suggestion for ${field.displayLabel}."
        }
        notify(msg)
        scheduleAutosave()
    }

    fun revertDiff(field: ExpandableField) {
        _uiState.update { state ->
            val reverted = DiffEngine.applyRevertDiff(state.context, state.pendingDiffs, field)
            state.copy(
                context = reverted.nextContext,
                pendingDiffs = reverted.nextDiffs,
                userEditedSinceLaunch = true,
            )
        }
        notify("Reverted to previous value.")
    }

    fun enhanceActiveTabSection(target: EnhanceSelectionTarget) {
        val state = _uiState.value
        val activeTab = state.activeTab
        if (!activeTab.isMarkdownFile || state.expandingField != null) return

        val fileName = activeTab.fileName
        val fullContent = state.blueprints.getMarkdownForTab(activeTab)
        val hasSelection = target.text.isNotBlank()
        val promptInput = if (hasSelection) target.text else fullContent
        val wireField = if (hasSelection) "$fileName (selected section)" else fileName
        val providerLabel = activeProviderName()
        val client = activeAiClient()

        _uiState.update { it.copy(expandingField = fileName, banner = null) }

        viewModelScope.launch {
            val result = client.expandField(
                ExpandFieldRequest(
                    fieldName = wireField,
                    currentValue = promptInput,
                    context = _uiState.value.context,
                ),
            )
            result.fold(
                onSuccess = { response ->
                    var replacementError: String? = null
                    _uiState.update { s ->
                        val latestContent = s.blueprints.getMarkdownForTab(activeTab)
                        val replaced = DiffEngine.applySectionReplacement(
                            fullContent = latestContent,
                            target = target,
                            replacement = response.expandedText,
                        )
                        if (replaced.error != null) {
                            replacementError = replaced.error
                            s.copy(expandingField = null)
                        } else {
                            pushUndoSnapshot(s).copy(
                                expandingField = null,
                                previousBlueprints = s.blueprints,
                                blueprints = s.blueprints.withUpdatedTab(activeTab, replaced.content),
                            )
                        }
                    }
                    val err = replacementError
                    if (err != null) {
                        notify(err, BannerKind.ERROR)
                        return@fold
                    }

                    notify(
                        if (hasSelection) {
                            "Enhanced selected section in $fileName."
                        } else {
                            "Regenerated $fileName via $providerLabel."
                        },
                    )
                    scheduleAutosave()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(expandingField = null) }
                    notify(err.message ?: "Failed to enhance $fileName.", BannerKind.ERROR)
                },
            )
        }
    }

    // =========================================================================
    // Stitch Studio Prompt Enhancement & Custom Description Flesh-Out
    // =========================================================================

    fun updateStitchCustomDescription(description: String) {
        _uiState.update { it.copy(stitchCustomDescription = description) }
    }

    fun fleshOutStitchDescription() {
        val state = _uiState.value
        if (state.isFleshingOutStitchDescription || state.isEnhancingStitch || state.isGenerating) return
        val currentDesc = state.stitchCustomDescription.trim()
        if (currentDesc.isEmpty()) {
            notify("Enter a short Stitch UI description first, then tap AI Flesh Out.", BannerKind.ERROR)
            return
        }

        val providerLabel = activeProviderName()
        val client = activeAiClient()
        _uiState.update { it.copy(isFleshingOutStitchDescription = true, banner = null) }

        viewModelScope.launch {
            val result = client.expandField(
                ExpandFieldRequest(
                    fieldName = "Stitch Studio Custom UI & Screen/Menu Description (flesh out into detailed screens, navigation menus, dialogs, visual hierarchy, and interaction states for Google Stitch)",
                    currentValue = currentDesc,
                    context = state.context,
                ),
            )
            result.fold(
                onSuccess = { response ->
                    _uiState.update { s ->
                        s.copy(
                            isFleshingOutStitchDescription = false,
                            stitchCustomDescription = response.expandedText,
                        )
                    }
                    notify("Fleshed out custom Stitch description via $providerLabel.")
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isFleshingOutStitchDescription = false) }
                    notify(err.message ?: "Failed to flesh out Stitch description.", BannerKind.ERROR)
                },
            )
        }
    }

    fun enhanceStitchPrompts() {
        val state = _uiState.value
        if (state.isEnhancingStitch || state.isFleshingOutStitchDescription || state.isGenerating) return

        val providerLabel = activeProviderName()
        val client = activeAiClient()
        _uiState.update { it.copy(isEnhancingStitch = true, banner = null) }

        viewModelScope.launch {
            val result = client.enhanceStitchPrompts(
                StitchPromptsRequest(
                    context = state.context,
                    customDescription = state.stitchCustomDescription,
                    existingGlobalPrompt = state.blueprints.stitchGlobalPrompt,
                    existingScreenPrompts = state.blueprints.stitchScreenPrompts,
                ),
            )
            result.fold(
                onSuccess = { response ->
                    _uiState.update { s ->
                        val updatedBlueprints = s.blueprints.copy(
                            stitchGlobalPrompt = response.stitchGlobalPrompt,
                            stitchScreenPrompts = response.stitchScreenPrompts,
                        )
                        pushUndoSnapshot(s).copy(
                            isEnhancingStitch = false,
                            previousBlueprints = s.blueprints,
                            blueprints = updatedBlueprints,
                        )
                    }
                    val latest = _uiState.value
                    persistDraftImmediately(
                        draftId = latest.activeDraftId,
                        context = latest.context,
                        blueprints = latest.blueprints,
                        stitchSummary = latest.stitchSummary,
                        outputLabel = latest.savedTreeLabel,
                    )
                    notify(
                        "Enhanced Stitch prompts (${response.stitchScreenPrompts.size} screens & menus) via $providerLabel.",
                    )
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isEnhancingStitch = false) }
                    notify(err.message ?: "Failed to enhance Stitch prompts.", BannerKind.ERROR)
                },
            )
        }
    }

    // =========================================================================
    // In-Memory Stitch ZIP Importer & Offline Drafts & Scoped Storage Export
    // =========================================================================

    fun importStitchZip(uri: Uri) {
        if (_uiState.value.isParsingZip) return
        _uiState.update {
            it.copy(
                isParsingZip = true,
                banner = null,
                activeTab = BlueprintTab.STITCH,
                mobilePane = MobileWorkspacePane.STITCH_STUDIO,
            )
        }

        viewModelScope.launch {
            val result = StitchZipParser.parseFromUri(appContext.contentResolver, uri)
            result.fold(
                onSuccess = { summary ->
                    _uiState.update { state ->
                        val merged = state.blueprints.copy(
                            designMd = summary.designMd,
                            tasksMd = StackMetadata.syncStitchScreensIntoTasks(state.blueprints.tasksMd, summary),
                            stitchScreenPrompts = StackMetadata.syncStitchScreensIntoPrompts(
                                state.blueprints.stitchScreenPrompts,
                                summary,
                            ),
                        )
                        pushUndoSnapshot(state).copy(
                            isParsingZip = false,
                            previousBlueprints = state.blueprints,
                            stitchSummary = summary,
                            blueprints = merged,
                        )
                    }
                    val latest = _uiState.value
                    persistDraftImmediately(
                        draftId = latest.activeDraftId,
                        context = latest.context,
                        blueprints = latest.blueprints,
                        stitchSummary = summary,
                        outputLabel = latest.savedTreeLabel,
                    )
                    notify(
                        "Parsed ${summary.zipName} in memory: ${summary.screens.size} screens & ${summary.hexColors.size} colors synced to design.md & tasks.md.",
                    )
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isParsingZip = false) }
                    notify(err.message ?: "Failed to parse Stitch .zip archive.", BannerKind.ERROR)
                },
            )
        }
    }

    fun onOutputFolderSelected(treeUri: Uri) {
        try {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            appContext.contentResolver.takePersistableUriPermission(treeUri, flags)
        } catch (_: SecurityException) {
            // Provider does not support persistable permissions; continue with session grant
        }
        val label = DocumentFile.fromTreeUri(appContext, treeUri)?.name ?: "Selected Folder"
        val uriStr = treeUri.toString()
        preferences.savedTreeUri = uriStr
        preferences.savedTreeLabel = label
        _uiState.update {
            it.copy(
                savedTreeUri = uriStr,
                savedTreeLabel = label,
                lastExportResult = null,
                folderSelectedSinceLaunch = true,
            )
        }
        notify("Workspace output folder set to $label")
    }

    fun saveBlueprintsToFolder(
        selectedFiles: List<String>,
        createSubfolder: Boolean,
        overwriteExisting: Boolean,
        onComplete: (Result<SaveBlueprintsResult>) -> Unit,
    ) {
        val state = _uiState.value
        val uriString = state.savedTreeUri
        if (uriString.isNullOrBlank()) {
            onComplete(Result.failure(IllegalStateException("Choose a destination folder first.")))
            return
        }

        viewModelScope.launch {
            val result = BlueprintExporter.saveToDocumentTree(
                context = appContext,
                treeUri = Uri.parse(uriString),
                appName = state.context.appName,
                bundle = state.blueprints,
                selectedFiles = selectedFiles,
                createSubfolder = createSubfolder,
                overwriteExisting = overwriteExisting,
            )
            result.fold(
                onSuccess = { saved ->
                    _uiState.update {
                        it.copy(
                            savedTreeLabel = saved.folderDisplayPath,
                            lastExportResult = saved,
                        )
                    }
                    persistDraftImmediately(
                        draftId = state.activeDraftId,
                        context = state.context,
                        blueprints = state.blueprints,
                        stitchSummary = state.stitchSummary,
                        outputLabel = saved.folderDisplayPath,
                    )
                    notify("Wrote ${saved.files.size} files to ${saved.folderDisplayPath}")
                    onComplete(Result.success(saved))
                },
                onFailure = { err ->
                    onComplete(Result.failure(err))
                },
            )
        }
    }

    fun exportBlueprintsZip(destUri: Uri, selectedFiles: List<String>?) {
        val bundle = _uiState.value.blueprints
        viewModelScope.launch {
            val result = BlueprintExporter.exportZipToUri(
                context = appContext,
                destUri = destUri,
                bundle = bundle,
                selectedFiles = selectedFiles,
            )
            result.fold(
                onSuccess = { fileLabel ->
                    notify("Exported blueprint ZIP archive to $fileLabel")
                },
                onFailure = { err ->
                    notify(err.message ?: "Failed to export ZIP archive.", BannerKind.ERROR)
                },
            )
        }
    }

    fun loadDraft(draft: SavedProjectDraft) {
        _uiState.update { state ->
            pushUndoSnapshot(state).copy(
                activeDraftId = draft.id,
                context = draft.context,
                blueprints = draft.blueprints,
                stitchSummary = draft.stitchSummary,
                savedTreeLabel = draft.outputFolder ?: state.savedTreeLabel,
                pendingDiffs = emptyMap(),
                isCompareMode = false,
                draftsModalOpen = false,
            )
        }
        notify("Loaded offline draft \"${draft.name}\".")
    }

    fun deleteDraft(draftId: String) {
        viewModelScope.launch {
            draftStore.deleteDraft(draftId).fold(
                onSuccess = { updated ->
                    _uiState.update { it.copy(savedDrafts = updated) }
                    notify("Removed draft from local offline store.")
                },
                onFailure = { err ->
                    notify(err.message ?: "Could not delete local draft.", BannerKind.ERROR)
                },
            )
        }
    }

    companion object {
        private const val MAX_HISTORY = 20
    }
}
