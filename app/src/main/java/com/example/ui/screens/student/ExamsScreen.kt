package com.example.ui.screens.student

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.ExamEntity
import com.example.ui.components.AiPreviewNoticeBanner
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusPill
import com.example.ui.theme.GoldAccent
import com.example.ui.viewmodel.StudentViewModel
import java.io.File

@Composable
fun ExamsScreen(viewModel: StudentViewModel) {
    val student by viewModel.student.collectAsStateWithLifecycle()
    val allSubjects by viewModel.allSubjects.collectAsStateWithLifecycle()
    val exams by viewModel.exams.collectAsStateWithLifecycle()
    val scriptPhotos by viewModel.allScriptPhotos.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val st = student ?: return
    val enrolled = remember(allSubjects, st) {
        allSubjects.filter { it.level == st.level && it.name in st.subjects }
    }
    var activeExam by remember { mutableStateOf<ExamEntity?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    // Keep activeExam synced with database updates after marking
    val currentExam = activeExam?.let { sel -> exams.firstOrNull { it.id == sel.id } ?: sel }

    BackHandler(enabled = currentExam != null) { activeExam = null }

    if (currentExam == null) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.4f))
                ) {
                    Box(Modifier.fillMaxWidth().height(132.dp)) {
                        Image(
                            painter = painterResource(id = R.drawable.img_exam_desk),
                            contentDescription = "Examination booklet and calculator",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            Modifier.fillMaxSize().background(
                                Brush.horizontalGradient(listOf(Color(0xDD0D3B2E), Color(0x880D3B2E)))
                            )
                        )
                        Row(
                            modifier = Modifier.fillMaxSize().padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Weekly Examinations", style = MaterialTheme.typography.headlineLarge, color = Color.White)
                                Text(
                                    "Write on paper, upload answer sheet photos & review structured marking.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFE7EFEA)
                                )
                            }
                            Button(
                                onClick = { showCreateDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = Color(0xFF1F1600)),
                                modifier = Modifier.testTag("create_exam_button")
                            ) {
                                Text("New Exam")
                            }
                        }
                    }
                }
            }

            if (!viewModel.isLiveAi) {
                item { AiPreviewNoticeBanner(compact = true) }
            }

            if (exams.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Outlined.Assignment,
                        title = "No weekly exams scheduled",
                        subtitle = "Generate a Topic, Cumulative, or Diagnostic paper for any registered subject.",
                        actionLabel = "Generate Exam",
                        onAction = { showCreateDialog = true }
                    )
                }
            } else {
                items(exams) { exam ->
                    val photoCount = scriptPhotos.count { it.examId == exam.id }
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { activeExam = exam },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(exam.examType)
                                StatusPill(
                                    label = if (exam.status == "MARKED") "${exam.scoreObtained}/${exam.totalMarks} (${exam.grade})" else exam.status,
                                    containerColor = if (exam.status == "MARKED") MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer
                                )
                            }
                            Text(exam.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${exam.subjectName} • ${exam.durationMinutes} mins • ${exam.totalMarks} marks" +
                                    if (photoCount > 0) " • $photoCount photo(s)" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(
                                onClick = { activeExam = exam },
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text(if (exam.status == "MARKED") "Review Marked Script →" else "Open Paper & Upload Photos →")
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    } else {
        ExamDetailView(
            exam = currentExam,
            savedPhotos = scriptPhotos.filter { it.examId == currentExam.id }.map { it.filePath },
            isBusy = isBusy,
            isLiveAi = viewModel.isLiveAi,
            onBack = { activeExam = null },
            onSubmitPhotos = { uris -> viewModel.submitExamPhotos(currentExam, uris) { activeExam = it } },
            onChallenge = { reason -> viewModel.challengeMark(currentExam, reason) }
        )
    }

    if (showCreateDialog) {
        var chosenSubject by remember { mutableStateOf(enrolled.firstOrNull()) }
        var examType by remember { mutableStateOf("TOPIC") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Generate Weekly Exam") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Note: Generated papers are practice assessments and are NOT official ZIMSEC past-paper questions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text("Subject", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        enrolled.forEach { s ->
                            FilterChip(
                                selected = chosenSubject?.id == s.id,
                                onClick = { chosenSubject = s },
                                label = { Text(s.name) }
                            )
                        }
                    }
                    Text("Assessment Type", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("TOPIC", "CUMULATIVE", "DIAGNOSTIC").forEach { t ->
                            FilterChip(selected = examType == t, onClick = { examType = t }, label = { Text(t) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        chosenSubject?.let { viewModel.createExam(it, examType) }
                        showCreateDialog = false
                    },
                    enabled = chosenSubject != null
                ) { Text("Create Paper") }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ExamDetailView(
    exam: ExamEntity,
    savedPhotos: List<String>,
    isBusy: Boolean,
    isLiveAi: Boolean,
    onBack: () -> Unit,
    onSubmitPhotos: (List<Uri>) -> Unit,
    onChallenge: (String) -> Unit
) {
    var pendingUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var showScheme by remember { mutableStateOf(false) }
    var showChallengeDialog by remember { mutableStateOf(false) }
    var challengeText by remember { mutableStateOf("") }

    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 8)
    ) { uris ->
        if (uris.isNotEmpty()) pendingUris = pendingUris + uris
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back to exams")
                }
                Column(Modifier.weight(1f)) {
                    Text(exam.title, style = MaterialTheme.typography.titleLarge)
                    Text("${exam.subjectName} • ${exam.durationMinutes} min • ${exam.totalMarks} marks", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (!isLiveAi) {
            item { AiPreviewNoticeBanner(compact = false) }
        }
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Instructions", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    Text(exam.instructions, style = MaterialTheme.typography.bodySmall)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text("Questions", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    Text(exam.questionsText, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        item {
            TextButton(onClick = { showScheme = !showScheme }) {
                Icon(if (showScheme) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (showScheme) "Hide Marking Scheme" else "View Marking Scheme")
            }
            if (showScheme) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Text(exam.markingScheme, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(14.dp))
                }
            }
        }

        // Photo Upload Section
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f))
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Photographic Script Submission", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Write your answers on paper, take clear photos of every page, and attach them below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (pendingUris.isNotEmpty()) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pendingUris.forEach { uri ->
                                AsyncImage(
                                    model = uri,
                                    contentDescription = "Selected answer sheet photo",
                                    modifier = Modifier.size(86.dp).clip(RoundedCornerShape(12.dp)),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }
                    }
                    if (savedPhotos.isNotEmpty()) {
                        Text("Preserved Original Script Photos (${savedPhotos.size})", style = MaterialTheme.typography.labelMedium)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            savedPhotos.forEach { path ->
                                AsyncImage(
                                    model = File(path),
                                    contentDescription = "Uploaded original script photo",
                                    modifier = Modifier.size(86.dp).clip(RoundedCornerShape(12.dp)),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                multiPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier.testTag("pick_exam_photos_button")
                        ) {
                            Icon(Icons.Outlined.AddPhotoAlternate, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add Photos")
                        }
                        Button(
                            onClick = {
                                onSubmitPhotos(pendingUris)
                                pendingUris = emptyList()
                            },
                            enabled = !isBusy && pendingUris.isNotEmpty(),
                            modifier = Modifier.testTag("submit_mark_exam_button")
                        ) {
                            if (isBusy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            else Text("Submit & Mark")
                        }
                    }
                }
            }
        }

        // Marked Report
        if (exam.status == "MARKED") {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Marking Report", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                            StatusPill("${exam.scoreObtained}/${exam.totalMarks} • ${exam.percentage}% (${exam.grade})")
                        }
                        Text(exam.teacherComment, style = MaterialTheme.typography.bodySmall)
                        Text("Correct: ${exam.correctSummary}", style = MaterialTheme.typography.bodySmall)
                        Text("Mistakes / Improvements: ${exam.incorrectSummary}", style = MaterialTheme.typography.bodySmall)
                        Text("Unanswered / Clarification: ${exam.unansweredSummary}", style = MaterialTheme.typography.bodySmall)
                        Text("Weak Focus: ${exam.weakTopics}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = { showChallengeDialog = true }) {
                            Icon(Icons.Outlined.Flag, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Challenge Marking Decision")
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }

    if (showChallengeDialog) {
        AlertDialog(
            onDismissRequest = { showChallengeDialog = false },
            title = { Text("Challenge Marking") },
            text = {
                OutlinedTextField(
                    value = challengeText,
                    onValueChange = { challengeText = it },
                    label = { Text("Explain question number & reason") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )
            },
            confirmButton = {
                Button(onClick = {
                    onChallenge(challengeText)
                    challengeText = ""
                    showChallengeDialog = false
                }, enabled = challengeText.isNotBlank()) { Text("Submit Appeal") }
            },
            dismissButton = { TextButton(onClick = { showChallengeDialog = false }) { Text("Cancel") } }
        )
    }
}
