package com.example.ui.screens.student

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.pdf.PdfExporter
import com.example.ui.components.*
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldContainer
import com.example.ui.viewmodel.StudentViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    viewModel: StudentViewModel,
    onNavigateSection: (StudentSection) -> Unit,
    onOpenSubject: (String) -> Unit,
    onOpenAiTeacher: (String) -> Unit
) {
    val student by viewModel.student.collectAsStateWithLifecycle()
    val subjects by viewModel.allSubjects.collectAsStateWithLifecycle()
    val syllabuses by viewModel.syllabuses.collectAsStateWithLifecycle()
    val topics by viewModel.topics.collectAsStateWithLifecycle()
    val timetable by viewModel.timetable.collectAsStateWithLifecycle()
    val exams by viewModel.exams.collectAsStateWithLifecycle()
    val lessonLogs by viewModel.lessonLogs.collectAsStateWithLifecycle()
    val announcements by viewModel.announcements.collectAsStateWithLifecycle()
    val coordinator by viewModel.coordinator.collectAsStateWithLifecycle()
    val session by viewModel.session.collectAsStateWithLifecycle()

    LaunchedEffect(student?.id, exams.size) {
        if (student != null) viewModel.refreshCoordinator()
    }

    val context = LocalContext.current
    var showIdDialog by remember { mutableStateOf(false) }
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) viewModel.updatePhoto(uri) }

    val st = student ?: return
    val enrolledSubjects = remember(subjects, st) {
        subjects.filter { it.level == st.level && it.name in st.subjects }
    }
    val enrolledSylIds = remember(syllabuses, st) {
        syllabuses.filter { it.level == st.level && it.subjectName in st.subjects }.map { it.id }.toSet()
    }
    val myTopics = remember(topics, enrolledSylIds) { topics.filter { it.syllabusId in enrolledSylIds } }
    val completedTopicsCount = myTopics.count { it.isCompleted }
    val totalTopicsCount = myTopics.size.coerceAtLeast(1)
    val progressRatio = completedTopicsCount.toFloat() / totalTopicsCount.toFloat()

    val todayName = remember { SimpleDateFormat("EEEE", Locale.ENGLISH).format(Date()) }
    val todaySlots = remember(timetable, todayName) { timetable.filter { it.dayOfWeek.equals(todayName, ignoreCase = true) } }
    val markedExams = remember(exams) { exams.filter { it.status == "MARKED" } }
    val avgScore = if (markedExams.isEmpty()) 0 else markedExams.map { it.percentage }.average().toInt()
    val studyMinutes = lessonLogs.sumOf { it.durationMinutes }
    val relevantAnnouncements = announcements.filter {
        it.targetScope == "ALL" || it.targetScope == st.level || it.targetScope in st.subjects
    }.take(2)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Welcome Banner
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f))
            ) {
                Box(modifier = Modifier.fillMaxWidth().heightIn(min = 186.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_campus),
                        contentDescription = "Study Pro digital campus library",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color(0xEE0D3B2E), Color(0xBB0D3B2E), Color(0x550D3B2E))
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(shape = RoundedCornerShape(999.dp), color = GoldAccent) {
                                Text(
                                    text = "${st.level} • ${st.formClass}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF1F1600),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = "Welcome, ${st.fullName.substringBefore(" ")}",
                                style = MaterialTheme.typography.headlineLarge,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable { showIdDialog = true }
                                        .testTag("dashboard_id_badge"),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color.White.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.65f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Badge,
                                                contentDescription = "Open Digital Student ID",
                                                tint = GoldContainer,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = st.studentCode,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "Exam: ${session.targetExamDate}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFE1ECE7),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilledTonalButton(
                                    onClick = { onNavigateSection(StudentSection.AI_TEACHERS) },
                                    modifier = Modifier.testTag("dashboard_ask_ai_button"),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = GoldAccent,
                                        contentColor = Color(0xFF1F1600)
                                    ),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Icon(Icons.Outlined.AutoAwesome, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Ask AI", style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    onClick = { onNavigateSection(StudentSection.SYLLABUSES) },
                                    modifier = Modifier.testTag("dashboard_download_syllabus_button"),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.7f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Icon(Icons.Outlined.Download, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Syllabuses", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                        StudentPhotoAvatar(
                            photoPath = st.photoPath,
                            fullName = st.fullName,
                            size = 64.dp,
                            borderColor = GoldAccent,
                            modifier = Modifier.clickable { onNavigateSection(StudentSection.PROFILE) }
                        )
                    }
                }
            }
        }

        if (!viewModel.isLiveAi) {
            item { AiPreviewNoticeBanner(compact = true) }
        }

        // Key Progress Metrics Row
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    ProgressRingCanvas(
                        progress = progressRatio,
                        label = "${(progressRatio * 100).toInt()}%",
                        size = 76.dp
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Academic Progress", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "$completedTopicsCount / ${myTopics.size} syllabus topics mastered",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MetricMiniBadge("Exam Avg", if (markedExams.isEmpty()) "—" else "$avgScore%")
                            MetricMiniBadge("Study Time", "${studyMinutes / 60}h ${studyMinutes % 60}m")
                            MetricMiniBadge("Goal", "${session.weeklyGoalHours}h/wk")
                        }
                    }
                }
            }
        }

        // Quick Action Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickActionTile(Icons.Outlined.CalendarMonth, "Timetable", { onNavigateSection(StudentSection.TIMETABLE) }, modifier = Modifier.weight(1f))
                    QuickActionTile(Icons.Outlined.Assignment, "Exams", { onNavigateSection(StudentSection.EXAMINATIONS) }, modifier = Modifier.weight(1f))
                    QuickActionTile(Icons.Outlined.EditNote, "Notebook", { onNavigateSection(StudentSection.NOTEBOOK) }, modifier = Modifier.weight(1f))
                    QuickActionTile(Icons.Outlined.Analytics, "Reports", { onNavigateSection(StudentSection.REPORTS) }, modifier = Modifier.weight(1f))
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showIdDialog = true }
                        .testTag("dashboard_digital_id_tile"),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Badge,
                                contentDescription = null,
                                tint = GoldContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "My Digital Student ID",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${st.studentCode} • Tap to view flip card, QR & PDF",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Outlined.QrCode2,
                            contentDescription = "View Digital Student ID",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // AI Academic Coordinator Cycle Banner
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Hub, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("AI Academic Coordinator", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Text(
                        text = coordinator?.summary ?: "Analyzing your learning cycle, timetable, and exam history...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    // Visual Learning Cycle strip
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf("Learn", "Revise", "Weekly Exam", "Photo Upload", "AI Marking", "Results", "Adjust").forEachIndexed { idx, step ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surface
                            ) {
                                Text(
                                    step,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            if (idx < 6) {
                                Icon(Icons.Outlined.ArrowForward, null, Modifier.size(12.dp), tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }

        // Institutional Announcements
        if (relevantAnnouncements.isNotEmpty()) {
            item {
                SectionHeader("Academy Announcements", "From Academic Office")
                Spacer(Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    relevantAnnouncements.forEach { ann ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text(ann.title, style = MaterialTheme.typography.titleSmall)
                                    StatusPill(ann.targetScope)
                                }
                                Text(ann.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        // Registered Subjects horizontal rail
        item {
            SectionHeader(
                title = "My Subjects & AI Teachers",
                subtitle = "${enrolledSubjects.size} enrolled",
                actionLabel = "View All",
                onAction = { onNavigateSection(StudentSection.SUBJECTS) }
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                enrolledSubjects.forEach { subj ->
                    Card(
                        modifier = Modifier
                            .width(178.dp)
                            .clickable { onOpenSubject(subj.name) },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(subj.colorHex)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    subj.syllabusCode.take(4),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                            Text(
                                subj.name,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                subj.teacherName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(
                                onClick = { onOpenAiTeacher(subj.name) },
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text("Chat with Tutor →", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }

        // Today's Timetable
        item {
            SectionHeader(
                title = "Today's Timetable ($todayName)",
                actionLabel = "Manage",
                onAction = { onNavigateSection(StudentSection.TIMETABLE) }
            )
            Spacer(Modifier.height(6.dp))
            if (todaySlots.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Outlined.Schedule,
                    title = "No sessions scheduled today",
                    subtitle = "Generate your personalised study timetable tailored to your weak subjects and school hours.",
                    actionLabel = "Generate Timetable",
                    onAction = { onNavigateSection(StudentSection.TIMETABLE) }
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    todaySlots.take(4).forEach { slot ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (slot.sessionType == "Break") MaterialTheme.colorScheme.surfaceContainerLow
                            else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    "${slot.startTime}\n${slot.endTime}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(slot.subjectName, style = MaterialTheme.typography.titleSmall)
                                    Text(slot.sessionType, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                StatusPill(
                                    label = when {
                                        slot.isCompleted -> "DONE"
                                        slot.isMissed -> "MISSED"
                                        else -> "NEXT"
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Upcoming Exams & Recent Results
        item {
            SectionHeader(
                title = "Weekly Examinations",
                actionLabel = "Open Exams",
                onAction = { onNavigateSection(StudentSection.EXAMINATIONS) }
            )
        }
        if (exams.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Outlined.Quiz,
                    title = "No exams yet",
                    subtitle = "Create a topic, cumulative, or diagnostic check in the Examinations tab."
                )
            }
        } else {
            items(exams.take(3)) { exam ->
                Surface(
                    modifier = Modifier.fillMaxWidth().clickable { onNavigateSection(StudentSection.EXAMINATIONS) },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.Description, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(exam.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${exam.examType} • ${exam.durationMinutes} min • ${exam.totalMarks} marks", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill(
                            label = if (exam.status == "MARKED") "${exam.percentage}% (${exam.grade})" else exam.status
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showIdDialog) {
        DigitalIdFullScreenDialog(
            student = st,
            onDismiss = { showIdDialog = false },
            onExportPdf = {
                val file = PdfExporter.exportDigitalIdPdf(context, st)
                PdfExporter.shareOrOpenPdf(context, file)
            },
            onUpdatePhoto = {
                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
        )
    }
}

@Composable
private fun MetricMiniBadge(label: String, value: String) {
    Column {
        Text(value, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
