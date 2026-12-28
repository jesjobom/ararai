package com.jesjobom.ararai.chat

import com.jesjobom.ararai.knowledge.KnowledgeSource
import com.jesjobom.ararai.tools.OcrFormat
import com.jesjobom.ararai.ui.UserMessageKey

data class ChatUiState(
    val modelStatus: String,
    val modelStatusKey: UserMessageKey? = null,
    val prompt: String = "",
    val imageAttachments: List<ImageAttachment> = emptyList(),
    val audioPrompt: AudioPrompt? = null,
    val canAttachImage: Boolean = false,
    val canUseAudioPrompt: Boolean = false,
    val canEnableReasoning: Boolean = false,
    val canShowReasoning: Boolean = false,
    val reasoningEnabled: Boolean = false,
    val showReasoning: Boolean = false,
    val showAudioTranscriptions: Boolean = true,
    val sessions: List<ChatSessionUiState> = emptyList(),
    val selectedSessionId: String? = null,
    val messages: List<ChatMessage> = emptyList(),
    val hasOlderMessages: Boolean = false,
    val oldestIncludedContextMessageId: String? = null,
    val hasOmittedContextHistory: Boolean = false,
    val isLoadingOlderMessages: Boolean = false,
    val isPersistenceBusy: Boolean = false,
    val messageDisplayRevision: Long = 0L,
    val completedAssistantMessageId: String? = null,
    val isLoadingModel: Boolean = false,
    val isGenerating: Boolean = false,
    val toolInProgress: Boolean = false,
    val activeToolName: String? = null,
    val researchSources: List<KnowledgeSource> = emptyList(),
    val canRetryModelDownload: Boolean = false,
    val error: String? = null,
    val errorKey: UserMessageKey? = null,
    val ocrDiagnosticEnabled: Boolean = false,
) {
    val canSubmit: Boolean
        get() =
            (ocrDiagnosticFormat != null || modelStatus == MODEL_AVAILABLE) &&
                selectedSessionId != null &&
                hasSubmittableDraft &&
                !isLoadingModel &&
                !isGenerating &&
                !isPersistenceBusy

    internal val ocrDiagnosticFormat: OcrFormat?
        get() {
            if (!ocrDiagnosticEnabled) return null
            val command = prompt.trim()
            return if (command == "/ocr") {
                OcrFormat.Text
            } else {
                command.removePrefix("/ocr ").takeIf { it != command }?.trim()?.let(OcrFormat::fromWireName)
            }
        }

    val hasSubmittableDraft: Boolean
        get() = prompt.isNotBlank() || imageAttachments.isNotEmpty() || audioPrompt != null

    val canDeleteCurrentSession: Boolean
        get() = selectedSessionId != null && sessions.size > 1

    companion object {
        const val MODEL_AVAILABLE = "Model available"
    }
}

data class ChatSessionUiState(
    val id: String,
    val title: String,
)

data class ChatMessage(
    val role: ChatRole,
    val content: MessageContent,
    val id: String = "",
    val createdAtMillis: Long = 0L,
) {
    constructor(
        role: ChatRole,
        text: String,
        id: String = "",
        createdAtMillis: Long = 0L,
    ) : this(
        role = role,
        content = MessageContent.TextPrompt(text = text),
        id = id,
        createdAtMillis = createdAtMillis,
    )

    val text: String
        get() = content.displayText
}

sealed interface MessageContent {
    data class TextPrompt(
        val text: String,
        val imageAttachments: List<ImageAttachment> = emptyList(),
        val reasoningText: String = "",
        val sources: List<KnowledgeSource> = emptyList(),
        val completionStatus: AssistantCompletionStatus = AssistantCompletionStatus.Complete,
        val incompleteReason: AssistantIncompleteReason? = null,
    ) : MessageContent

    data class AudioPromptContent(
        val audio: AudioPrompt,
        val imageAttachments: List<ImageAttachment> = emptyList(),
        val transcript: String? = null,
        val transcriptionStatus: AudioTranscriptionStatus = AudioTranscriptionStatus.NotRequested,
        val transcriptionError: String? = null,
        val transcriptionFailureKind: AudioTranscriptionFailureKind? = null,
        val transcriptionDiagnostic: String? = null,
        val transcriptionMayBeIncomplete: Boolean = false,
        val transcriptionIncompleteReason: String? = null,
        val instruction: String = "",
    ) : MessageContent
}

enum class AssistantCompletionStatus {
    Complete,
    Incomplete,
    Cancelled,
    PossiblyIncomplete,
}

enum class AssistantIncompleteReason {
    ContextCapacityLikely,
    AfterToolCall,
}

enum class AudioTranscriptionStatus { NotRequested, Pending, Completed, Failed }

enum class AudioTranscriptionFailureKind {
    EmptyResults,
    RecognizerError,
    InvalidAudio,
    PipeWriteFailure,
    Unavailable,
    Timeout,
    Unknown,
}

data class ImageAttachment(
    val uri: String,
    val mimeType: String,
    val displayName: String? = null,
    val byteSize: Long? = null,
)

data class AudioPrompt(
    val uri: String,
    val mimeType: String,
    val displayName: String? = null,
    val byteSize: Long? = null,
    val durationMillis: Long? = null,
)

val MessageContent.displayText: String
    get() =
        when (this) {
            is MessageContent.TextPrompt -> text
            is MessageContent.AudioPromptContent ->
                if (transcriptionStatus != AudioTranscriptionStatus.Completed || transcript.isNullOrBlank()) {
                    instruction
                } else if (instruction.isBlank()) {
                    transcript
                } else {
                    "$instruction\n\nAudio transcript:\n$transcript"
                }
        }

enum class ChatRole {
    User,
    Assistant,
}
