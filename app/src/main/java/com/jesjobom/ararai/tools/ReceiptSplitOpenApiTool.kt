package com.jesjobom.ararai.tools

import com.google.ai.edge.litertlm.OpenApiTool
import com.google.gson.JsonParser
import com.jesjobom.ararai.knowledge.ApplicationToolExecutionEvent
import com.jesjobom.ararai.knowledge.ToolFailureReason
import kotlinx.coroutines.runBlocking
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Currency
import java.util.concurrent.atomic.AtomicInteger

internal class ReceiptSplitOpenApiTool(
    dispatcher: ApplicationToolDispatcher,
    supportedTools: Set<String>,
) : OpenApiTool {
    private val turn = ReceiptSplitTurn(dispatcher, supportedTools)

    fun beginTurn(observer: (ApplicationToolExecutionEvent) -> Unit) = turn.beginTurn(observer)

    override fun getToolDescriptionJsonString(): String = """
        {"name":"$RECEIPT_SPLIT",
         "description":"Validate a receipt and locally split only explicitly assigned consumption and service in cents.",
         "parameters":$RECEIPT_INPUT_SCHEMA}
    """.trimIndent()

    override fun execute(paramsJsonString: String): String = turn.execute(paramsJsonString)
}

internal class ReceiptSplitTurn(
    private val dispatcher: ApplicationToolDispatcher,
    private val supportedTools: Set<String>,
) {
    private val calls = AtomicInteger()

    @Volatile
    private var observer: (ApplicationToolExecutionEvent) -> Unit = {}

    fun beginTurn(observer: (ApplicationToolExecutionEvent) -> Unit) {
        calls.set(0)
        this.observer = observer
    }

    fun execute(paramsJsonString: String): String {
        if (calls.incrementAndGet() > MAX_CALLS) return """{"error":"CALL_LIMIT_REACHED"}"""
        observer(ApplicationToolExecutionEvent.Started)
        val result = runBlocking {
            dispatcher.execute(
                ApplicationToolInvocation(
                    id = RECEIPT_SPLIT,
                    version = CURRENT_TOOL_CONTRACT_VERSION,
                    consumer = ApplicationToolConsumer.Model,
                    argumentsJson = paramsJsonString,
                    verifiedModelToolIds = supportedTools,
                ),
            )
        }
        val payload = when (result) {
            is ApplicationToolDispatchResult.Executed -> result.payloadJson
            is ApplicationToolDispatchResult.Rejected -> """{"error":"${result.reason.name}"}"""
        }
        val split = JsonParser.parseString(payload).asJsonObject
        val event = if (split.has("error")) {
            ApplicationToolExecutionEvent.Failed(ToolFailureReason.Unavailable)
        } else {
            val format = NumberFormat.getCurrencyInstance().apply {
                currency = Currency.getInstance(split["currency"].asString)
                minimumFractionDigits = 2
                maximumFractionDigits = 2
            }
            val answer = split.getAsJsonArray("people").joinToString("\n\n") {
                val person = it.asJsonObject
                val name = person["name"].asString.replace(MARKDOWN_SPECIAL) { match -> "\\${match.value}" }
                val food = format.format(BigDecimal.valueOf(person["consumptionCents"].asLong, 2))
                val fee = format.format(BigDecimal.valueOf(person["serviceCents"].asLong, 2))
                val total = format.format(BigDecimal.valueOf(person["totalCents"].asLong, 2))
                "**$name: $total** ($food + $fee)"
            }
            ApplicationToolExecutionEvent.Succeeded(emptyList(), answer)
        }
        observer(event)
        return payload
    }

    private companion object {
        const val MAX_CALLS = 2
        val MARKDOWN_SPECIAL = Regex("""[\\`*_{}\[\]<>()!&#|~]""")
    }
}
