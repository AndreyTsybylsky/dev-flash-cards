package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.MainViewModel
import com.example.ui.components.MarkdownText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseReaderScreen(
    viewModel: MainViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeCourse by viewModel.activeCourse.collectAsStateWithLifecycle()
    val chapters by viewModel.courseChapters.collectAsStateWithLifecycle()
    val currentChapIdx by viewModel.currentChapterIndex.collectAsStateWithLifecycle()
    val contentText by viewModel.activeChapterContent.collectAsStateWithLifecycle()

    var isMenuOpen by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()

    // Scroll to top when active chapter content is refreshed
    LaunchedEffect(currentChapIdx) {
        scrollState.scrollTo(0)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = activeCourse?.title ?: "Читалка",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Назад к списку курсов")
                    }
                },
                actions = {
                    if (chapters.isNotEmpty()) {
                        IconButton(onClick = { isMenuOpen = true }) {
                            Icon(Icons.Filled.List, contentDescription = "Главы курса", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        bottomBar = {
            if (chapters.isNotEmpty() && currentChapIdx != -1) {
                Surface(
                    tonalElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                            .windowInsetsPadding(WindowInsets.navigationBars),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { viewModel.loadPreviousChapter() },
                            enabled = currentChapIdx > 0
                        ) {
                            Icon(Icons.Filled.NavigateBefore, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Предыдущая")
                        }

                        Text(
                            text = "${currentChapIdx + 1} / ${chapters.size}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )

                        TextButton(
                            onClick = { viewModel.loadNextChapter() },
                            enabled = currentChapIdx < chapters.size - 1
                        ) {
                            Text("Следующая")
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.Filled.NavigateNext, contentDescription = null)
                        }
                    }
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (contentText == null) {
                // Loading spinner skeleton
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Text(text = "Загрузка главы...", fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                    }
                }
            } else {
                // Rich Chapter body content container
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(16.dp)
                        .testTag("course_reader_markdown_container"),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val currentTitleStr = chapters.getOrNull(currentChapIdx)?.title ?: "Глава"
                    Text(
                        text = currentTitleStr.uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f), modifier = Modifier.padding(bottom = 8.dp))

                    MarkdownText(
                        text = contentText!!,
                        baseFontSize = 15f
                    )
                    Spacer(modifier = Modifier.height(44.dp))
                }
            }

            // Simple DropDown style selector list
            if (isMenuOpen) {
                AlertDialog(
                    onDismissRequest = { isMenuOpen = false },
                    title = { Text("Содержание курса") },
                    text = {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 300.dp)
                        ) {
                            itemsIndexed(chapters) { idx, summary ->
                                val isSelected = idx == currentChapIdx
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface)
                                        .clickable {
                                            viewModel.loadChapter(idx)
                                            isMenuOpen = false
                                        }
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (isSelected) Icons.Filled.MenuBook else Icons.Filled.BookmarkBorder,
                                        contentDescription = null,
                                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = summary.title,
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { isMenuOpen = false }) {
                            Text("Закрыть")
                        }
                    }
                )
            }
        }
    }
}
