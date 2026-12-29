package com.promptforge.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.promptforge.android.domain.TooltipMode
import com.promptforge.android.ui.theme.LocalPromptForgePalette
import com.promptforge.android.ui.theme.LocalTooltipMode
import kotlinx.coroutines.launch

/**
 * Universal Purple Glass tooltip wrapper (Hard Rule #3).
 *
 * Displays rich Beginner explanation cards or compact Short pills on hover (mouse/stylus/DeX)
 * and long-press (touchscreen).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InfoTooltip(
    text: String,
    modifier: Modifier = Modifier,
    beginnerTitle: String? = null,
    beginnerText: String? = null,
    content: @Composable () -> Unit,
) {
    val mode = LocalTooltipMode.current
    val palette = LocalPromptForgePalette.current
    val tooltipState = rememberTooltipState(isPersistent = false)
    val showBeginnerCard = mode == TooltipMode.BEGINNER && (!beginnerTitle.isNullOrBlank() || !beginnerText.isNullOrBlank())

    @Suppress("DEPRECATION")
    val positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider()

    TooltipBox(
        positionProvider = positionProvider,
        state = tooltipState,
        modifier = modifier,
        tooltip = {
            if (showBeginnerCard) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .widthIn(max = 310.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xF21A142B))
                        .border(1.dp, palette.electricViolet.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 13.dp, vertical = 10.dp),
                ) {
                    if (!beginnerTitle.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            InfoCircleIcon(tint = palette.darkPrimary, size = 12.dp)
                            Text(
                                text = beginnerTitle,
                                color = palette.darkPrimary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    Text(
                        text = beginnerText ?: text,
                        color = Color.White,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .widthIn(max = 285.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xF21A142B))
                        .border(1.dp, palette.electricViolet.copy(alpha = 0.32f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = text,
                        color = Color.White,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        lineHeight = 15.sp,
                    )
                }
            }
        },
        content = content,
    )
}

/**
 * Tap-and-hover friendly (?) info icon trigger so touchscreen users can tap once
 * (in addition to long-pressing or hovering) to read field tooltips.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpInfoButton(
    label: String,
    shortText: String,
    beginnerTitle: String? = null,
    beginnerText: String? = null,
    onClickOverride: (() -> Unit)? = null,
) {
    val mode = LocalTooltipMode.current
    val palette = LocalPromptForgePalette.current
    val scope = rememberCoroutineScope()
    val tooltipState = rememberTooltipState(isPersistent = true)
    val showBeginnerCard = mode == TooltipMode.BEGINNER && (!beginnerTitle.isNullOrBlank() || !beginnerText.isNullOrBlank())

    @Suppress("DEPRECATION")
    val positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider()

    TooltipBox(
        positionProvider = positionProvider,
        state = tooltipState,
        tooltip = {
            if (showBeginnerCard) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .widthIn(max = 310.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xF51A142B))
                        .border(1.dp, palette.electricViolet.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 13.dp, vertical = 10.dp),
                ) {
                    if (!beginnerTitle.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            InfoCircleIcon(tint = palette.darkPrimary, size = 12.dp)
                            Text(
                                text = beginnerTitle,
                                color = palette.darkPrimary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    Text(
                        text = beginnerText ?: shortText,
                        color = Color.White,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .widthIn(max = 285.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xF51A142B))
                        .border(1.dp, palette.electricViolet.copy(alpha = 0.32f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = shortText,
                        color = Color.White,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button) {
                    if (onClickOverride != null) {
                        onClickOverride()
                    } else {
                        scope.launch { tooltipState.show() }
                    }
                }
                .semantics { contentDescription = "$label help" },
        ) {
            InfoCircleIcon(
                tint = palette.darkOutline,
                size = 14.dp,
            )
        }
    }
}
