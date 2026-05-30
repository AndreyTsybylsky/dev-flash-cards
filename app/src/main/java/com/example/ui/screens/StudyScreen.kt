package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.db.CardEntity
import com.example.ui.MainViewModel
import com.example.ui.SessionStats
import com.example.ui.components.MarkdownText
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudyScreen(
    viewModel: MainViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cards by viewModel.studyCards.collectAsStateWithLifecycle()
    val currentIndex by viewModel.currentCardIndex.collectAsStateWithLifecycle()
    val isFlipped by viewModel.isCardFlipped.collectAsStateWithLifecycle()
    val isFullScreen by viewModel.isFullScreenMode.collectAsStateWithLifecycle()
    val sessionStats by viewModel.sessionStats.collectAsStateWithLifecycle()
    val activeCard by viewModel.activeCard.collectAsStateWithLifecycle()
    val activeDeck by viewModel.selectedDeckName.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = activeDeck ?: "Изучение",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Назад к колодам")
                    }
                },
                actions = {
                    if (activeCard != null) {
                        // AI Chat Button
                        IconButton(
                            onClick = {
                                viewModel.resetChat()
                                onNavigateToChat()
                            },
                            modifier = Modifier.testTag("chat_shortcut_top")
                        ) {
                            Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = "AI Chat", tint = MaterialTheme.colorScheme.primary)
                        }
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
        ) {
            if (sessionStats != null) {
                // Session Complete Screen layout
                SessionCompleteView(
                    stats = sessionStats!!,
                    onRepeat = { viewModel.repeatDifficultCards() },
                    onDone = onNavigateBack
                )
            } else if (cards.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "В этой сессии нет доступных карточек.",
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                // Main Study Session Workspace
                val currentCard = activeCard ?: return@Scaffold

                // Thin progress line
                val currentProgress = (currentIndex.toFloat() / cards.size)
                LinearProgressIndicator(
                    progress = { currentProgress },
                    modifier = Modifier.fillMaxWidth().height(4.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Index session text indicator
                    Text(
                        text = "Карточка ${currentIndex + 1} из ${cards.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold
                    )

                    // Swipeable & 3D Flippable physical card representation container
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        Swipeable3FlipCard(
                            card = currentCard,
                            isFlipped = isFlipped,
                            isFullScreen = isFullScreen,
                            onFlip = { viewModel.flipCard() },
                            onToggleFullScreen = { viewModel.setFullScreenMode(!isFullScreen) },
                            onOpenChat = {
                                viewModel.resetChat()
                                onNavigateToChat()
                            },
                            onSwipeLeft = { viewModel.evaluateCurrentCard(2) }, // Complexity
                            onSwipeRight = { viewModel.evaluateCurrentCard(5) } // Ease
                        )
                    }

                    // SM-2 evaluation rating buttons under card
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ScoreRatingButton(
                            scoreValue = "0",
                            tagDescription = "😵 Забыл",
                            colorAccent = MaterialTheme.colorScheme.error,
                            onRate = { viewModel.evaluateCurrentCard(0) },
                            modifier = Modifier.weight(1f).testTag("rate_btn_0")
                        )
                        ScoreRatingButton(
                            scoreValue = "2",
                            tagDescription = "😕 Сложно",
                            colorAccent = Color(0xFFD08770),
                            onRate = { viewModel.evaluateCurrentCard(2) },
                            modifier = Modifier.weight(1f).testTag("rate_btn_2")
                        )
                        ScoreRatingButton(
                            scoreValue = "3",
                            tagDescription = "🙂 Норм",
                            colorAccent = Color(0xFFEBCB8B),
                            onRate = { viewModel.evaluateCurrentCard(3) },
                            modifier = Modifier.weight(1f).testTag("rate_btn_3")
                        )
                        ScoreRatingButton(
                            scoreValue = "5",
                            tagDescription = "💪 Легко",
                            colorAccent = Color(0xFFA3BE8C),
                            onRate = { viewModel.evaluateCurrentCard(5) },
                            modifier = Modifier.weight(1f).testTag("rate_btn_5")
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun Swipeable3FlipCard(
    card: CardEntity,
    isFlipped: Boolean,
    isFullScreen: Boolean,
    onFlip: () -> Unit,
    onToggleFullScreen: () -> Unit,
    onOpenChat: () -> Unit,
    onSwipeLeft: () -> Unit,
    onSwipeRight: () -> Unit
) {
    // Left/Right swiping physical indicators
    var dragAmountX by remember { mutableStateOf(0f) }

    val rotationY by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow
        )
    )

    val translationX by animateFloatAsState(
        targetValue = dragAmountX,
        animationSpec = spring()
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(card.id) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (dragAmountX < -150) {
                            onSwipeLeft()
                        } else if (dragAmountX > 150) {
                            onSwipeRight()
                        }
                        dragAmountX = 0f
                    },
                    onDragCancel = { dragAmountX = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        dragAmountX += dragAmount
                    }
                )
            }
            .graphicsLayer {
                this.translationX = translationX
                this.rotationZ = (translationX / 30f) // dynamic physical tilt angle
            }
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable { onFlip() }
            .testTag("study_flashcard_container")
    ) {
        // Swipe overlay color feedback
        if (dragAmountX != 0f) {
            val filterColor = if (dragAmountX > 0) Color(0xFFA3BE8C).copy(alpha = 0.15f) else Color(0xFFD08770).copy(alpha = 0.15f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(filterColor)
            )
        }

        // Inner 3D Flip Layout
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    this.rotationY = rotationY
                    cameraDistance = 14f * density
                }
        ) {
            if (rotationY <= 90f) {
                // FRONT SIDE of Card
                CardFrontContent(
                    card = card,
                    dragOffsetX = dragAmountX,
                    onOpenChat = onOpenChat,
                    onToggleFullScreen = onToggleFullScreen
                )
            } else {
                // BACK SIDE of Card (Flipped Y back to avoid mirrored text layout!)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { this.rotationY = 180f }
                ) {
                    CardBackContent(
                        card = card,
                        onOpenChat = onOpenChat,
                        onToggleFullScreen = onToggleFullScreen
                    )
                }
            }
        }
    }
}

@Composable
fun CardFrontContent(
    card: CardEntity,
    dragOffsetX: Float,
    onOpenChat: () -> Unit,
    onToggleFullScreen: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize().padding(20.dp)
    ) {
        // Top categories
        Text(
            text = "ВОПРОС",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.align(Alignment.TopStart)
        )

        // Center formulation text question
        Text(
            text = card.front,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .align(Alignment.Center)
        )

        // Dynamic Swipe cues
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(bottom = 44.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "← Сложно",
                color = Color(0xFFD08770),
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.graphicsLayer { alpha = if (dragOffsetX < 0) 1f else 0.4f }
            )
            Text(
                text = "Легко →",
                color = Color(0xFFA3BE8C),
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.graphicsLayer { alpha = if (dragOffsetX > 0) 1f else 0.4f }
            )
        }

        // Action tools (Chat, fullscreen zoom)
        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconButton(
                onClick = onToggleFullScreen,
                modifier = Modifier.size(36.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(18.dp))
            ) {
                Icon(Icons.Filled.Fullscreen, contentDescription = "FullScreen", tint = MaterialTheme.colorScheme.primary)
            }
            IconButton(
                onClick = onOpenChat,
                modifier = Modifier.size(36.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(18.dp))
            ) {
                Icon(Icons.Filled.ChatBubble, contentDescription = "Card Chat AI", tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
fun CardBackContent(
    card: CardEntity,
    onOpenChat: () -> Unit,
    onToggleFullScreen: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 44.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "ОТВЕТ",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFFA3BE8C)
            )

            // Markdown Answer rendering
            MarkdownText(
                text = card.back,
                baseFontSize = 15f
            )

            // Structural Code snippet highlighting
            if (!card.codeSnippet.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                com.example.ui.components.CodeBlock(
                    code = card.codeSnippet,
                    language = card.language ?: "code"
                )
            }
        }

        // Bottom widgets container
        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconButton(
                onClick = onToggleFullScreen,
                modifier = Modifier.size(36.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(18.dp))
            ) {
                Icon(Icons.Filled.FullscreenExit, contentDescription = "FullScreen Exit", tint = MaterialTheme.colorScheme.primary)
            }
            IconButton(
                onClick = onOpenChat,
                modifier = Modifier.size(36.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(18.dp))
            ) {
                Icon(Icons.Filled.ChatBubble, contentDescription = "Card Chat AI", tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
fun ScoreRatingButton(
    scoreValue: String,
    tagDescription: String,
    colorAccent: Color,
    onRate: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onRate,
        modifier = modifier.height(54.dp),
        colors = ButtonDefaults.buttonColors(containerColor = colorAccent.copy(alpha = 0.15f), contentColor = colorAccent),
        shape = RoundedCornerShape(8.dp),
        contentPadding = PaddingValues(4.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = scoreValue, fontSize = 16.sp, fontWeight = FontWeight.Black)
            Text(text = tagDescription, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun SessionCompleteView(
    stats: SessionStats,
    onRepeat: () -> Unit,
    onDone: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "🎉 Сессия завершена!",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))

        // Session results metrics summary card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Итоговые результаты:",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))

                ResultLine(label = "Всего просмотрено", value = "${stats.totalCount} карт", color = MaterialTheme.colorScheme.primary)
                ResultLine(label = "💪 Легко", value = "${stats.easyCount} (${getPercentStr(stats.easyCount, stats.totalCount)})", color = Color(0xFFA3BE8C))
                ResultLine(label = "🙂 Нормально", value = "${stats.normalCount} (${getPercentStr(stats.normalCount, stats.totalCount)})", color = Color(0xFFEBCB8B))
                ResultLine(label = "😕 Сложно", value = "${stats.hardCount} (${getPercentStr(stats.hardCount, stats.totalCount)})", color = Color(0xFFD08770))
                ResultLine(label = "😵 Не помню", value = "${stats.forgotCount} (${getPercentStr(stats.forgotCount, stats.totalCount)})", color = MaterialTheme.colorScheme.error)
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onRepeat,
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = "Повторить")
                Spacer(modifier = Modifier.width(6.dp))
                Text("Повторить", fontSize = 13.sp)
            }
            Button(
                onClick = onDone,
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Filled.Check, contentDescription = "К колодам")
                Spacer(modifier = Modifier.width(6.dp))
                Text("К колодам", fontSize = 13.sp)
            }
        }
    }
}

fun getPercentStr(count: Int, total: Int): String {
    if (total == 0) return "0%"
    return "${(count * 100f / total).toInt()}%"
}

@Composable
fun ResultLine(label: String, value: String, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = color)
    }
}
