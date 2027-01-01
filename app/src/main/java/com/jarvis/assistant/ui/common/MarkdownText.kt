package com.jarvis.assistant.ui.common

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.graphics.Color

@Composable
fun MarkdownText(
    text: String,
    color: Color,
    fontSize: androidx.compose.ui.unit.TextUnit,
    boldColor: Color = color
) {
    Text(
        text = parseMarkdown(text, boldColor),
        color = color,
        fontSize = fontSize
    )
}

fun parseMarkdown(raw: String, boldColor: Color): AnnotatedString {
    return buildAnnotatedString {
        var i = 0
        val n = raw.length
        while (i < n) {
            when {
                raw.startsWith("**", i) -> {
                    val end = raw.indexOf("**", i + 2)
                    if (end > i) {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = boldColor)) {
                            append(raw.substring(i + 2, end))
                        }
                        i = end + 2
                    } else {
                        append(raw[i]); i++
                    }
                }
                raw.startsWith("*", i) || raw.startsWith("_", i) -> {
                    val marker = raw[i]
                    val end = raw.indexOf(marker, i + 1)
                    if (end > i && end < n) {
                        withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                            append(raw.substring(i + 1, end))
                        }
                        i = end + 1
                    } else {
                        append(raw[i]); i++
                    }
                }
                raw.startsWith("`", i) -> {
                    val end = raw.indexOf("`", i + 1)
                    if (end > i) {
                        withStyle(SpanStyle(fontWeight = FontWeight.Medium)) {
                            append(raw.substring(i + 1, end))
                        }
                        i = end + 1
                    } else {
                        append(raw[i]); i++
                    }
                }
                else -> {
                    append(raw[i]); i++
                }
            }
        }
    }
}
