@file:Suppress("TooManyFunctions", "MaxLineLength", "ReturnCount")

package com.jesjobom.ararai.ui

import android.util.Log
import com.jesjobom.ararai.BuildConfig
import com.jesjobom.ararai.engine.ImmediateLocalLlmRecoveryGate
import com.jesjobom.ararai.engine.LocalLlmEngine
import com.jesjobom.ararai.engine.LocalLlmRecoveryGate
import com.jesjobom.ararai.model.InferenceConfig
import com.jesjobom.ararai.model.LocalModel
import com.jesjobom.ararai.widget.managed.ConfirmedWidgetRevision
import com.jesjobom.ararai.widget.managed.ManagedWidgetApplicationServices
import com.jesjobom.ararai.widget.managed.ManagedWidgetAuthoringPipeline
import com.jesjobom.ararai.widget.managed.ManagedWidgetDefinition
import com.jesjobom.ararai.widget.managed.ManagedWidgetExecutionStatus
import com.jesjobom.ararai.widget.managed.OfficialWidget
import com.jesjobom.ararai.widget.managed.RETIRED_LOCAL_DATE_ID
import com.jesjobom.ararai.widget.managed.ValidatedWidgetDraft
import com.jesjobom.ararai.widget.managed.WidgetAuthoringAttemptFailure
import com.jesjobom.ararai.widget.managed.WidgetAuthoringContextBuilder
import com.jesjobom.ararai.widget.managed.WidgetAuthoringPipelineModelController
import com.jesjobom.ararai.widget.managed.WidgetAuthoringPipelineResult
import com.jesjobom.ararai.widget.managed.WidgetAuthoringPipelineValidator
import com.jesjobom.ararai.widget.managed.WidgetAuthoringProgress
import com.jesjobom.ararai.widget.managed.WidgetAuthoringRoundLifecycle
import com.jesjobom.ararai.widget.managed.WidgetAuthoringStage
import com.jesjobom.ararai.widget.managed.WidgetAuthoringStageFailureCode
import com.jesjobom.ararai.widget.managed.WidgetConfirmationMode
import com.jesjobom.ararai.widget.managed.WidgetConfirmationResult
import com.jesjobom.ararai.widget.managed.WidgetDraftBuilder
import com.jesjobom.ararai.widget.managed.WidgetDraftConfirmationService
import com.jesjobom.ararai.widget.managed.WidgetDraftDiff
import com.jesjobom.ararai.widget.managed.WidgetDraftSummary
import com.jesjobom.ararai.widget.managed.WidgetProgramRevision
import com.jesjobom.ararai.widget.managed.WidgetRunRecord
import com.jesjobom.ararai.widget.managed.WidgetToolCallingDiagnosticEnvironment
import com.jesjobom.ararai.widget.managed.WidgetToolCallingDiagnosticMode
import com.jesjobom.ararai.widget.managed.WidgetToolCallingDiagnosticReport
import com.jesjobom.ararai.widget.managed.WidgetToolCallingDiagnosticRunner
import com.jesjobom.ararai.widget.managed.consentDigest
import com.jesjobom.ararai.widget.managed.diffWidgetDraft
import com.jesjobom.ararai.widget.managed.forAuthoringCharacterization
import com.jesjobom.ararai.widget.managed.isOfficialWidget
import com.jesjobom.ararai.widget.runtime.QuickJsWidgetJavaScriptEngine
import com.jesjobom.ararai.widget.runtime.WidgetJavaScriptEngine
import com.jesjobom.ararai.widget.runtime.WidgetPresentationCodec
import com.jesjobom.ararai.widget.runtime.WidgetPresentationNode
import com.jesjobom.ararai.widget.runtime.WidgetProgramParser
import com.jesjobom.ararai.widget.runtime.WidgetProgramValidationResult
import com.jesjobom.ararai.widget.runtime.WidgetRuntimeContext
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

internal data class ManagedWidgetListItemUiState(
    val definition: ManagedWidgetDefinition,
    val latestRun: WidgetRunRecord?,
) {
    val stale: Boolean
        get() = definition.lastAttemptAtMillis != null &&
            definition.lastAttemptAtMillis != definition.lastSuccessAtMillis
}

internal data class ManagedWidgetDetailUiState(
    val definition: ManagedWidgetDefinition,
    val revision: WidgetProgramRevision,
    val revisions: List<WidgetProgramRevision>,
    val runs: List<WidgetRunRecord>,
    val presentation: WidgetPresentationNode?,
    val presentationCompletedAtMillis: Long?,
    val presentationInvalid: Boolean,
    val persisted: Boolean = true,
) {
    val latestRun: WidgetRunRecord?
        get() = runs.firstOrNull()

    val stale: Boolean
        get() = definition.lastAttemptAtMillis != null &&
            definition.lastAttemptAtMillis != definition.lastSuccessAtMillis
}

internal data class ManagedWidgetDraftUiState(
    val widgetId: String?,
    val draft: ValidatedWidgetDraft,
    val diff: WidgetDraftDiff?,
)

internal sealed interface ManagedWidgetDraftGenerationResult {
    data class Ready(val value: ManagedWidgetDraftUiState) : ManagedWidgetDraftGenerationResult
    data object ModelUnavailable : ManagedWidgetDraftGenerationResult
    data object ModelLoadFailed : ManagedWidgetDraftGenerationResult
    data object MissingWidget : ManagedWidgetDraftGenerationResult
    data class Unachievable(val reason: String) : ManagedWidgetDraftGenerationResult
    data class NeedsClarification(val question: String) : ManagedWidgetDraftGenerationResult
    data class StageFailed(
        val stage: WidgetAuthoringStage,
        val code: WidgetAuthoringStageFailureCode,
    ) : ManagedWidgetDraftGenerationResult
    data object GenerationTimedOut : ManagedWidgetDraftGenerationResult
}

internal class ManagedWidgetsController(
    private val services: ManagedWidgetApplicationServices,
    private val localLlmEngine: LocalLlmEngine,
    private val widgetJavaScriptEngine: WidgetJavaScriptEngine = QuickJsWidgetJavaScriptEngine(),
    private val runtimeContextProvider: () -> WidgetRuntimeContext = ::currentManagedWidgetRuntimeContext,
    private val recoveryGate: LocalLlmRecoveryGate = ImmediateLocalLlmRecoveryGate,
) {
    private val toolCallingDiagnostic = WidgetToolCallingDiagnosticRunner(
        engine = localLlmEngine,
        registry = services.toolRegistry,
        javascriptEngine = widgetJavaScriptEngine,
        runtimeContextProvider = runtimeContextProvider,
        recoveryGate = recoveryGate,
    )
    private val draftBuilder = WidgetDraftBuilder(
        registry = services.toolRegistry,
        planner = com.jesjobom.ararai.widget.managed.JavaScriptWidgetDraftPlanner(widgetJavaScriptEngine),
    )
    private val authoring = ManagedWidgetAuthoringPipeline(
        modelController = WidgetAuthoringPipelineModelController(localLlmEngine, recoveryGate = recoveryGate),
        validator = WidgetAuthoringPipelineValidator(services.toolRegistry, widgetJavaScriptEngine),
        draftBuilder = draftBuilder,
        registry = services.toolRegistry,
    )

    private val confirmations = WidgetDraftConfirmationService(services.schedules)

    suspend fun loadList(): List<ManagedWidgetListItemUiState> {
        val definitions = services.repository.listDefinitions()
        val catalogIds = OfficialWidget.entries.mapTo(mutableSetOf()) { it.id }
        val (activated, existing) = definitions.filterNot { it.id == RETIRED_LOCAL_DATE_ID }
            .partition { it.id in catalogIds }
        val byId = activated.associateBy { it.id }
        val savedItems = existing.map { definition ->
            ManagedWidgetListItemUiState(definition, services.repository.listRuns(definition.id).firstOrNull())
        }
        return savedItems + OfficialWidget.entries.map { entry ->
            val definition = byId[entry.id]
            ManagedWidgetListItemUiState(
                definition ?: entry.previewDefinition(),
                definition?.let { services.repository.listRuns(it.id).firstOrNull() },
            )
        }
    }

    suspend fun loadDetail(widgetId: String): ManagedWidgetDetailUiState? {
        val definition = services.repository.listDefinitions().firstOrNull { it.id == widgetId }
            ?: return OfficialWidget.find(widgetId)?.let { entry ->
                ManagedWidgetDetailUiState(
                    definition = entry.previewDefinition(),
                    revision = entry.previewRevision(),
                    revisions = emptyList(),
                    runs = emptyList(),
                    presentation = null,
                    presentationCompletedAtMillis = null,
                    presentationInvalid = false,
                    persisted = false,
                )
            }
        val revision = services.repository.activeRevision(widgetId) ?: return null
        val revisions = services.repository.listRevisions(widgetId)
        val runs = services.repository.listRuns(widgetId)
        val cache = services.repository.cachedPresentation(widgetId)
        val presentation = cache?.let { runCatching { WidgetPresentationCodec.decodeCached(it.presentationJson) }.getOrNull() }
        return ManagedWidgetDetailUiState(
            definition = definition,
            revision = revision,
            revisions = revisions,
            runs = runs,
            presentation = presentation,
            presentationCompletedAtMillis = cache?.completedAtMillis,
            presentationInvalid = cache != null && presentation == null,
        )
    }

    suspend fun refresh(widgetId: String): ManagedWidgetExecutionStatus = services.manualRefresh.refresh(widgetId).also { status ->
        if (status == ManagedWidgetExecutionStatus.Completed || status == ManagedWidgetExecutionStatus.RetryableFailure) {
            services.schedules.resetPeriodicBaseline(widgetId)
        }
    }

    suspend fun presentDraft(
        widgetId: String?,
        draft: ValidatedWidgetDraft,
    ): ManagedWidgetDraftUiState {
        val existing = widgetId?.let { loadExisting(it) }
        return ManagedWidgetDraftUiState(
            widgetId = widgetId,
            draft = draft,
            diff = existing?.let { diffWidgetDraft(it.first, it.second, draft) },
        )
    }

    suspend fun setEnabled(widgetId: String, enabled: Boolean): ManagedWidgetDefinition = services.schedules.setEnabled(widgetId, enabled)

    suspend fun setPeriodicIntervalHours(widgetId: String, intervalHours: Long?): ManagedWidgetDefinition = services.schedules.setPeriodicIntervalHours(widgetId, intervalHours)

    suspend fun delete(widgetId: String) = services.schedules.delete(widgetId)

    suspend fun duplicate(widgetId: String): ManagedWidgetDefinition? {
        if (isOfficialWidget(widgetId)) return null
        val definition = services.repository.listDefinitions().firstOrNull { it.id == widgetId } ?: return null
        val revision = services.repository.activeRevision(widgetId) ?: return null
        val parsed = WidgetProgramParser.parse(revision.manifestJson, revision.source)
        if (parsed !is WidgetProgramValidationResult.Valid) return null
        val capabilities = parsed.program.manifest.capabilities
        val summary = WidgetDraftSummary(
            displayName = duplicateName(definition.displayName),
            enabledIntent = false,
            periodicIntervalHours = definition.periodicIntervalHours,
            tools = capabilities.tools,
            runtimeValues = capabilities.runtimeValues,
            presentation = capabilities.presentation,
            plannedToolIds = emptyList(),
        )
        return services.schedules.createConfirmed(
            ConfirmedWidgetRevision(
                displayName = summary.displayName,
                enabled = false,
                periodicIntervalHours = summary.periodicIntervalHours,
                manifestJson = parsed.program.canonicalManifestJson,
                source = parsed.program.source,
                programDigest = revision.programDigest,
                consentDigest = consentDigest(revision.programDigest, summary),
                initialPrompt = revision.initialPrompt,
            ),
        )
    }

    suspend fun generateDraft(
        model: LocalModel?,
        inference: InferenceConfig?,
        instruction: String,
        widgetId: String?,
        onProgress: (WidgetAuthoringProgress) -> Unit = {},
    ): ManagedWidgetDraftGenerationResult {
        val existing = widgetId?.let { loadExisting(it) }
        if (widgetId != null && existing == null) return ManagedWidgetDraftGenerationResult.MissingWidget
        val prompt = WidgetAuthoringContextBuilder.build(
            userInstruction = instruction,
            toolContracts = services.toolRegistry.descriptors(),
            currentDefinition = existing?.first,
            currentRevision = existing?.second,
        )
        return when (
            val generated = authoring.generate(
                model,
                inference,
                prompt,
                runtimeContextProvider(),
                onProgress,
            )
        ) {
            is WidgetAuthoringPipelineResult.DraftReady -> ManagedWidgetDraftGenerationResult.Ready(
                ManagedWidgetDraftUiState(
                    widgetId = widgetId,
                    draft = generated.draft,
                    diff = existing?.let { diffWidgetDraft(it.first, it.second, generated.draft) },
                ),
            )
            WidgetAuthoringPipelineResult.ModelUnavailable -> ManagedWidgetDraftGenerationResult.ModelUnavailable
            WidgetAuthoringPipelineResult.ModelLoadFailed -> ManagedWidgetDraftGenerationResult.ModelLoadFailed
            is WidgetAuthoringPipelineResult.Unachievable -> ManagedWidgetDraftGenerationResult.Unachievable(
                generated.reason,
            )
            is WidgetAuthoringPipelineResult.NeedsClarification -> {
                ManagedWidgetDraftGenerationResult.NeedsClarification(generated.question)
            }
            is WidgetAuthoringPipelineResult.StageFailed -> ManagedWidgetDraftGenerationResult.StageFailed(
                generated.stage,
                generated.code,
            )
            WidgetAuthoringPipelineResult.TimedOut -> ManagedWidgetDraftGenerationResult.GenerationTimedOut
        }
    }

    /**
     * Controlled background-authoring probe: runs the complete pipeline with
     * the fixed diagnostic prompt and without model eligibility gating, so the
     * pending physical validation can exercise the background job lifecycle
     * (single-flight, notification, cancellation, device-state deferral) with
     * the installed test models. Nothing is persisted: the probe stores no
     * widget, revision, or schedule. Each round emits sanitized lifecycle
     * lines under the ArarAI.WidgetDiagnostic tag (debug builds only).
     */
    suspend fun runBackgroundAuthoringProbe(
        model: LocalModel,
        inference: InferenceConfig,
        onProgress: (WidgetAuthoringProgress) -> Unit = {},
    ): ManagedWidgetDraftGenerationResult {
        val prompt = WidgetAuthoringContextBuilder.build(
            userInstruction = TOOL_CALLING_DIAGNOSTIC_PROMPT,
            toolContracts = services.toolRegistry.descriptors(),
        )
        val trace = WidgetProbeTrace()
        // This non-persistent probe intentionally characterizes the selected
        // candidate independently of production authoring eligibility.
        val characterizedModel = model.forAuthoringCharacterization()
        val pipeline = ManagedWidgetAuthoringPipeline(
            modelController = WidgetAuthoringPipelineModelController(
                engine = localLlmEngine,
                requireDeclaredProtocol = false,
                onCapture = trace::onCapture,
                onRoundLifecycle = trace::onRoundLifecycle,
                recoveryGate = recoveryGate,
            ),
            validator = WidgetAuthoringPipelineValidator(services.toolRegistry, widgetJavaScriptEngine),
            draftBuilder = draftBuilder,
            registry = services.toolRegistry,
            onAttemptFailure = trace::onAttemptFailure,
        )
        return when (
            val generated = pipeline.generate(
                characterizedModel,
                inference,
                prompt,
                runtimeContextProvider(),
                onProgress,
            )
        ) {
            is WidgetAuthoringPipelineResult.DraftReady -> ManagedWidgetDraftGenerationResult.Ready(
                ManagedWidgetDraftUiState(
                    widgetId = null,
                    draft = generated.draft,
                    diff = null,
                ),
            )
            WidgetAuthoringPipelineResult.ModelUnavailable -> ManagedWidgetDraftGenerationResult.ModelUnavailable
            WidgetAuthoringPipelineResult.ModelLoadFailed -> ManagedWidgetDraftGenerationResult.ModelLoadFailed
            is WidgetAuthoringPipelineResult.Unachievable ->
                ManagedWidgetDraftGenerationResult.Unachievable(generated.reason)
            is WidgetAuthoringPipelineResult.NeedsClarification ->
                ManagedWidgetDraftGenerationResult.NeedsClarification(generated.question)
            is WidgetAuthoringPipelineResult.StageFailed -> ManagedWidgetDraftGenerationResult.StageFailed(
                generated.stage,
                generated.code,
            )
            WidgetAuthoringPipelineResult.TimedOut -> ManagedWidgetDraftGenerationResult.GenerationTimedOut
        }
    }

    suspend fun runToolCallingDiagnostic(
        model: LocalModel,
        inference: InferenceConfig,
        environment: WidgetToolCallingDiagnosticEnvironment,
        mode: WidgetToolCallingDiagnosticMode = WidgetToolCallingDiagnosticMode.FullMatrix,
    ): WidgetToolCallingDiagnosticReport {
        val productionPrompt = WidgetAuthoringContextBuilder.build(
            userInstruction = if (mode == WidgetToolCallingDiagnosticMode.FeasibilityCompactExplicit) {
                TOOL_CALLING_DIAGNOSTIC_EXPLICIT_PROMPT
            } else {
                TOOL_CALLING_DIAGNOSTIC_PROMPT
            },
            toolContracts = services.toolRegistry.descriptors(),
        )
        return toolCallingDiagnostic.run(
            model,
            inference,
            productionPrompt,
            environment,
            mode,
            captureRawArtifacts = BuildConfig.DEBUG,
        ).also { report ->
            if (BuildConfig.DEBUG) report.logControlledTrace()
        }
    }

    suspend fun confirm(
        draft: ManagedWidgetDraftUiState,
        mode: WidgetConfirmationMode,
    ): WidgetConfirmationResult = if (draft.widgetId == null) {
        confirmations.confirmCreate(draft.draft, mode)
    } else {
        confirmations.confirmEdit(draft.widgetId, draft.draft, mode)
    }

    fun declineDraft() = authoring.clear()

    private suspend fun loadExisting(widgetId: String): Pair<ManagedWidgetDefinition, WidgetProgramRevision>? {
        if (isOfficialWidget(widgetId)) return null
        val definition = services.repository.listDefinitions().firstOrNull { it.id == widgetId } ?: return null
        val revision = services.repository.activeRevision(widgetId) ?: return null
        return definition to revision
    }

    private fun duplicateName(name: String): String {
        val suffix = " copy"
        return name.take(80 - suffix.length).trimEnd() + suffix
    }
}

internal const val TOOL_CALLING_DIAGNOSTIC_PROMPT =
    "Mostre um evento aleatório da Wikipédia para o dia e o mês de hoje. " +
        "Atualize o evento a cada hora."
internal const val TOOL_CALLING_DIAGNOSTIC_EXPLICIT_PROMPT =
    "Mostre um evento da Wikipédia para o dia e o mês de hoje e atualize a cada hora. " +
        "Use wikipedia_on_this_day@1 com a data de runtime.currentLocalDateTime() e escolha o evento com " +
        "runtime.seededIndex(events.length)."
private const val WIDGET_DIAGNOSTIC_LOG_TAG = "ArarAI.WidgetDiagnostic"

private fun WidgetToolCallingDiagnosticReport.logControlledTrace() {
    controlledLogLines().forEach { line -> Log.i(WIDGET_DIAGNOSTIC_LOG_TAG, line) }
}

/**
 * Sanitized lifecycle trace for the background-authoring probe. Emits per
 * round and per attempt lines (stage, attempt, repair flag, controlled
 * outcome, bounded byte counts, and monotonic timings) under the same
 * ArarAI.WidgetDiagnostic tag the diagnostic runner uses. Never includes the
 * prompt, context text, generated arguments, or raw model output.
 */
private class WidgetProbeTrace {
    private val attemptsByStage = mutableMapOf<WidgetAuthoringStage, Int>()

    fun onCapture(toolName: String, argumentBytes: Int) {
        log("capture tool=$toolName argumentBytes=$argumentBytes")
    }

    fun onRoundLifecycle(lifecycle: WidgetAuthoringRoundLifecycle) {
        val attempt = attemptsByStage.getOrDefault(lifecycle.stage, 0) + 1
        attemptsByStage[lifecycle.stage] = attempt
        log(
            "round stage=${lifecycle.stage.name} attempt=$attempt repair=${lifecycle.isRepair} " +
                "outcome=${lifecycle.outcome.diagnosticWireName} " +
                "firstGen=${lifecycle.firstGenerationEventMillis ?: "none"} " +
                "capture=${lifecycle.toolCaptureMillis ?: "none"} " +
                "terminal=${lifecycle.terminalEventMillis ?: "none"} " +
                "watchdog=${lifecycle.watchdogMillis ?: "none"} " +
                "return=${lifecycle.returnMillis} " +
                "cleanupOverrun=${lifecycle.cleanupOverrunMillis ?: "none"}",
        )
    }

    fun onAttemptFailure(failure: WidgetAuthoringAttemptFailure) {
        log(
            "attempt_failure stage=${failure.stage.name} attempt=${failure.attempt} " +
                "code=${failure.code.name} argumentBytes=${failure.argumentBytes ?: "none"}",
        )
    }

    private fun log(message: String) {
        if (BuildConfig.DEBUG) Log.i(WIDGET_DIAGNOSTIC_LOG_TAG, "probe $message")
    }
}

private fun currentManagedWidgetRuntimeContext(): WidgetRuntimeContext {
    val now = ZonedDateTime.now()
    return WidgetRuntimeContext(
        locale = Locale.getDefault().toLanguageTag(),
        timezone = now.zone.id,
        localTime = now.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
        seed = System.currentTimeMillis(),
    )
}
