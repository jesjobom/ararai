package com.jesjobom.ararai.tools

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.jesjobom.ararai.knowledge.ApplicationToolExecutionEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReceiptSplitToolTest {
    private val dispatcher = ApplicationToolDispatcher(
        ApplicationToolRegistry(
            listOf(receiptSplitBinding { ApplicationToolOperationalState(enabled = true, ready = true) }),
        ),
    )
    private val tool = ReceiptSplitTurn(dispatcher, setOf(RECEIPT_SPLIT))

    @Test
    fun `uses unit price and apportions only the fee between two people`() {
        val events = mutableListOf<ApplicationToolExecutionEvent>()
        tool.beginTurn { events += it }
        val result = runSample()
        val person = result.getAsJsonArray("people")[0].asJsonObject
        assertEquals(3600, person["consumptionCents"].asInt)
        assertEquals(300, person["serviceCents"].asInt)
        assertEquals(3900, person["totalCents"].asInt)
        assertEquals(2700, result["unassignedCents"].asInt)
        val answer = (events.last() as ApplicationToolExecutionEvent.Succeeded).authoritativeAnswer.orEmpty()
        assertTrue(answer.contains("39"))
    }

    @Test
    fun `rejects line total used as a unit price`() {
        val result = runSample(SAMPLE.replace("\"unitCents\":600", "\"unitCents\":1200"))
        assertEquals("UNIT_PRICE_DOES_NOT_MATCH_LINE_TOTAL", result["error"].asString)
        assertFalse(result.has("people"))
    }

    @Test
    fun `rejects an excess allocation`() {
        val result = runSample(
            SAMPLE.replace(
                "\"partsPerUnit\":1,\"assignments\":[{\"person\":0,\"parts\":1}]",
                "\"partsPerUnit\":1,\"assignments\":[{\"person\":0,\"parts\":3}]",
            ),
        )
        assertEquals("INVALID_OR_EXCESS_ALLOCATION", result["error"].asString)
    }

    @Test
    fun `rounds shared food and fee without losing cents`() {
        val result = runSample(
            """
            {"currency":"BRL","people":["A","B","C"],"lines":[
              {"quantity":1,"unitCents":100,"lineCents":100,"partsPerUnit":3,"assignments":[
                {"person":0,"parts":1},{"person":1,"parts":1},{"person":2,"parts":1}
              ]}
            ],"subtotalCents":100,"totalCents":201,"service":{"cents":101,"parts":3,"assignments":[
              {"person":0,"parts":1},{"person":1,"parts":1},{"person":2,"parts":1}
            ]}}
            """.trimIndent(),
        )
        val people = result.getAsJsonArray("people")
        assertEquals(listOf(68, 67, 66), people.map { it.asJsonObject["totalCents"].asInt })
        assertEquals(0, result["unassignedCents"].asInt)
    }

    private fun runSample(raw: String = SAMPLE): JsonObject = JsonParser.parseString(tool.execute(raw)).asJsonObject

    private companion object {
        val SAMPLE = """
            {"currency":"BRL","people":["JJ"],"lines":[
              {"quantity":1,"unitCents":3000,"lineCents":3000,"partsPerUnit":1,"assignments":[{"person":0,"parts":1}]},
              {"quantity":2,"unitCents":600,"lineCents":1200,"partsPerUnit":1,"assignments":[{"person":0,"parts":1}]},
              {"quantity":1,"unitCents":1800,"lineCents":1800,"partsPerUnit":1,"assignments":[]}
            ],"subtotalCents":6000,"totalCents":6600,
              "service":{"cents":600,"parts":2,"assignments":[{"person":0,"parts":1}]}}
        """.trimIndent()
    }
}
