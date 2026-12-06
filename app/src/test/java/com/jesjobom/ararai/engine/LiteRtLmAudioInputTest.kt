package com.jesjobom.ararai.engine

import com.jesjobom.ararai.chat.AudioPrompt
import com.jesjobom.ararai.chat.ImageAttachment
import com.jesjobom.ararai.chat.MessageContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LiteRtLmAudioInputTest {
    @Test
    fun `builds LiteRT contents with current audio and textual chat context`() {
        val audio = AudioPrompt("file:///tmp/current.wav", "audio/wav")
        val request =
            PromptRequest(
                content = MessageContent.AudioPromptContent(audio),
                chatMessages =
                listOf(
                    PromptChatMessage(PromptChatRole.System, "Be useful."),
                    PromptChatMessage(PromptChatRole.User, "Earlier question"),
                    PromptChatMessage(PromptChatRole.Assistant, "Earlier answer"),
                ),
            )

        val contents = request.toLiteRtInputParts()

        assertEquals(listOf("/tmp/current.wav"), contents.filterIsInstance<LiteRtInputPart.AudioFile>().map { it.path })
        val context = contents.filterIsInstance<LiteRtInputPart.Text>().single().text
        assertTrue(context.contains("System: Be useful."))
        assertTrue(context.contains("User: Earlier question"))
        assertTrue(context.contains("Assistant: Earlier answer"))
    }

    @Test
    fun `builds current LiteRT parts in instruction audio image order`() {
        val request =
            PromptRequest(
                content =
                MessageContent.AudioPromptContent(
                    audio = AudioPrompt("file:///tmp/current.wav", "audio/wav"),
                    imageAttachments =
                    listOf(ImageAttachment("file:///tmp/current.jpg", "image/jpeg")),
                    instruction = "Traduza o áudio para português.",
                ),
            )

        assertEquals(
            listOf(
                LiteRtInputPart.Text("Traduza o áudio para português."),
                LiteRtInputPart.AudioFile("/tmp/current.wav"),
                LiteRtInputPart.ImageFile("/tmp/current.jpg"),
            ),
            request.toCurrentLiteRtInputParts(),
        )
    }
}
