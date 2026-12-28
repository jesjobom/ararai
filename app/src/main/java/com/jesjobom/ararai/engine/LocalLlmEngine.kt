package com.jesjobom.ararai.engine

import com.jesjobom.ararai.chat.AudioPrompt
import com.jesjobom.ararai.chat.ImageAttachment
import com.jesjobom.ararai.chat.MessageContent
import com.jesjobom.ararai.knowledge.KnowledgeSource
import com.jesjobom.ararai.knowledge.ToolFailureReason
import com.jesjobom.ararai.model.InferenceConfig
import com.jesjobom.ararai.model.LocalModel
import kotlinx.coroutines.flow.Flow

interface LocalLlmEngine {
    val supportsIncrementalConversation: Boolean
        get() = false

    suspend fun load(
        model: LocalModel,
        config: InferenceConfig,
    )

    suspend fun loadForWorkload(
        model: LocalModel,
        config: InferenceConfig,
        workload: LocalLlmWorkload,
    ) {
        load(model, config)
        prepare(workload)
    }

    suspend fun prepare(workload: LocalLlmWorkload) = Unit

    fun generate(request: PromptRequest): Flow<GenerationEvent>

    suspend fun reload(
        model: LocalModel,
        config: InferenceConfig,
    ) {
        unload()
        load(model, config)
    }

    suspend fun reloadWhenReady(
        model: LocalModel,
        config: InferenceConfig,
        awaitReady: suspend () -> Boolean,
    ): Boolean {
        unload()
        if (!awaitReady()) return false
        load(model, config)
        return true
    }

    suspend fun unload()
}

data class LocalLlmWorkload(
    val image: Boolean = false,
    val audio: Boolean = false,
) {
    companion object {
        val Audio = LocalLlmWorkload(audio = true)
    }
}

data class PromptRequest(
    val content: MessageContent,
    val chatMessages: List<PromptChatMessage> = defaultChatMessages(content),
    val reasoningEnabled: Boolean = false,
    val chatSessionId: String? = null,
    val advertisedToolNames: Set<String> = emptySet(),
    val ephemeralTools: List<EphemeralLocalLlmTool> = emptyList(),
) {
    constructor(prompt: String) : this(MessageContent.TextPrompt(prompt), userChatMessages(prompt))

    val prompt: String
        get() =
            when (content) {
                is MessageContent.TextPrompt -> content.text
                is MessageContent.AudioPromptContent -> content.audio.displayName ?: "Audio prompt"
            }

    val textPrompt: String?
        get() = (content as? MessageContent.TextPrompt)?.text

    val imageAttachments: List<ImageAttachment>
        get() = when (content) {
            is MessageContent.TextPrompt -> content.imageAttachments
            is MessageContent.AudioPromptContent -> content.imageAttachments
        }

    val audioPrompt: AudioPrompt?
        get() = (content as? MessageContent.AudioPromptContent)?.audio

    val plainChatPrompt: String
        get() = chatMessages.toPlainChatPrompt()

    companion object {
        private fun defaultChatMessages(content: MessageContent): List<PromptChatMessage> = when (content) {
            is MessageContent.TextPrompt -> userChatMessages(content.text)
            is MessageContent.AudioPromptContent -> userChatMessages(content.instruction)
        }

        private fun userChatMessages(prompt: String): List<PromptChatMessage> = if (prompt.isBlank()) {
            emptyList()
        } else {
            listOf(PromptChatMessage(PromptChatRole.User, prompt))
        }
    }
}

interface EphemeralLocalLlmTool {
    val name: String
    val descriptionJson: String

    fun execute(argumentsJson: String): String
}

data class PromptChatMessage(
    val role: PromptChatRole,
    val text: String,
)

enum class PromptChatRole(
    val templateRole: String,
    val transcriptLabel: String,
) {
    System("system", "System"),
    User("user", "User"),
    Assistant("assistant", "Assistant"),
}

fun List<PromptChatMessage>.toPlainChatPrompt(): String = this.filter { it.text.isNotBlank() }.let { messages ->
    buildString {
        messages.forEach { message ->
            append(message.role.transcriptLabel)
            append(": ")
            append(message.text.trim())
            append('\n')
        }
        append("Assistant:")
    }
}

sealed interface GenerationEvent {
    data class Token(
        val text: String,
    ) : GenerationEvent

    data class ReasoningToken(
        val text: String,
    ) : GenerationEvent

    data class Metrics(
        val value: GenerationMetrics,
    ) : GenerationEvent

    data class ConversationTokenCount(val value: Int) : GenerationEvent

    data class Failed(
        val message: String,
        val kind: GenerationFailureKind = GenerationFailureKind.Unexpected,
        val cause: Throwable? = null,
    ) : GenerationEvent

    data class ToolStarted(
        val toolName: String,
        val displayName: String = toolName,
    ) : GenerationEvent

    data class ToolFinished(
        val toolName: String,
        val sources: List<KnowledgeSource> = emptyList(),
        val failureReason: ToolFailureReason? = null,
        val authoritativeAnswer: String? = null,
    ) : GenerationEvent

    data object Completed : GenerationEvent
}

enum class GenerationFailureKind {
    Expected,
    Unexpected,
    ToolCallParsing,
}

data class GenerationMetrics(
    val timeToFirstTokenMillis: Long,
    val prefillTokenCount: Int,
    val prefillTokensPerSecond: Double,
    val decodeTokenCount: Int,
    val decodeTokensPerSecond: Double,
    val contextTokenCount: Int? = null,
)
