package com.jesjobom.ararai

import android.app.Application
import android.util.Log
import androidx.work.Configuration
import androidx.work.WorkManager
import com.google.firebase.FirebaseApp
import com.jesjobom.ararai.chat.SharedPreferencesInstructionPreferences
import com.jesjobom.ararai.engine.AndroidLiteRtLmBridge
import com.jesjobom.ararai.engine.AppLocalLlmRuntime
import com.jesjobom.ararai.engine.LiteRtLmLocalLlmEngine
import com.jesjobom.ararai.engine.LiteRtLmRuntimeTelemetry
import com.jesjobom.ararai.engine.LocalLlmRecoveryGate
import com.jesjobom.ararai.engine.WebSearchKnowledgeToolResolver
import com.jesjobom.ararai.engine.androidLocalLlmRecoveryGate
import com.jesjobom.ararai.engine.prepareLiteRtLmCacheDir
import com.jesjobom.ararai.knowledge.EncryptedWebSearchPreferences
import com.jesjobom.ararai.knowledge.FallbackKnowledgeTool
import com.jesjobom.ararai.knowledge.FallbackWebSearchResultsTool
import com.jesjobom.ararai.knowledge.ProviderWebSearchResultsTool
import com.jesjobom.ararai.knowledge.WebSearchProvider
import com.jesjobom.ararai.knowledge.WebSearchToolFactory
import com.jesjobom.ararai.knowledge.WikipediaKnowledgeTool
import com.jesjobom.ararai.knowledge.WikipediaOnThisDayKnowledgeTool
import com.jesjobom.ararai.math.EvalExLocalMathEngine
import com.jesjobom.ararai.model.ForegroundModelDownloadGateway
import com.jesjobom.ararai.model.LegacyModelArtifactMigration
import com.jesjobom.ararai.model.ModelCatalogController
import com.jesjobom.ararai.model.ModelConfigLoader
import com.jesjobom.ararai.model.ModelFileDownloader
import com.jesjobom.ararai.model.ModelStartupState
import com.jesjobom.ararai.model.SharedPreferencesModelSelectionStore
import com.jesjobom.ararai.reporting.DiagnosticErrorReportCoordinator
import com.jesjobom.ararai.reporting.FirebaseAppCheckInstaller
import com.jesjobom.ararai.reporting.FirestoreGeneratedContentReportTransport
import com.jesjobom.ararai.reporting.FirestoreRestDiagnosticErrorReportTransport
import com.jesjobom.ararai.reporting.GeneratedContentReportDelivery
import com.jesjobom.ararai.reporting.ReportDeliveryProvider
import com.jesjobom.ararai.reporting.SharedPreferencesReportDeliveryReceiptStore
import com.jesjobom.ararai.reporting.SqlitePendingReportQueue
import com.jesjobom.ararai.reporting.WorkManagerReportDeliveryScheduler
import com.jesjobom.ararai.tools.ApplicationToolCategory
import com.jesjobom.ararai.tools.ApplicationToolDispatcher
import com.jesjobom.ararai.tools.ApplicationToolOperationalState
import com.jesjobom.ararai.tools.MlKitImageOcr
import com.jesjobom.ararai.tools.defaultApplicationToolRegistry
import com.jesjobom.ararai.tools.defaultWidgetApplicationToolRegistry
import com.jesjobom.ararai.ui.ManagedWidgetDraftGenerationResult
import com.jesjobom.ararai.ui.ManagedWidgetDraftUiState
import com.jesjobom.ararai.ui.ManagedWidgetsController
import com.jesjobom.ararai.widget.WidgetToolExecutionGateway
import com.jesjobom.ararai.widget.managed.AndroidWidgetAuthoringDeviceState
import com.jesjobom.ararai.widget.managed.DispatcherManagedWidgetRepository
import com.jesjobom.ararai.widget.managed.DispatcherWidgetAuthoringWorkflowRepository
import com.jesjobom.ararai.widget.managed.JavaScriptWidgetDraftPlanner
import com.jesjobom.ararai.widget.managed.ManagedWidgetApplicationServices
import com.jesjobom.ararai.widget.managed.ManagedWidgetExecutionCoordinator
import com.jesjobom.ararai.widget.managed.ManagedWidgetExecutionProvider
import com.jesjobom.ararai.widget.managed.ManagedWidgetExecutionStatus
import com.jesjobom.ararai.widget.managed.ManagedWidgetManualRefresh
import com.jesjobom.ararai.widget.managed.ManagedWidgetScheduleController
import com.jesjobom.ararai.widget.managed.ManagedWidgetStartupReconciler
import com.jesjobom.ararai.widget.managed.ManagedWidgetWorkerOutcome
import com.jesjobom.ararai.widget.managed.ResumableWidgetAuthoringController
import com.jesjobom.ararai.widget.managed.RuntimeManagedWidgetProgramExecutor
import com.jesjobom.ararai.widget.managed.SqliteManagedWidgetRepository
import com.jesjobom.ararai.widget.managed.WidgetAuthoringAssemblyBuilder
import com.jesjobom.ararai.widget.managed.WidgetAuthoringJobController
import com.jesjobom.ararai.widget.managed.WidgetAuthoringJobFailureReason
import com.jesjobom.ararai.widget.managed.WidgetAuthoringJobOutcome
import com.jesjobom.ararai.widget.managed.WidgetAuthoringPipelineModelController
import com.jesjobom.ararai.widget.managed.WidgetAuthoringPipelineValidator
import com.jesjobom.ararai.widget.managed.WidgetAuthoringStageRunner
import com.jesjobom.ararai.widget.managed.WidgetAuthoringWorkflowCoordinator
import com.jesjobom.ararai.widget.managed.WidgetDraftBuilder
import com.jesjobom.ararai.widget.managed.WorkManagerManagedWidgetScheduler
import com.jesjobom.ararai.widget.runtime.GatewayWidgetProgramToolExecutor
import com.jesjobom.ararai.widget.runtime.QuickJsWidgetJavaScriptEngine
import com.jesjobom.ararai.widget.runtime.WidgetProgramParser
import com.jesjobom.ararai.widget.runtime.WidgetProgramValidationResult
import com.jesjobom.ararai.widget.runtime.WidgetRuntimeContext
import com.jesjobom.ararai.widget.runtime.WidgetRuntimeCoordinator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

class ArarAiApplication :
    Application(),
    ReportDeliveryProvider,
    ManagedWidgetExecutionProvider,
    Configuration.Provider {
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override val workManagerConfiguration: Configuration = Configuration.Builder().build()

    override fun onCreate() {
        super.onCreate()
        if (FirebaseApp.initializeApp(this) != null) FirebaseAppCheckInstaller.install()
        LegacyModelArtifactMigration.run(filesDir)
        applicationScope.launch(Dispatchers.IO) {
            runCatching { managedWidgetStartupReconciler.reconcile() }
        }
        applicationScope.launch {
            runCatching { resumableWidgetAuthoringController.initialize() }
        }
        applicationScope.launch {
            combine(
                widgetAuthoringWorkflowCoordinator.activeSession,
                resumableWidgetAuthoringController.autoProgressionActive,
            ) { snapshot, autoProgressionActive -> snapshot to autoProgressionActive }
                .collect { (snapshot, autoProgressionActive) ->
                    resumableWidgetAuthoringNotificationPresenter.onStateChanged(snapshot, autoProgressionActive)
                }
        }
    }

    val pendingReportQueue by lazy { SqlitePendingReportQueue(this) }

    val instructionPreferences by lazy { SharedPreferencesInstructionPreferences(this) }

    val weatherTool by lazy { com.jesjobom.ararai.weather.OpenMeteoWeatherTool() }

    val widgetToolPreferences by lazy { com.jesjobom.ararai.widget.SharedPreferencesWidgetToolPreferences(this) }

    val reportDeliveryReceiptStore by lazy { SharedPreferencesReportDeliveryReceiptStore(this) }

    val reportDeliveryScheduler by lazy {
        WorkManagerReportDeliveryScheduler(WorkManager.getInstance(this))
    }

    override val reportDelivery by lazy {
        GeneratedContentReportDelivery(
            queue = pendingReportQueue,
            transport = FirestoreGeneratedContentReportTransport(),
            receiptStore = reportDeliveryReceiptStore,
        )
    }

    private val managedWidgetStore by lazy { SqliteManagedWidgetRepository(this) }

    private val managedWidgetRepository by lazy { DispatcherManagedWidgetRepository(managedWidgetStore) }

    private val managedWidgetJavaScriptEngine by lazy { QuickJsWidgetJavaScriptEngine() }

    private val widgetAuthoringWorkflowRepository by lazy {
        DispatcherWidgetAuthoringWorkflowRepository(managedWidgetStore)
    }

    val wikipediaTool by lazy { WikipediaKnowledgeTool() }

    private val wikipediaPageSummaryTool by lazy { com.jesjobom.ararai.knowledge.WikipediaPageSummaryKnowledgeTool() }

    val wikipediaOnThisDayTool by lazy { WikipediaOnThisDayKnowledgeTool() }

    private val calculatorEngine by lazy { EvalExLocalMathEngine() }

    val webSearchPreferences by lazy { EncryptedWebSearchPreferences(this) }

    private val webSearchToolFactory by lazy { WebSearchToolFactory() }

    private val webSearchResolver by lazy {
        WebSearchKnowledgeToolResolver {
            webSearchPreferences.settings.value.orderedEnabledProviders
                .map { provider ->
                    webSearchToolFactory.create(provider) {
                        webSearchPreferences.token(provider)
                    }
                }
                .takeIf(List<*>::isNotEmpty)
                ?.let(::FallbackKnowledgeTool)
        }
    }

    val applicationToolRegistry by lazy {
        defaultApplicationToolRegistry(
            instructionPreferences = instructionPreferences,
            webSearchPreferences = webSearchPreferences,
            wikipediaTool = wikipediaTool,
            wikipediaPagesTool = wikipediaTool,
            wikipediaOnThisDayTool = wikipediaOnThisDayTool,
            webSearchTool = webSearchResolver::resolve,
            calculatorEngine = calculatorEngine,
            experimentalWebSearchEnabled = com.jesjobom.ararai.BuildConfig.EXPERIMENTAL_WEB_SEARCH,
            weatherTool = weatherTool,
            imageOcr = MlKitImageOcr(this),
        )
    }

    private val applicationToolDispatcher by lazy {
        ApplicationToolDispatcher(applicationToolRegistry)
    }

    private val managedWidgetToolRegistry by lazy {
        defaultWidgetApplicationToolRegistry(
            wikipediaTool,
            wikipediaOnThisDayTool,
            state = {
                ApplicationToolOperationalState(
                    enabled = widgetToolPreferences.wikipediaEnabled.value,
                    ready = true,
                )
            },
            summaryTool = wikipediaPageSummaryTool,
            webResultsTool = {
                val configured = webSearchPreferences.settings.value.configuredProviders
                listOf(
                    WebSearchProvider.Exa,
                    WebSearchProvider.Tavily,
                ).filter(configured::contains)
                    .map { provider ->
                        ProviderWebSearchResultsTool(provider, token = { webSearchPreferences.token(provider) })
                    }.takeIf(List<*>::isNotEmpty)
                    ?.let(::FallbackWebSearchResultsTool)
            },
            webSearchState = {
                ApplicationToolOperationalState(
                    enabled = widgetToolPreferences.webSearchEnabled.value && BuildConfig.EXPERIMENTAL_WEB_SEARCH,
                    ready = webSearchPreferences.settings.value.configuredProviders.isNotEmpty(),
                )
            },
            webContentTool = {
                webSearchPreferences.settings.value.configuredProviders
                    .let { configured ->
                        listOf(WebSearchProvider.Exa, WebSearchProvider.Tavily).filter(configured::contains)
                    }
                    .map { provider ->
                        webSearchToolFactory.create(provider) { webSearchPreferences.token(provider) }
                    }
                    .takeIf(List<*>::isNotEmpty)
                    ?.let(::FallbackKnowledgeTool)
            },
            weatherTool = weatherTool,
            weatherState = {
                ApplicationToolOperationalState(
                    enabled = widgetToolPreferences.weatherEnabled.value,
                    ready = true,
                )
            },
        )
    }

    val widgetToolContracts get() = managedWidgetToolRegistry.descriptors()

    val liteRtLmRuntimeTelemetry by lazy {
        LiteRtLmRuntimeTelemetry.android(
            context = this,
            enabled = com.jesjobom.ararai.BuildConfig.DEBUG,
        )
    }

    internal val localLlmRecoveryGate: LocalLlmRecoveryGate by lazy {
        androidLocalLlmRecoveryGate(
            context = this,
            telemetryEnabled = com.jesjobom.ararai.BuildConfig.DEBUG,
        )
    }

    val liteRtLmCacheDir: String? by lazy {
        prepareLiteRtLmCacheDir(cacheDir) { error ->
            Log.w("ArarAI.LiteRtLm", "Unable to prepare LiteRT-LM cache", error)
        }
    }

    val localLlmRuntime: AppLocalLlmRuntime by lazy {
        AppLocalLlmRuntime(
            engineFactory = {
                LiteRtLmLocalLlmEngine(
                    bridge = AndroidLiteRtLmBridge(
                        cacheDir = liteRtLmCacheDir,
                        wikipediaKnowledgeTool = wikipediaTool,
                        webSearchKnowledgeToolResolver = webSearchResolver,
                        calculatorEngine = calculatorEngine,
                        applicationToolDispatcher = applicationToolDispatcher,
                        webSearchDisplayNameProvider = {
                            webSearchPreferences.settings.value.preferredProvider?.displayName
                                ?: "Web search"
                        },
                        runtimeTelemetry = liteRtLmRuntimeTelemetry,
                    ),
                )
            },
        )
    }

    private val managedWidgetNetworkToolIds by lazy {
        managedWidgetToolRegistry.descriptors()
            .filter { it.category == ApplicationToolCategory.ExternalKnowledge }
            .mapTo(mutableSetOf()) { it.id }
    }

    private val managedWidgetScheduler by lazy {
        WorkManagerManagedWidgetScheduler(WorkManager.getInstance(this), managedWidgetNetworkToolIds)
    }

    private val managedWidgetCoordinator by lazy {
        val runtime = WidgetRuntimeCoordinator(
            QuickJsWidgetJavaScriptEngine(),
            GatewayWidgetProgramToolExecutor(
                WidgetToolExecutionGateway(ApplicationToolDispatcher(managedWidgetToolRegistry)),
            ),
        )
        ManagedWidgetExecutionCoordinator(
            repository = managedWidgetRepository,
            executor = RuntimeManagedWidgetProgramExecutor(runtime),
            contextProvider = ::currentWidgetRuntimeContext,
            onCommitted = { com.jesjobom.ararai.widget.launcher.LauncherWidgetUpdates.request(this) },
        )
    }

    private val managedWidgetStartupReconciler by lazy {
        ManagedWidgetStartupReconciler(managedWidgetRepository, managedWidgetScheduler)
    }

    internal val managedWidgetApplicationServices by lazy {
        ManagedWidgetApplicationServices(
            repository = managedWidgetRepository,
            schedules = ManagedWidgetScheduleController(managedWidgetRepository, managedWidgetScheduler) {
                com.jesjobom.ararai.widget.launcher.LauncherWidgetUpdates.request(this)
            },
            manualRefresh = ManagedWidgetManualRefresh(managedWidgetCoordinator),
            toolRegistry = managedWidgetToolRegistry,
        )
    }

    internal val managedWidgetsController: ManagedWidgetsController by lazy {
        ManagedWidgetsController(
            services = managedWidgetApplicationServices,
            localLlmEngine = localLlmRuntime.engine,
            widgetJavaScriptEngine = managedWidgetJavaScriptEngine,
            recoveryGate = localLlmRecoveryGate,
        )
    }

    internal val resumableWidgetAuthoringController: ResumableWidgetAuthoringController by lazy {
        val stageRunner = WidgetAuthoringStageRunner(
            repository = widgetAuthoringWorkflowRepository,
            modelController = WidgetAuthoringPipelineModelController(
                localLlmRuntime.engine,
                recoveryGate = localLlmRecoveryGate,
            ),
            recoveryGate = localLlmRecoveryGate,
            validator = WidgetAuthoringPipelineValidator(managedWidgetToolRegistry, managedWidgetJavaScriptEngine),
            registry = managedWidgetToolRegistry,
        )
        ResumableWidgetAuthoringController(
            scope = applicationScope,
            repository = widgetAuthoringWorkflowRepository,
            executor = stageRunner,
            onSuccessfulAttempt = { completed, execution ->
                try {
                    val selected = modelController.state.value.models
                        .firstOrNull { it.config.id == completed.session.modelId }
                    val available = selected?.state as? ModelStartupState.Available
                    if (available != null && selected.config.sha256 == completed.session.modelArtifactDigest) {
                        widgetAuthoringWorkflowCoordinator.advanceAndStartNext(
                            model = available.model,
                            inference = execution.inference,
                            modelArtifactDigest = selected.config.sha256,
                            acceptActionId = UUID.randomUUID().toString(),
                            startActionId = UUID.randomUUID().toString(),
                            expectedSession = completed,
                        )
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: RuntimeException) {
                    // Keep the validated candidate reviewable if automatic continuation cannot proceed.
                }
            },
        )
    }

    internal val widgetAuthoringWorkflowCoordinator: WidgetAuthoringWorkflowCoordinator by lazy {
        val validator = WidgetAuthoringPipelineValidator(managedWidgetToolRegistry, managedWidgetJavaScriptEngine)
        val draftBuilder = WidgetDraftBuilder(
            registry = managedWidgetToolRegistry,
            planner = JavaScriptWidgetDraftPlanner(managedWidgetJavaScriptEngine),
        )
        WidgetAuthoringWorkflowCoordinator(
            controller = resumableWidgetAuthoringController,
            widgetRepository = managedWidgetRepository,
            schedules = managedWidgetApplicationServices.schedules,
            registry = managedWidgetToolRegistry,
            assemblyBuilder = WidgetAuthoringAssemblyBuilder(validator, draftBuilder, managedWidgetToolRegistry),
            runtimeContextProvider = ::currentWidgetRuntimeContext,
        )
    }

    internal val widgetAuthoringNotificationPresenter by lazy {
        WidgetAuthoringNotificationPresenter(this)
    }

    internal val resumableWidgetAuthoringNotificationPresenter by lazy {
        ResumableWidgetAuthoringNotificationPresenter(this)
    }

    internal val widgetAuthoringJobs: WidgetAuthoringJobController<ManagedWidgetDraftUiState> by lazy {
        WidgetAuthoringJobController(
            scope = applicationScope,
            executor = { request, onProgress ->
                require(request.probe) {
                    "Continuous widget authoring is disabled; use the resumable workflow"
                }
                when (
                    val result = managedWidgetsController.runBackgroundAuthoringProbe(
                        request.model,
                        request.inference,
                        onProgress,
                    )
                ) {
                    is ManagedWidgetDraftGenerationResult.Ready ->
                        WidgetAuthoringJobOutcome.Ready(result.value)
                    ManagedWidgetDraftGenerationResult.ModelUnavailable ->
                        WidgetAuthoringJobOutcome.Failure(WidgetAuthoringJobFailureReason.ModelUnavailable)
                    ManagedWidgetDraftGenerationResult.ModelLoadFailed ->
                        WidgetAuthoringJobOutcome.Failure(WidgetAuthoringJobFailureReason.ModelLoadFailed)
                    ManagedWidgetDraftGenerationResult.MissingWidget ->
                        WidgetAuthoringJobOutcome.Failure(WidgetAuthoringJobFailureReason.MissingWidget)
                    is ManagedWidgetDraftGenerationResult.Unachievable ->
                        WidgetAuthoringJobOutcome.Failure(
                            WidgetAuthoringJobFailureReason.Unachievable,
                            result.reason,
                        )
                    is ManagedWidgetDraftGenerationResult.NeedsClarification ->
                        WidgetAuthoringJobOutcome.Failure(
                            WidgetAuthoringJobFailureReason.NeedsClarification,
                            result.question,
                        )
                    is ManagedWidgetDraftGenerationResult.StageFailed ->
                        WidgetAuthoringJobOutcome.Failure(
                            WidgetAuthoringJobFailureReason.StageFailed,
                            "${result.stage.name}|${result.code.name}",
                        )
                    ManagedWidgetDraftGenerationResult.GenerationTimedOut ->
                        WidgetAuthoringJobOutcome.Failure(WidgetAuthoringJobFailureReason.GenerationTimedOut)
                }
            },
            deviceState = AndroidWidgetAuthoringDeviceState(this),
            presenter = widgetAuthoringNotificationPresenter,
        )
    }

    override suspend fun executeManagedWidget(widgetId: String): ManagedWidgetWorkerOutcome {
        val status = managedWidgetCoordinator.execute(widgetId)
        return if (status == ManagedWidgetExecutionStatus.RetryableFailure) {
            ManagedWidgetWorkerOutcome.Retry
        } else {
            ManagedWidgetWorkerOutcome.Completed
        }
    }

    override suspend fun requiresNetworkForManagedWidget(widgetId: String): Boolean {
        val revision = managedWidgetRepository.activeRevision(widgetId) ?: return false
        val validated = WidgetProgramParser.parse(revision.manifestJson, revision.source)
        return validated is WidgetProgramValidationResult.Valid &&
            validated.program.manifest.capabilities.tools.any { it.id in managedWidgetNetworkToolIds }
    }

    val diagnosticErrorReportCoordinator by lazy {
        DiagnosticErrorReportCoordinator(FirestoreRestDiagnosticErrorReportTransport())
    }

    val modelCatalog by lazy { ModelConfigLoader(this, R.raw.fixed_model).loadCatalog() }

    val modelController: ModelCatalogController by lazy {
        ModelCatalogController(
            catalog = modelCatalog,
            appFilesRoot = filesDir,
            downloader = ModelFileDownloader(appFilesRoot = filesDir),
            selectionStore = SharedPreferencesModelSelectionStore(this),
            downloadGateway = ForegroundModelDownloadGateway(this),
        )
    }

    private fun currentWidgetRuntimeContext(): WidgetRuntimeContext {
        val now = ZonedDateTime.now()
        return WidgetRuntimeContext(
            locale = Locale.getDefault().toLanguageTag(),
            timezone = now.zone.id,
            localTime = now.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
            seed = System.currentTimeMillis(),
        )
    }
}
