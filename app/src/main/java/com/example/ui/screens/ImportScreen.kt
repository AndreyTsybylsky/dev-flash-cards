package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import kotlinx.coroutines.launch
import androidx.compose.foundation.clickable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportScreen(
    viewModel: MainViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var importMode by remember { mutableStateOf(0) } // 0: Text, 1: File

    var rawInputText by remember { mutableStateOf("") }
    var deckNameInput by remember { mutableStateOf("Design Patterns Kotlin") }

    var selectedFileUri by remember { mutableStateOf<Uri?>(null) }
    var selectedFileName by remember { mutableStateOf<String?>(null) }

    var snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedFileUri = uri
            selectedFileName = uri.path?.substringAfterLast('/') ?: "file_to_import"
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Импорт колоды 📥", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Segmented Button Custom Switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TabButton(
                    isActive = importMode == 0,
                    text = "Текст (JSON)",
                    onClick = { importMode = 0 },
                    modifier = Modifier.weight(1f)
                )
                TabButton(
                    isActive = importMode == 1,
                    text = "Файл (JSON или MD)",
                    onClick = { importMode = 1 },
                    modifier = Modifier.weight(1f)
                )
            }

            AnimatedContent(
                targetState = importMode,
                transitionSpec = { fadeIn() togetherWith fadeOut() }
            ) { targetMode ->
                if (targetMode == 0) {
                    // TEXT INSERT MODE
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        OutlinedTextField(
                            value = deckNameInput,
                            onValueChange = { deckNameInput = it },
                            label = { Text("Название колоды по умолчанию") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("import_deck_name_input"),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = rawInputText,
                            onValueChange = { rawInputText = it },
                            placeholder = { Text("Вставьте JSON-массив карточек...") },
                            label = { Text("JSON Текст") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                                .testTag("import_text_field"),
                            maxLines = 15
                        )

                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "💡 Формат JSON: массив объектов с обязательными полями [front, back]. Дополнительные: [codeSnippet, language, deckName].",
                                fontSize = 11.sp,
                                modifier = Modifier.padding(12.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Button(
                            onClick = {
                                if (rawInputText.isBlank()) {
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Пожалуйста, вставьте JSON перед импортом.")
                                    }
                                    return@Button
                                }
                                viewModel.importDeckFromJson(
                                    jsonString = rawInputText,
                                    deckName = deckNameInput,
                                    onError = { err ->
                                        coroutineScope.launch { snackbarHostState.showSnackbar("❌ Ошибка: $err") }
                                    },
                                    onSuccess = { count ->
                                        coroutineScope.launch {
                                            snackbarHostState.showSnackbar("✅ Успешно импортировано $count карточек!")
                                            rawInputText = ""
                                        }
                                    }
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("import_json_btn"),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Импортировать")
                        }
                    }
                } else {
                    // FILE SELECT IMPORT MODE
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .clickable {
                                    filePickerLauncher.launch("*/*")
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.FileOpen,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = if (selectedFileName != null) "Изменить выбранный файл" else "Выбрать .json или .md файл",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (selectedFileName != null) {
                                    Text(
                                        text = selectedFileName!!,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 16.dp)
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = deckNameInput,
                            onValueChange = { deckNameInput = it },
                            label = { Text("Название колоды (для MD или по умолчанию)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "💡 Вы можете выбрать .json или .md файлы. Файлы .md должны содержать разметку DevDeck (## Q: [Вопрос] и A: [Ответ] на новых строках).",
                                fontSize = 11.sp,
                                modifier = Modifier.padding(12.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Button(
                            onClick = {
                                val uri = selectedFileUri
                                if (uri == null) {
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Пожалуйста, выберите файл перед импортом.")
                                    }
                                    return@Button
                                }
                                viewModel.importFromFile(
                                    uri = uri,
                                    defaultDeckName = deckNameInput,
                                    onError = { err ->
                                        coroutineScope.launch { snackbarHostState.showSnackbar("❌ Ошибка: $err") }
                                    },
                                    onSuccess = { count ->
                                        coroutineScope.launch {
                                            snackbarHostState.showSnackbar("✅ Успешно загружено $count карточек!")
                                            selectedFileUri = null
                                            selectedFileName = null
                                        }
                                    }
                                )
                            },
                            enabled = selectedFileUri != null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("import_file_btn"),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Загрузить файл")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TabButton(
    isActive: Boolean,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (isActive) MaterialTheme.colorScheme.primary else Color.Transparent
    val textColor = if (isActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = modifier
            .fillMaxHeight()
            .padding(2.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(bgColor)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = textColor
        )
    }
}
