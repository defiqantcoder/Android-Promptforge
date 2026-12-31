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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.promptforge.android.data.DraftStore
import com.promptforge.android.data.PocketPalClient
import com.promptforge.android.domain.AiProvider
import com.promptforge.android.domain.BlueprintBundle
import com.promptforge.android.domain.ComplexityTier
import com.promptforge.android.domain.SaveBlueprintsResult
import com.promptforge.android.domain.SavedProjectDraft
import com.promptforge.android.domain.StackMetadata
import com.promptforge.android.domain.ThemePreset
import com.promptforge.android.domain.TooltipMode
import com.promptforge.android.ui.theme.LocalPromptForgePalette
import com.promptforge.android.ui.theme.PromptForgeMonoFamily
import java.text.DateFormat
import java.util.Date

@Composable
fun OnboardingDialog(
    hasApiKey: Boolean,
    defaultFolderLabel: String?,
    onSaveApiKey: (String, (Result<Unit>) -> Unit) -> Unit,
    onPickFolder: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalPromptForgePalette.current
    val draftKeyState = rememberTextFieldState()
    var saving by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .clip(RoundedCornerShape(16.dp))
                .background(palette.darkSurfaceContainer)
                .border(1.dp, palette.subtleBorder, RoundedCornerShape(16.dp))
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.electricViolet.copy(alpha = 0.20f))
                            .border(1.dp, palette.electricViolet.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                    ) {
                        BrandSparkIcon(size = 20.dp)
                    }
                    Column {
                        Text(
                            text = "Welcome to PromptForge",
                            color = palette.darkOnSurface,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Android AI Blueprint & Stitch Workstation",
                            color = palette.darkOnSurfaceVariant,
                            fontSize = 12.sp,
                        )
                    }
                }
                ModalCloseButton(onClick = onDismiss)
            }

            // 3-step horizontal checklist
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                StepBadge("1", "Keystore", done = hasApiKey, modifier = Modifier.weight(1f))
                StepBadge("2", "Folder", done = defaultFolderLabel != null, modifier = Modifier.weight(1f))
                StepBadge("3", "Launch", done = false, modifier = Modifier.weight(1f))
            }

            // Step 1: Android Keystore API Key
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(11.dp))
                    .background(palette.darkSurfaceLow)
                    .border(1.dp, palette.subtleBorder, RoundedCornerShape(11.dp))
                    .padding(13.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        KeyVaultIcon(tint = palette.darkPrimary, size = 14.dp)
                        Text(
                            text = "Gemini API Key (Android Keystore)",
                            color = palette.darkOnSurface,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    if (hasApiKey) {
                        Text(
                            text = "Connected",
                            color = palette.mintStatus,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    MaskedKeyInput(
                        state = draftKeyState,
                        placeholder = if (hasApiKey) "Key saved — paste to replace..." else "Paste Gemini API key...",
                        modifier = Modifier.weight(1f),
                    )

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .height(38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.grapeHover)
                            .border(1.dp, palette.electricViolet.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .clickable(enabled = !saving, role = Role.Button) {
                                val trimmed = draftKeyState.text.toString().trim()
                                if (trimmed.isEmpty()) {
                                    errorMsg = "Please paste a valid Gemini API key."
                                    return@clickable
                                }
                                saving = true
                                errorMsg = null
                                onSaveApiKey(trimmed) { res ->
                                    saving = false
                                    draftKeyState.clearText()
                                    res.onFailure { err ->
                                        errorMsg = err.message ?: "Failed to store API key."
                                    }
                                }
                            }
                            .padding(horizontal = 12.dp),
                    ) {
                        Text(
                            text = if (saving) "Saving..." else "Save Key",
                            color = palette.darkOnSurface,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                Text(
                    text = "Encrypted with AES-256-GCM inside Android Keystore. Never stored in UI state or plaintext.",
                    color = palette.mintStatus,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                )
            }

            // Step 2: Default Output Folder
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(11.dp))
                    .background(palette.darkSurfaceLow)
                    .border(1.dp, palette.subtleBorder, RoundedCornerShape(11.dp))
                    .padding(13.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FolderSimpleIcon(tint = palette.darkPrimary, size = 14.dp)
                        Text(
                            text = "Default Export Folder",
                            color = palette.darkOnSurface,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Text(
                        text = defaultFolderLabel ?: "Not selected yet (you can also pick on Export)",
                        color = palette.darkOutline,
                        fontFamily = PromptForgeMonoFamily,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.grapeHover)
                        .border(1.dp, palette.subtleBorder, RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button, onClick = onPickFolder)
                        .padding(horizontal = 12.dp),
                ) {
                    Text(
                        text = "Choose...",
                        color = palette.darkOnSurface,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }

            errorMsg?.let { err ->
                ErrorNoticeBox(text = err)
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.primaryButtonBrush)
                    .border(1.dp, Color(0x66D8B4FE), RoundedCornerShape(10.dp))
                    .clickable(role = Role.Button, onClick = onDismiss),
            ) {
                Text(
                    text = "Launch Workstation",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun StepBadge(
    stepNum: String,
    title: String,
    done: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPromptForgePalette.current
    val tint = if (done) palette.mintStatus else palette.darkOnSurfaceVariant
    val bg = if (done) palette.mintStatus.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.03f)
    val border = if (done) palette.mintStatus.copy(alpha = 0.35f) else palette.subtleBorder

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(9.dp))
            .padding(horizontal = 8.dp, vertical = 7.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .border(1.dp, tint, CircleShape),
        ) {
            if (done) {
                CheckMarkIcon(tint = tint, size = 10.dp)
            } else {
                Text(text = stepNum, color = tint, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Text(
            text = title,
            color = tint,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun SettingsDialog(
    hasApiKey: Boolean,
    aiProvider: AiProvider = AiProvider.GEMINI,
    pocketPalBaseUrl: String = PocketPalClient.DEFAULT_BASE_URL,
    pocketPalModel: String = "",
    pocketPalTokenConfigured: Boolean = false,
    isTestingPocketPal: Boolean = false,
    themePreset: ThemePreset,
    glassBlurEnabled: Boolean,
    tooltipMode: TooltipMode,
    onChangeTheme: (ThemePreset) -> Unit,
    onToggleGlassBlur: () -> Unit,
    onSetTooltipMode: (TooltipMode) -> Unit,
    onSetAiProvider: (AiProvider) -> Unit = {},
    onSaveApiKey: (String, (Result<Unit>) -> Unit) -> Unit,
    onRemoveApiKey: ((Result<Unit>) -> Unit) -> Unit,
    onSavePocketPalConfig: (String, String, String?, (Result<Unit>) -> Unit) -> Unit = { _, _, _, _ -> },
    onRemovePocketPalToken: ((Result<Unit>) -> Unit) -> Unit = {},
    onTestPocketPalConnection: (String, (Result<String>) -> Unit) -> Unit = { _, _ -> },
    onDismiss: () -> Unit,
) {
    val palette = LocalPromptForgePalette.current
    val draftKeyState = rememberTextFieldState()
    val pocketPalUrlState = rememberTextFieldState(initialText = pocketPalBaseUrl)
    val pocketPalModelState = rememberTextFieldState(initialText = pocketPalModel)
    val pocketPalTokenState = rememberTextFieldState()
    var busy by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var pocketPalStatusMsg by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .clip(RoundedCornerShape(16.dp))
                .background(palette.darkSurfaceContainer)
                .border(1.dp, palette.darkOutlineVariant, RoundedCornerShape(16.dp))
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.grapeHover)
                            .border(1.dp, palette.electricViolet, RoundedCornerShape(8.dp)),
                    ) {
                        KeyVaultIcon(tint = palette.darkPrimary, size = 15.dp)
                    }
                    Column {
                        Text(
                            text = "Settings & AI Provider",
                            color = palette.darkOnSurface,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Gemini • PocketPal AI • Appearance • Tooltips",
                            color = palette.darkOnSurfaceVariant,
                            fontSize = 11.5.sp,
                        )
                    }
                }
                ModalCloseButton(onClick = onDismiss)
            }

            // Theme & Appearance Picker
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.darkSurfaceLow)
                    .border(1.dp, palette.darkOutlineVariant, RoundedCornerShape(10.dp))
                    .padding(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Theme & Appearance",
                            color = palette.darkOnSurface,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = if (glassBlurEnabled) {
                                "Translucent Purple Glass surfaces enabled"
                            } else {
                                "Solid low-GPU surface mode active"
                            },
                            color = palette.darkOnSurfaceVariant,
                            fontSize = 11.sp,
                        )
                    }

                    InfoTooltip(text = "Toggle translucent glass surfaces for lower GPU usage") {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (glassBlurEnabled) palette.mintStatus.copy(alpha = 0.12f) else palette.darkBackground,
                                )
                                .border(
                                    1.dp,
                                    if (glassBlurEnabled) palette.mintStatus.copy(alpha = 0.40f) else palette.darkOutlineVariant,
                                    RoundedCornerShape(999.dp),
                                )
                                .clickable(role = Role.Switch, onClick = onToggleGlassBlur)
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = "Glass: ${if (glassBlurEnabled) "On" else "Off"}",
                                color = if (glassBlurEnabled) palette.mintStatus else palette.darkOnSurfaceVariant,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    ThemePreset.entries.forEach { preset ->
                        val selected = themePreset == preset
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) palette.grapeHover else palette.darkBackground)
                                .border(
                                    1.dp,
                                    if (selected) palette.electricViolet else palette.darkOutlineVariant,
                                    RoundedCornerShape(8.dp),
                                )
                                .clickable(role = Role.RadioButton) { onChangeTheme(preset) }
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(preset.swatchHex)),
                            )
                            Text(
                                text = preset.displayName,
                                color = if (selected) Color.White else palette.darkOnSurfaceVariant,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Tooltips Mode Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.darkSurfaceLow)
                    .border(1.dp, palette.darkOutlineVariant, RoundedCornerShape(10.dp))
                    .padding(12.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Interactive Tooltips",
                        color = palette.darkOnSurface,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = if (tooltipMode == TooltipMode.BEGINNER) {
                            "Beginner cards with plain-language context"
                        } else {
                            "Compact one-line Short pills"
                        },
                        color = palette.darkOnSurfaceVariant,
                        fontSize = 11.sp,
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xCC0C0918))
                        .border(1.dp, palette.subtleBorder, RoundedCornerShape(999.dp))
                        .padding(2.dp),
                ) {
                    TooltipMode.entries.forEach { mode ->
                        val active = tooltipMode == mode
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (active) palette.grapeHover else Color.Transparent)
                                .clickable { onSetTooltipMode(mode) }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = mode.label,
                                color = if (active) palette.darkOnSurface else palette.darkOutline,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }

            // AI Provider Switcher
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.darkSurfaceLow)
                    .border(1.dp, palette.darkOutlineVariant, RoundedCornerShape(10.dp))
                    .padding(12.dp),
            ) {
                Column {
                    Text(
                        text = "AI Backend Provider",
                        color = palette.darkOnSurface,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = if (aiProvider == AiProvider.POCKETPAL) {
                            "Uses your local on-device PocketPal AI OpenAI-compatible server"
                        } else {
                            "Uses cloud Gemini API with Keystore-encrypted API key"
                        },
                        color = palette.darkOnSurfaceVariant,
                        fontSize = 11.sp,
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    AiProvider.entries.forEach { provider ->
                        val selected = aiProvider == provider
                        InfoTooltip(
                            text = if (provider == AiProvider.GEMINI) {
                                "Cloud Gemini 3.5 Flash-Lite via Android Keystore API key"
                            } else {
                                "Local PocketPal AI server (127.0.0.1 OpenAI-compatible API)"
                            },
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) palette.grapeHover else palette.darkBackground)
                                    .border(
                                        1.dp,
                                        if (selected) palette.electricViolet else palette.darkOutlineVariant,
                                        RoundedCornerShape(8.dp),
                                    )
                                    .clickable(role = Role.RadioButton) {
                                        errorMsg = null
                                        pocketPalStatusMsg = null
                                        onSetAiProvider(provider)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                            ) {
                                Text(
                                    text = provider.label,
                                    color = if (selected) Color.White else palette.darkOnSurfaceVariant,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
            }

            if (aiProvider == AiProvider.GEMINI) {
                // Security assurance banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.darkSurfaceLow)
                        .border(1.dp, palette.darkOutlineVariant, RoundedCornerShape(10.dp))
                        .padding(12.dp),
                ) {
                    Text(
                        text = "Your Gemini API key is encrypted directly inside Android Keystore (AES-256-GCM). It is never exposed to UI state, logged, or backed up.",
                        color = palette.mintStatus,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (hasApiKey) "Replace Gemini API Key" else "Gemini API Key",
                        color = palette.darkOnSurface,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    MaskedKeyInput(
                        state = draftKeyState,
                        placeholder = "Paste your Gemini API key...",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                errorMsg?.let { err -> ErrorNoticeBox(text = err) }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (hasApiKey) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.darkSurfaceLow)
                                .border(1.dp, palette.darkOutlineVariant, RoundedCornerShape(8.dp))
                                .clickable(enabled = !busy, role = Role.Button) {
                                    busy = true
                                    errorMsg = null
                                    onRemoveApiKey { res ->
                                        busy = false
                                        draftKeyState.clearText()
                                        res.onFailure { err -> errorMsg = err.message ?: "Failed to remove key." }
                                    }
                                }
                                .padding(horizontal = 12.dp),
                        ) {
                            Text(
                                text = "Remove Key",
                                color = palette.darkError,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    } else {
                        Text(
                            text = "No key stored",
                            color = palette.amberWarning,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.darkSurfaceLow)
                                .border(1.dp, palette.darkOutlineVariant, RoundedCornerShape(8.dp))
                                .clickable(enabled = !busy, role = Role.Button, onClick = onDismiss)
                                .padding(horizontal = 12.dp),
                        ) {
                            Text(
                                text = "Cancel",
                                color = palette.darkOnSurfaceVariant,
                                fontSize = 12.sp,
                            )
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.electricViolet)
                                .clickable(enabled = !busy, role = Role.Button) {
                                    val trimmed = draftKeyState.text.toString().trim()
                                    if (trimmed.isEmpty()) {
                                        errorMsg = "Please enter a valid Gemini API key."
                                        return@clickable
                                    }
                                    busy = true
                                    errorMsg = null
                                    onSaveApiKey(trimmed) { res ->
                                        busy = false
                                        draftKeyState.clearText()
                                        res.fold(
                                            onSuccess = { onDismiss() },
                                            onFailure = { err ->
                                                errorMsg = err.message ?: "Failed to save API key securely."
                                            },
                                        )
                                    }
                                }
                                .padding(horizontal = 14.dp),
                        ) {
                            Text(
                                text = if (busy) "Saving..." else "Save to Vault",
                                color = palette.darkBackground,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            } else {
                // PocketPal AI Local Server Config
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.darkSurfaceLow)
                        .border(1.dp, palette.darkOutlineVariant, RoundedCornerShape(10.dp))
                        .padding(12.dp),
                ) {
                    Text(
                        text = "Enable Settings → Local API server in PocketPal AI, load a model, and turn off Auto Offload/Load on Android. Only loopback HTTP (127.0.0.1 / localhost) is allowed without HTTPS.",
                        color = palette.mintStatus,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Server Base URL",
                        color = palette.darkOnSurface,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    PlainModalTextField(
                        state = pocketPalUrlState,
                        placeholder = PocketPalClient.DEFAULT_BASE_URL,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Model Override (optional)",
                        color = palette.darkOnSurface,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    PlainModalTextField(
                        state = pocketPalModelState,
                        placeholder = "Leave blank to use PocketPal's loaded model",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (pocketPalTokenConfigured) {
                            "Replace Bearer Token (optional, Keystore-encrypted)"
                        } else {
                            "Bearer Token (optional, Keystore-encrypted)"
                        },
                        color = palette.darkOnSurface,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    MaskedKeyInput(
                        state = pocketPalTokenState,
                        placeholder = if (pocketPalTokenConfigured) "Token saved — paste to replace..." else "Only needed if PocketPal requires a key",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                pocketPalStatusMsg?.let { status ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.mintStatus.copy(alpha = 0.12f))
                            .border(1.dp, palette.mintStatus.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = status,
                            color = palette.mintStatus,
                            fontSize = 11.5.sp,
                        )
                    }
                }

                errorMsg?.let { err -> ErrorNoticeBox(text = err) }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.darkSurfaceLow)
                                .border(1.dp, palette.darkOutlineVariant, RoundedCornerShape(8.dp))
                                .clickable(enabled = !busy && !isTestingPocketPal, role = Role.Button) {
                                    errorMsg = null
                                    pocketPalStatusMsg = null
                                    onTestPocketPalConnection(pocketPalUrlState.text.toString()) { res ->
                                        res.fold(
                                            onSuccess = { modelName ->
                                                pocketPalStatusMsg = "Connected: $modelName"
                                            },
                                            onFailure = { err ->
                                                errorMsg = err.message ?: "Could not connect to PocketPal AI."
                                            },
                                        )
                                    }
                                }
                                .padding(horizontal = 10.dp),
                        ) {
                            Text(
                                text = if (isTestingPocketPal) "Testing..." else "Test",
                                color = palette.darkPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }

                        if (pocketPalTokenConfigured) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(palette.darkSurfaceLow)
                                    .border(1.dp, palette.darkOutlineVariant, RoundedCornerShape(8.dp))
                                    .clickable(enabled = !busy, role = Role.Button) {
                                        busy = true
                                        errorMsg = null
                                        onRemovePocketPalToken { res ->
                                            busy = false
                                            pocketPalTokenState.clearText()
                                            res.onFailure { err -> errorMsg = err.message ?: "Failed to remove token." }
                                        }
                                    }
                                    .padding(horizontal = 10.dp),
                            ) {
                                Text(
                                    text = "Clear Token",
                                    color = palette.darkError,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.darkSurfaceLow)
                                .border(1.dp, palette.darkOutlineVariant, RoundedCornerShape(8.dp))
                                .clickable(enabled = !busy, role = Role.Button, onClick = onDismiss)
                                .padding(horizontal = 12.dp),
                        ) {
                            Text(
                                text = "Cancel",
                                color = palette.darkOnSurfaceVariant,
                                fontSize = 12.sp,
                            )
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.electricViolet)
                                .clickable(enabled = !busy, role = Role.Button) {
                                    busy = true
                                    errorMsg = null
                                    val tokenInput = pocketPalTokenState.text.toString().trim().ifEmpty { null }
                                    onSavePocketPalConfig(
                                        pocketPalUrlState.text.toString(),
                                        pocketPalModelState.text.toString(),
                                        tokenInput,
                                    ) { res ->
                                        busy = false
                                        pocketPalTokenState.clearText()
                                        res.fold(
                                            onSuccess = { onDismiss() },
                                            onFailure = { err ->
                                                errorMsg = err.message ?: "Failed to save PocketPal settings."
                                            },
                                        )
                                    }
                                }
                                .padding(horizontal = 14.dp),
                        ) {
                            Text(
                                text = if (busy) "Saving..." else "Save",
                                color = palette.darkBackground,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlainModalTextField(
    state: TextFieldState,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPromptForgePalette.current
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(palette.darkBackground)
            .border(1.dp, palette.darkOutlineVariant, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp),
    ) {
        BasicTextField(
            state = state,
            lineLimits = TextFieldLineLimits.SingleLine,
            cursorBrush = SolidColor(palette.electricViolet),
            textStyle = TextStyle(
                color = palette.darkOnSurface,
                fontFamily = PromptForgeMonoFamily,
                fontSize = 12.sp,
            ),
            modifier = Modifier.fillMaxWidth(),
            decorator = { inner ->
                if (state.text.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = palette.darkOutline,
                        fontFamily = PromptForgeMonoFamily,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                inner()
            },
        )
    }
}

@Composable
fun ComplexityTierDialog(
    currentTier: ComplexityTier,
    onSelectTier: (ComplexityTier) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalPromptForgePalette.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .clip(RoundedCornerShape(16.dp))
                .background(palette.darkSurfaceContainer)
                .border(1.dp, palette.subtleBorder, RoundedCornerShape(16.dp))
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Complexity Tier Comparison",
                        color = palette.darkOnSurface,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Choose how much architectural detail Gemini includes in your blueprints.",
                        color = palette.darkOnSurfaceVariant,
                        fontSize = 12.sp,
                    )
                }
                ModalCloseButton(onClick = onDismiss)
            }

            StackMetadata.TIER_OPTIONS.forEach { item ->
                val active = currentTier == item.tier
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (active) palette.grapeHover else palette.darkSurfaceLow)
                        .border(
                            1.dp,
                            if (active) palette.electricViolet else palette.subtleBorder,
                            RoundedCornerShape(11.dp),
                        )
                        .padding(14.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = item.tier.label,
                            color = palette.darkOnSurface,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (active) palette.mintStatus.copy(alpha = 0.16f) else palette.electricViolet.copy(alpha = 0.16f),
                                )
                                .padding(horizontal = 9.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = if (active) "Active" else item.badge,
                                color = if (active) palette.mintStatus else palette.darkPrimary,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    Text(
                        text = item.summary,
                        color = palette.darkOnSurfaceVariant,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )

                    item.bullets.forEach { bullet ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            CheckMarkIcon(tint = palette.mintStatus, size = 11.dp)
                            Text(
                                text = bullet,
                                color = palette.darkOnSurfaceVariant,
                                fontSize = 11.5.sp,
                            )
                        }
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) palette.electricViolet else palette.darkSurfaceContainer)
                            .border(1.dp, palette.subtleBorder, RoundedCornerShape(8.dp))
                            .clickable(role = Role.Button) {
                                onSelectTier(item.tier)
                                onDismiss()
                            },
                    ) {
                        Text(
                            text = if (active) "Selected" else "Use ${item.tier.label}",
                            color = if (active) Color.White else palette.darkOnSurface,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ExportBlueprintsDialog(
    appName: String,
    bundle: BlueprintBundle,
    savedFolderLabel: String?,
    lastExportResult: SaveBlueprintsResult?,
    onBrowseFolder: () -> Unit,
    onSaveToFolder: (List<String>, Boolean, Boolean, (Result<SaveBlueprintsResult>) -> Unit) -> Unit,
    onExportZip: (List<String>) -> Unit,
    onShareCombined: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalPromptForgePalette.current
    val availableFiles = remember(bundle) {
        buildList {
            add("spec.md" to formatByteSize(bundle.specMd))
            add("plan.md" to formatByteSize(bundle.planMd))
            add("tasks.md" to formatByteSize(bundle.tasksMd))
            add("AGENTS.md" to formatByteSize(bundle.agentsMd))
            bundle.designMd?.takeIf { it.isNotBlank() }?.let { design ->
                add("design.md" to formatByteSize(design))
            }
            add("stitch-prompt.txt" to formatByteSize(bundle.formatStitchPromptFile()))
        }
    }

    val selectedMap = remember(availableFiles) {
        mutableStateMapOf<String, Boolean>().apply {
            availableFiles.forEach { (name, _) -> put(name, true) }
        }
    }
    var createSubfolder by remember { mutableStateOf(true) }
    var overwriteExisting by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val selectedFiles = availableFiles.map { it.first }.filter { selectedMap[it] == true }
    val slug = DraftStore.sanitizeFolderName(appName)
    val previewPath = if (savedFolderLabel != null) {
        if (createSubfolder) "$savedFolderLabel/$slug" else savedFolderLabel
    } else {
        "Choose destination folder via Browse..."
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .clip(RoundedCornerShape(16.dp))
                .background(palette.darkSurfaceContainer)
                .border(1.dp, palette.subtleBorder, RoundedCornerShape(16.dp))
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Export & Save Blueprints",
                        color = palette.darkOnSurface,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Scoped Storage folder export, single ZIP archive, or Android Share.",
                        color = palette.darkOnSurfaceVariant,
                        fontSize = 11.5.sp,
                    )
                }
                ModalCloseButton(onClick = onDismiss)
            }

            // File Checklist
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Files to Write",
                        color = palette.darkOnSurface,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "${selectedFiles.size} of ${availableFiles.size} selected",
                        color = palette.darkPrimary,
                        fontSize = 11.sp,
                    )
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x800A0714))
                        .border(1.dp, palette.subtleBorder, RoundedCornerShape(10.dp))
                        .padding(6.dp),
                ) {
                    availableFiles.forEach { (name, sizeLabel) ->
                        val checked = selectedMap[name] == true
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(7.dp))
                                .clickable { selectedMap[name] = !checked }
                                .padding(horizontal = 9.dp, vertical = 7.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(9.dp),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(17.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (checked) palette.electricViolet else palette.darkBackground)
                                        .border(
                                            1.dp,
                                            if (checked) palette.darkPrimary else palette.subtleBorder,
                                            RoundedCornerShape(4.dp),
                                        ),
                                ) {
                                    if (checked) {
                                        CheckMarkIcon(tint = Color.White, size = 11.dp)
                                    }
                                }
                                Text(
                                    text = name,
                                    color = palette.darkOnSurface,
                                    fontFamily = PromptForgeMonoFamily,
                                    fontSize = 12.sp,
                                )
                            }
                            Text(
                                text = sizeLabel,
                                color = palette.darkOutline,
                                fontFamily = PromptForgeMonoFamily,
                                fontSize = 11.sp,
                            )
                        }
                    }
                }
            }

            // Switches
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.darkSurfaceLow)
                    .border(1.dp, palette.subtleBorder, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Create subfolder from project name",
                        color = palette.darkOnSurface,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = "Writes into `$slug` inside target folder",
                        color = palette.darkOutline,
                        fontSize = 10.5.sp,
                    )
                }
                Switch(
                    checked = createSubfolder,
                    onCheckedChange = { createSubfolder = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = palette.electricViolet),
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.amberWarning.copy(alpha = 0.08f))
                    .border(1.dp, palette.amberWarning.copy(alpha = 0.30f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Overwrite existing files",
                        color = Color(0xFFFDE68A),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = "Replaces matching blueprint filenames cleanly",
                        color = Color(0xCCFDE68A),
                        fontSize = 10.5.sp,
                    )
                }
                Switch(
                    checked = overwriteExisting,
                    onCheckedChange = { overwriteExisting = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = palette.amberWarning),
                )
            }

            // Destination Folder Picker
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Destination Folder",
                    color = palette.darkOnSurface,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.darkBackground)
                            .border(1.dp, palette.subtleBorder, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp),
                    ) {
                        FolderSimpleIcon(tint = palette.darkPrimary, size = 14.dp)
                        Text(
                            text = previewPath,
                            color = palette.darkOnSurfaceVariant,
                            fontFamily = PromptForgeMonoFamily,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .height(38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.grapeHover)
                            .border(1.dp, palette.subtleBorder, RoundedCornerShape(8.dp))
                            .clickable(role = Role.Button, onClick = onBrowseFolder)
                            .padding(horizontal = 13.dp),
                    ) {
                        Text(
                            text = "Browse...",
                            color = palette.darkOnSurface,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }

            errorMsg?.let { err -> ErrorNoticeBox(text = err) }

            if (lastExportResult != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(9.dp))
                        .background(palette.mintStatus.copy(alpha = 0.14f))
                        .border(1.dp, palette.mintStatus.copy(alpha = 0.36f), RoundedCornerShape(9.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                ) {
                    CheckMarkIcon(tint = palette.mintStatus, size = 13.dp)
                    Text(
                        text = "Saved ${lastExportResult.files.size} files to ${lastExportResult.folderDisplayPath}",
                        color = palette.mintStatus,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }

            // Footer CTAs
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .border(1.dp, palette.subtleBorder, RoundedCornerShape(8.dp))
                        .clickable(enabled = selectedFiles.isNotEmpty() && !saving) {
                            val combined = buildString {
                                if ("spec.md" in selectedFiles) append("=== spec.md ===\n${bundle.specMd}\n\n")
                                if ("plan.md" in selectedFiles) append("=== plan.md ===\n${bundle.planMd}\n\n")
                                if ("tasks.md" in selectedFiles) append("=== tasks.md ===\n${bundle.tasksMd}\n\n")
                                if ("AGENTS.md" in selectedFiles) append("=== AGENTS.md ===\n${bundle.agentsMd}\n\n")
                                if ("design.md" in selectedFiles && !bundle.designMd.isNullOrBlank()) {
                                    append("=== design.md ===\n${bundle.designMd}\n\n")
                                }
                                if ("stitch-prompt.txt" in selectedFiles) {
                                    append("=== stitch-prompt.txt ===\n${bundle.formatStitchPromptFile()}")
                                }
                            }
                            onShareCombined(combined)
                        },
                ) {
                    Text(
                        text = "Share",
                        color = palette.darkOnSurface,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1.2f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .border(1.dp, palette.subtleBorder, RoundedCornerShape(8.dp))
                        .clickable(enabled = selectedFiles.isNotEmpty() && !saving) {
                            onExportZip(selectedFiles)
                        },
                ) {
                    Text(
                        text = "Export ZIP",
                        color = palette.darkOnSurface,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1.5f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.primaryButtonBrush)
                        .border(1.dp, Color(0x66D8B4FE), RoundedCornerShape(8.dp))
                        .clickable(enabled = selectedFiles.isNotEmpty() && !saving) {
                            if (savedFolderLabel == null) {
                                onBrowseFolder()
                                return@clickable
                            }
                            saving = true
                            errorMsg = null
                            onSaveToFolder(selectedFiles, createSubfolder, overwriteExisting) { res ->
                                saving = false
                                res.onFailure { err -> errorMsg = err.message ?: "Export failed." }
                            }
                        },
                ) {
                    Text(
                        text = if (saving) "Saving..." else "Save to Folder",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
fun RecentDraftsDialog(
    drafts: List<SavedProjectDraft>,
    activeDraftId: String,
    onLoadDraft: (SavedProjectDraft) -> Unit,
    onDeleteDraft: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalPromptForgePalette.current
    val queryState = rememberTextFieldState()
    val query = queryState.text.toString()

    val filtered = remember(drafts, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) {
            drafts
        } else {
            drafts.filter { d ->
                d.name.lowercase().contains(q) ||
                    d.context.targetPlatform.label.lowercase().contains(q) ||
                    d.context.primaryLanguage.lowercase().contains(q)
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .clip(RoundedCornerShape(16.dp))
                .background(palette.darkSurfaceContainer)
                .border(1.dp, palette.subtleBorder, RoundedCornerShape(16.dp))
                .padding(20.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Local Drafts & Projects (${drafts.size}/20)",
                        color = palette.darkOnSurface,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Cached offline in private Android filesDir",
                        color = palette.darkOnSurfaceVariant,
                        fontSize = 11.5.sp,
                    )
                }
                ModalCloseButton(onClick = onDismiss)
            }

            // Search Box
            Box(
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.darkBackground)
                    .border(1.dp, palette.subtleBorder, RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp),
            ) {
                BasicTextField(
                    state = queryState,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    cursorBrush = SolidColor(palette.electricViolet),
                    textStyle = TextStyle(color = palette.darkOnSurface, fontSize = 12.5.sp),
                    modifier = Modifier.fillMaxWidth(),
                    decorator = { inner ->
                        if (queryState.text.isEmpty()) {
                            Text(
                                text = "Search drafts by app name, OS, or language...",
                                color = palette.darkOutline,
                                fontSize = 12.5.sp,
                            )
                        }
                        inner()
                    },
                )
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                if (filtered.isEmpty()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.02f))
                            .border(1.dp, palette.subtleBorder, RoundedCornerShape(10.dp))
                            .padding(22.dp),
                    ) {
                        Text(
                            text = if (drafts.isEmpty()) {
                                "No local drafts stored yet. Edit or generate blueprints to cache up to 20 offline drafts."
                            } else {
                                "No saved drafts match your search."
                            },
                            color = palette.darkOutline,
                            fontSize = 12.sp,
                        )
                    }
                } else {
                    filtered.forEach { draft ->
                        val isCurrent = draft.id == activeDraftId
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isCurrent) palette.grapeHover else palette.darkBackground)
                                .border(
                                    1.dp,
                                    if (isCurrent) palette.electricViolet else palette.subtleBorder,
                                    RoundedCornerShape(10.dp),
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = draft.name,
                                        color = palette.darkOnSurface,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (isCurrent) {
                                        Text(
                                            text = "Active",
                                            color = palette.mintStatus,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                                Text(
                                    text = "${draft.context.targetPlatform.label} • ${draft.context.primaryLanguage} • ${draft.context.complexityTier.label} • ${formatRelativeTime(draft.updatedAtMs)}",
                                    color = palette.darkOutline,
                                    fontFamily = PromptForgeMonoFamily,
                                    fontSize = 10.5.sp,
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .height(28.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(palette.grapeHover)
                                        .border(1.dp, palette.subtleBorder, RoundedCornerShape(6.dp))
                                        .clickable { onLoadDraft(draft) }
                                        .padding(horizontal = 10.dp),
                                ) {
                                    Text(
                                        text = "Load",
                                        color = palette.darkOnSurface,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .height(28.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0x1FF43F5E))
                                        .border(1.dp, Color(0x47F43F5E), RoundedCornerShape(6.dp))
                                        .clickable { onDeleteDraft(draft.id) }
                                        .padding(horizontal = 9.dp),
                                ) {
                                    Text(
                                        text = "Delete",
                                        color = palette.roseDanger,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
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

@Composable
fun WorkflowHelpDialog(onDismiss: () -> Unit) {
    val palette = LocalPromptForgePalette.current

    Dialog(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(palette.darkSurfaceContainer)
                .border(1.dp, palette.subtleBorder, RoundedCornerShape(16.dp))
                .padding(20.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BrandSparkIcon(size = 18.dp)
                    Text(
                        text = "PromptForge for Android",
                        color = palette.darkOnSurface,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                ModalCloseButton(onClick = onDismiss)
            }

            Text(
                text = "1. Save your Gemini API key in Settings (encrypted inside Android Keystore).\n" +
                    "2. Describe your app in plain language on the Input Deck, or tap any AI Spark button for context-aware auto-fill with Accept / Revert diff review.\n" +
                    "3. Pick your Target Platform, Primary/Secondary stack, and Complexity Tier, then tap Generate All Blueprints.\n" +
                    "4. Copy your Stitch prompt sequence in Stitch Studio, then import a completed Stitch .zip archive in memory to auto-generate design.md and sync tasks.md.\n" +
                    "5. Export blueprints directly to an Android folder, ZIP bundle, or Share Sheet.",
                color = palette.darkOnSurfaceVariant,
                fontSize = 12.sp,
                lineHeight = 18.sp,
            )

            Text(
                text = "v1.0.0 • Native Kotlin + Jetpack Compose • Android Keystore AES-256-GCM • Offline 20-Draft Store",
                color = palette.mintStatus,
                fontFamily = PromptForgeMonoFamily,
                fontSize = 10.5.sp,
            )
        }
    }
}

@Composable
private fun MaskedKeyInput(
    state: TextFieldState,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPromptForgePalette.current
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(palette.darkBackground)
            .border(1.dp, palette.subtleBorder, RoundedCornerShape(8.dp))
            .padding(horizontal = 11.dp),
    ) {
        BasicSecureTextField(
            state = state,
            cursorBrush = SolidColor(palette.electricViolet),
            textStyle = TextStyle(
                color = palette.darkOnSurface,
                fontFamily = PromptForgeMonoFamily,
                fontSize = 12.sp,
            ),
            modifier = Modifier.fillMaxWidth(),
            decorator = { inner ->
                if (state.text.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = palette.darkOutline,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                inner()
            },
        )
    }
}

@Composable
private fun ModalCloseButton(onClick: () -> Unit) {
    val palette = LocalPromptForgePalette.current
    InfoTooltip(text = "Close dialog") {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(Color.White.copy(alpha = 0.05f))
                .clickable(role = Role.Button, onClick = onClick),
        ) {
            Text(text = "✕", color = palette.darkOnSurfaceVariant, fontSize = 13.sp)
        }
    }
}

@Composable
private fun ErrorNoticeBox(text: String) {
    val palette = LocalPromptForgePalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(7.dp))
            .background(palette.darkErrorContainer.copy(alpha = 0.32f))
            .border(1.dp, palette.darkErrorContainer, RoundedCornerShape(7.dp))
            .padding(horizontal = 11.dp, vertical = 7.dp),
    ) {
        Text(
            text = text,
            color = palette.darkError,
            fontSize = 11.5.sp,
        )
    }
}

private fun formatByteSize(text: String): String {
    val bytes = text.encodeToByteArray().size
    return if (bytes < 1024) {
        "$bytes B"
    } else {
        String.format(java.util.Locale.US, "%.1f KB", bytes / 1024.0)
    }
}

private fun formatRelativeTime(epochMs: Long): String {
    if (epochMs <= 0L) return "Saved locally"
    val diffSec = ((System.currentTimeMillis() - epochMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "Just now"
        diffSec < 3600L -> "${diffSec / 60L}m ago"
        diffSec < 86400L -> "${diffSec / 3600L}h ago"
        else -> DateFormat.getDateInstance(DateFormat.SHORT).format(Date(epochMs))
    }
}
