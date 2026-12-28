@file:Suppress("MaxLineLength")

package com.jesjobom.ararai.tools

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import java.util.Currency

internal const val RECEIPT_SPLIT = "split_receipt"
internal const val RECEIPT_SPLIT_LABEL = "Receipt split"

private const val MAX_CENTS = 100_000_000
private const val MAX_LINES = 40
private const val MAX_PARTS = 10_000
private const val MAX_PEOPLE = 16

internal fun receiptSplitBinding(state: () -> ApplicationToolOperationalState) = applicationToolBinding(
    contract = ApplicationToolContract(
        id = RECEIPT_SPLIT,
        version = CURRENT_TOOL_CONTRACT_VERSION,
        displayName = RECEIPT_SPLIT_LABEL,
        category = ApplicationToolCategory.LocalCompute,
        consumers = setOf(ApplicationToolConsumer.Model),
        inputSchemaJson = RECEIPT_INPUT_SCHEMA,
        outputSchemaJson = """{"type":"object","properties":{"error":{"type":"string"},"currency":{"type":"string"},"people":{"type":"array"},"unassignedCents":{"type":"integer"}}}""",
    ),
    state = state,
    executor = ApplicationTool(RECEIPT_SPLIT_LABEL, ApplicationToolCategory.LocalCompute, Receipt::split),
    decodeArguments = ::decodeReceipt,
    encodeResult = JsonObject::toString,
)

private data class Portion(val person: Int, val parts: Int)

private data class SharePool(
    val cents: Int,
    val parts: Int,
    val assigned: List<Portion>,
) {
    fun isValid(people: List<String>): Boolean = assigned.all { it.person in people.indices } &&
        assigned.map(Portion::person).distinct().size == assigned.size &&
        assigned.sumOf(Portion::parts) <= parts

    fun distribute(destination: IntArray) {
        val unassigned = parts - assigned.sumOf(Portion::parts)
        val weights = assigned + Portion(destination.lastIndex, unassigned)
        val sorted = weights.map { portion ->
            val weighted = cents.toLong() * portion.parts
            destination[portion.person] += (weighted / parts).toInt()
            portion.person to weighted % parts
        }.sortedWith(compareByDescending<Pair<Int, Long>> { it.second }.thenBy { it.first })

        val remainder = (sorted.sumOf { it.second } / parts).toInt()
        sorted.take(remainder).forEach { (person, _) -> destination[person]++ }
    }
}

private data class ReceiptLine(
    val quantity: Int,
    val unitCents: Int,
    val total: SharePool,
)

private data class Receipt(
    val currency: String,
    val people: List<String>,
    val lines: List<ReceiptLine>,
    val subtotalCents: Int,
    val totalCents: Int,
    val service: SharePool,
) {
    fun split(): JsonObject = when {
        lines.any { it.quantity.toLong() * it.unitCents != it.total.cents.toLong() } ->
            errorResult("UNIT_PRICE_DOES_NOT_MATCH_LINE_TOTAL")
        lines.sumOf { it.total.cents.toLong() } != subtotalCents.toLong() ||
            subtotalCents + service.cents != totalCents ->
            errorResult("RECEIPT_TOTALS_DO_NOT_MATCH")
        lines.any { !it.total.isValid(people) } || !service.isValid(people) ->
            errorResult("INVALID_OR_EXCESS_ALLOCATION")
        lines.all { it.total.assigned.isEmpty() } && service.assigned.isEmpty() ->
            errorResult("NO_ALLOCATIONS")
        else -> calculate()
    }

    private fun calculate(): JsonObject {
        val consumption = IntArray(people.size + 1)
        val fees = IntArray(consumption.size)
        lines.forEach { it.total.distribute(consumption) }
        service.distribute(fees)
        val balances = JsonArray()
        people.forEachIndexed { index, name ->
            balances.add(
                JsonObject().apply {
                    addProperty("name", name)
                    addProperty("consumptionCents", consumption[index])
                    addProperty("serviceCents", fees[index])
                    addProperty("totalCents", consumption[index] + fees[index])
                },
            )
        }
        return JsonObject().apply {
            addProperty("currency", currency)
            add("people", balances)
            addProperty("unassignedCents", consumption.last() + fees.last())
        }
    }
}

private fun errorResult(code: String): JsonObject = JsonObject().apply { addProperty("error", code) }

@Suppress("ReturnCount")
private fun decodeReceipt(json: JsonObject): Receipt? {
    if (json.keySet() != setOf("currency", "people", "lines", "subtotalCents", "totalCents", "service")) return null
    val currency = json.text("currency") ?: return null
    if (!hasTwoMinorDigits(currency)) return null
    val people = json.array("people", 1..MAX_PEOPLE)?.map {
        it.takeIf { name -> name.isJsonPrimitive && name.asJsonPrimitive.isString }
            ?.asString?.trim()?.takeIf { name -> name.length in 1..48 && name.none(Char::isISOControl) } ?: return null
    } ?: return null
    if (people.map { it.lowercase() }.distinct().size != people.size) return null
    val lines = json.objects("lines", 1..MAX_LINES)?.map { decodeLine(it) ?: return null } ?: return null
    val subtotal = json.integer("subtotalCents", 0..MAX_CENTS) ?: return null
    val total = json.integer("totalCents", 0..MAX_CENTS) ?: return null
    val service = json.get("service")?.takeIf { it.isJsonObject }?.asJsonObject?.let(::decodeService) ?: return null
    return Receipt(currency, people, lines, subtotal, total, service)
}

private fun hasTwoMinorDigits(code: String): Boolean = runCatching { Currency.getInstance(code).defaultFractionDigits }.getOrNull() == 2

@Suppress("ReturnCount")
private fun decodeLine(json: JsonObject): ReceiptLine? {
    if (json.keySet() != setOf("quantity", "unitCents", "lineCents", "partsPerUnit", "assignments")) return null
    val quantity = json.integer("quantity", 1..100) ?: return null
    val unit = json.integer("unitCents", 0..MAX_CENTS) ?: return null
    val total = json.integer("lineCents", 0..MAX_CENTS) ?: return null
    val partsPerUnit = json.integer("partsPerUnit", 1..100) ?: return null
    val assignments = json.assignments() ?: return null
    return ReceiptLine(quantity, unit, SharePool(total, quantity * partsPerUnit, assignments))
}

@Suppress("ReturnCount")
private fun decodeService(json: JsonObject): SharePool? {
    if (json.keySet() != setOf("cents", "parts", "assignments")) return null
    val cents = json.integer("cents", 0..MAX_CENTS) ?: return null
    val parts = json.integer("parts", 1..MAX_PARTS) ?: return null
    return SharePool(cents, parts, json.assignments() ?: return null)
}

@Suppress("ReturnCount")
private fun JsonObject.assignments(): List<Portion>? = objects("assignments", 0..MAX_PEOPLE)?.map { assignment ->
    if (assignment.keySet() != setOf("person", "parts")) return null
    val person = assignment.integer("person", 0 until MAX_PEOPLE) ?: return null
    val parts = assignment.integer("parts", 1..MAX_PARTS) ?: return null
    Portion(person, parts)
}

private fun JsonObject.text(key: String): String? = get(key)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString

private fun JsonObject.integer(key: String, range: IntRange): Int? = get(key)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }
    ?.asString?.toIntOrNull()?.takeIf { it in range }

private fun JsonObject.array(key: String, size: IntRange): JsonArray? = get(key)?.takeIf { it.isJsonArray }?.asJsonArray?.takeIf { it.size() in size }

@Suppress("ReturnCount")
private fun JsonObject.objects(key: String, size: IntRange): List<JsonObject>? = array(key, size)?.map { it.takeIf { item -> item.isJsonObject }?.asJsonObject ?: return null }

internal const val RECEIPT_INPUT_SCHEMA = """
{
  "type":"object",
  "additionalProperties":false,
  "properties":{
    "currency":{"type":"string","description":"ISO currency code, e.g. BRL."},
    "people":{"type":"array","items":{"type":"string"},"description":"Names of people or groups. Assignments reference zero-based indexes here."},
    "lines":{"type":"array","description":"All priced receipt lines, including those not assigned. Ignore headers and totals as item lines.","items":{
      "type":"object","additionalProperties":false,
      "properties":{
        "quantity":{"type":"integer"},
        "unitCents":{"type":"integer","description":"Price of ONE item in cents, not the line total."},
        "lineCents":{"type":"integer","description":"Full price of the line from the receipt, in cents."},
        "partsPerUnit":{"type":"integer","description":"1 for whole units; e.g. 2 to allow halves. Total available parts is quantity times partsPerUnit."},
        "assignments":{"type":"array","items":{"type":"object","additionalProperties":false,"properties":{"person":{"type":"integer"},"parts":{"type":"integer"}},"required":["person","parts"]}}
      },"required":["quantity","unitCents","lineCents","partsPerUnit","assignments"]
    }},
    "subtotalCents":{"type":"integer"},
    "totalCents":{"type":"integer"},
    "service":{"type":"object","additionalProperties":false,"properties":{
      "cents":{"type":"integer","description":"Full service fee; 0 if none."},
      "parts":{"type":"integer","description":"Denominator of the service allocation; 2 for two equal shares. Use 1 when there is no fee."},
      "assignments":{"type":"array","items":{"type":"object","additionalProperties":false,"properties":{"person":{"type":"integer"},"parts":{"type":"integer"}},"required":["person","parts"]}}
    },"required":["cents","parts","assignments"]}
  },"required":["currency","people","lines","subtotalCents","totalCents","service"]
}
"""
