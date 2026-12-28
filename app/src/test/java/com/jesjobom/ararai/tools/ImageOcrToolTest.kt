package com.jesjobom.ararai.tools

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.jesjobom.ararai.chat.InstructionSettings
import com.jesjobom.ararai.chat.InteractionMode
import com.jesjobom.ararai.chat.conversationTurnSettings
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageOcrToolTest {
    private val text = "Hambúrguer\nSuco\n\n30,00\n6,00"
    private val positions = OcrBounds(140, 11, 200, 21)
    private val recognized = ImageOcrResult.Recognized(
        text,
        listOf(
            OcrBlock(null, listOf(OcrLine("30,00", positions), OcrLine("6,00", OcrBounds(140, 31, 200, 41)))),
            OcrBlock(
                OcrBounds(10, 10, 100, 40),
                listOf(
                    OcrLine("Hambúrguer", OcrBounds(10, 10, 100, 20)),
                    OcrLine("Suco", OcrBounds(10, 30, 100, 40)),
                    OcrLine("Sem posição", null),
                ),
            ),
        ),
    )

    @Test
    fun `generic tool defaults to the original concatenated text`() {
        assertEquals(text, execute("{}")["text"].asString)
        assertEquals(text, execute("""{"format":"text"}""")["text"].asString)
    }

    @Test
    fun `visual lines rebuild rows across ML Kit blocks and keep unpositioned text`() {
        val output = execute("""{"format":"lines"}""")
        assertEquals(
            listOf("Hambúrguer 30,00", "Suco 6,00", "Sem posição"),
            output.getAsJsonArray("lines").map { it.asString },
        )
        assertFalse(output["truncated"].asBoolean)
    }

    @Test
    fun `row grouping does not chain overlapping fragments into the next row`() {
        val fragments = listOf(
            OcrLine("top-left", OcrBounds(0, 0, 20, 12)),
            OcrLine("top-right", OcrBounds(30, 5, 50, 17)),
            OcrLine("next", OcrBounds(0, 10, 20, 22)),
        )
        assertEquals(
            listOf("top-left top-right", "next"),
            ImageOcrResult.Recognized("original", listOf(OcrBlock(null, fragments))).visualLines(),
        )
    }

    @Test
    fun `structured output keeps ML Kit order and bounds rather than rebuilding rows`() {
        val output = execute("""{"format":"structured"}""")
        val firstBlock = output.getAsJsonArray("blocks")[0].asJsonObject
        val firstLine = firstBlock.getAsJsonArray("lines")[0].asJsonObject
        val bounds = firstLine.getAsJsonObject("bounds")
        assertEquals(text, output["text"].asString)
        assertTrue(firstBlock["bounds"].isJsonNull)
        assertEquals("30,00", firstLine["text"].asString)
        assertEquals(listOf(140, 11, 200, 21), listOf("left", "top", "right", "bottom").map { bounds[it].asInt })
    }

    @Test
    fun `legacy receipt tool still returns nonblank ML Kit lines in original order`() {
        val output = execute("{}", id = RECEIPT_OCR)
        assertEquals(listOf("Hambúrguer", "Suco", "30,00", "6,00"), output.getAsJsonArray("lines").map { it.asString })
        assertFalse(output.has("text"))
        assertEquals("ATTACH_ONE_RECEIPT_IMAGE", execute("{}", id = RECEIPT_OCR, uri = null)["error"].asString)
        assertEquals("InvalidArguments", execute("""{"format":"lines"}""", id = RECEIPT_OCR)["error"].asString)
    }

    @Test
    fun `generic tool only reads current attachment and rejects invalid formats`() {
        assertEquals("ATTACH_ONE_IMAGE", execute("{}", uri = null)["error"].asString)
        for (arguments in listOf(
            """{"format":"csv"}""",
            """{"format":null}""",
            """{"format":1}""",
            """{"format":["lines"]}""",
            """{"format":"lines","uri":"/tmp/other.jpg"}""",
        )) {
            assertEquals("InvalidArguments", execute(arguments)["error"].asString)
        }
    }

    @Test
    fun `recognition failures remain distinguishable`() {
        val failures = mapOf(
            ImageOcrResult.Failure.ImageOpenFailed to "IMAGE_OPEN_FAILED",
            ImageOcrResult.Failure.RecognitionFailed to "OCR_FAILED",
            ImageOcrResult.Failure.NoReadableText to "NO_READABLE_TEXT",
        )
        for ((failure, code) in failures) {
            assertEquals(code, execute("{}", page = failure)["error"].asString)
        }
    }

    @Test
    fun `structured output remains within the dispatcher result budget even with escaped characters`() {
        val largeText = "\u0000".repeat(10_000)
        val edge = OcrBounds(Int.MIN_VALUE, Int.MIN_VALUE, Int.MAX_VALUE, Int.MAX_VALUE)
        val largePage = ImageOcrResult.Recognized(
            largeText,
            List(50) { OcrBlock(edge, listOf(OcrLine(largeText, edge))) },
        )
        val result = execute("""{"format":"structured"}""", page = largePage)

        assertTrue(result["truncated"].asBoolean)
        assertTrue(result.getAsJsonArray("blocks").size() < largePage.blocks.size)
    }

    @Test
    fun `rateio advertises lines for receipt photos but voice does not advertise OCR`() {
        val tools = setOf(IMAGE_OCR, RECEIPT_SPLIT)
        val chat = conversationTurnSettings(InstructionSettings(), InteractionMode.Chat, tools)
        val voice = conversationTurnSettings(InstructionSettings(), InteractionMode.Voice, tools)
        assertTrue(chat.systemInstruction.contains("read_image_text with format lines"))
        assertFalse(IMAGE_OCR in voice.advertisedToolNames)
    }

    private fun execute(
        arguments: String,
        id: String = IMAGE_OCR,
        uri: String? = IMAGE,
        page: ImageOcrResult = recognized,
    ): JsonObject {
        val binding = imageOcrBinding(
            reader = ImageOcr {
                assertEquals(IMAGE, it)
                page
            },
            state = { ApplicationToolOperationalState(enabled = true, ready = true) },
            id = id,
        )
        val dispatcher = ApplicationToolDispatcher(ApplicationToolRegistry(listOf(binding)))
        val invocation = ApplicationToolInvocation(
            id = id,
            version = CURRENT_TOOL_CONTRACT_VERSION,
            consumer = ApplicationToolConsumer.Model,
            argumentsJson = arguments,
            verifiedModelToolIds = setOf(id),
        ).apply { ocrImageUri = uri }
        return when (val result = runBlocking { dispatcher.execute(invocation) }) {
            is ApplicationToolDispatchResult.Executed -> JsonParser.parseString(result.payloadJson).asJsonObject
            is ApplicationToolDispatchResult.Rejected -> JsonObject().apply { addProperty("error", result.reason.name) }
        }
    }

    private companion object {
        const val IMAGE = "/app/receipt.jpg"
    }
}
