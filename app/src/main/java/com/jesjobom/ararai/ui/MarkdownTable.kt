package com.jesjobom.ararai.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private data class MarkdownTableHeading(val cells: List<String>, val alignment: List<TextAlign>)

internal data class ParsedMarkdownTable(val block: MarkdownBlock.Table, val nextIndex: Int)

private fun markdownTableHeading(lines: List<String>, start: Int): MarkdownTableHeading? {
    val separator = lines.getOrNull(start + 1)?.let(::splitTableRow) ?: return null
    val cells = splitTableRow(lines[start]).orEmpty()
    val hasMatchingHeader = cells.size == separator.size && cells.any { it.isNotBlank() }
    return if (hasMatchingHeader && separator.all(TABLE_SEPARATOR::matches)) {
        MarkdownTableHeading(cells, separator.map(::columnAlignment))
    } else {
        null
    }
}

internal fun startsMarkdownTable(lines: List<String>, start: Int): Boolean = markdownTableHeading(lines, start) != null

internal fun parseMarkdownTable(lines: List<String>, start: Int): ParsedMarkdownTable? {
    val heading = markdownTableHeading(lines, start) ?: return null
    val rows = mutableListOf<List<String>>()
    var next = start + 2
    while (next < lines.size && !startsMarkdownBlock(lines[next]) && !startsMarkdownTable(lines, next)) {
        val cells = splitTableRow(lines[next]).orEmpty()
        if (cells.size != heading.cells.size) break
        rows += cells
        next += 1
    }
    return ParsedMarkdownTable(MarkdownBlock.Table(heading.cells, heading.alignment, rows), next)
}

private fun splitTableRow(line: String): List<String>? {
    val text = line.trim()
    val pipes = TABLE_TOKEN.findAll(text).filter { it.value == "|" }.map { it.range.first }.toList()
    if (pipes.isEmpty()) return null
    val cells = mutableListOf<String>()
    var start = 0
    for (pipe in pipes) {
        cells += tableCell(text.substring(start, pipe))
        start = pipe + 1
    }
    cells += tableCell(text.substring(start))
    return cells.subList(
        if (pipes.first() == 0) 1 else 0,
        if (pipes.last() == text.lastIndex) cells.lastIndex else cells.size,
    ).takeIf { it.isNotEmpty() }
}

private fun tableCell(text: String): String = TABLE_TOKEN.replace(text.trim()) {
    if (it.value == "\\|") "|" else it.value
}

private fun columnAlignment(separator: String): TextAlign = when {
    separator.startsWith(':') && separator.endsWith(':') -> TextAlign.Center
    separator.endsWith(':') -> TextAlign.Right
    else -> TextAlign.Left
}

private val TABLE_TOKEN = Regex("""\\[\\|]|[|]""")
private val TABLE_SEPARATOR = Regex(":?-{3,}:?")

@Composable
internal fun MarkdownTable(table: MarkdownBlock.Table) {
    BoxWithConstraints {
        val cellWidth = (maxWidth / table.header.size).coerceIn(112.dp, 200.dp)
        Column(Modifier.horizontalScroll(rememberScrollState()).width(cellWidth * table.header.size)) {
            MarkdownTableRow(table.header, table.alignment, cellWidth, header = true)
            table.rows.forEach { row ->
                HorizontalDivider()
                MarkdownTableRow(row, table.alignment, cellWidth, header = false)
            }
        }
    }
}

@Composable
private fun MarkdownTableRow(cells: List<String>, alignment: List<TextAlign>, cellWidth: Dp, header: Boolean) {
    val rowModifier = if (header) Modifier.background(MaterialTheme.colorScheme.surfaceVariant) else Modifier
    Row(rowModifier) {
        cells.forEachIndexed { index, cell ->
            InlineMarkdownText(
                text = cell,
                style = MaterialTheme.typography.bodyMedium.copy(textAlign = alignment[index]),
                fontWeight = if (header) FontWeight.Bold else null,
                modifier = Modifier
                    .width(cellWidth)
                    .then(if (header) Modifier.semantics { heading() } else Modifier)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            )
        }
    }
}
