package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AetherAccent
import com.example.ui.theme.AetherInk

@Composable
fun FormattedAiText(
    markdown: String,
    modifier: Modifier = Modifier,
    textColor: Color = AetherInk,
    accentColor: Color = AetherAccent,
) {
    val lines = remember(markdown) { markdown.lines() }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        lines.forEach { rawLine ->
            val trimmed = rawLine.trim()
            when {
                trimmed.isEmpty() -> Unit
                trimmed.startsWith("###") -> {
                    Text(
                        text = parseInlineBold(trimmed.removePrefix("###").trim(), accentColor, isHeading = true),
                        style = MaterialTheme.typography.titleMedium,
                        color = textColor,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
                trimmed.startsWith("##") -> {
                    Text(
                        text = parseInlineBold(trimmed.removePrefix("##").trim(), accentColor, isHeading = true),
                        style = MaterialTheme.typography.titleLarge,
                        color = accentColor,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                trimmed.startsWith("#") -> {
                    Text(
                        text = parseInlineBold(trimmed.removePrefix("#").trim(), accentColor, isHeading = true),
                        style = MaterialTheme.typography.headlineSmall,
                        color = accentColor,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodyLarge,
                            color = accentColor,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = parseInlineBold(trimmed.drop(2).trim(), accentColor),
                            style = MaterialTheme.typography.bodyLarge,
                            color = textColor,
                        )
                    }
                }
                else -> {
                    Text(
                        text = parseInlineBold(trimmed, accentColor),
                        style = MaterialTheme.typography.bodyLarge,
                        color = textColor,
                    )
                }
            }
        }
    }
}

private fun parseInlineBold(
    text: String,
    accentColor: Color,
    isHeading: Boolean = false,
): AnnotatedString {
    return buildAnnotatedString {
        var idx = 0
        while (idx < text.length) {
            val start = text.indexOf("**", idx)
            if (start == -1) {
                append(text.substring(idx).replace("`", ""))
                break
            }
            if (start > idx) {
                append(text.substring(idx, start).replace("`", ""))
            }
            val end = text.indexOf("**", start + 2)
            if (end == -1) {
                append(text.substring(start).replace("`", ""))
                break
            }
            withStyle(
                SpanStyle(
                    fontWeight = FontWeight.SemiBold,
                    color = if (isHeading) accentColor else AetherInk,
                )
            ) {
                append(text.substring(start + 2, end).replace("`", ""))
            }
            idx = end + 2
        }
    }
}
