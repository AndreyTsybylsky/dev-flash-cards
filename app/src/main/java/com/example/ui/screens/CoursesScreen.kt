package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Delete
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.db.CourseEntity
import com.example.ui.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoursesScreen(
    viewModel: MainViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToReader: () -> Unit,
    modifier: Modifier = Modifier
) {
    val coursesList by viewModel.courses.collectAsStateWithLifecycle()

    var showAddDialog by remember { mutableStateOf(false) }
    var addMenuMode by remember { mutableStateOf(0) } // 0: ZIP, 1: Drive

    var localCourseTitle by remember { mutableStateOf("") }
    var selectedZipUri by remember { mutableStateOf<Uri?>(null) }
    var selectedZipName by remember { mutableStateOf<String?>(null) }

    var driveCourseTitle by remember { mutableStateOf("") }
    var selectedFolderUri by remember { mutableStateOf<Uri?>(null) }

    var errorMsg by remember { mutableStateOf<String?>(null) }
    var scaffoldMessageHost = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    // SAF Launchers
    val zipPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedZipUri = uri
            selectedZipName = uri.path?.substringAfterLast('/') ?: "course_archive.zip"
        }
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedFolderUri = uri
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(scaffoldMessageHost) },
        topBar = {
            TopAppBar(
                title = { Text("Курсы и Статьи 📚", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                icon = { Icon(Icons.Filled.Add, contentDescription = "Добавить курс") },
                text = { Text("Добавить курс") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("fab_add_course")
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Доступная литература для чтения. Курсы строятся из файлов разметки Markdown (.md).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (coursesList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CollectionsBookmark,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f),
                            modifier = Modifier.size(56.dp)
                        )
                        Text(
                            text = "Нет доступных курсов",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Вы можете добавить учебные курсы, разархивировав локальный ZIP с главами .md, либо подключить папку в облаке Google Drive.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(bottom = 80.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(coursesList) { course ->
                        CourseRowItem(
                            course = course,
                            onClick = {
                                viewModel.selectCourseAndLoad(course)
                                onNavigateToReader()
                            },
                            onDelete = {
                                viewModel.deleteCourse(course.id)
                            }
                        )
                    }
                }
            }
        }

        // Add Course Dialog Form
        if (showAddDialog) {
            AlertDialog(
                onDismissRequest = { showAddDialog = false },
                title = { Text("Добавить Учебный Курс") },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Switch source type
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                                .clip(RoundedCornerShape(19.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(19.dp))
                                    .background(if (addMenuMode == 0) MaterialTheme.colorScheme.primary else Color.Transparent)
                                    .clickable { addMenuMode = 0 },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Локальный ZIP", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (addMenuMode == 0) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(19.dp))
                                    .background(if (addMenuMode == 1) MaterialTheme.colorScheme.primary else Color.Transparent)
                                    .clickable { addMenuMode = 1 },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Google Drive (SAF)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (addMenuMode == 1) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        if (addMenuMode == 0) {
                            // Local ZIP inputs
                            OutlinedTextField(
                                value = localCourseTitle,
                                onValueChange = { localCourseTitle = it },
                                label = { Text("Название курса") },
                                modifier = Modifier.fillMaxWidth()
                            )

                            Button(
                                onClick = { zipPickerLauncher.launch("application/zip") },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(Icons.Filled.FileUpload, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(selectedZipName ?: "Выбрать ZIP архив")
                            }
                        } else {
                            // Google Drive folder Tree imports
                            OutlinedTextField(
                                value = driveCourseTitle,
                                onValueChange = { driveCourseTitle = it },
                                label = { Text("Название курса") },
                                modifier = Modifier.fillMaxWidth()
                            )

                            Button(
                                onClick = { folderPickerLauncher.launch(null) },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(Icons.Filled.Folder, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (selectedFolderUri != null) "Папка выбрана!" else "Указать папку в облаке")
                            }
                        }

                        errorMsg?.let { error ->
                            Text(text = error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            errorMsg = null
                            if (addMenuMode == 0) {
                                // Save Zip local Course
                                val title = localCourseTitle.trim()
                                val zipUri = selectedZipUri
                                if (title.isEmpty() || zipUri == null) {
                                    errorMsg = "Укажите название и выберите ZIP архив."
                                    return@Button
                                }
                                viewModel.addLocalCourse(
                                    zipUri = zipUri,
                                    title = title,
                                    onError = { errorMsg = it },
                                    onSuccess = {
                                        showAddDialog = false
                                        localCourseTitle = ""
                                        selectedZipUri = null
                                        selectedZipName = null
                                    }
                                )
                            } else {
                                // Save google drive SAF path course
                                val title = driveCourseTitle.trim()
                                val treeUri = selectedFolderUri
                                if (title.isEmpty() || treeUri == null) {
                                    errorMsg = "Укажите название и выберите папку."
                                    return@Button
                                }
                                viewModel.addGoogleDriveCourse(
                                    treeUri = treeUri,
                                    title = title,
                                    onError = { errorMsg = it },
                                    onSuccess = {
                                        showAddDialog = false
                                        driveCourseTitle = ""
                                        selectedFolderUri = null
                                    }
                                )
                            }
                        }
                    ) {
                        Text("Добавить")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            showAddDialog = false
                            errorMsg = null
                        }
                    ) {
                        Text("Отмена")
                    }
                }
            )
        }
    }
}

@Composable
fun CourseRowItem(
    course: CourseEntity,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("course_item_card_${course.title}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (course.isLocal) Icons.Filled.FolderZip else Icons.Filled.CloudQueue,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1.0f)) {
                Text(
                    text = course.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${course.chapterCount} глав • ${if (course.isLocal) "Локально (ZIP)" else "Google Cloud Drive"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = "Удалить курс",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
