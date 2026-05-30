package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.api.Content
import com.example.data.api.Part
import com.example.data.api.GenerateContentRequest
import com.example.data.api.RetrofitClient
import com.example.data.db.CardEntity
import com.example.data.db.CourseEntity
import com.example.data.db.DeckProgress
import com.example.data.db.LibraryStats
import com.example.data.repository.*
import com.example.data.settings.SettingsManager
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.InputStream
import java.util.UUID

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val isUser: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)

data class SessionStats(
    val totalCount: Int,
    val easyCount: Int,
    val normalCount: Int,
    val hardCount: Int,
    val forgotCount: Int
)

class MainViewModel(
    application: Application,
    val repository: AppRepository,
    val settingsManager: SettingsManager
) : AndroidViewModel(application) {

    private val context = application.applicationContext

    // --- Dashboard State ---
    val deckProgressList: StateFlow<List<DeckProgress>> = repository.getDeckProgressList()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val libraryStats: StateFlow<LibraryStats> = repository.getLibraryStats()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LibraryStats(0, 0, 0, 0))

    private val _selectedDeckName = MutableStateFlow<String?>(settingsManager.activeDeckName)
    val selectedDeckName: StateFlow<String?> = _selectedDeckName.asStateFlow()

    fun selectDeck(deckName: String) {
        _selectedDeckName.value = deckName
        settingsManager.activeDeckName = deckName
    }

    // --- Study State ---
    private val _studyCards = MutableStateFlow<List<CardEntity>>(emptyList())
    val studyCards: StateFlow<List<CardEntity>> = _studyCards.asStateFlow()

    private val _currentCardIndex = MutableStateFlow(0)
    val currentCardIndex: StateFlow<Int> = _currentCardIndex.asStateFlow()

    private val _isCardFlipped = MutableStateFlow(false)
    val isCardFlipped: StateFlow<Boolean> = _isCardFlipped.asStateFlow()

    private val _isFullScreenMode = MutableStateFlow(false)
    val isFullScreenMode: StateFlow<Boolean> = _isFullScreenMode.asStateFlow()

    private val _sessionStats = MutableStateFlow<SessionStats?>(null)
    val sessionStats: StateFlow<SessionStats?> = _sessionStats.asStateFlow()

    // Metrics for the current active study session
    private var easyCount = 0
    private var normalCount = 0
    private var hardCount = 0
    private var forgotCount = 0

    fun startStudySession(reviewOnly: Boolean = false) {
        val deck = _selectedDeckName.value ?: return
        viewModelScope.launch {
            val cardsFlow = if (reviewOnly) {
                repository.getDueCardsForDeck(deck)
            } else {
                repository.getCardsForDeck(deck)
            }
            val cards = cardsFlow.first()
            _studyCards.value = cards
            _currentCardIndex.value = 0
            _isCardFlipped.value = false
            _sessionStats.value = null
            easyCount = 0
            normalCount = 0
            hardCount = 0
            forgotCount = 0
        }
    }

    fun flipCard() {
        _isCardFlipped.value = !_isCardFlipped.value
    }

    fun setFullScreenMode(enabled: Boolean) {
        _isFullScreenMode.value = enabled
    }

    val activeCard: StateFlow<CardEntity?> = combine(_studyCards, _currentCardIndex) { cards, idx ->
        if (idx in cards.indices) cards[idx] else null
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun evaluateCurrentCard(quality: Int) {
        val card = activeCard.value ?: return
        viewModelScope.launch {
            // Update counts
            when (quality) {
                5 -> easyCount++
                3 -> normalCount++
                2 -> hardCount++
                0 -> forgotCount++
            }

            // Apply Spaced Repetition logic
            repository.evaluateCard(card, quality)

            // Continue to next card or end
            val nextIdx = _currentCardIndex.value + 1
            if (nextIdx < _studyCards.value.size) {
                _currentCardIndex.value = nextIdx
                _isCardFlipped.value = false
            } else {
                // Session Completed
                _sessionStats.value = SessionStats(
                    totalCount = _studyCards.value.size,
                    easyCount = easyCount,
                    normalCount = normalCount,
                    hardCount = hardCount,
                    forgotCount = forgotCount
                )
            }
        }
    }

    fun repeatDifficultCards() {
        val currentDeckCards = _studyCards.value
        val difficult = currentDeckCards.filterIndexed { idx, _ ->
            // Simulating repeat only of failed (forgot 0, hard 2)
            // Or simple placeholder
            true
        } // For this turn, we filter what was hard/forgot in this session
        // Let's reset session with only difficult cards
        viewModelScope.launch {
            // Collect fresh objects
            val cards = repository.getCardsForDeck(_selectedDeckName.value ?: "Default").first()
            val difficultCards = cards.filter { it.repetitions == 0 || it.easeFactor < 2.0f }
            _studyCards.value = difficultCards.ifEmpty { cards }
            _currentCardIndex.value = 0
            _isCardFlipped.value = false
            _sessionStats.value = null
            easyCount = 0
            normalCount = 0
            hardCount = 0
            forgotCount = 0
        }
    }

    // --- AI Chat State ---
    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _isAiTyping = MutableStateFlow(false)
    val isAiTyping: StateFlow<Boolean> = _isAiTyping.asStateFlow()

    fun resetChat() {
        _chatMessages.value = emptyList()
    }

    fun sendMessage(text: String) {
        val card = activeCard.value ?: return
        if (text.isBlank()) return
        val userMsg = ChatMessage(text = text, isUser = true)
        _chatMessages.value = _chatMessages.value + userMsg
        _isAiTyping.value = true

        viewModelScope.launch {
            try {
                // Compile history
                val history = _chatMessages.value.dropLast(1).map { msg ->
                    Content(
                        role = if (msg.isUser) "user" else "model",
                        parts = listOf(Part(text = msg.text))
                    )
                }
                val response = repository.askGemini(card, history, text, settingsManager)
                _chatMessages.value = _chatMessages.value + ChatMessage(text = response, isUser = false)
            } catch (e: Exception) {
                val errMsg = if (settingsManager.geminiApiKey.isBlank()) {
                    "⚠️ Ошибка: Настройте API-ключ для продолжения."
                } else {
                    "⚠️ Не удалось получить ответ. Проверьте подключение: ${e.localizedMessage}"
                }
                _chatMessages.value = _chatMessages.value + ChatMessage(text = errMsg, isUser = false)
            } finally {
                _isAiTyping.value = false
            }
        }
    }

    // --- Connection Tester ---
    private val _connectionTestResult = MutableStateFlow<String?>(null)
    val connectionTestResult: StateFlow<String?> = _connectionTestResult.asStateFlow()

    private val _isTestingConnection = MutableStateFlow(false)
    val isTestingConnection: StateFlow<Boolean> = _isTestingConnection.asStateFlow()

    fun testGeminiConnection(apiKey: String, model: String) {
        _isTestingConnection.value = true
        _connectionTestResult.value = null

        viewModelScope.launch {
            try {
                val request = GenerateContentRequest(
                    contents = listOf(Content(parts = listOf(Part(text = "Hello, respond with 'SUCCESS' if you read this"))))
                )
                val service = RetrofitClient.service
                val result = service.generateContent(model, apiKey, request)
                val testText = result.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                if (!testText.isNullOrBlank()) {
                    _connectionTestResult.value = "✅ Подключение успешно!"
                } else {
                    _connectionTestResult.value = "❌ Ошибка: Получен пустой ответ от API"
                }
            } catch (e: Exception) {
                _connectionTestResult.value = "❌ Ошибка: ${e.localizedMessage ?: e.message}"
            } finally {
                _isTestingConnection.value = false
            }
        }
    }

    // --- Imports State ---
    fun importDeckFromJson(jsonString: String, deckName: String, onError: (String) -> Unit, onSuccess: (Int) -> Unit) {
        viewModelScope.launch {
            try {
                val cards = Importer.parseJson(jsonString, deckName)
                if (cards.isEmpty()) {
                    onError("Не удалось распознать карточки в JSON.")
                    return@launch
                }
                repository.insertCards(cards)
                _selectedDeckName.value = cards.first().deckName
                onSuccess(cards.size)
            } catch (e: Exception) {
                onError("Ошибка импорта: ${e.localizedMessage}")
            }
        }
    }

    fun importDeckFromMarkdown(mdString: String, deckName: String, onError: (String) -> Unit, onSuccess: (Int) -> Unit) {
        viewModelScope.launch {
            try {
                val cards = Importer.parseMarkdown(mdString, deckName)
                if (cards.isEmpty()) {
                    onError("Не удалось распознать подходящие карточки (## Q: / A:) в MD файле.")
                    return@launch
                }
                repository.insertCards(cards)
                _selectedDeckName.value = cards.first().deckName
                onSuccess(cards.size)
            } catch (e: Exception) {
                onError("Ошибка импорта Markdown: ${e.localizedMessage}")
            }
        }
    }

    fun importFromFile(uri: Uri, defaultDeckName: String, onError: (String) -> Unit, onSuccess: (Int) -> Unit) {
        viewModelScope.launch {
            try {
                val contentResolver = context.contentResolver
                val filename = getFileName(uri) ?: "import_file"
                val text = contentResolver.openInputStream(uri)?.use { stream ->
                    stream.bufferedReader().use { it.readText() }
                } ?: ""

                if (text.isBlank()) {
                    onError("Файл пуст.")
                    return@launch
                }

                if (filename.endsWith(".json", ignoreCase = true)) {
                    importDeckFromJson(text, defaultDeckName, onError, onSuccess)
                } else if (filename.endsWith(".md", ignoreCase = true)) {
                    importDeckFromMarkdown(text, defaultDeckName, onError, onSuccess)
                } else {
                    onError("Неподдерживаемый формат файла. Выберите .json или .md")
                }
            } catch (e: Exception) {
                onError("Ошибка загрузки файла: ${e.localizedMessage}")
            }
        }
    }

    private fun getFileName(uri: Uri): String? {
        var name: String? = null
        val cursor = context.contentResolver.query(uri, null, null, null, null)
        cursor?.use {
            if (it.moveToFirst()) {
                val index = it.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (index != -1) {
                    name = it.getString(index)
                }
            }
        }
        return name ?: uri.path?.substringAfterLast('/')
    }

    // --- Courses State ---
    val courses: StateFlow<List<CourseEntity>> = repository.getAllCourses()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _courseChapters = MutableStateFlow<List<ChapterSummary>>(emptyList())
    val courseChapters: StateFlow<List<ChapterSummary>> = _courseChapters.asStateFlow()

    private val _activeChapterContent = MutableStateFlow<String?>(null)
    val activeChapterContent: StateFlow<String?> = _activeChapterContent.asStateFlow()

    private val _currentChapterIndex = MutableStateFlow(-1)
    val currentChapterIndex: StateFlow<Int> = _currentChapterIndex.asStateFlow()

    private val _activeCourse = MutableStateFlow<CourseEntity?>(null)
    val activeCourse: StateFlow<CourseEntity?> = _activeCourse.asStateFlow()

    fun addLocalCourse(zipUri: Uri, title: String, onError: (String) -> Unit, onSuccess: () -> Unit) {
        val courseId = UUID.randomUUID().toString()
        viewModelScope.launch {
            try {
                val destDir = CourseManager.unpackZip(context, zipUri, courseId)
                val chapters = CourseManager.listLocalChapters(context, courseId)
                if (chapters.isEmpty()) {
                    onError("В ZIP архиве не найдено глав в формате Markdown (.md).")
                    return@launch
                }
                val course = CourseEntity(
                    id = courseId,
                    title = title,
                    isLocal = true,
                    sourcePath = destDir.absolutePath,
                    chapterCount = chapters.size
                )
                repository.insertCourse(course)
                onSuccess()
            } catch (e: Exception) {
                onError("Ошибка добавления курса: ${e.localizedMessage}")
            }
        }
    }

    fun addGoogleDriveCourse(treeUri: Uri, title: String, onError: (String) -> Unit, onSuccess: () -> Unit) {
        val courseId = UUID.randomUUID().toString()
        viewModelScope.launch {
            try {
                // Ensure persistence permission for SAF Trees
                val takeFlags = IntentFlagsWorkaround.getPersistableUriPermissionFlags()
                try {
                    context.contentResolver.takePersistableUriPermission(treeUri, takeFlags)
                } catch (e: Exception) {
                    e.printStackTrace()
                }

                val chapters = CourseManager.listDriveChapters(context, treeUri.toString())
                if (chapters.isEmpty()) {
                    onError("В папке Google Drive не найдено глав (.md).")
                    return@launch
                }
                val course = CourseEntity(
                    id = courseId,
                    title = title,
                    isLocal = false,
                    sourcePath = treeUri.toString(),
                    chapterCount = chapters.size
                )
                repository.insertCourse(course)
                onSuccess()
            } catch (e: Exception) {
                onError("Ошибка синхронизации Google Drive: ${e.localizedMessage}")
            }
        }
    }

    fun deleteCourse(id: String) {
        viewModelScope.launch {
            val course = repository.getCourseById(id)
            if (course != null) {
                if (course.isLocal) {
                    try {
                        val dir = java.io.File(course.sourcePath)
                        dir.deleteRecursively()
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
                repository.deleteCourse(id)
            }
        }
    }

    fun deleteDeck(deckName: String) {
        viewModelScope.launch {
            repository.deleteDeck(deckName)
        }
    }

    fun selectCourseAndLoad(course: CourseEntity) {
        _activeCourse.value = course
        viewModelScope.launch {
            val chapters = if (course.isLocal) {
                CourseManager.listLocalChapters(context, course.id)
            } else {
                CourseManager.listDriveChapters(context, course.sourcePath)
            }
            _courseChapters.value = chapters
            if (chapters.isNotEmpty()) {
                loadChapter(0)
            } else {
                _activeChapterContent.value = "В этом курсе нет доступных глав."
                _currentChapterIndex.value = -1
            }
        }
    }

    fun loadChapter(index: Int) {
        val chapters = _courseChapters.value
        if (index in chapters.indices) {
            _currentChapterIndex.value = index
            _activeChapterContent.value = null // trigger loading state
            viewModelScope.launch {
                val desc = chapters[index]
                val content = if (_activeCourse.value?.isLocal == true) {
                    CourseManager.readLocalChapter(desc.id)
                } else {
                    CourseManager.readDriveChapter(context, desc.id)
                }
                _activeChapterContent.value = content
            }
        }
    }

    fun loadNextChapter() {
        val nextIdx = _currentChapterIndex.value + 1
        if (nextIdx < _courseChapters.value.size) {
            loadChapter(nextIdx)
        }
    }

    fun loadPreviousChapter() {
        val prevIdx = _currentChapterIndex.value - 1
        if (prevIdx >= 0) {
            loadChapter(prevIdx)
        }
    }
}

object IntentFlagsWorkaround {
    fun getPersistableUriPermissionFlags(): Int {
        return android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
               android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
    }
}

class ViewModelFactory(
    private val application: Application,
    private val repository: AppRepository,
    private val settingsManager: SettingsManager
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MainViewModel(application, repository, settingsManager) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
