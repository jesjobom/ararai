@file:Suppress("LongMethod", "LongParameterList", "MaxLineLength", "TooManyFunctions")

package com.jesjobom.ararai.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.jesjobom.ararai.R
import com.jesjobom.ararai.widget.managed.ManagedWidgetExecutionStatus
import com.jesjobom.ararai.widget.managed.ManagedWidgetPolicy
import com.jesjobom.ararai.widget.managed.ManagedWidgetStatus
import com.jesjobom.ararai.widget.managed.OfficialWidget
import com.jesjobom.ararai.widget.managed.RETIRED_LOCAL_DATE_ID
import com.jesjobom.ararai.widget.managed.WidgetRunDiagnostic
import com.jesjobom.ararai.widget.managed.WidgetRunOutcome
import com.jesjobom.ararai.widget.managed.WidgetRunRecord
import com.jesjobom.ararai.widget.managed.isOfficialWidget
import com.jesjobom.ararai.widget.managed.usesWeatherTool
import com.jesjobom.ararai.widget.runtime.WidgetProgramParser
import com.jesjobom.ararai.widget.runtime.WidgetProgramValidationResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

@Composable
internal fun ManagedWidgetsRoute(
    controller: ManagedWidgetsController,
    onBack: () -> Unit,
    onOpenTools: () -> Unit = {},
    onCreate: () -> Unit,
    onOpenWidget: (String) -> Unit,
) {
    var items by remember { mutableStateOf<List<ManagedWidgetListItemUiState>?>(null) }
    var failed by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }
    var busyWidgetId by remember { mutableStateOf<String?>(null) }
    var toggleErrorWidgetId by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(reload) {
        runCatching { controller.loadList() }
            .onSuccess {
                items = it
                failed = false
            }
            .onFailure { failed = true }
    }
    ManagedWidgetsScreen(
        items = items,
        loadFailed = failed,
        onBack = onBack,
        onOpenTools = onOpenTools,
        onCreate = onCreate,
        onOpenWidget = onOpenWidget,
        onRetry = { reload += 1 },
        busyWidgetId = busyWidgetId,
        toggleErrorWidgetId = toggleErrorWidgetId,
        onEnabledChange = { widgetId, enabled ->
            if (busyWidgetId == null) {
                busyWidgetId = widgetId
                toggleErrorWidgetId = null
                scope.launch {
                    try {
                        val updated = controller.setEnabled(widgetId, enabled)
                        items = items?.map { item ->
                            if (item.definition.id == widgetId) item.copy(definition = updated) else item
                        }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: RuntimeException) {
                        toggleErrorWidgetId = widgetId
                        reload += 1
                    } finally {
                        busyWidgetId = null
                    }
                }
            }
        },
    )
}

@Composable
internal fun ManagedWidgetsScreen(
    items: List<ManagedWidgetListItemUiState>?,
    loadFailed: Boolean,
    onBack: () -> Unit,
    onOpenTools: () -> Unit = {},
    onCreate: () -> Unit,
    onOpenWidget: (String) -> Unit,
    onRetry: () -> Unit,
    busyWidgetId: String? = null,
    toggleErrorWidgetId: String? = null,
    onEnabledChange: (String, Boolean) -> Unit,
) {
    ArarAiScaffold(
        title = stringResource(R.string.widgets_title),
        onBack = onBack,
        topBarActions = {
            IconButton(onClick = onOpenTools, modifier = Modifier.testTag("widgets-open-tools")) {
                Icon(Icons.Filled.Build, contentDescription = stringResource(R.string.widgets_tools_title))
            }
        },
    ) { modifier ->
        Column(
            modifier = modifier
                .verticalScroll(rememberScrollState())
                .padding(vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Button(onClick = onCreate, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Text(stringResource(R.string.widgets_create))
            }
            when {
                loadFailed -> WidgetLoadFailure(onRetry)
                items == null -> CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                items.isEmpty() -> WidgetEmptyState(onCreate)
                else -> items.forEach { item ->
                    WidgetListCard(
                        item = item,
                        onOpenWidget = onOpenWidget,
                        onEnabledChange = onEnabledChange,
                        toggleEnabled = busyWidgetId == null,
                        toggling = busyWidgetId == item.definition.id,
                        toggleFailed = toggleErrorWidgetId == item.definition.id,
                    )
                }
            }
        }
    }
}

@Composable
private fun WidgetEmptyState(onCreate: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(Icons.Filled.Widgets, contentDescription = null)
            Text(stringResource(R.string.widgets_empty_title), style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.widgets_empty_description), style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = onCreate) { Text(stringResource(R.string.widgets_create)) }
        }
    }
}

@Composable
private fun WidgetLoadFailure(onRetry: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Filled.Error, contentDescription = null)
            Text(stringResource(R.string.widgets_load_failed))
            TextButton(onClick = onRetry) { Text(stringResource(R.string.models_retry)) }
        }
    }
}

@Composable
private fun WidgetListCard(
    item: ManagedWidgetListItemUiState,
    onOpenWidget: (String) -> Unit,
    onEnabledChange: (String, Boolean) -> Unit,
    toggleEnabled: Boolean,
    toggling: Boolean,
    toggleFailed: Boolean,
) {
    val title = widgetDisplayName(item.definition.id, item.definition.displayName)
    val toggleLabel = stringResource(
        if (item.definition.enabled) R.string.widgets_disable_named else R.string.widgets_enable_named,
        title,
    )
    Card(onClick = { onOpenWidget(item.definition.id) }, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = item.definition.enabled,
                    enabled = toggleEnabled,
                    onCheckedChange = { onEnabledChange(item.definition.id, it) },
                    modifier = Modifier.semantics { contentDescription = toggleLabel },
                )
            }
            OfficialWidgetInfo(item.definition.id)
            if (toggling) CircularProgressIndicator()
            if (toggleFailed) Text(stringResource(R.string.widgets_toggle_failed), color = MaterialTheme.colorScheme.error)
            Text(
                if (item.definition.status == ManagedWidgetStatus.NeedsAttention) {
                    stringResource(R.string.widgets_needs_attention)
                } else {
                    stringResource(R.string.widgets_ready)
                },
                color = if (item.definition.status == ManagedWidgetStatus.NeedsAttention) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.primary
                },
            )
            WidgetRefreshFeedback(item.latestRun, item.stale)
            Text(
                item.definition.lastSuccessAtMillis?.let {
                    stringResource(R.string.widgets_last_result, formatWidgetTimestamp(it))
                } ?: stringResource(R.string.widgets_never_run),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun widgetDisplayName(widgetId: String, savedName: String): String = when (OfficialWidget.find(widgetId)) {
    OfficialWidget.TwoCityWeather -> stringResource(R.string.widget_official_two_city_weather)
    OfficialWidget.OnThisDay -> stringResource(R.string.widget_official_on_this_day)
    null -> savedName
}

@Composable
private fun OfficialWidgetInfo(widgetId: String, showToolRequirement: Boolean = false) {
    val official = OfficialWidget.find(widgetId) ?: return
    Text(stringResource(R.string.widget_official), style = MaterialTheme.typography.labelMedium)
    val description = when (official) {
        OfficialWidget.TwoCityWeather -> R.string.widget_official_two_city_weather_description
        OfficialWidget.OnThisDay -> R.string.widget_official_on_this_day_description
    }
    Text(stringResource(description), style = MaterialTheme.typography.bodySmall)
    if (showToolRequirement) {
        val requirement = when (official) {
            OfficialWidget.TwoCityWeather -> R.string.widget_official_weather_tool
            OfficialWidget.OnThisDay -> R.string.widget_official_wikipedia_tool
        }
        Text(stringResource(requirement), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
internal fun ManagedWidgetDetailRoute(
    controller: ManagedWidgetsController,
    widgetId: String,
    onBack: () -> Unit,
    onEdit: (String?) -> Unit,
    onDeleted: () -> Unit,
    onDuplicated: (String) -> Unit,
) {
    var state by remember(widgetId) { mutableStateOf<ManagedWidgetDetailUiState?>(null) }
    var failed by remember(widgetId) { mutableStateOf(false) }
    var busy by remember(widgetId) { mutableStateOf(false) }
    var reload by remember(widgetId) { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(widgetId, reload) {
        runCatching { controller.loadDetail(widgetId) }
            .onSuccess {
                state = it
                failed = it == null
            }
            .onFailure { failed = true }
    }
    fun operation(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        scope.launch {
            try {
                block()
            } catch (_: RuntimeException) {
                failed = true
            } finally {
                busy = false
            }
        }
    }
    ManagedWidgetDetailScreen(
        state = state,
        loadFailed = failed,
        busy = busy,
        onBack = onBack,
        onEdit = onEdit,
        onRefresh = {
            operation {
                val result = controller.refresh(widgetId)
                if (result == ManagedWidgetExecutionStatus.Missing) onDeleted() else reload += 1
            }
        },
        onEnabledChange = { enabled ->
            operation {
                controller.setEnabled(widgetId, enabled)
                reload += 1
            }
        },
        onScheduleChange = { intervalHours ->
            operation {
                controller.setPeriodicIntervalHours(widgetId, intervalHours)
                reload += 1
            }
        },
        onDuplicate = {
            operation {
                val duplicate = controller.duplicate(widgetId)
                if (duplicate == null) failed = true else onDuplicated(duplicate.id)
            }
        },
        onDelete = {
            operation {
                controller.delete(widgetId)
                onDeleted()
            }
        },
        onRetry = { reload += 1 },
    )
}

@Composable
internal fun ManagedWidgetDetailScreen(
    state: ManagedWidgetDetailUiState?,
    loadFailed: Boolean,
    busy: Boolean,
    onBack: () -> Unit,
    onEdit: (String?) -> Unit,
    onRefresh: () -> Unit,
    onEnabledChange: (Boolean) -> Unit,
    onScheduleChange: (Long?) -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onRetry: () -> Unit,
) {
    var confirmDelete by remember { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.widget_delete_title)) },
            text = { Text(stringResource(R.string.widget_delete_description)) },
            confirmButton = {
                TextButton(
                    enabled = !busy,
                    onClick = {
                        confirmDelete = false
                        onDelete()
                    },
                ) { Text(stringResource(R.string.widget_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
    val title = state?.definition?.let { widgetDisplayName(it.id, it.displayName) }
        ?: stringResource(R.string.widget_detail_title)
    ArarAiScaffold(title = title, onBack = onBack) { modifier ->
        Column(
            modifier = modifier
                .verticalScroll(rememberScrollState())
                .padding(vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when {
                loadFailed -> WidgetLoadFailure(onRetry)
                state == null -> CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                else -> {
                    WidgetManagementActions(
                        state = state,
                        busy = busy,
                        onEnabledChange = onEnabledChange,
                        onEdit = { onEdit(state.revision.initialPrompt) },
                        onDuplicate = onDuplicate,
                        onDelete = { confirmDelete = true },
                    )
                    OfficialWidgetInfo(state.definition.id, showToolRequirement = true)
                    WidgetPresentationSection(state) { uriHandler.openUri(it) }
                    Button(onClick = onRefresh, enabled = !busy && state.definition.enabled) {
                        Icon(Icons.Filled.Refresh, contentDescription = null)
                        Text(stringResource(R.string.widget_refresh))
                    }
                    WidgetScheduleSection(state, busy, onScheduleChange)
                    WidgetPermissionSection(state)
                    WidgetRunHistory(state.definition.id, state.runs)
                    state.revision.initialPrompt?.let { prompt ->
                        Text(stringResource(R.string.widget_initial_prompt), style = MaterialTheme.typography.titleMedium)
                        SelectionContainer { Text(prompt, style = MaterialTheme.typography.bodyMedium) }
                    }
                    WidgetSourceSection(state.revision.source)
                }
            }
        }
    }
}

@Composable
private fun WidgetPresentationSection(
    state: ManagedWidgetDetailUiState,
    onOpenArticle: (String) -> Unit,
) {
    when {
        state.presentationInvalid -> Text(
            stringResource(R.string.widget_invalid_presentation),
            color = MaterialTheme.colorScheme.error,
        )
        state.presentation != null -> ManagedWidgetPresentation(
            presentation = state.presentation,
            onOpenLink = onOpenArticle,
            modifier = Modifier.fillMaxWidth(),
        )
        else -> Text(stringResource(R.string.widget_no_presentation))
    }
    if (state.presentation != null && state.revision.usesWeatherTool()) {
        TextButton(onClick = { onOpenArticle(com.jesjobom.ararai.widget.managed.WEATHER_ATTRIBUTION_URL) }) {
            Text(stringResource(R.string.widgets_weather_attribution))
        }
    }
    WidgetRefreshFeedback(state.latestRun, state.stale)
    state.presentationCompletedAtMillis?.let {
        Text(
            stringResource(R.string.widgets_last_result, formatWidgetTimestamp(it)),
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun WidgetRefreshFeedback(latestRun: WidgetRunRecord?, stale: Boolean) {
    val message = when {
        latestRun?.diagnostic == WidgetRunDiagnostic.ToolDisabled -> R.string.widgets_required_tool_disabled
        stale -> R.string.widgets_stale
        else -> return
    }
    Text(stringResource(message), color = MaterialTheme.colorScheme.error)
}

@Composable
private fun WidgetScheduleSection(
    state: ManagedWidgetDetailUiState,
    busy: Boolean,
    onScheduleChange: (Long?) -> Unit,
) {
    var editing by remember(state.definition.id) { mutableStateOf(false) }
    var automatic by remember(state.definition.id, editing) {
        mutableStateOf(state.definition.periodicIntervalHours != null)
    }
    var hours by remember(state.definition.id, editing) {
        mutableStateOf(
            state.definition.periodicIntervalHours?.takeIf {
                it in ManagedWidgetPolicy.CONFIGURABLE_PERIODIC_INTERVAL_HOURS
            }?.toString() ?: "24",
        )
    }
    MetadataField(
        label = stringResource(R.string.widget_schedule),
        value = state.definition.periodicIntervalHours?.let {
            stringResource(R.string.widget_schedule_periodic, it)
        } ?: stringResource(R.string.widget_schedule_manual),
        showScheduleHelp = state.definition.periodicIntervalHours != null,
    )
    if (state.persisted && !isOfficialWidget(state.definition.id)) {
        OutlinedButton(onClick = { editing = true }, enabled = !busy) {
            Text(stringResource(R.string.widget_schedule_change))
        }
    }
    if (editing) {
        val interval = hours.toLongOrNull()?.takeIf {
            it in ManagedWidgetPolicy.CONFIGURABLE_PERIODIC_INTERVAL_HOURS
        }
        val selected = if (automatic) interval else null
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text(stringResource(R.string.widget_schedule_change)) },
            text = {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.widget_schedule_automatic), modifier = Modifier.weight(1f))
                        Switch(checked = automatic, onCheckedChange = { automatic = it })
                    }
                    if (automatic) {
                        OutlinedTextField(
                            value = hours,
                            onValueChange = { input ->
                                if (input.length <= 2 && input.all(Char::isDigit)) hours = input
                            },
                            label = { Text(stringResource(R.string.widget_schedule_hours)) },
                            supportingText = { Text(stringResource(R.string.widget_schedule_hours_range)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            isError = interval == null,
                            singleLine = true,
                            modifier = Modifier.testTag("widget_schedule_hours"),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !busy && (!automatic || interval != null) &&
                        selected != state.definition.periodicIntervalHours,
                    onClick = {
                        editing = false
                        onScheduleChange(selected)
                    },
                ) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = {
                TextButton(onClick = { editing = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MetadataField(label: String, value: String, showScheduleHelp: Boolean = false) {
    val tooltipState = rememberTooltipState()
    val scope = rememberCoroutineScope()
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                if (showScheduleHelp) {
                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                        tooltip = { PlainTooltip { Text(stringResource(R.string.widget_schedule_inexact)) } },
                        state = tooltipState,
                    ) {
                        IconButton(onClick = { scope.launch { tooltipState.show() } }) {
                            Icon(Icons.Filled.Info, contentDescription = stringResource(R.string.widget_schedule_help))
                        }
                    }
                }
            }
            Text(value, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun WidgetManagementActions(
    state: ManagedWidgetDetailUiState,
    busy: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val toggleLabel = stringResource(
        if (state.definition.enabled) R.string.widgets_disable_named else R.string.widgets_enable_named,
        widgetDisplayName(state.definition.id, state.definition.displayName),
    )
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.widget_active_revision, state.definition.activeRevision),
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = state.definition.enabled,
            enabled = !busy && state.definition.id != RETIRED_LOCAL_DATE_ID,
            onCheckedChange = onEnabledChange,
            modifier = Modifier.semantics { contentDescription = toggleLabel },
        )
        if (!isOfficialWidget(state.definition.id)) {
            Box {
                IconButton(onClick = { menuExpanded = true }, enabled = !busy) {
                    Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.widget_more_actions))
                }
                DropdownMenu(expanded = menuExpanded && !busy, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.widget_edit)) },
                        leadingIcon = { Icon(Icons.Filled.AutoAwesome, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onEdit()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.widget_duplicate)) },
                        leadingIcon = { Icon(Icons.Filled.ContentCopy, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onDuplicate()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.widget_delete)) },
                        leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        },
                    )
                }
            }
        }
    }
    if (busy) CircularProgressIndicator()
}

@Composable
private fun WidgetPermissionSection(state: ManagedWidgetDetailUiState) {
    Text(stringResource(R.string.widget_permissions), style = MaterialTheme.typography.titleMedium)
    val parsed = remember(state.revision) {
        WidgetProgramParser.parse(state.revision.manifestJson, state.revision.source)
    }
    if (parsed is WidgetProgramValidationResult.Valid) {
        val capabilities = parsed.program.manifest.capabilities
        Text(stringResource(R.string.widget_tools, capabilities.tools.joinToString { "${it.id}@${it.version}" }.ifEmpty { "—" }))
        Text(stringResource(R.string.widget_runtime_values, capabilities.runtimeValues.joinToString { it.wireName }.ifEmpty { "—" }))
        Text(stringResource(R.string.widget_presentation_scope, capabilities.presentation.joinToString { it.wireName }.ifEmpty { "—" }))
    } else {
        Text(stringResource(R.string.widgets_needs_attention), color = MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun WidgetRunHistory(widgetId: String, runs: List<WidgetRunRecord>) {
    var expanded by remember(widgetId) { mutableStateOf(false) }
    val orderedRuns = remember(runs) { runs.sortedWith(compareByDescending<WidgetRunRecord> { it.startedAtMillis }.thenByDescending { it.id }) }
    Text(stringResource(R.string.widget_run_history), style = MaterialTheme.typography.titleMedium)
    if (orderedRuns.isEmpty()) {
        Text(stringResource(R.string.widget_no_runs))
    } else {
        val visibleRuns = if (expanded) orderedRuns else orderedRuns.take(4)
        visibleRuns.forEachIndexed { index, run ->
            Text(
                stringResource(
                    R.string.widget_run_entry,
                    formatWidgetTimestamp(run.startedAtMillis),
                    run.revision,
                    run.diagnostic?.localizedName() ?: run.outcome.localizedName(),
                ),
                style = MaterialTheme.typography.bodySmall,
            )
            if (index != visibleRuns.lastIndex) HorizontalDivider()
        }
        if (orderedRuns.size > 4) {
            TextButton(onClick = { expanded = !expanded }) {
                Text(if (expanded) stringResource(R.string.widget_history_show_less) else stringResource(R.string.widget_history_show_all, orderedRuns.size))
            }
        }
    }
}

@Composable
internal fun WidgetSourceSection(source: String) {
    Text(stringResource(R.string.widget_source), style = MaterialTheme.typography.titleMedium)
    val keywordColor = MaterialTheme.colorScheme.primary
    val stringColor = MaterialTheme.colorScheme.tertiary
    val numberColor = MaterialTheme.colorScheme.secondary
    val commentColor = MaterialTheme.colorScheme.outline
    val highlighted = remember(source, keywordColor, stringColor, numberColor, commentColor) {
        highlightJavaScript(source, keywordColor, stringColor, numberColor, commentColor)
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        SelectionContainer {
            Text(
                text = highlighted,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.bodySmall,
                softWrap = true,
            )
        }
    }
}

@Composable
private fun WidgetRunOutcome.localizedName(): String = name.replace(Regex("([a-z])([A-Z])"), "$1 $2")

@Composable
private fun WidgetRunDiagnostic.localizedName(): String = when (this) {
    WidgetRunDiagnostic.ToolDisabled -> stringResource(R.string.widgets_required_tool_disabled)
    else -> name.replace(Regex("([a-z])([A-Z])"), "$1 $2")
}

private fun formatWidgetTimestamp(timestampMillis: Long): String = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(timestampMillis))
