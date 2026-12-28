package com.jesjobom.ararai.chat

import com.jesjobom.ararai.engine.GenerationEvent
import com.jesjobom.ararai.engine.GenerationFailureKind
import com.jesjobom.ararai.engine.GenerationMetrics
import com.jesjobom.ararai.engine.LocalLlmEngine
import com.jesjobom.ararai.engine.PromptRequest
import com.jesjobom.ararai.model.InferenceConfig
import com.jesjobom.ararai.model.LocalModel
import com.jesjobom.ararai.model.ModelCatalog
import com.jesjobom.ararai.model.ModelStartupState
import com.jesjobom.ararai.reporting.DiagnosticOperationContext
import com.jesjobom.ararai.tools.OcrFormat
import com.jesjobom.ararai.ui.UserMessageKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

@Suppress("LongParameterList")
class ChatViewModel(
    private val engine: LocalLlmEngine,
    initialModel: LocalModel?,
    inferenceConfig: InferenceConfig,
    private val systemPrompt: String = ModelCatalog.DEFAULT_SYSTEM_PROMPT,
    private val conversationTurnSettingsProvider: (LocalModel?) -> ConversationTurnSettings = {
        ConversationTurnSettings(systemPrompt)
    },
    private val generationConfigProvider: (LocalModel, InferenceConfig) -> InferenceConfig = { _, config -> config },
    private val generationMetricsConsumer: (LocalModel, GenerationMetrics) -> Unit = { _, _ -> },
    private val unexpectedErrorConsumer: (Throwable, DiagnosticOperationContext) -> Unit = { _, _ -> },
    private val generationFailureConsumer: (GenerationEvent.Failed, DiagnosticOperationContext) -> Unit = { _, _ -> },
    private val sessionStore: ChatSessionStore = InMemoryChatSessionStore(),
    private val mediaRepository: ChatMediaRepository = NoOpChatMediaRepository,
    promptContextBuilder: PromptContextBuilder = PromptContextBuilder(),
    private val audioTranscriber: AudioTranscriber = UnavailableAudioTranscriber,
    private val audioSessionTitleProvider: () -> String = { "Voice message" },
    private val preferences: ChatPreferences = InMemoryChatPreferences(),
    private val conversationSelection: ConversationSelection = ConversationSelection(),
    private val conversationCoordinator: ConversationCoordinator =
        ConversationCoordinator(
            sessionStore = sessionStore,
            contextProjector = ConversationContextProjector(systemPrompt, promptContextBuilder),
        ),
    initialModelStatus: String =
        if (initialModel == null) {
            "Model unavailable"
        } else {
            ChatUiState.MODEL_AVAILABLE
        },
    scope: CoroutineScope = CoroutineScope(Dispatchers.Default),
    private val persistenceDispatcher: CoroutineDispatcher = Dispatchers.Unconfined,
    private val assistantPersistenceIntervalMillis: Long = DEFAULT_ASSISTANT_PERSISTENCE_INTERVAL_MILLIS,
    private val assistantPresentationIntervalMillis: Long = DEFAULT_ASSISTANT_PRESENTATION_INTERVAL_MILLIS,
    private val ocrDiagnostic: (suspend (String?, OcrFormat) -> String)? = null,
) {
    private val lifecycleJob = SupervisorJob()
    private val scope = CoroutineScope(scope.coroutineContext + lifecycleJob)
    private val closed = AtomicBoolean(false)

    init {
        require(assistantPersistenceIntervalMillis > 0L) {
            "Assistant persistence interval must be positive"
        }
        require(assistantPresentationIntervalMillis > 0L) {
            "Assistant presentation interval must be positive"
        }
    }

    private var model = initialModel
    private var inferenceConfig = inferenceConfig
    private var generationJob: Job? = null
    private var activeAssistantMessageId: String? = null
    private var assistantPersistenceJob: Job? = null
    private var assistantPresentationJob: Job? = null
    private var assistantBuffer: AssistantMessageBuffer? = null
    private var pendingResearchSources = emptyList<com.jesjobom.ararai.knowledge.KnowledgeSource>()
    private val assistantBufferLock = Any()
    private val messageWindowSizes = ConcurrentHashMap<String, Int>()
    private val submissionPending = AtomicBoolean(false)
    private val sessionMutationPending = AtomicBoolean(false)
    private val contextBoundaryRevision = AtomicLong(0L)
    private val shareScreenRevision = AtomicLong(0L)
    private var contextBoundaryJob: Job? = null
    private val initialSession =
        conversationSelection.currentSessionId
            ?.let { selected -> sessionStore.listSessions().firstOrNull { it.id == selected } }
            ?: sessionStore.ensureSession().also { conversationSelection.select(it.id) }
    private val _uiState =
        MutableStateFlow(
            ChatUiState(
                modelStatus = initialModelStatus,
                ocrDiagnosticEnabled = ocrDiagnostic != null,
                modelStatusKey =
                if (initialModelStatus == ChatUiState.MODEL_AVAILABLE) {
                    UserMessageKey.ModelAvailable
                } else {
                    null
                },
                canAttachImage = canUseChatImages(initialModel),
                canUseAudioPrompt = initialModel.canUseRecordedAudio(),
                canEnableReasoning = initialModel?.reasoningCapabilities?.request == true,
                canShowReasoning = initialModel?.reasoningCapabilities?.output == true,
                reasoningEnabled =
                preferences.reasoningEnabled.value &&
                    initialModel?.reasoningCapabilities?.request == true,
                showReasoning =
                preferences.showReasoning.value &&
                    initialModel?.reasoningCapabilities?.output == true,
                sessions = sessionStore.listSessions().toUiState(),
                selectedSessionId = initialSession.id,
                messages = displayedMessages(initialSession.id),
                hasOlderMessages = hasOlderMessages(initialSession.id),
                showAudioTranscriptions = preferences.showAudioTranscriptions.value,
            ),
        )

    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    init {
        refreshContextBoundary()
    }

    private fun refreshContextBoundary() {
        contextBoundaryJob?.cancel()
        val revision = contextBoundaryRevision.incrementAndGet()
        val snapshot = _uiState.value
        val sessionId = snapshot.selectedSessionId
        if (snapshot.isGenerating || sessionId == null) return
        val selectedModel = model
        if (selectedModel == null) {
            _uiState.update { it.copy(oldestIncludedContextMessageId = null, hasOmittedContextHistory = false) }
            return
        }
        val current = snapshot.toSubmittedContent(audioTranscriber.isAvailable)
        contextBoundaryJob = scope.launch {
            delay(CONTEXT_BOUNDARY_DEBOUNCE_MILLIS)
            val config = generationConfigProvider(selectedModel, inferenceConfig)
            val instruction = conversationTurnSettingsProvider(selectedModel).systemInstruction
            val projected = withContext(persistenceDispatcher) {
                conversationCoordinator.preview(sessionId, current, config, instruction)
            }
            _uiState.update { state ->
                if (
                    revision != contextBoundaryRevision.get() ||
                    state.selectedSessionId != sessionId ||
                    state.isGenerating
                ) {
                    state
                } else {
                    state.copy(
                        oldestIncludedContextMessageId = projected.oldestIncludedHistoryId,
                        hasOmittedContextHistory = projected.hasOmittedHistory,
                    )
                }
            }
        }
    }

    fun onPromptChanged(prompt: String) {
        _uiState.update { it.copy(prompt = prompt, error = null, errorKey = null) }
        refreshContextBoundary()
    }

    fun attachImage(image: ImageAttachment) {
        _uiState.update {
            if (!it.canAttachImage) {
                it
            } else {
                it.copy(imageAttachments = it.imageAttachments + image, error = null, errorKey = null)
            }
        }
        refreshContextBoundary()
    }

    fun removeImage(uri: String) {
        val removed = _uiState.value.imageAttachments.any { it.uri == uri }
        _uiState.update {
            it.copy(
                imageAttachments = it.imageAttachments.filterNot { image -> image.uri == uri },
                error = null,
                errorKey = null,
            )
        }
        if (removed) mediaRepository.deleteDraft(uri, sessionStore.referencedMediaUris())
        refreshContextBoundary()
    }

    fun useAudioPrompt(audio: AudioPrompt) {
        val current = _uiState.value
        _uiState.update {
            if (!it.canUseAudioPrompt) {
                it
            } else {
                it.copy(
                    audioPrompt = audio,
                    error = null,
                    errorKey = null,
                )
            }
        }
        if (current.canUseAudioPrompt) {
            deleteDraftMedia(listOfNotNull(current.audioPrompt?.uri?.takeUnless { it == audio.uri }))
        } else {
            deleteDraftMedia(listOf(audio.uri))
        }
        refreshContextBoundary()
    }

    fun clearAudioPrompt() {
        val removedUri = _uiState.value.audioPrompt?.uri
        _uiState.update { it.copy(audioPrompt = null, error = null, errorKey = null) }
        removedUri?.let { mediaRepository.deleteDraft(it, sessionStore.referencedMediaUris()) }
        refreshContextBoundary()
    }

    fun setReasoningEnabled(enabled: Boolean) {
        if (!_uiState.value.canEnableReasoning && enabled) return
        preferences.setReasoningEnabled(enabled)
        _uiState.update {
            it.copy(reasoningEnabled = enabled && it.canEnableReasoning, error = null, errorKey = null)
        }
    }

    fun setShowReasoning(show: Boolean) {
        if (!_uiState.value.canShowReasoning && show) return
        preferences.setShowReasoning(show)
        _uiState.update {
            it.copy(showReasoning = show && it.canShowReasoning, error = null, errorKey = null)
        }
    }

    fun setShowAudioTranscriptions(show: Boolean) {
        preferences.setShowAudioTranscriptions(show)
        _uiState.update { it.copy(showAudioTranscriptions = show) }
    }

    fun createSession() {
        if (closed.get()) return
        runSessionMutation(::createSessionAfterPersistenceDispatch)
    }

    private fun createSessionAfterPersistenceDispatch() {
        if (generationJob?.isActive == true) return
        deleteCurrentDraftMedia()
        val session = sessionStore.createSession("New chat")
        conversationSelection.select(session.id)
        messageWindowSizes[session.id] = INITIAL_MESSAGE_WINDOW_SIZE
        _uiState.update {
            it.copy(
                sessions = sessionStore.listSessions().toUiState(),
                selectedSessionId = session.id,
                messages = emptyList(),
                hasOlderMessages = false,
                oldestIncludedContextMessageId = null,
                hasOmittedContextHistory = false,
                prompt = "",
                imageAttachments = emptyList(),
                audioPrompt = null,
                toolInProgress = false,
                activeToolName = null,
                researchSources = emptyList(),
                error = null,
                errorKey = null,
            )
        }
    }

    fun selectSession(sessionId: String) {
        if (closed.get()) return
        runSessionMutation { selectSessionAfterPersistenceDispatch(sessionId) }
    }

    private fun selectSessionAfterPersistenceDispatch(sessionId: String) {
        if (generationJob?.isActive == true) return
        if (sessionStore.listSessions().none { it.id == sessionId }) return
        deleteCurrentDraftMedia()
        conversationSelection.select(sessionId)
        messageWindowSizes[sessionId] = INITIAL_MESSAGE_WINDOW_SIZE
        _uiState.update {
            it.copy(
                selectedSessionId = sessionId,
                sessions = sessionStore.listSessions().toUiState(),
                messages = displayedMessages(sessionId),
                hasOlderMessages = hasOlderMessages(sessionId),
                oldestIncludedContextMessageId = null,
                hasOmittedContextHistory = false,
                prompt = "",
                imageAttachments = emptyList(),
                audioPrompt = null,
                toolInProgress = false,
                activeToolName = null,
                researchSources = emptyList(),
                error = null,
                errorKey = null,
            )
        }
    }

    internal fun placeSharedContent(
        sessionId: String?,
        text: String = "",
        importImage: (() -> ImageAttachment)? = null,
    ): Boolean = runSessionMutation {
        if (generationJob?.isActive == true || submissionPending.get()) return@runSessionMutation
        if (sessionId != null && sessionStore.listSessions().none { it.id == sessionId }) return@runSessionMutation
        if (importImage != null && !_uiState.value.canAttachImage) {
            showShareError(UserMessageKey.SharedImageUnavailable)
            return@runSessionMutation
        }
        val image = try {
            importImage?.invoke()
        } catch (error: CancellationException) {
            throw error
        } catch (_: IOException) {
            showShareError(UserMessageKey.SharedImageImportFailed)
            return@runSessionMutation
        } catch (_: RuntimeException) {
            showShareError(UserMessageKey.SharedImageImportFailed)
            return@runSessionMutation
        }
        openShareDestination(sessionId)
        _uiState.update { state ->
            state.copy(prompt = text, imageAttachments = listOfNotNull(image).filter { state.canAttachImage })
        }
        if (image != null && _uiState.value.imageAttachments.none { it.uri == image.uri }) {
            deleteDraftMedia(listOf(image.uri))
            showShareError(UserMessageKey.SharedImageUnavailable)
        }
    }

    internal fun placeSharedAudio(sessionId: String?, importAudio: () -> AudioPrompt): Boolean = runSessionMutation {
        if (generationJob?.isActive == true || submissionPending.get()) return@runSessionMutation
        if (!hasShareTarget(sessionId)) return@runSessionMutation
        val screenRevision = shareScreenRevision.get()
        if (sessionId == null) openShareDestination(null)
        if (!_uiState.value.canUseAudioPrompt) {
            showShareError(UserMessageKey.SharedAudioUnavailable)
            return@runSessionMutation
        }
        val audio = try {
            importAudio()
        } catch (error: CancellationException) {
            throw error
        } catch (_: IOException) {
            showShareError(UserMessageKey.SharedAudioImportFailed, screenRevision)
            return@runSessionMutation
        } catch (_: RuntimeException) {
            showShareError(UserMessageKey.SharedAudioImportFailed, screenRevision)
            return@runSessionMutation
        }
        var attached = false
        try {
            if (shareScreenRevision.get() != screenRevision) return@runSessionMutation
            if (!_uiState.value.canUseAudioPrompt) {
                showShareError(UserMessageKey.SharedAudioUnavailable)
                return@runSessionMutation
            }
            if (sessionId != null && sessionId != _uiState.value.selectedSessionId) openShareDestination(sessionId)
            useAudioPrompt(audio)
            attached = _uiState.value.audioPrompt?.uri == audio.uri
        } finally {
            if (!attached) deleteDraftMedia(listOf(audio.uri))
        }
    }

    private fun hasShareTarget(sessionId: String?): Boolean {
        val sessions = sessionStore.listSessions()
        return sessionId == null || sessions.any { it.id == sessionId }
    }

    private fun openShareDestination(sessionId: String?) {
        if (sessionId == null) {
            createSessionAfterPersistenceDispatch()
        } else {
            selectSessionAfterPersistenceDispatch(sessionId)
        }
    }

    private fun showShareError(key: UserMessageKey, screenRevision: Long = shareScreenRevision.get()) {
        _uiState.update {
            if (shareScreenRevision.get() == screenRevision) it.copy(error = null, errorKey = key) else it
        }
    }

    fun renameCurrentSession(title: String) {
        val sessionId = _uiState.value.selectedSessionId ?: return
        renameSession(sessionId, title)
    }

    fun renameSession(
        sessionId: String,
        title: String,
    ) {
        if (closed.get()) return
        runSessionMutation { renameSessionAfterPersistenceDispatch(sessionId, title) }
    }

    private fun renameSessionAfterPersistenceDispatch(
        sessionId: String,
        title: String,
    ) {
        if (_uiState.value.sessions.none { it.id == sessionId }) return
        sessionStore.renameSession(sessionId, title)
        _uiState.update {
            it.copy(sessions = sessionStore.listSessions().toUiState(), error = null, errorKey = null)
        }
    }

    fun deleteCurrentSession() {
        val sessionId = _uiState.value.selectedSessionId ?: return
        deleteSession(sessionId)
    }

    fun deleteSession(sessionId: String) {
        if (closed.get()) return
        runSessionMutation { deleteSessionAfterPersistenceDispatch(sessionId) }
    }

    private fun deleteSessionAfterPersistenceDispatch(sessionId: String) {
        val current = _uiState.value
        if (current.sessions.size <= 1 || generationJob?.isActive == true) return

        val deletingSelectedSession = current.selectedSessionId == sessionId
        if (deletingSelectedSession) deleteCurrentDraftMedia()
        val deletedMedia = sessionStore.mediaUrisForSession(sessionId)
        sessionStore.deleteSession(sessionId)
        conversationSelection.clear(sessionId)
        mediaRepository.deleteUnreferenced(deletedMedia, sessionStore.referencedMediaUris())
        val next =
            if (current.selectedSessionId == sessionId) {
                sessionStore.ensureSession()
            } else {
                sessionStore.listSessions().first { it.id == current.selectedSessionId }
            }
        conversationSelection.select(next.id)
        _uiState.update {
            it.copy(
                sessions = sessionStore.listSessions().toUiState(),
                selectedSessionId = next.id,
                messages = displayedMessages(next.id),
                hasOlderMessages = hasOlderMessages(next.id),
                oldestIncludedContextMessageId = null,
                hasOmittedContextHistory = false,
                prompt = "",
                imageAttachments = if (deletingSelectedSession) emptyList() else it.imageAttachments,
                audioPrompt = if (deletingSelectedSession) null else it.audioPrompt,
                error = null,
                errorKey = null,
            )
        }
    }

    fun clearAllSessions() {
        if (closed.get()) return
        runSessionMutation(::clearAllSessionsAfterPersistenceDispatch)
    }

    private fun clearAllSessionsAfterPersistenceDispatch() {
        if (generationJob?.isActive == true) return

        val deletedMedia = sessionStore.referencedMediaUris()
        deleteCurrentDraftMedia()
        sessionStore.clearSessions()
        mediaRepository.deleteUnreferenced(deletedMedia, emptySet())
        val replacement = sessionStore.ensureSession()
        conversationSelection.select(replacement.id)
        activeAssistantMessageId = null
        _uiState.update {
            it.copy(
                sessions = sessionStore.listSessions().toUiState(),
                selectedSessionId = replacement.id,
                messages = emptyList(),
                hasOlderMessages = false,
                oldestIncludedContextMessageId = null,
                hasOmittedContextHistory = false,
                prompt = "",
                imageAttachments = emptyList(),
                audioPrompt = null,
                toolInProgress = false,
                activeToolName = null,
                researchSources = emptyList(),
                error = null,
                errorKey = null,
            )
        }
    }

    private fun runSessionMutation(block: () -> Unit): Boolean {
        if (closed.get() || !sessionMutationPending.compareAndSet(false, true)) return false
        _uiState.update { it.copy(isPersistenceBusy = true) }
        scope.launch(persistenceDispatcher) {
            try {
                block()
            } finally {
                sessionMutationPending.set(false)
                _uiState.update { it.copy(isPersistenceBusy = false) }
                refreshContextBoundary()
            }
        }
        return true
    }

    fun onModelStartupState(state: ModelStartupState) {
        if (closed.get()) return
        val current = _uiState.value
        if (state is ModelStartupState.Available) {
            val discardedUris =
                buildList {
                    if (!state.model.inputCapabilities.image) addAll(current.imageAttachments.map { it.uri })
                    if (!state.model.canUseRecordedAudio()) current.audioPrompt?.uri?.let(::add)
                }
            deleteDraftMedia(discardedUris)
        } else {
            deleteCurrentDraftMedia()
        }
        when (state) {
            ModelStartupState.Missing -> {
                model = null
                stopActiveGeneration()
                unloadEngine()
                _uiState.update {
                    it.copy(
                        modelStatus = "Model unavailable",
                        modelStatusKey = UserMessageKey.ModelUnavailable,
                        isLoadingModel = false,
                        isGenerating = false,
                        canRetryModelDownload = false,
                        canAttachImage = ocrDiagnostic != null,
                        canUseAudioPrompt = false,
                        canEnableReasoning = false,
                        canShowReasoning = false,
                        reasoningEnabled = false,
                        showReasoning = false,
                        imageAttachments = emptyList(),
                        audioPrompt = null,
                    )
                }
            }
            is ModelStartupState.Invalid -> {
                model = null
                stopActiveGeneration()
                unloadEngine()
                _uiState.update {
                    it.copy(
                        modelStatus = "Model unavailable",
                        modelStatusKey = UserMessageKey.ModelUnavailable,
                        isLoadingModel = false,
                        isGenerating = false,
                        canRetryModelDownload = false,
                        canAttachImage = ocrDiagnostic != null,
                        canUseAudioPrompt = false,
                        canEnableReasoning = false,
                        canShowReasoning = false,
                        reasoningEnabled = false,
                        showReasoning = false,
                        imageAttachments = emptyList(),
                        audioPrompt = null,
                    )
                }
            }
            is ModelStartupState.Downloading -> {
                model = null
                stopActiveGeneration()
                unloadEngine()
                _uiState.update {
                    it.copy(
                        modelStatus = state.downloadStatusText(),
                        modelStatusKey = null,
                        isLoadingModel = false,
                        isGenerating = false,
                        canRetryModelDownload = false,
                        canAttachImage = ocrDiagnostic != null,
                        canUseAudioPrompt = false,
                        canEnableReasoning = false,
                        canShowReasoning = false,
                        reasoningEnabled = false,
                        showReasoning = false,
                        imageAttachments = emptyList(),
                        audioPrompt = null,
                    )
                }
            }
            is ModelStartupState.Available -> {
                model = state.model
                inferenceConfig = requireNotNull(state.inference) {
                    "Selected Chat model does not define inference settings"
                }
                _uiState.update {
                    it.copy(
                        modelStatus = ChatUiState.MODEL_AVAILABLE,
                        modelStatusKey = UserMessageKey.ModelAvailable,
                        isLoadingModel = false,
                        canRetryModelDownload = false,
                        canAttachImage = canUseChatImages(state.model),
                        canUseAudioPrompt = state.model.canUseRecordedAudio(),
                        canEnableReasoning = state.model.reasoningCapabilities.request,
                        canShowReasoning = state.model.reasoningCapabilities.output,
                        reasoningEnabled =
                        preferences.reasoningEnabled.value && state.model.reasoningCapabilities.request,
                        showReasoning =
                        preferences.showReasoning.value && state.model.reasoningCapabilities.output,
                        imageAttachments = if (state.model.inputCapabilities.image) it.imageAttachments else emptyList(),
                        audioPrompt = if (state.model.canUseRecordedAudio()) it.audioPrompt else null,
                        error = null,
                        errorKey = null,
                    )
                }
            }
            is ModelStartupState.Failed -> {
                model = null
                stopActiveGeneration()
                unloadEngine()
                _uiState.update {
                    it.copy(
                        modelStatus = "Download failed: ${state.message}",
                        modelStatusKey = null,
                        isLoadingModel = false,
                        isGenerating = false,
                        canRetryModelDownload = true,
                        canAttachImage = ocrDiagnostic != null,
                        canUseAudioPrompt = false,
                        canEnableReasoning = false,
                        canShowReasoning = false,
                        reasoningEnabled = false,
                        showReasoning = false,
                        imageAttachments = emptyList(),
                        audioPrompt = null,
                    )
                }
            }
        }
        refreshContextBoundary()
    }

    private fun ModelStartupState.Downloading.downloadStatusText(): String {
        val total = totalBytes
        if (total == null || total <= 0L || bytesDownloaded <= 0L) {
            return "Downloading configured model"
        }

        val percent = ((bytesDownloaded * 100) / total).coerceIn(0, 100)
        return "Downloading configured model: $percent%"
    }

    fun submitPrompt() {
        if (closed.get()) return
        val requestedState = _uiState.value
        if (!requestedState.canSubmit || generationJob?.isActive == true) return
        if (!submissionPending.compareAndSet(false, true)) return
        _uiState.update { it.copy(isPersistenceBusy = true) }
        scope.launch(persistenceDispatcher) {
            try {
                submitPromptAfterPersistenceDispatch(requestedState)
            } finally {
                submissionPending.set(false)
                _uiState.update { it.copy(isPersistenceBusy = false) }
            }
        }
    }

    @Suppress("CyclomaticComplexMethod", "LongMethod", "ReturnCount")
    private fun submitPromptAfterPersistenceDispatch(current: ChatUiState) {
        if (generationJob?.isActive == true) return

        val sessionId = current.selectedSessionId ?: return
        val ocrFormat = current.ocrDiagnosticFormat
        if (ocrFormat != null) {
            submitOcrDiagnostic(sessionId, current, ocrFormat)
            return
        }
        val modelForRequest = model
        val inferenceForRequest =
            modelForRequest?.let { generationConfigProvider(it, inferenceConfig) } ?: inferenceConfig
        val submittedContent = current.toSubmittedContent(audioTranscriber.isAvailable)
        val submittedTitle =
            submittedContent.displayText.ifBlank {
                if ((submittedContent as? MessageContent.TextPrompt)?.imageAttachments?.isNotEmpty() == true) {
                    DEFAULT_IMAGE_PROMPT
                } else {
                    ""
                }
            }
        if (submittedContent !is MessageContent.AudioPromptContent || submittedContent.instruction.isNotBlank()) {
            maybeTitleSession(sessionId, submittedTitle)
        }
        val begunTurn = conversationCoordinator.beginUserTurn(sessionId, submittedContent)
        val history = begunTurn.history
        val userMessage = begunTurn.userMessage
        if (submittedContent is MessageContent.AudioPromptContent) {
            maybeTitleSessionFromAudio(sessionId, userMessage.id, submittedContent)
        }
        val requiresTranscriptionBeforeGeneration =
            submittedContent is MessageContent.AudioPromptContent && modelForRequest?.inputCapabilities?.audio != true
        if (!requiresTranscriptionBeforeGeneration) prepareAssistantMessage(sessionId, refresh = false)

        _uiState.update {
            it.copy(
                prompt = current.prompt,
                sessions = sessionStore.listSessions().toUiState(),
                messages = displayedMessages(sessionId),
                hasOlderMessages = hasOlderMessages(sessionId),
                isLoadingModel = true,
                isGenerating = true,
                toolInProgress = false,
                activeToolName = null,
                researchSources = emptyList(),
                error = null,
                errorKey = null,
            )
        }

        generationJob =
            scope.launch {
                if (modelForRequest == null) {
                    finalizeAssistantMessage()
                    _uiState.update {
                        it.copy(
                            isLoadingModel = false,
                            isGenerating = false,
                            error = null,
                            errorKey = UserMessageKey.ModelUnavailable,
                        )
                    }
                    return@launch
                }

                var diagnosticToolNames = emptySet<String>()
                try {
                    val turnSettings = conversationTurnSettingsProvider(modelForRequest)
                    diagnosticToolNames = turnSettings.advertisedToolNames
                    val effectiveContent =
                        if (submittedContent is MessageContent.AudioPromptContent) {
                            if (modelForRequest.inputCapabilities.audio) {
                                startAsyncTranscription(sessionId, userMessage.id, submittedContent)
                                submittedContent
                            } else {
                                transcribeAndPersist(sessionId, userMessage.id, submittedContent)
                                    ?: return@launch
                            }
                        } else {
                            submittedContent
                        }
                    val transcribedInput = (effectiveContent as? MessageContent.AudioPromptContent)
                        ?.takeIf { requiresTranscriptionBeforeGeneration }
                        ?.let { MessageContent.TextPrompt(it.displayText, it.imageAttachments) }
                    val projected =
                        conversationCoordinator.project(
                            sessionId = sessionId,
                            history = history,
                            current = transcribedInput ?: effectiveContent,
                            inferenceConfig = inferenceForRequest,
                            effectiveSystemPrompt = turnSettings.systemInstruction,
                        )
                    _uiState.update {
                        it.copy(
                            oldestIncludedContextMessageId = projected.oldestIncludedHistoryId,
                            hasOmittedContextHistory = projected.hasOmittedHistory,
                        )
                    }
                    // Like direct audio, transcribed audio uses only images attached to this turn.
                    val requestContent = transcribedInput ?: projected.requestContent
                    if (activeAssistantMessageId == null) prepareAssistantMessage(sessionId)
                    engine.load(modelForRequest, inferenceForRequest)
                    _uiState.update { it.copy(isLoadingModel = false) }

                    var latestContextTokenCount: Int? = null
                    var toolCalled = false
                    var authoritativeAnswerReceived = false
                    conversationCoordinator
                        .generate(
                            engine,
                            PromptRequest(
                                content = requestContent,
                                chatMessages = projected.messages,
                                reasoningEnabled = current.reasoningEnabled && modelForRequest.reasoningCapabilities.request,
                                chatSessionId = sessionId,
                                advertisedToolNames = turnSettings.advertisedToolNames,
                            ),
                        ).collect { event ->
                            when (event) {
                                is GenerationEvent.Token -> if (!authoritativeAnswerReceived) {
                                    appendAssistantToken(event.text)
                                }
                                is GenerationEvent.ReasoningToken -> appendAssistantReasoningToken(event.text)
                                is GenerationEvent.Metrics -> {
                                    latestContextTokenCount = event.value.contextTokenCount ?: latestContextTokenCount
                                    generationMetricsConsumer(modelForRequest, event.value)
                                }
                                is GenerationEvent.ConversationTokenCount -> latestContextTokenCount = event.value
                                is GenerationEvent.ToolStarted -> {
                                    _uiState.update {
                                        it.copy(
                                            toolInProgress = true,
                                            activeToolName = event.displayName,
                                            researchSources = pendingResearchSources,
                                        )
                                    }
                                }
                                is GenerationEvent.ToolFinished -> {
                                    toolCalled = true
                                    event.authoritativeAnswer?.let { answer ->
                                        authoritativeAnswerReceived = true
                                        appendAssistantContent { buffer ->
                                            buffer.text.clear()
                                            buffer.text.append(answer)
                                        }
                                    }
                                    pendingResearchSources =
                                        (pendingResearchSources + event.sources)
                                            .distinctBy { source -> source.canonicalUrl }
                                    _uiState.update {
                                        it.copy(
                                            toolInProgress = false,
                                            activeToolName = null,
                                            researchSources = pendingResearchSources,
                                        )
                                    }
                                }
                                is GenerationEvent.Failed -> {
                                    generationFailureConsumer(
                                        event,
                                        DiagnosticOperationContext(
                                            stage = "chat_generation",
                                            modelId = modelForRequest.id,
                                            runtime = modelForRequest.runtime.configValue,
                                            contextTokens = inferenceForRequest.contextTokens,
                                            reasoningEnabled = current.reasoningEnabled,
                                            enabledToolNames = diagnosticToolNames,
                                        ),
                                    )
                                    pendingResearchSources = emptyList()
                                    flushAssistantPresentation()
                                    flushAssistantMessage()
                                    val expectedFailure = event.kind == GenerationFailureKind.Expected
                                    _uiState.update {
                                        it.copy(
                                            isLoadingModel = false,
                                            isGenerating = false,
                                            toolInProgress = false,
                                            activeToolName = null,
                                            error = event.message.takeIf { expectedFailure },
                                            errorKey = UserMessageKey.GenerationFailed.takeUnless { expectedFailure },
                                        )
                                    }
                                }
                                GenerationEvent.Completed -> {
                                    markAssistantIncompleteWhenNeeded(
                                        latestContextTokenCount,
                                        inferenceForRequest.contextTokens,
                                        toolCalled,
                                    )
                                    attachSourcesToAssistant(pendingResearchSources)
                                    flushAssistantPresentation()
                                    flushAssistantMessage()
                                    _uiState.update {
                                        it.copy(
                                            isLoadingModel = false,
                                            isGenerating = false,
                                            toolInProgress = false,
                                            activeToolName = null,
                                            prompt = "",
                                            imageAttachments = emptyList(),
                                            audioPrompt = null,
                                            sessions = sessionStore.listSessions().toUiState(),
                                            completedAssistantMessageId = activeAssistantMessageId,
                                        )
                                    }
                                }
                            }
                        }
                } catch (error: Throwable) {
                    if (error is kotlinx.coroutines.CancellationException) return@launch
                    unexpectedErrorConsumer(
                        error,
                        DiagnosticOperationContext(
                            stage = "chat_generation",
                            modelId = modelForRequest.id,
                            runtime = modelForRequest.runtime.configValue,
                            contextTokens = inferenceForRequest.contextTokens,
                            reasoningEnabled = current.reasoningEnabled,
                            enabledToolNames = diagnosticToolNames,
                        ),
                    )
                    flushAssistantPresentation()
                    flushAssistantMessage()
                    _uiState.update {
                        it.copy(
                            isLoadingModel = false,
                            isGenerating = false,
                            error = error.message,
                            errorKey = if (error.message == null) UserMessageKey.GenerationFailed else null,
                        )
                    }
                } finally {
                    finalizeAssistantMessage()
                    refreshContextBoundary()
                }
            }
    }

    private fun submitOcrDiagnostic(sessionId: String, current: ChatUiState, format: OcrFormat) {
        val recognize = checkNotNull(ocrDiagnostic)
        val image = current.imageAttachments.singleOrNull()?.takeIf { current.audioPrompt == null }
        maybeTitleSession(sessionId, current.prompt.trim())
        conversationCoordinator.beginUserTurn(sessionId, current.toSubmittedContent(audioTranscriber.isAvailable))
        prepareAssistantMessage(sessionId)
        _uiState.update { it.copy(isGenerating = true, error = null, errorKey = null) }
        generationJob = scope.launch {
            try {
                val result = recognize(image?.uri, format)
                appendAssistantToken(result)
                flushAssistantPresentation()
                flushAssistantMessage()
                _uiState.update {
                    it.copy(
                        prompt = "",
                        imageAttachments = emptyList(),
                        audioPrompt = null,
                        completedAssistantMessageId = activeAssistantMessageId,
                    )
                }
            } finally {
                finalizeAssistantMessage()
                _uiState.update { it.copy(isGenerating = false) }
            }
        }
    }

    private fun prepareAssistantMessage(sessionId: String, refresh: Boolean = true) {
        val assistantMessage =
            conversationCoordinator
                .appendAssistant(sessionId, MessageContent.TextPrompt(""))
                .toChatMessage()
        activeAssistantMessageId = assistantMessage.id
        synchronized(assistantBufferLock) {
            assistantBuffer = AssistantMessageBuffer(assistantMessage.id)
        }
        if (refresh) refreshSession(sessionId)
    }

    private fun startAsyncTranscription(
        sessionId: String,
        messageId: String,
        content: MessageContent.AudioPromptContent,
    ) {
        if (!audioTranscriber.isAvailable) return
        scope.launch { transcribeAndPersist(sessionId, messageId, content) }
    }

    private suspend fun transcribeAndPersist(
        sessionId: String,
        messageId: String,
        content: MessageContent.AudioPromptContent,
    ): MessageContent.AudioPromptContent? = try {
        val result = audioTranscriber.transcribe(content.audio)
        val transcript = result.transcript.trim()
        check(transcript.isNotBlank()) { "No speech was recognized" }
        val completed = content.copy(
            transcript = transcript,
            transcriptionStatus = AudioTranscriptionStatus.Completed,
            transcriptionError = null,
            transcriptionFailureKind = null,
            transcriptionDiagnostic = result.diagnosticReport,
            transcriptionMayBeIncomplete = result.mayBeIncomplete,
            transcriptionIncompleteReason = result.incompleteReason,
        )
        sessionStore.updateMessage(messageId, completed)
        maybeTitleSessionFromTranscript(sessionId, transcript)
        refreshSession(sessionId)
        completed
    } catch (error: Throwable) {
        if (error is kotlinx.coroutines.CancellationException) throw error
        val typedFailure = (error as? AudioTranscriptionException)?.failure
        val message = typedFailure?.userMessage ?: error.message ?: "Audio transcription failed"
        sessionStore.updateMessage(
            messageId,
            content.copy(
                transcriptionStatus = AudioTranscriptionStatus.Failed,
                transcriptionError = message,
                transcriptionFailureKind = typedFailure?.kind ?: AudioTranscriptionFailureKind.Unknown,
                transcriptionDiagnostic = typedFailure?.diagnosticReport,
                transcriptionMayBeIncomplete = false,
                transcriptionIncompleteReason = null,
            ),
        )
        refreshSession(sessionId)
        if (model?.inputCapabilities?.audio != true) {
            _uiState.update {
                it.copy(isLoadingModel = false, isGenerating = false, error = message, errorKey = null)
            }
        }
        null
    }

    private fun refreshSession(sessionId: String) {
        _uiState.update { state ->
            if (state.selectedSessionId != sessionId) {
                state
            } else {
                state.copy(
                    sessions = sessionStore.listSessions().toUiState(),
                    messages = displayedMessages(sessionId),
                    hasOlderMessages = hasOlderMessages(sessionId),
                    messageDisplayRevision = state.messageDisplayRevision + 1,
                )
            }
        }
        if (!_uiState.value.isGenerating) refreshContextBoundary()
    }

    private fun maybeTitleSessionFromTranscript(sessionId: String, transcript: String) {
        val session = sessionStore.listSessions().firstOrNull { it.id == sessionId } ?: return
        if (session.title == "New chat" && sessionStore.getMessages(sessionId).firstOrNull()?.id != null) {
            sessionStore.renameSession(sessionId, transcript.take(42))
        }
    }

    private fun maybeTitleSessionFromAudio(
        sessionId: String,
        messageId: String,
        content: MessageContent.AudioPromptContent,
    ) {
        if (content.transcriptionStatus != AudioTranscriptionStatus.NotRequested) return
        val session = sessionStore.listSessions().firstOrNull { it.id == sessionId } ?: return
        val isFirstMessage = sessionStore.getMessages(sessionId).firstOrNull()?.id == messageId
        if (session.title == "New chat" && isFirstMessage) {
            sessionStore.renameSession(sessionId, audioSessionTitleProvider())
        }
    }

    private fun deleteCurrentDraftMedia() {
        val current = _uiState.value
        deleteDraftMedia(current.imageAttachments.map { it.uri } + listOfNotNull(current.audioPrompt?.uri))
    }

    private fun deleteDraftMedia(uris: Iterable<String>) {
        val persistedUris = sessionStore.referencedMediaUris()
        uris.forEach { mediaRepository.deleteDraft(it, persistedUris) }
    }

    fun onLeavingChat() {
        shareScreenRevision.incrementAndGet()
        stopActiveGeneration(userCancelled = true)
        _uiState.update {
            it.copy(
                isLoadingModel = false,
                isGenerating = false,
                toolInProgress = false,
                activeToolName = null,
                researchSources = emptyList(),
                error = null,
                errorKey = null,
            )
        }
        refreshContextBoundary()
    }

    fun onEnteringChat() {
        if (closed.get()) return
        if (generationJob?.isActive == true) return
        val session =
            conversationSelection.currentSessionId
                ?.let { selected -> sessionStore.listSessions().firstOrNull { it.id == selected } }
                ?: sessionStore.ensureSession().also { conversationSelection.select(it.id) }
        _uiState.update {
            it.copy(
                sessions = sessionStore.listSessions().toUiState(),
                selectedSessionId = session.id,
                messages = displayedMessages(session.id),
                hasOlderMessages = hasOlderMessages(session.id),
                oldestIncludedContextMessageId = null,
                hasOmittedContextHistory = false,
                messageDisplayRevision = it.messageDisplayRevision + 1,
            )
        }
        refreshContextBoundary()
    }

    fun loadOlderMessages() {
        if (closed.get()) return
        runSessionMutation(::loadOlderMessagesAfterPersistenceDispatch)
    }

    private fun loadOlderMessagesAfterPersistenceDispatch() {
        val sessionId = _uiState.value.selectedSessionId ?: return
        if (!_uiState.value.hasOlderMessages || _uiState.value.isLoadingOlderMessages) return
        _uiState.update { it.copy(isLoadingOlderMessages = true) }
        messageWindowSizes[sessionId] = messageWindowSize(sessionId) + MESSAGE_WINDOW_PAGE_SIZE
        _uiState.update {
            it.copy(
                messages = displayedMessages(sessionId),
                hasOlderMessages = hasOlderMessages(sessionId),
                isLoadingOlderMessages = false,
                messageDisplayRevision = it.messageDisplayRevision + 1L,
            )
        }
    }

    fun cancelGeneration() {
        if (closed.get()) return
        stopActiveGeneration(userCancelled = true)
        unloadEngine()
        _uiState.update {
            it.copy(
                isLoadingModel = false,
                isGenerating = false,
                toolInProgress = false,
                activeToolName = null,
                researchSources = emptyList(),
                error = null,
                errorKey = null,
            )
        }
        refreshContextBoundary()
    }

    fun close() {
        if (!closed.compareAndSet(false, true)) return
        generationJob?.cancel()
        assistantPersistenceJob?.cancel()
        assistantPresentationJob?.cancel()
        scope.cancel()
        _uiState.update {
            it.copy(
                isLoadingModel = false,
                isGenerating = false,
                isPersistenceBusy = false,
                toolInProgress = false,
                activeToolName = null,
            )
        }
    }

    private fun stopActiveGeneration(userCancelled: Boolean = false) {
        val cancelledTurn = userCancelled && _uiState.value.isGenerating
        generationJob?.cancel()
        generationJob = null
        if (cancelledTurn) {
            if (activeAssistantMessageId == null) {
                _uiState.value.selectedSessionId?.let { prepareAssistantMessage(it) }
            }
            appendAssistantContent { buffer ->
                buffer.completionStatus = AssistantCompletionStatus.Cancelled
                buffer.incompleteReason = null
            }
        }
        finalizeAssistantMessage()
    }

    private fun unloadEngine() {
        scope.launch {
            engine.unload()
        }
    }

    private fun appendAssistantToken(token: String) {
        appendAssistantContent { it.text.append(token) }
    }

    private fun appendAssistantReasoningToken(token: String) {
        appendAssistantContent { it.reasoning.append(token) }
    }

    private fun attachSourcesToAssistant(sources: List<com.jesjobom.ararai.knowledge.KnowledgeSource>) {
        if (sources.isEmpty()) return
        appendAssistantContent { it.sources = sources }
    }

    private fun markAssistantIncompleteWhenNeeded(
        nativeTokenCount: Int?,
        contextTokens: Int,
        toolCalled: Boolean,
    ) {
        appendAssistantContent { buffer ->
            val atCapacity = contextCapacityReached(nativeTokenCount, contextTokens)
            if (buffer.text.isBlank()) {
                buffer.completionStatus = AssistantCompletionStatus.Incomplete
                buffer.incompleteReason = when {
                    contextCapacityLikelyReached(nativeTokenCount, contextTokens) ->
                        AssistantIncompleteReason.ContextCapacityLikely
                    toolCalled -> AssistantIncompleteReason.AfterToolCall
                    else -> null
                }
            } else if (atCapacity) {
                buffer.completionStatus = AssistantCompletionStatus.PossiblyIncomplete
                buffer.incompleteReason = AssistantIncompleteReason.ContextCapacityLikely
            }
        }
    }

    private fun appendAssistantContent(update: (AssistantMessageBuffer) -> Unit) {
        val assistantMessageId = activeAssistantMessageId ?: return
        synchronized(assistantBufferLock) {
            val buffer = assistantBuffer?.takeIf { it.messageId == assistantMessageId } ?: return
            update(buffer)
            buffer.persistenceDirty = true
            buffer.presentationDirty = true
        }
        scheduleAssistantPresentation()
        scheduleAssistantPersistence()
    }

    private fun scheduleAssistantPresentation() {
        synchronized(assistantBufferLock) {
            if (assistantPresentationJob?.isActive == true || assistantBuffer?.presentationDirty != true) return
            assistantPresentationJob =
                scope.launch {
                    delay(assistantPresentationIntervalMillis)
                    flushAssistantPresentation()
                }
        }
    }

    private fun flushAssistantPresentation() {
        val pending =
            synchronized(assistantBufferLock) {
                assistantPresentationJob?.cancel()
                assistantPresentationJob = null
                val buffer = assistantBuffer?.takeIf { it.presentationDirty } ?: return
                buffer.presentationDirty = false
                buffer.messageId to buffer.snapshot()
            }
        _uiState.update { state ->
            val assistantIndex = state.messages.indexOfLast { it.id == pending.first }
            if (assistantIndex < 0) return@update state
            val updatedMessages = state.messages.toMutableList()
            updatedMessages[assistantIndex] = updatedMessages[assistantIndex].copy(content = pending.second)
            state.copy(
                messages = updatedMessages,
                messageDisplayRevision = state.messageDisplayRevision + 1L,
            )
        }
    }

    private fun scheduleAssistantPersistence() {
        synchronized(assistantBufferLock) {
            if (assistantPersistenceJob?.isActive == true || assistantBuffer?.persistenceDirty != true) return
            assistantPersistenceJob =
                scope.launch {
                    delay(assistantPersistenceIntervalMillis)
                    flushAssistantMessage()
                }
        }
    }

    private fun flushAssistantMessage() {
        val pending =
            synchronized(assistantBufferLock) {
                assistantPersistenceJob?.cancel()
                assistantPersistenceJob = null
                val buffer = assistantBuffer?.takeIf { it.persistenceDirty } ?: return
                buffer.persistenceDirty = false
                buffer.messageId to buffer.snapshot()
            }
        conversationCoordinator.updateMessage(pending.first, pending.second)
    }

    private fun finalizeAssistantMessage() {
        flushAssistantPresentation()
        flushAssistantMessage()
        synchronized(assistantBufferLock) {
            assistantPresentationJob?.cancel()
            assistantPresentationJob = null
            assistantPersistenceJob?.cancel()
            assistantPersistenceJob = null
            assistantBuffer = null
            activeAssistantMessageId = null
            pendingResearchSources = emptyList()
        }
    }

    private fun maybeTitleSession(
        sessionId: String,
        submittedPrompt: String,
    ) {
        val session = sessionStore.listSessions().firstOrNull { it.id == sessionId } ?: return
        if (session.title != "New chat" || sessionStore.getMessages(sessionId).isNotEmpty()) return
        sessionStore.renameSession(sessionId, submittedPrompt.take(42))
    }

    private fun ChatUiState.toSubmittedContent(transcriptionAvailable: Boolean): MessageContent = audioPrompt?.let {
        MessageContent.AudioPromptContent(
            audio = it,
            instruction = prompt.trim(),
            imageAttachments = imageAttachments,
            transcriptionStatus =
            if (transcriptionAvailable) AudioTranscriptionStatus.Pending else AudioTranscriptionStatus.NotRequested,
        )
    }
        ?: MessageContent.TextPrompt(
            text = prompt.trim(),
            imageAttachments = imageAttachments,
        )

    private fun canUseChatImages(model: LocalModel?): Boolean {
        val supportsImages = model?.inputCapabilities?.image == true
        return ocrDiagnostic != null || supportsImages
    }

    private fun LocalModel?.canUseRecordedAudio(): Boolean = this?.let {
        it.inputCapabilities.audio || (it.inputCapabilities.text && audioTranscriber.isAvailable)
    } == true

    private fun List<ChatSession>.toUiState(): List<ChatSessionUiState> = map { ChatSessionUiState(id = it.id, title = it.title) }

    private fun List<StoredChatMessage>.toChatMessages(): List<ChatMessage> = map { it.toChatMessage() }

    private fun displayedMessages(sessionId: String): List<ChatMessage> {
        val limit = messageWindowSize(sessionId)
        return sessionStore.getRecentMessages(sessionId, limit).toChatMessages()
    }

    private fun hasOlderMessages(sessionId: String): Boolean {
        val displayedCount = messageWindowSize(sessionId)
        return sessionStore.countMessages(sessionId) > displayedCount
    }

    private fun messageWindowSize(sessionId: String): Int {
        messageWindowSizes.putIfAbsent(sessionId, INITIAL_MESSAGE_WINDOW_SIZE)
        return checkNotNull(messageWindowSizes[sessionId])
    }

    private fun StoredChatMessage.toChatMessage(): ChatMessage = ChatMessage(
        role = role,
        content = content,
        id = id,
        createdAtMillis = createdAtMillis,
    )

    private class AssistantMessageBuffer(
        val messageId: String,
        val text: StringBuilder = StringBuilder(),
        val reasoning: StringBuilder = StringBuilder(),
        var sources: List<com.jesjobom.ararai.knowledge.KnowledgeSource> = emptyList(),
        var completionStatus: AssistantCompletionStatus = AssistantCompletionStatus.Complete,
        var incompleteReason: AssistantIncompleteReason? = null,
        var persistenceDirty: Boolean = false,
        var presentationDirty: Boolean = false,
    ) {
        fun snapshot(): MessageContent.TextPrompt = MessageContent.TextPrompt(
            text = text.toString(),
            reasoningText = reasoning.toString(),
            sources = sources,
            completionStatus = completionStatus,
            incompleteReason = incompleteReason,
        )
    }

    private companion object {
        const val DEFAULT_ASSISTANT_PERSISTENCE_INTERVAL_MILLIS = 250L
        const val DEFAULT_ASSISTANT_PRESENTATION_INTERVAL_MILLIS = 50L
        const val INITIAL_MESSAGE_WINDOW_SIZE = 100
        const val MESSAGE_WINDOW_PAGE_SIZE = 100
        const val CONTEXT_BOUNDARY_DEBOUNCE_MILLIS = 150L
    }
}

private fun contextCapacityLikelyReached(usedTokens: Int?, contextTokens: Int): Boolean {
    usedTokens ?: return false
    return contextTokens > 0 && usedTokens >= contextTokens - 8
}

private fun contextCapacityReached(usedTokens: Int?, contextTokens: Int): Boolean {
    usedTokens ?: return false
    return contextTokens > 0 && usedTokens >= contextTokens
}
