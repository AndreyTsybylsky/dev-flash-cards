package com.example.data.repository

import com.example.data.api.Content
import com.example.data.api.GenerateContentRequest
import com.example.data.api.GenerationConfig
import com.example.data.api.Part
import com.example.data.api.RetrofitClient
import com.example.data.db.CardDao
import com.example.data.db.CardEntity
import com.example.data.db.CourseDao
import com.example.data.db.CourseEntity
import com.example.data.db.DeckProgress
import com.example.data.db.LibraryStats
import com.example.data.settings.SettingsManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class AppRepository(
    private val cardDao: CardDao,
    private val courseDao: CourseDao
) {

    fun getDeckProgressList(now: Long = System.currentTimeMillis()): Flow<List<DeckProgress>> {
        return cardDao.getDeckProgressList(now)
    }

    fun getLibraryStats(now: Long = System.currentTimeMillis()): Flow<LibraryStats> {
        return cardDao.getLibraryStatsDirect(now).map { it ?: LibraryStats(0, 0, 0, 0) }
    }

    fun getCardsForDeck(deckName: String): Flow<List<CardEntity>> {
        return cardDao.getCardsForDeck(deckName)
    }

    fun getDueCardsForDeck(deckName: String, now: Long = System.currentTimeMillis()): Flow<List<CardEntity>> {
        return cardDao.getDueCardsForDeck(deckName, now)
    }

    suspend fun insertCard(card: CardEntity): Long = withContext(Dispatchers.IO) {
        cardDao.insertCard(card)
    }

    suspend fun insertCards(cards: List<CardEntity>) = withContext(Dispatchers.IO) {
        cardDao.insertCards(cards)
    }

    suspend fun deleteCard(id: Long) = withContext(Dispatchers.IO) {
        cardDao.deleteCardById(id)
    }

    suspend fun deleteDeck(deckName: String) = withContext(Dispatchers.IO) {
        cardDao.deleteDeck(deckName)
    }

    suspend fun updateCard(card: CardEntity) = withContext(Dispatchers.IO) {
        cardDao.updateCard(card)
    }

    // SM-2 Spaced Repetition Algorithm
    suspend fun evaluateCard(card: CardEntity, rating: Int, now: Long = System.currentTimeMillis()) = withContext(Dispatchers.IO) {
        var reps = card.repetitions
        var interval = card.interval
        var ease = card.easeFactor

        if (rating >= 3) {
            if (reps == 0) {
                interval = 1
            } else if (reps == 1) {
                interval = 6
            } else {
                interval = Math.round(interval * ease).toInt()
            }
            reps++
        } else {
            reps = 0
            interval = 1
        }

        ease += (0.1f - (5f - rating) * (0.08f + (5f - rating) * 0.02f))
        if (ease < 1.3f) {
            ease = 1.3f
        }

        // Apply interval to nextReviewDate
        val nextReview = now + (interval.toLong() * 24 * 60 * 60 * 1000)

        val updatedCard = card.copy(
            repetitions = reps,
            interval = interval,
            easeFactor = ease,
            nextReviewDate = nextReview
        )
        cardDao.updateCard(updatedCard)
    }

    // Gemini API Request Builder
    suspend fun askGemini(
        card: CardEntity,
        chatHistory: List<Content>,
        userMsg: String,
        settings: SettingsManager
    ): String = withContext(Dispatchers.IO) {
        if (settings.geminiApiKey.isBlank()) {
            throw IllegalArgumentException("API Key is missing")
        }

        // Prepare System Prompt
        val systemPrompt = """
            Ты профессиональный AI-ментор по программированию. Отвечай кратко, по делу и на русском языке.
            Приводи понятные и лаконичные примеры кода.
            Ты ведешь беседу в контексте следующей обучающей флэш-карточки:
            Колода: ${card.deckName}
            Вопрос (Лицевая сторона): ${card.front}
            Ответ (Обратная сторона): ${card.back}
            ${if (!card.codeSnippet.isNullOrBlank()) "Связанный код: ${card.codeSnippet}" else ""}
            ${if (!card.language.isNullOrBlank()) "Язык кодирования: ${card.language}" else ""}
        """.trimIndent()

        // Combine system instruction with active turn context
        val contents = chatHistory + listOf(
            Content(role = "user", parts = listOf(Part(text = userMsg)))
        )

        val request = GenerateContentRequest(
            contents = contents,
            generationConfig = GenerationConfig(
                temperature = settings.temperature,
                maxOutputTokens = settings.maxTokens
            ),
            systemInstruction = Content(parts = listOf(Part(text = systemPrompt)))
        )

        val modelName = settings.geminiModel.ifBlank { "gemini-3.5-flash" }

        try {
            val response = RetrofitClient.service.generateContent(
                model = modelName,
                apiKey = settings.geminiApiKey,
                request = request
            )
            val reply = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            reply ?: "Не удалось получить текстовый ответ от нейросети."
        } catch (e: Exception) {
            "Ошибка запроса: ${e.localizedMessage ?: e.message}"
        }
    }

    // Courses Persistence Operations
    fun getAllCourses(): Flow<List<CourseEntity>> = courseDao.getAllCourses()

    suspend fun getCourseById(id: String): CourseEntity? = withContext(Dispatchers.IO) {
        courseDao.getCourseById(id)
    }

    suspend fun insertCourse(course: CourseEntity) = withContext(Dispatchers.IO) {
        courseDao.insertCourse(course)
    }

    suspend fun deleteCourse(id: String) = withContext(Dispatchers.IO) {
        courseDao.deleteCourseById(id)
    }
}
