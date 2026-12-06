package com.jesjobom.ararai

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.jesjobom.ararai.ui.ChatSendButton
import com.jesjobom.ararai.ui.PromptTarget
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ChatPromptActionGestureTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun longPressPreparesDraftAndOnlyTapSends() {
        var draft = ""
        var submissions = 0
        composeRule.setContent {
            MaterialTheme {
                ChatSendButton(
                    prompt = "Original draft",
                    targets = listOf(PromptTarget.Audio),
                    enabled = true,
                    onSubmit = { submissions++ },
                    onPromptChanged = { draft = it },
                )
            }
        }

        composeRule.onNodeWithContentDescription("Send").performTouchInput { longClick() }
        composeRule.onNodeWithText("Transcribe audio").performClick()
        composeRule.runOnIdle {
            assertEquals(
                "Transcribe what was said in this voice message in its original language.\n\nOriginal draft",
                draft,
            )
            assertEquals(0, submissions)
        }

        composeRule.onNodeWithContentDescription("Send").performClick()
        composeRule.runOnIdle { assertEquals(1, submissions) }
    }
}
