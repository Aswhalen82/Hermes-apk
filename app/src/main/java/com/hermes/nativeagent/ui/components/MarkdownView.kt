package com.hermes.nativeagent.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hermes.nativeagent.ui.theme.HermesTokens

private sealed class MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock()
    data class Code(val lang: String, val content: String) : MdBlock()
    data class Quote(val text: String) : MdBlock()
    data class Bullet(val marker: String, val text: String) : MdBlock()
    data class TaskItem(val checked: Boolean, val text: String) : MdBlock()
    data class Table(val headers: List<String>, val rows: List<List<String>>) : MdBlock()
    data class Paragraph(val text: String) : MdBlock()
    data object Rule : MdBlock()
}

@Composable
fun MarkdownView(
    markdown: String,
    modifier: Modifier = Modifier,
    fontSizeSp: Float = 14.5f
) {
    val blocks = remember(markdown) { parseBlocks(markdown) }
    val ext = HermesTokens.colors
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val safeSize = fontSizeSp.coerceIn(11f, 22f)
    val bodyLineHeight = (safeSize * 1.5f).sp

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        blocks.forEach { block ->
            when (block) {
                is MdBlock.Heading -> {
                    val size = when (block.level) {
                        1 -> (safeSize + 4.5f).sp
                        2 -> (safeSize + 2.5f).sp
                        else -> (safeSize + 0.5f).sp
                    }
                    Text(
                        text = parseInline(block.text, ext.codeBg, primary, onSurface),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = size,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                is MdBlock.Code -> CodeBlockCard(lang = block.lang, code = block.content)

                is MdBlock.Quote -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ext.cardSubtle, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = parseInline(block.text, ext.codeBg, primary, ext.textMuted),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = safeSize.sp,
                                lineHeight = bodyLineHeight,
                                fontStyle = FontStyle.Italic,
                                color = ext.textMuted
                            )
                        )
                    }
                }

                is MdBlock.TaskItem -> {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (block.checked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                            contentDescription = null,
                            tint = if (block.checked) ext.success else ext.textDim,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = parseInline(block.text, ext.codeBg, primary, if (block.checked) ext.textMuted else onSurface),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = safeSize.sp,
                                lineHeight = bodyLineHeight,
                                textDecoration = if (block.checked) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is MdBlock.Bullet -> {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = block.marker,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = safeSize.sp,
                                lineHeight = bodyLineHeight,
                                color = primary,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = parseInline(block.text, ext.codeBg, primary, onSurface),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = safeSize.sp,
                                lineHeight = bodyLineHeight
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is MdBlock.Table -> TableCard(block.headers, block.rows, ext.codeBg, primary, onSurface)

                is MdBlock.Paragraph -> {
                    Text(
                        text = parseInline(block.text, ext.codeBg, primary, onSurface),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = safeSize.sp,
                            lineHeight = bodyLineHeight
                        )
                    )
                }

                MdBlock.Rule -> HorizontalDivider(
                    color = ext.border,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun TableCard(
    headers: List<String>,
    rows: List<List<String>>,
    codeBg: Color,
    primary: Color,
    onSurface: Color
) {
    val ext = HermesTokens.colors
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = ext.cardSubtle,
        border = BorderStroke(1.dp, ext.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.horizontalScroll(rememberScrollState())) {
            Row(
                modifier = Modifier
                    .background(ext.cardElevated)
                    .height(IntrinsicSize.Min)
            ) {
                headers.forEach { cell ->
                    Text(
                        text = parseInline(cell.trim(), codeBg, primary, onSurface),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp
                        ),
                        modifier = Modifier.widthIn(min = 90.dp, max = 210.dp).padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }
            rows.forEachIndexed { idx, row ->
                HorizontalDivider(color = ext.border, thickness = 0.7.dp)
                Row(
                    modifier = Modifier
                        .background(if (idx % 2 == 1) ext.codeBg.copy(alpha = 0.5f) else Color.Transparent)
                        .height(IntrinsicSize.Min)
                ) {
                    headers.indices.forEach { colIdx ->
                        val cell = row.getOrNull(colIdx).orEmpty().trim()
                        Text(
                            text = parseInline(cell, codeBg, primary, onSurface),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            modifier = Modifier.widthIn(min = 90.dp, max = 210.dp).padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CodeBlockCard(lang: String, code: String) {
    val ext = HermesTokens.colors
    val clipboard = LocalClipboardManager.current

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = ext.codeBg,
        border = BorderStroke(1.dp, ext.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ext.cardElevated)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = lang.ifBlank { "code" },
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.textMuted
                )
                IconButton(
                    onClick = { clipboard.setText(AnnotatedString(code)) },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Salin kode",
                        tint = ext.textMuted,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
            Text(
                text = code,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp
                ),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(12.dp)
            )
        }
    }
}

private fun parseBlocks(raw: String): List<MdBlock> {
    val lines = raw.replace("\r\n", "\n").lines()
    val blocks = mutableListOf<MdBlock>()
    val paraBuf = mutableListOf<String>()
    var inCode = false
    var codeLang = ""
    val codeBuf = StringBuilder()

    fun flushPara() {
        if (paraBuf.isNotEmpty()) {
            blocks += MdBlock.Paragraph(paraBuf.joinToString("\n"))
            paraBuf.clear()
        }
    }

    var idx = 0
    while (idx < lines.size) {
        val line = lines[idx]
        val trimmed = line.trimStart()
        if (trimmed.startsWith("```")) {
            if (!inCode) {
                flushPara()
                inCode = true
                codeLang = trimmed.removePrefix("```").trim()
                codeBuf.setLength(0)
            } else {
                blocks += MdBlock.Code(codeLang, codeBuf.toString().trimEnd('\n'))
                inCode = false
                codeLang = ""
            }
            idx++
            continue
        }
        if (inCode) {
            codeBuf.appendLine(line)
            idx++
            continue
        }
        // Markdown table detection
        if (trimmed.contains("|") && idx + 1 < lines.size && isTableSeparator(lines[idx + 1])) {
            flushPara()
            val headers = splitTableRow(trimmed)
            idx += 2
            val rows = mutableListOf<List<String>>()
            while (idx < lines.size && lines[idx].trimStart().contains("|") && lines[idx].isNotBlank()) {
                rows += splitTableRow(lines[idx])
                idx++
            }
            blocks += MdBlock.Table(headers, rows)
            continue
        }
        when {
            trimmed.isEmpty() -> flushPara()
            trimmed == "---" || trimmed == "***" -> {
                flushPara(); blocks += MdBlock.Rule
            }
            trimmed.startsWith("### ") -> {
                flushPara(); blocks += MdBlock.Heading(3, trimmed.removePrefix("### ").trim())
            }
            trimmed.startsWith("## ") -> {
                flushPara(); blocks += MdBlock.Heading(2, trimmed.removePrefix("## ").trim())
            }
            trimmed.startsWith("# ") -> {
                flushPara(); blocks += MdBlock.Heading(1, trimmed.removePrefix("# ").trim())
            }
            trimmed.startsWith("> ") -> {
                flushPara(); blocks += MdBlock.Quote(trimmed.removePrefix("> ").trim())
            }
            trimmed.startsWith("- [x] ", ignoreCase = true) || trimmed.startsWith("* [x] ", ignoreCase = true) -> {
                flushPara(); blocks += MdBlock.TaskItem(true, trimmed.substring(6).trim())
            }
            trimmed.startsWith("- [ ] ") || trimmed.startsWith("* [ ] ") -> {
                flushPara(); blocks += MdBlock.TaskItem(false, trimmed.substring(6).trim())
            }
            trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                flushPara(); blocks += MdBlock.Bullet("•", trimmed.substring(2).trim())
            }
            Regex("""^\d+\.\s+""").containsMatchIn(trimmed) -> {
                flushPara()
                val num = trimmed.substringBefore(".") + "."
                blocks += MdBlock.Bullet(num, trimmed.substringAfter(". ").trim())
            }
            else -> paraBuf += line
        }
        idx++
    }
    flushPara()
    if (inCode && codeBuf.isNotEmpty()) {
        blocks += MdBlock.Code(codeLang, codeBuf.toString().trimEnd('\n'))
    }
    return blocks
}

private fun isTableSeparator(line: String): Boolean {
    val clean = line.trim().trim('|')
    if (!clean.contains('-')) return false
    return clean.split('|').all { it.trim().matches(Regex(""":?-{2,}:?""")) }
}

private fun splitTableRow(line: String): List<String> =
    line.trim().trim('|').split('|').map { it.trim() }

private fun parseInline(
    text: String,
    codeBg: Color,
    accent: Color,
    baseColor: Color
): AnnotatedString = buildAnnotatedString {
    var i = 0
    while (i < text.length) {
        when {
            text.startsWith("**", i) -> {
                val end = text.indexOf("**", i + 2)
                if (end > i + 2) {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = baseColor)) {
                        append(text.substring(i + 2, end))
                    }
                    i = end + 2
                } else {
                    append("**"); i += 2
                }
            }
            text[i] == '`' -> {
                val end = text.indexOf('`', i + 1)
                if (end > i + 1) {
                    withStyle(
                        SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            background = codeBg,
                            color = accent,
                            fontSize = 13.sp
                        )
                    ) {
                        append(" ${text.substring(i + 1, end)} ")
                    }
                    i = end + 1
                } else {
                    append('`'); i++
                }
            }
            text[i] == '*' && i + 1 < text.length && text[i + 1] != ' ' -> {
                val end = text.indexOf('*', i + 1)
                if (end > i + 1) {
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = baseColor)) {
                        append(text.substring(i + 1, end))
                    }
                    i = end + 1
                } else {
                    append('*'); i++
                }
            }
            text[i] == '[' -> {
                val closeBracket = text.indexOf("](", i + 1)
                val closeParen = if (closeBracket > 0) text.indexOf(')', closeBracket + 2) else -1
                if (closeBracket > i && closeParen > closeBracket) {
                    val label = text.substring(i + 1, closeBracket)
                    withStyle(SpanStyle(color = accent, textDecoration = TextDecoration.Underline)) {
                        append(label)
                    }
                    i = closeParen + 1
                } else {
                    append('['); i++
                }
            }
            else -> {
                append(text[i]); i++
            }
        }
    }
}
