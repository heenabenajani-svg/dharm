package com.example.utils

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PulsePalette

object RichTextFormatter {

    private val urlRegex = Regex("""https?://[^\s]+""")
    private val tokenRegex = Regex(
        """(```[\s\S]*?```)|(`[^`\n]+`)|(\|\|[^|\n]+\|\|)|(\*[^*\n]+\*)|(_[^_\n]+_)|(~[^~\n]+~)|(#[a-zA-Z0-9_-]+)|(@[a-zA-Z0-9_.-]+)|(https?://[^\s]+)"""
    )

    fun extractFirstUrl(text: String): String? = urlRegex.find(text)?.value

    fun formatMessageText(text: String, palette: PulsePalette): AnnotatedString {
        if (text.isEmpty()) return AnnotatedString("")
        return buildAnnotatedString {
            var cursor = 0
            for (match in tokenRegex.findAll(text)) {
                if (match.range.first > cursor) {
                    append(text.substring(cursor, match.range.first))
                }
                val token = match.value
                when {
                    token.startsWith("```") && token.endsWith("```") && token.length >= 6 -> {
                        val inner = token.removePrefix("```").removeSuffix("```").trim()
                        withStyle(
                            SpanStyle(
                                fontFamily = JetBrainsMonoFontFamily,
                                background = palette.codeBackground,
                                color = palette.primary
                            )
                        ) {
                            append("\n$inner\n")
                        }
                    }
                    token.startsWith("`") && token.endsWith("`") && token.length >= 2 -> {
                        val inner = token.removeSurrounding("`")
                        withStyle(
                            SpanStyle(
                                fontFamily = JetBrainsMonoFontFamily,
                                background = palette.codeBackground.copy(alpha = 0.85f),
                                color = palette.primary,
                                fontWeight = FontWeight.Medium
                            )
                        ) {
                            append(" $inner ")
                        }
                    }
                    token.startsWith("||") && token.endsWith("||") && token.length >= 4 -> {
                        withStyle(
                            SpanStyle(
                                background = palette.textMuted.copy(alpha = 0.35f),
                                color = palette.textMuted.copy(alpha = 0.08f)
                            )
                        ) {
                            append(token.removeSurrounding("||"))
                        }
                    }
                    token.startsWith("*") && token.endsWith("*") && token.length >= 2 -> {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                            append(token.removeSurrounding("*"))
                        }
                    }
                    token.startsWith("_") && token.endsWith("_") && token.length >= 2 -> {
                        withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                            append(token.removeSurrounding("_"))
                        }
                    }
                    token.startsWith("~") && token.endsWith("~") && token.length >= 2 -> {
                        withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough, color = palette.textMuted)) {
                            append(token.removeSurrounding("~"))
                        }
                    }
                    token.startsWith("#") || token.startsWith("@") -> {
                        withStyle(
                            SpanStyle(
                                color = palette.secondary,
                                fontWeight = FontWeight.SemiBold
                            )
                        ) {
                            append(token)
                        }
                    }
                    token.startsWith("http") -> {
                        withStyle(
                            SpanStyle(
                                color = palette.secondary,
                                textDecoration = TextDecoration.Underline
                            )
                        ) {
                            append(token)
                        }
                    }
                    else -> append(token)
                }
                cursor = match.range.last + 1
            }
            if (cursor < text.length) {
                append(text.substring(cursor))
            }
        }
    }

    private val codeKeywords = setOf(
        "fun", "val", "var", "class", "interface", "object", "data", "sealed", "enum",
        "return", "if", "else", "when", "for", "while", "suspend", "async", "await",
        "import", "package", "const", "let", "function", "export", "default", "type",
        "SELECT", "FROM", "WHERE", "INSERT", "UPDATE", "JOIN", "ON", "CREATE", "TABLE",
        "def", "from", "try", "catch", "throw", "true", "false", "null", "override", "private"
    )

    private val codeTokenRegex = Regex(
        """(//[^\n]*|#[^\n]*|--[^\n]*)|("[^"\n]*"|'[^'\n]*')|(\b\d+(\.\d+)?\b)|(\b[A-Za-z_][A-Za-z0-9_]*\b)"""
    )

    fun highlightCodeLine(line: String, isDark: Boolean): AnnotatedString {
        val commentColor = Color(0xFF64748B)
        val stringColor = Color(0xFF34D399)
        val numberColor = Color(0xFFFBBF24)
        val keywordColor = Color(0xFFC084FC)
        val typeColor = Color(0xFF38BDF8)
        val baseColor = if (isDark) Color(0xFFE2E8F0) else Color(0xFFE2E8F0)

        return buildAnnotatedString {
            var cursor = 0
            for (match in codeTokenRegex.findAll(line)) {
                if (match.range.first > cursor) {
                    withStyle(SpanStyle(color = baseColor)) {
                        append(line.substring(cursor, match.range.first))
                    }
                }
                val token = match.value
                val style = when {
                    token.startsWith("//") || token.startsWith("#") || token.startsWith("--") ->
                        SpanStyle(color = commentColor, fontStyle = FontStyle.Italic)
                    token.startsWith("\"") || token.startsWith("'") ->
                        SpanStyle(color = stringColor)
                    token.firstOrNull()?.isDigit() == true ->
                        SpanStyle(color = numberColor)
                    token in codeKeywords ->
                        SpanStyle(color = keywordColor, fontWeight = FontWeight.SemiBold)
                    token.firstOrNull()?.isUpperCase() == true ->
                        SpanStyle(color = typeColor)
                    else ->
                        SpanStyle(color = baseColor)
                }
                withStyle(style) { append(token) }
                cursor = match.range.last + 1
            }
            if (cursor < line.length) {
                withStyle(SpanStyle(color = baseColor)) {
                    append(line.substring(cursor))
                }
            }
        }
    }
}
