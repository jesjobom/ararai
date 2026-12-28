package com.jesjobom.ararai.tools

import com.google.gson.JsonArray
import com.google.gson.JsonNull
import com.google.gson.JsonObject
import kotlin.math.abs

enum class OcrFormat(internal val wireName: String) {
    Text("text"),
    Lines("lines"),
    Structured("structured"),
    ;

    internal companion object {
        fun fromWireName(name: String): OcrFormat? = entries.firstOrNull { it.wireName == name }
    }
}

data class OcrBounds(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    private val height: Double get() = bottom.toDouble() - top
    internal val centerY: Double get() = top + height / 2

    internal fun sharesRowWith(other: OcrBounds): Boolean = height > 0 && other.height > 0 &&
        abs(centerY - other.centerY) <= minOf(height, other.height) / 2
}

data class OcrLine(val text: String, val bounds: OcrBounds?)

data class OcrBlock(val bounds: OcrBounds?, val lines: List<OcrLine>)

internal fun ImageOcrResult.Recognized.visualLines(): List<String> {
    val fragments = blocks.flatMap(OcrBlock::lines).filter { it.text.isNotBlank() }
    if (fragments.isEmpty()) return text.lines().filter(String::isNotBlank)
    val (positioned, unpositioned) = fragments.partition { it.bounds != null && it.bounds.bottom > it.bounds.top }
    val rows = mutableListOf<MutableList<OcrLine>>()
    for (fragment in positioned.sortedBy { checkNotNull(it.bounds).centerY }) {
        val row = rows.lastOrNull()
        // Keep the first fragment as the anchor so overlaps cannot chain across multiple rows.
        if (row != null && checkNotNull(row.first().bounds).sharesRowWith(checkNotNull(fragment.bounds))) {
            row += fragment
        } else {
            rows += mutableListOf(fragment)
        }
    }
    return rows.map { row ->
        row.sortedBy { checkNotNull(it.bounds).left }.joinToString(" ") { it.text.trim() }
    } + unpositioned.map { it.text.trim() }
}

internal fun ImageOcrResult.Recognized.encode(format: OcrFormat): JsonObject = when (format) {
    OcrFormat.Text -> JsonObject().apply {
        addProperty("text", text.takeWholeCharacters(MAX_TEXT_CHARS))
        addProperty("truncated", text.length > MAX_TEXT_CHARS)
    }
    OcrFormat.Lines -> encodeOcrLines(visualLines())
    OcrFormat.Structured -> encodeStructured()
}

internal fun encodeOcrLines(lines: List<String>): JsonObject = JsonObject().apply {
    add("lines", JsonArray().apply { lines.take(MAX_LINES).forEach { add(it.takeWholeCharacters(MAX_LINE_CHARS)) } })
    addProperty("truncated", lines.size > MAX_LINES || lines.any { it.length > MAX_LINE_CHARS })
}

private fun ImageOcrResult.Recognized.encodeStructured(): JsonObject {
    var remainingLines = MAX_STRUCTURED_LINES
    var truncated = text.length > MAX_STRUCTURED_TEXT_CHARS || blocks.size > MAX_STRUCTURED_LINES
    val encodedBlocks = JsonArray()
    for (block in blocks.take(MAX_STRUCTURED_LINES)) {
        val lines = block.lines.take(remainingLines)
        truncated = truncated || lines.size < block.lines.size || lines.any { it.text.length > MAX_LINE_CHARS }
        remainingLines -= lines.size
        encodedBlocks.add(block.toJson(lines))
    }
    return JsonObject().apply {
        addProperty("text", text.takeWholeCharacters(MAX_STRUCTURED_TEXT_CHARS))
        add("blocks", encodedBlocks)
        addProperty("truncated", truncated)
    }
}

private fun OcrBlock.toJson(lines: List<OcrLine>) = JsonObject().apply {
    add("bounds", bounds.toJson())
    add("lines", JsonArray().apply { lines.forEach { add(it.toJson()) } })
}

private fun OcrLine.toJson() = JsonObject().apply {
    addProperty("text", text.takeWholeCharacters(MAX_LINE_CHARS))
    add("bounds", bounds.toJson())
}

private fun OcrBounds?.toJson() = if (this == null) {
    JsonNull.INSTANCE
} else {
    JsonObject().apply {
        addProperty("left", left)
        addProperty("top", top)
        addProperty("right", right)
        addProperty("bottom", bottom)
    }
}

private fun String.takeWholeCharacters(limit: Int): String {
    if (length <= limit) return this
    val end = if (this[limit - 1].isHighSurrogate() && this[limit].isLowSurrogate()) limit - 1 else limit
    return substring(0, end)
}

private const val MAX_LINES = 60
private const val MAX_LINE_CHARS = 120
private const val MAX_TEXT_CHARS = MAX_LINES * MAX_LINE_CHARS

// Leave room for block/line metadata even if every character takes six bytes when JSON-escaped.
private const val MAX_STRUCTURED_LINES = 40
private const val MAX_STRUCTURED_TEXT_CHARS = 3_600
