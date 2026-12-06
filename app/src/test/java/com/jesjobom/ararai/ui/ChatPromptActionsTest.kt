package com.jesjobom.ararai.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class ChatPromptActionsTest {
    @Test
    fun `targets exclude absent draft modalities`() {
        assertEquals(emptyList<PromptTarget>(), promptTargets(" ", hasImage = false, hasAudio = false))
        assertEquals(listOf(PromptTarget.Audio), promptTargets("", hasImage = false, hasAudio = true))
        assertEquals(PromptTarget.entries, promptTargets("draft", hasImage = true, hasAudio = true))
    }

    @Test
    fun `describe and transcribe only target compatible attachments`() {
        val common = listOf(PromptAction.Summarize, PromptAction.Explain, PromptAction.Translate)
        assertEquals(common, PromptTarget.Text.actions())
        assertEquals(common + PromptAction.Describe, PromptTarget.Image.actions())
        assertEquals(common + PromptAction.Transcribe, PromptTarget.Audio.actions())
    }

    @Test
    fun `instruction preserves draft text and its formatting`() {
        assertEquals("Summarize.\n\n  draft\n", preparePrompt("Summarize.", "  draft\n"))
        assertEquals("Describe.", preparePrompt("Describe.", ""))
    }
}
