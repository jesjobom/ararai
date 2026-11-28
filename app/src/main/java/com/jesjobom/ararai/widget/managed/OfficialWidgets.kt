package com.jesjobom.ararai.widget.managed

import com.jesjobom.ararai.tools.WEATHER_FORECAST_TOOL_NAME
import com.jesjobom.ararai.tools.WIKIPEDIA_ON_THIS_DAY_TOOL_NAME
import com.jesjobom.ararai.widget.runtime.WidgetPresentationCapability
import com.jesjobom.ararai.widget.runtime.WidgetProgramParser
import com.jesjobom.ararai.widget.runtime.WidgetProgramValidationResult
import com.jesjobom.ararai.widget.runtime.WidgetRuntimeValue
import com.jesjobom.ararai.widget.runtime.WidgetToolCapability
import com.jesjobom.ararai.widget.runtime.sha256

private const val OFFICIAL_ID_PREFIX = "official-"
private const val HOURLY = 1L
internal const val RETIRED_LOCAL_DATE_ID = "official-local-date"
private const val WEATHER_SOURCE = """function plan() {
  return [
    {alias: 'sao_paulo', toolId: 'weather_forecast', contractVersion: 1, arguments: {location: 'São Paulo, BR', period: 'now'}},
    {alias: 'new_york', toolId: 'weather_forecast', contractVersion: 1, arguments: {location: 'New York, New York, US', period: 'now'}}
  ];
}
function weatherLine(runtime, outcomes, alias, city) {
  const pt = runtime.language === 'pt';
  const missing = pt ? 'indisponível' : 'unavailable';
  if (!runtime.isSuccess(outcomes, alias)) return city + ' · ' + missing;
  const current = runtime.get(outcomes, alias, 'current');
  const temp = typeof current.temperatureC === 'number' ? current.temperatureC + ' °C' : missing;
  const payload = outcomes[alias].payload;
  const hours = Array.isArray(payload.hours) ? payload.hours : [];
  const next = hours.find(hour => typeof current.time === 'string' && hour.time > current.time);
  const rain = next && typeof next.precipitationProbabilityPercent === 'number'
    ? next.precipitationProbabilityPercent + '%' : missing;
  return city + ' · ' + temp + ' · ' + (pt ? 'Chuva: ' : 'Rain: ') + rain;
}
function render(runtime, outcomes) {
  return runtime.card([
    weatherLine(runtime, outcomes, 'sao_paulo', 'São Paulo'),
    weatherLine(runtime, outcomes, 'new_york', runtime.language === 'pt' ? 'Nova York' : 'New York')
  ]);
}"""

private const val HISTORY_SOURCE = """function plan(runtime) {
  const date = runtime.currentLocalDateTime();
  return [{
    alias: 'events',
    toolId: 'wikipedia_on_this_day',
    contractVersion: 1,
    arguments: { month: date.month, day: date.day, language: runtime.language }
  }];
}
function eventTitle(event) {
  return event.title + ' (' + event.year + ')';
}
function render(runtime, outcomes, state) {
  const portuguese = runtime.language === 'pt';
  const events = runtime.isSuccess(outcomes, 'events') ? runtime.getArray(outcomes, 'events', 'events') : [];
  const choices = events.map((event, index) => ({ event, index }));
  const alternatives = choices.filter(choice => eventTitle(choice.event) !== state.previousOfficialTitle);
  const pool = alternatives.length ? alternatives : choices;
  if (!pool.length) {
    return { type: 'text', text: portuguese ? 'Nenhum evento disponível' : 'No event available', tone: 'warning' };
  }
  const picked = pool[runtime.seededIndex(pool.length)];
  const event = picked.event;
  const children = [
    { type: 'value', text: eventTitle(event), tone: 'neutral' },
    { type: 'text', text: event.text, tone: 'neutral' }
  ];
  if (typeof event.canonicalUrl === 'string' && event.canonicalUrl.startsWith('https://')) {
    const path = 'events.' + picked.index + '.canonicalUrl';
    children.push(runtime.linkFor(outcomes, 'events', path, portuguese ? 'Ler artigo' : 'Read article'));
  }
  return { type: 'column', children: children };
}"""

internal fun isOfficialWidget(widgetId: String): Boolean = widgetId.startsWith(OFFICIAL_ID_PREFIX)

internal enum class OfficialWidget(
    slug: String,
    title: String,
    source: String,
    tools: Set<WidgetToolCapability>,
    runtimeValues: Set<WidgetRuntimeValue>,
    presentation: Set<WidgetPresentationCapability>,
) {
    OnThisDay(
        "on-this-day",
        "Today in history",
        HISTORY_SOURCE,
        setOf(WidgetToolCapability(WIKIPEDIA_ON_THIS_DAY_TOOL_NAME, 1)),
        setOf(WidgetRuntimeValue.LocalTime, WidgetRuntimeValue.Locale, WidgetRuntimeValue.Seed),
        setOf(
            WidgetPresentationCapability.Column,
            WidgetPresentationCapability.Value,
            WidgetPresentationCapability.Text,
            WidgetPresentationCapability.HttpsLink,
        ),
    ),
    TwoCityWeather(
        "two-city-weather",
        "Weather: São Paulo and New York",
        WEATHER_SOURCE,
        setOf(WidgetToolCapability(WEATHER_FORECAST_TOOL_NAME, 1)),
        setOf(WidgetRuntimeValue.Locale),
        setOf(
            WidgetPresentationCapability.Card,
            WidgetPresentationCapability.Column,
            WidgetPresentationCapability.Text,
        ),
    ),
    ;

    val id = OFFICIAL_ID_PREFIX + slug
    private val proposal = UntrustedWidgetProposal(
        displayName = title,
        enabled = true,
        periodicIntervalHours = HOURLY,
        tools = tools,
        runtimeValues = runtimeValues,
        presentation = presentation,
        source = source,
    )
    val candidate by lazy {
        val parsed = WidgetProgramParser.parse(proposal.manifestJson(), proposal.source)
        check(parsed is WidgetProgramValidationResult.Valid) { "Invalid official widget: $id" }
        val manifest = parsed.program.canonicalManifestJson
        val digest = sha256(manifest + "\n" + proposal.source)
        ConfirmedWidgetRevision(
            displayName = proposal.displayName,
            enabled = proposal.enabled,
            periodicIntervalHours = proposal.periodicIntervalHours,
            manifestJson = manifest,
            source = proposal.source,
            programDigest = digest,
            consentDigest = consentDigest(digest, proposal.summary(emptyList())),
        )
    }

    fun previewDefinition() = ManagedWidgetDefinition(
        id = id,
        displayName = candidate.displayName,
        enabled = false,
        periodicIntervalHours = candidate.periodicIntervalHours,
        activeRevision = 1,
        consentDigest = candidate.consentDigest,
        status = ManagedWidgetStatus.Ready,
        createdAtMillis = 0,
        updatedAtMillis = 0,
    )

    fun previewRevision() = WidgetProgramRevision(
        widgetId = id,
        revision = 1,
        manifestJson = candidate.manifestJson,
        source = candidate.source,
        programDigest = candidate.programDigest,
        createdAtMillis = 0,
    )

    companion object {
        fun find(id: String): OfficialWidget? = entries.firstOrNull { it.id == id }
    }
}
