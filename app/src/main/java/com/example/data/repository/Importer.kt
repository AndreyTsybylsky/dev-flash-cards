package com.example.data.repository

import com.example.data.db.CardEntity
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

@JsonClass(generateAdapter = true)
data class JsonFlashcard(
    val front: String,
    val back: String,
    val codeSnippet: String? = null,
    val language: String? = null,
    val deckName: String? = null
)

object Importer {
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()

    fun parseJson(content: String, defaultDeck: String): List<CardEntity> {
        val trimmed = content.trim()
        val flashcardsListType = Types.newParameterizedType(List::class.java, JsonFlashcard::class.java)
        val listAdapter = moshi.adapter<List<JsonFlashcard>>(flashcardsListType)

        // It could be a simple list of cards or a single card object
        val rawList = if (trimmed.startsWith("[")) {
            listAdapter.fromJson(trimmed) ?: emptyList()
        } else if (trimmed.startsWith("{")) {
            val singleAdapter = moshi.adapter(JsonFlashcard::class.java)
            val single = singleAdapter.fromJson(trimmed)
            if (single != null) listOf(single) else emptyList()
        } else {
            emptyList()
        }

        return rawList.map {
            CardEntity(
                front = it.front.trim(),
                back = it.back.trim(),
                codeSnippet = it.codeSnippet?.trim(),
                language = it.language?.trim()?.lowercase(),
                deckName = (it.deckName?.trim() ?: defaultDeck).ifBlank { defaultDeck }
            )
        }
    }

    fun parseMarkdown(content: String, defaultDeck: String): List<CardEntity> {
        val lines = content.split("\n")
        var currentDeck = defaultDeck

        var index = 0
        // Parse YAML Frontmatter
        if (lines.isNotEmpty() && lines[0].trim() == "---") {
            index = 1
            while (index < lines.size && lines[index].trim() != "---") {
                val line = lines[index].trim()
                if (line.startsWith("deck:")) {
                    val possibleDeck = line.substringAfter("deck:").trim()
                    if (possibleDeck.isNotEmpty()) {
                        currentDeck = possibleDeck
                    }
                }
                index++
            }
            if (index < lines.size) {
                index++ // skip closing '---'
            }
        }

        val cards = mutableListOf<CardEntity>()
        var currentFront = ""
        val currentBack = StringBuilder()
        var currentCode = StringBuilder()
        var inCodeBlock = false
        var codeLang = ""

        fun flushCard() {
            if (currentFront.isNotEmpty()) {
                val backText = currentBack.toString().trim()
                val codeText = currentCode.toString().trim()
                cards.add(
                    CardEntity(
                        front = currentFront.trim(),
                        back = backText,
                        codeSnippet = if (codeText.isNotEmpty()) codeText else null,
                        language = if (codeLang.isNotEmpty()) codeLang.lowercase() else null,
                        deckName = currentDeck
                    )
                )
                currentFront = ""
                currentBack.clear()
                currentCode.clear()
                codeLang = ""
            }
        }

        while (index < lines.size) {
            val rawLine = lines[index]
            val line = rawLine.trim()

            when {
                line.startsWith("## Q:") -> {
                    // Save previous
                    flushCard()
                    currentFront = line.removePrefix("## Q:").trim()
                }
                line.startsWith("A:") -> {
                    currentBack.append(line.removePrefix("A:").trim()).append("\n")
                }
                line.startsWith("```") -> {
                    if (inCodeBlock) {
                        inCodeBlock = false
                    } else {
                        inCodeBlock = true
                        codeLang = line.removePrefix("```").trim()
                    }
                }
                inCodeBlock -> {
                    currentCode.append(rawLine).append("\n")
                }
                else -> {
                    if (currentFront.isNotEmpty()) {
                        // Append to back (could be multi-line answer)
                        // Ignore blockquote '>' character representation if starts with it
                        val formatted = if (line.startsWith(">")) line.removePrefix(">").trim() else line
                        currentBack.append(formatted).append("\n")
                    }
                }
            }
            index++
        }
        flushCard()

        return cards
    }
}
