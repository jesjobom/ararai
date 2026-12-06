package com.jesjobom.ararai.chat

import com.jesjobom.ararai.engine.FakeLocalLlmEngine
import com.jesjobom.ararai.model.InferenceConfig
import com.jesjobom.ararai.model.LocalModel
import com.jesjobom.ararai.model.ModelInputCapabilities
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ChatSharedAudioDraftTest {
    @Test
    fun `shared audio joins the current draft without submitting`() = runTest {
        val store = InMemoryChatSessionStore()
        val viewModel = ChatViewModel(
            engine = FakeLocalLlmEngine(chunks = emptyList()),
            initialModel = LocalModel(
                id = "test",
                name = "Test model",
                filePath = "/tmp/model",
                inputCapabilities = ModelInputCapabilities(audio = true, image = true),
            ),
            inferenceConfig = InferenceConfig(contextTokens = 128, temperature = 0.7f, topP = 0.9f),
            sessionStore = store,
            scope = this,
        )
        val session = requireNotNull(viewModel.uiState.value.selectedSessionId)
        val audio = AudioPrompt("/tmp/shared.wav", "audio/wav")
        val image = ImageAttachment("/tmp/image.jpg", "image/jpeg")
        viewModel.onPromptChanged("Translate this")
        viewModel.attachImage(image)

        assertTrue(viewModel.placeSharedAudio(session) { audio })
        runCurrent()

        val state = viewModel.uiState.value
        assertEquals(session, state.selectedSessionId)
        assertEquals(audio, state.audioPrompt)
        assertEquals("Translate this", state.prompt)
        assertEquals(listOf(image), state.imageAttachments)
        assertTrue(store.getMessages(session).isEmpty())
        viewModel.close()
    }

    @Test
    fun `failed audio share into new chat never shows old messages or leaves a stale error`() = runTest {
        val store = InMemoryChatSessionStore()
        val original = store.createSession("Earlier chat")
        store.appendMessage(original.id, ChatRole.User, "Earlier message")
        val viewModel = ChatViewModel(
            engine = FakeLocalLlmEngine(chunks = emptyList()),
            initialModel = LocalModel(
                id = "test",
                name = "Test model",
                filePath = "/tmp/model",
                inputCapabilities = ModelInputCapabilities(audio = true),
            ),
            inferenceConfig = InferenceConfig(contextTokens = 128, temperature = 0.7f, topP = 0.9f),
            sessionStore = store,
            scope = this,
        )

        assertTrue(viewModel.placeSharedAudio(null) { throw java.io.IOException("Invalid input") })
        runCurrent()

        assertTrue(viewModel.uiState.value.selectedSessionId != original.id)
        assertTrue(viewModel.uiState.value.messages.isEmpty())
        assertEquals(com.jesjobom.ararai.ui.UserMessageKey.SharedAudioImportFailed, viewModel.uiState.value.errorKey)
        viewModel.onLeavingChat()
        viewModel.onEnteringChat()
        assertEquals(null, viewModel.uiState.value.errorKey)
        assertEquals(1, store.getMessages(original.id).size)
        viewModel.close()
    }
}
