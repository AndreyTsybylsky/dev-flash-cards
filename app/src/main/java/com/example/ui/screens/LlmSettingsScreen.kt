package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LlmSettingsScreen(
    viewModel: MainViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settings = viewModel.settingsManager

    // Local inputs initialized from settings manager persistence
    var apiKey by remember { mutableStateOf(settings.geminiApiKey) }
    var selectedModel by remember { mutableStateOf(settings.geminiModel) }
    var customModelName by remember { mutableStateOf(if (selectedModel !in listOf("gemini-3.5-flash", "gemini-3.1-pro-preview", "gemini-1.5-flash")) selectedModel else "") }
    var showApiKey by remember { mutableStateOf(false) }

    var temperature by remember { mutableFloatStateOf(settings.temperature) }
    var maxTokens by remember { mutableIntStateOf(settings.maxTokens) }

    val connectionResult by viewModel.connectionTestResult.collectAsStateWithLifecycle()
    val isTesting by viewModel.isTestingConnection.collectAsStateWithLifecycle()

    val models = listOf(
        "gemini-3.5-flash" to "gemini-3.5-flash (Рекомендуемая fast)",
        "gemini-3.1-pro-preview" to "gemini-3.1-pro-preview (Улучшенная про)",
        "Custom" to "Настроить произвольное имя..."
    )
    var isDropdownExpanded by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Настройки AI", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium) },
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
            Text(
                text = "Настройте подключение к Gemini LLM для персонального AI-ментора.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // --- API Key Group ---
            OutlinedTextField(
                value = apiKey,
                onValueChange = { apiKey = it.trim() },
                label = { Text("Gemini API Key") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_api_key_input"),
                visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showApiKey = !showApiKey }) {
                        Icon(
                            imageVector = if (showApiKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = "Показать/Скрыть"
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true
            )

            // Link to fetch API Key
            Text(
                text = "Как получить бесплатный API-ключ в Google AI Studio?",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier
                    .clickable {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/"))
                        context.startActivity(intent)
                    }
                    .padding(vertical = 4.dp)
            )

            // --- Model Dropdown Selector ---
            Box(modifier = Modifier.fillMaxWidth()) {
                val currentLabel = models.find { it.first == selectedModel }?.second 
                    ?: if (selectedModel == "Custom" || customModelName.isNotEmpty()) "Другая модель: $selectedModel" else "Выберите модель..."
                
                OutlinedTextField(
                    value = currentLabel,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Используемая модель ИИ") },
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        IconButton(onClick = { isDropdownExpanded = true }) {
                            Icon(Icons.Filled.ArrowDropDown, contentDescription = "Dropdown")
                        }
                    }
                )

                DropdownMenu(
                    expanded = isDropdownExpanded,
                    onDismissRequest = { isDropdownExpanded = false },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    models.forEach { (modelId, label) ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = {
                                if (modelId == "Custom") {
                                    selectedModel = "Custom"
                                } else {
                                    selectedModel = modelId
                                    customModelName = ""
                                }
                                isDropdownExpanded = false
                            }
                        )
                    }
                }
            }

            // If "Custom" model is chosen
            if (selectedModel == "Custom" || customModelName.isNotEmpty()) {
                OutlinedTextField(
                    value = customModelName,
                    onValueChange = { customModelName = it.trim() },
                    label = { Text("Название кастомной модели (например id)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_model_input"),
                    singleLine = true
                )
            }

            // --- Generation Custom Params sliders ---
            Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Температура (креативность):", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(text = String.format("%.2f", temperature), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = temperature,
                    onValueChange = { temperature = it },
                    valueRange = 0.0f..2.0f
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Макс. токенов вывода:", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(text = maxTokens.toString(), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = maxTokens.toFloat(),
                    onValueChange = { maxTokens = it.toInt() },
                    valueRange = 256f..8192f,
                    steps = 31 // increment intervals
                )
            }

            // --- Connection Tester Action ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        val activeModel = if (selectedModel == "Custom") customModelName else selectedModel
                        viewModel.testGeminiConnection(apiKey, activeModel)
                    },
                    enabled = apiKey.isNotBlank() && !isTesting,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("test_conn_button")
                ) {
                    if (isTesting) {
                        CircularProgressIndicator(size = 18.dp, color = MaterialTheme.colorScheme.onSecondary)
                    } else {
                        Text("Проверить соединение", fontSize = 12.sp)
                    }
                }
            }

            // Connection Check Status feedback layout
            connectionResult?.let { result ->
                val boxBg = if (result.contains("успешно")) Color(0x22A3BE8C) else Color(0x22BF616A)
                val txColor = if (result.contains("успешно")) Color(0xFFA3BE8C) else Color(0xFFBF616A)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(boxBg)
                        .padding(12.dp)
                ) {
                    Text(
                        text = result,
                        color = txColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // --- Save Global Settings ---
            Button(
                onClick = {
                    val finalModel = if (selectedModel == "Custom") customModelName else selectedModel
                    settings.geminiApiKey = apiKey
                    settings.geminiModel = finalModel.ifBlank { "gemini-3.5-flash" }
                    settings.temperature = temperature
                    settings.maxTokens = maxTokens
                    onNavigateBack()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
                    .testTag("save_settings_button"),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Сохранить и вернуться", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun CircularProgressIndicator(size: androidx.compose.ui.unit.Dp, color: Color) {
    CircularProgressIndicator(
        modifier = Modifier.size(size),
        color = color,
        strokeWidth = 2.dp
    )
}
