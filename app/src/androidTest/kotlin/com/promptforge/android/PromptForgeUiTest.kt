package com.promptforge.android

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.promptforge.android.domain.StackMetadata
import com.promptforge.android.ui.components.StitchStudioPane
import com.promptforge.android.ui.theme.PromptForgeTheme
import org.junit.Rule
import org.junit.Test

class PromptForgeUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun stitchStudioPaneRendersBundlerAndCustomDescriptionControls() {
        composeRule.setContent {
            PromptForgeTheme {
                StitchStudioPane(
                    globalPrompt = StackMetadata.DEFAULT_BLUEPRINTS.stitchGlobalPrompt,
                    screenPrompts = StackMetadata.DEFAULT_BLUEPRINTS.stitchScreenPrompts,
                    importSummary = null,
                    isParsingZip = false,
                    onPickStitchZip = {},
                    onCopyText = { _, _ -> },
                    onOpenDesignTab = {},
                    onOpenTasksTab = {},
                )
            }
        }

        composeRule.onNodeWithText("Prompt Bundler").assertIsDisplayed()
        composeRule.onNodeWithText("AI Enhance").assertIsDisplayed()
        composeRule.onNodeWithText("Custom Stitch Description (Optional)").assertIsDisplayed()

        composeRule.onNodeWithText("Custom Stitch Description (Optional)").performClick()
        composeRule.onNodeWithText("AI Flesh Out").assertIsDisplayed()
    }
}
