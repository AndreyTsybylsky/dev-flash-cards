package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * A highly polished custom Markdown renderer for DevDeck.
 * Supports: Headers (h1-h6), bullet/numbered lists, bold, italics, blockquotes,
 * and Code Blocks with syntax coloring.
 */
@Composable
fun MarkdownText(
    text: String,
    modifier: Modifier = Modifier,
    baseColor: Color = MaterialTheme.colorScheme.onSurface,
    baseFontSize: Float = 14f
) {
    val lines = text.split("\n")
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        var inCodeBlock = false
        var codeLanguage = ""
        val codeLines = mutableListOf<String>()

        for (line in lines) {
            val trimmedLine = line.trim()
            if (trimmedLine.startsWith("```")) {
                if (inCodeBlock) {
                    // Output code block
                    CodeBlock(
                        code = codeLines.joinToString("\n"),
                        language = codeLanguage
                    )
                    codeLines.clear()
                    inCodeBlock = false
                } else {
                    inCodeBlock = true
                    codeLanguage = trimmedLine.removePrefix("```").trim()
                }
                continue
            }

            if (inCodeBlock) {
                codeLines.add(line)
                continue
            }

            // Standard Markdown rendering
            when {
                trimmedLine.startsWith("# ") -> {
                    Text(
                        text = parseInlineFormat(trimmedLine.removePrefix("# "), baseColor),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                    )
                }
                trimmedLine.startsWith("## ") -> {
                    Text(
                        text = parseInlineFormat(trimmedLine.removePrefix("## "), baseColor),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                    )
                }
                trimmedLine.startsWith("### ") -> {
                    Text(
                        text = parseInlineFormat(trimmedLine.removePrefix("### "), baseColor),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                trimmedLine.startsWith("#### ") || trimmedLine.startsWith("##### ") -> {
                    Text(
                        text = parseInlineFormat(trimmedLine.replace(Regex("^#+\\s+"), ""), baseColor),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                trimmedLine.startsWith(">") -> {
                    // Blockquote
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(IntrinsicSize.Min)
                                .background(MaterialTheme.colorScheme.tertiary, RoundedCornerShape(2.dp))
                                .padding(vertical = 2.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = parseInlineFormat(trimmedLine.removePrefix(">").trim(), baseColor),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontStyle = FontStyle.Italic,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
                trimmedLine.startsWith("- ") || trimmedLine.startsWith("* ") -> {
                    val content = trimmedLine.substring(2)
                    Row(modifier = Modifier.padding(start = 12.dp)) {
                        Text(
                            text = "• ",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary,
                            fontSize = baseFontSize.sp
                        )
                        Text(
                            text = parseInlineFormat(content, baseColor),
                            fontSize = baseFontSize.sp,
                            color = baseColor,
                            lineHeight = (baseFontSize + 4f).sp
                        )
                    }
                }
                trimmedLine.matches(Regex("^\\d+\\.\\s+.*")) -> {
                    val dotIndex = trimmedLine.indexOf('.')
                    val num = trimmedLine.substring(0, dotIndex + 1)
                    val content = trimmedLine.substring(dotIndex + 1).trim()
                    Row(modifier = Modifier.padding(start = 12.dp)) {
                        Text(
                            text = "$num ",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary,
                            fontSize = baseFontSize.sp
                        )
                        Text(
                            text = parseInlineFormat(content, baseColor),
                            fontSize = baseFontSize.sp,
                            color = baseColor,
                            lineHeight = (baseFontSize + 4f).sp
                        )
                    }
                }
                trimmedLine.isBlank() -> {
                    Spacer(modifier = Modifier.height(4.dp))
                }
                else -> {
                    Text(
                        text = parseInlineFormat(line, baseColor),
                        fontSize = baseFontSize.sp,
                        color = baseColor,
                        lineHeight = (baseFontSize + 5f).sp
                    )
                }
            }
        }

        // Handle edge-case: file ends while inside code block
        if (inCodeBlock && codeLines.isNotEmpty()) {
            CodeBlock(
                code = codeLines.joinToString("\n"),
                language = codeLanguage
            )
        }
    }
}

@Composable
fun CodeBlock(
    code: String,
    language: String,
    modifier: Modifier = Modifier
) {
    val containerBg = Color(0xFF1E242B) // Sleek dark Nord gray
    val headerBg = Color(0xFF15191E)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(containerBg)
    ) {
        // Code Block Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(headerBg)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = language.ifBlank { "code" }.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            // Visual accent dots
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(modifier = Modifier.size(6.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFFEF5350)))
                Box(modifier = Modifier.size(6.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFFFFB74D)))
                Box(modifier = Modifier.size(6.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFF81C784)))
            }
        }

        // Code Content
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(12.dp)
        ) {
            Text(
                text = highlightSyntax(code, language),
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }
    }
}

/**
 * Highlights programming language keywords, types, annotations, strings, and comments.
 */
fun highlightSyntax(code: String, language: String): AnnotatedString {
    return buildAnnotatedString {
        val keywords = setOf(
            "val", "var", "fun", "class", "interface", "object", "import", "package", "return",
            "if", "else", "when", "for", "while", "do", "try", "catch", "finally", "throw",
            "private", "protected", "public", "internal", "const", "override", "suspend", "data",
            "let", "const", "function", "export", "default", "from", "as", "def", "self", "lambda"
        )
        val basicTypes = setOf(
            "String", "Int", "Long", "Float", "Double", "Boolean", "Char", "Byte", "Short",
            "number", "string", "boolean", "any", "void", "List", "Map", "Set", "Flow", "StateFlow"
        )

        val keywordColor = Color(0xFF81A1C1) // Nord blue
        val typeColor = Color(0xFF8FBCBB)    // Nord cyan
        val stringColor = Color(0xFFA3BE8C)  // Nord green
        val commentColor = Color(0xFF4C566A) // Nord muted gray
        val annotationColor = Color(0xFFD08770) // Nord orange

        // Simple tokenizer
        var index = 0
        while (index < code.length) {
            val char = code[index]

            // Check comments
            if (char == '/' && index + 1 < code.length && code[index + 1] == '/') {
                val endOfLine = code.indexOf('\n', index)
                val commentEnd = if (endOfLine == -1) code.length else endOfLine
                withStyle(SpanStyle(color = commentColor)) {
                    append(code.substring(index, commentEnd))
                }
                index = commentEnd
                continue
            }
            if (char == '#') {
                val endOfLine = code.indexOf('\n', index)
                val commentEnd = if (endOfLine == -1) code.length else endOfLine
                withStyle(SpanStyle(color = commentColor)) {
                    append(code.substring(index, commentEnd))
                }
                index = commentEnd
                continue
            }

            // Check strings
            if (char == '"') {
                val nextQuote = code.indexOf('"', index + 1)
                val stringEnd = if (nextQuote == -1) code.length else nextQuote + 1
                withStyle(SpanStyle(color = stringColor)) {
                    append(code.substring(index, stringEnd))
                }
                index = stringEnd
                continue
            }
            if (char == '\'') {
                val nextQuote = code.indexOf('\'', index + 1)
                val stringEnd = if (nextQuote == -1) code.length else nextQuote + 1
                withStyle(SpanStyle(color = stringColor)) {
                    append(code.substring(index, stringEnd))
                }
                index = stringEnd
                continue
            }

            // Check annotation
            if (char == '@') {
                val nextSpace = code.indexOfFirst { it.isWhitespace() || it == '(' || it == '\n' }
                val end = if (nextSpace == -1) code.length else nextSpace
                withStyle(SpanStyle(color = annotationColor)) {
                    append(code.substring(index, end))
                }
                index = end
                continue
            }

            // Check words (keywords, types)
            if (char.isLetter() || char == '_') {
                val wordBuilder = StringBuilder()
                var wordIndex = index
                while (wordIndex < code.length && (code[wordIndex].isLetterOrDigit() || code[wordIndex] == '_')) {
                    wordBuilder.append(code[wordIndex])
                    wordIndex++
                }
                val word = wordBuilder.toString()
                when {
                    keywords.contains(word) -> {
                        withStyle(SpanStyle(color = keywordColor, fontWeight = FontWeight.Bold)) {
                            append(word)
                        }
                    }
                    basicTypes.contains(word) -> {
                        withStyle(SpanStyle(color = typeColor)) {
                            append(word)
                        }
                    }
                    else -> {
                        append(word)
                    }
                }
                index = wordIndex
                continue
            }

            // Otherwise, simple append
            append(char)
            index++
        }
    }
}

/**
 * Parses inline formatting like **bold** and *italic*.
 */
fun parseInlineFormat(text: String, baseColor: Color): AnnotatedString {
    return buildAnnotatedString {
        var index = 0
        while (index < text.length) {
            when {
                text.startsWith("**", index) -> {
                    val nextDoubleStar = text.indexOf("**", index + 2)
                    if (nextDoubleStar != -1) {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                            append(text.substring(index + 2, nextDoubleStar))
                        }
                        index = nextDoubleStar + 2
                    } else {
                        append("**")
                        index += 2
                    }
                }
                text.startsWith("*", index) -> {
                    val nextSingleStar = text.indexOf("*", index + 1)
                    if (nextSingleStar != -1) {
                        withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                            append(text.substring(index + 1, nextSingleStar))
                        }
                        index = nextSingleStar + 1
                    } else {
                        append("*")
                        index += 1
                    }
                }
                text.startsWith("`", index) -> {
                    val nextBacktick = text.indexOf("`", index + 1)
                    if (nextBacktick != -1) {
                        withStyle(SpanStyle(fontFamily = FontFamily.Monospace, color = Color(0xFFD08770), background = Color(0x334C566A))) {
                            append(text.substring(index + 1, nextBacktick))
                        }
                        index = nextBacktick + 1
                    } else {
                        append("`")
                        index += 1
                    }
                }
                else -> {
                    append(text[index])
                    index++
                }
            }
        }
    }
}
