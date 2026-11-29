package com.qambulance.androidapp.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.qambulance.androidapp.ui.theme.AppTheme
import com.qambulance.androidapp.ui.theme.AppThemePalette

internal sealed interface MarkdownBlock {
    data class Heading(
        val level: Int,
        val text: String,
    ) : MarkdownBlock

    data class Paragraph(
        val text: String,
    ) : MarkdownBlock

    data class ListItems(
        val items: List<String>,
        val ordered: Boolean,
    ) : MarkdownBlock
}

internal fun parseMarkdown(source: String): List<MarkdownBlock> {
    val blocks = mutableListOf<MarkdownBlock>()
    val paragraph = mutableListOf<String>()
    var listItems = mutableListOf<String>()
    var orderedList = false

    fun flushParagraph() {
        if (paragraph.isNotEmpty()) {
            blocks += MarkdownBlock.Paragraph(paragraph.joinToString("\n"))
            paragraph.clear()
        }
    }

    fun flushList() {
        if (listItems.isNotEmpty()) {
            blocks += MarkdownBlock.ListItems(listItems.toList(), orderedList)
            listItems = mutableListOf()
        }
    }

    source.lines().forEach { rawLine ->
        val line = rawLine.trimEnd()
        val heading = Regex("^(#{1,6})\\s+(.+?)\\s*#*\\s*$").matchEntire(line)
        val unordered = Regex("^\\s*[-*+]\\s+(.+)$").matchEntire(line)
        val ordered = Regex("^\\s*\\d+[.)]\\s+(.+)$").matchEntire(line)
        when {
            line.isBlank() -> {
                flushParagraph()
                flushList()
            }
            heading != null -> {
                flushParagraph()
                flushList()
                blocks += MarkdownBlock.Heading(heading.groupValues[1].length, heading.groupValues[2])
            }
            unordered != null || ordered != null -> {
                flushParagraph()
                val isOrdered = ordered != null
                if (listItems.isNotEmpty() && isOrdered != orderedList) flushList()
                orderedList = isOrdered
                listItems += (unordered ?: ordered!!).groupValues[1]
            }
            else -> {
                flushList()
                paragraph += line
            }
        }
    }
    flushParagraph()
    flushList()
    return blocks
}

@Composable
fun MarkdownContent(
    markdown: String,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val blocks = remember(markdown) { parseMarkdown(markdown) }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        blocks.forEachIndexed { index, block ->
            val delayMillis = index.coerceAtMost(6) * 65
            AnimatedVisibility(
                visible = true,
                enter =
                    fadeIn(tween(durationMillis = 380, delayMillis = delayMillis)) +
                        slideInVertically(tween(durationMillis = 380, delayMillis = delayMillis)) { it / 10 },
            ) {
                MarkdownBlockContent(block, colors)
            }
        }
    }
}

@Composable
private fun MarkdownBlockContent(
    block: MarkdownBlock,
    colors: AppThemePalette,
) {
    when (block) {
        is MarkdownBlock.Heading ->
            Text(
                text = inlineMarkdown(block.text),
                style =
                    when (block.level) {
                        1 -> MaterialTheme.typography.headlineSmall
                        2 -> MaterialTheme.typography.titleLarge
                        3 -> MaterialTheme.typography.titleMedium
                        else -> MaterialTheme.typography.titleSmall
                    },
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
            )
        is MarkdownBlock.Paragraph ->
            Text(
                text = inlineMarkdown(block.text),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
        is MarkdownBlock.ListItems ->
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                block.items.forEachIndexed { index, item ->
                    Text(
                        text = inlineMarkdown("${if (block.ordered) "${index + 1}." else "•"}  $item"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }
            }
    }
}

@Composable
fun CreditsContent(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val credits =
        remember(context) {
            context.assets
                .open("credits.md")
                .bufferedReader()
                .use { it.readText() }
        }
    MarkdownContent(credits, modifier)
}

private fun inlineMarkdown(text: String) =
    buildAnnotatedString {
        val pattern = Regex("(\\*\\*(.+?)\\*\\*|__(.+?)__|\\*(.+?)\\*|_(.+?)_|`(.+?)`)")
        var cursor = 0
        pattern.findAll(text).forEach { match ->
            append(text.substring(cursor, match.range.first))
            val content =
                match.groupValues
                    .drop(2)
                    .firstOrNull(String::isNotEmpty)
                    .orEmpty()
            val style =
                when {
                    match.value.startsWith("**") || match.value.startsWith("__") ->
                        SpanStyle(fontWeight = FontWeight.Bold)
                    match.value.startsWith("`") ->
                        SpanStyle(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                    else -> SpanStyle(fontStyle = FontStyle.Italic)
                }
            pushStyle(style)
            append(content)
            pop()
            cursor = match.range.last + 1
        }
        append(text.substring(cursor))
    }
