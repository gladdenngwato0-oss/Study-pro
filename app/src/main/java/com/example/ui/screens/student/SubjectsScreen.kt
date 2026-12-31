package com.example.ui.screens.student

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.SubjectEntity
import com.example.data.local.SyllabusTopicEntity
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusPill
import com.example.ui.viewmodel.StudentViewModel

@Composable
fun SubjectsScreen(
    viewModel: StudentViewModel,
    initialSubjectName: String? = null,
    onClearInitialSubject: () -> Unit = {},
    onOpenAiTeacher: (String) -> Unit,
    onOpenExamForSubject: () -> Unit
) {
    val student by viewModel.student.collectAsStateWithLifecycle()
    val allSubjects by viewModel.allSubjects.collectAsStateWithLifecycle()
    val syllabuses by viewModel.syllabuses.collectAsStateWithLifecycle()
    val allTopics by viewModel.topics.collectAsStateWithLifecycle()
    val lessonLogs by viewModel.lessonLogs.collectAsStateWithLifecycle()
    val discussionMessages by viewModel.discussionMessages.collectAsStateWithLifecycle()

    val st = student ?: return
    val enrolled = remember(allSubjects, st) {
        allSubjects.filter { it.level == st.level && it.name in st.subjects }
    }
    var selectedSubject by remember(initialSubjectName, enrolled) {
        mutableStateOf(initialSubjectName?.let { name -> enrolled.firstOrNull { it.name == name } })
    }

    LaunchedEffect(selectedSubject?.name) {
        selectedSubject?.let { viewModel.selectDiscussionSubject(it.name) }
    }

    BackHandler(enabled = selectedSubject != null) {
        selectedSubject = null
        onClearInitialSubject()
    }

    if (selectedSubject == null) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("My Subjects", style = MaterialTheme.typography.displayMedium)
                Text(
                    "${st.level} (${st.formClass}) • Select a subject to open its learning room, syllabus topics, worked examples & discussion room.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (enrolled.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Outlined.MenuBook,
                        title = "No subjects selected",
                        subtitle = "Enroll in subjects from your registration profile."
                    )
                }
            }
            items(enrolled) { subj ->
                val syl = syllabuses.firstOrNull { it.subjectName == subj.name && it.level == st.level }
                val topics = allTopics.filter { it.syllabusId == syl?.id }
                val done = topics.count { it.isCompleted }
                val total = topics.size.coerceAtLeast(1)
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { selectedSubject = subj },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(subj.colorHex)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(subj.syllabusCode, style = MaterialTheme.typography.labelSmall, color = Color.White)
                            }
                            Column(Modifier.weight(1f)) {
                                Text(subj.name, style = MaterialTheme.typography.titleMedium)
                                Text("${subj.teacherName} • ${subj.department}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusPill("$done/${topics.size}")
                        }
                        Text(subj.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        LinearProgressIndicator(
                            progress = { done.toFloat() / total.toFloat() },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp))
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(onClick = { selectedSubject = subj }) {
                                Text("Open Classroom")
                            }
                            OutlinedButton(onClick = { onOpenAiTeacher(subj.name) }) {
                                Icon(Icons.Outlined.AutoAwesome, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("AI Tutor")
                            }
                        }
                    }
                }
            }
        }
    } else {
        val subj = selectedSubject!!
        val syl = syllabuses.firstOrNull { it.subjectName == subj.name && it.level == st.level }
        val topics = allTopics.filter { it.syllabusId == syl?.id }
        val subjLogs = lessonLogs.filter { it.subjectName == subj.name }
        var tab by remember { mutableIntStateOf(0) }
        var expandedTopicId by remember { mutableStateOf<Long?>(topics.firstOrNull()?.id) }
        var discussionInput by remember { mutableStateOf("") }

        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(onClick = { selectedSubject = null; onClearInitialSubject() }) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back to subjects")
                        }
                        Column(Modifier.weight(1f)) {
                            Text(subj.name, style = MaterialTheme.typography.titleLarge)
                            Text("Code ${subj.syllabusCode} • Tutor: ${subj.teacherName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        FilledTonalButton(onClick = { onOpenAiTeacher(subj.name) }) {
                            Text("Ask AI")
                        }
                    }
                    TabRow(selectedTabIndex = tab) {
                        Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Lessons") })
                        Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("History") })
                        Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Discussion") })
                    }
                }
            }

            when (tab) {
                0 -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("${subj.teacherName} (${subj.teacherTitle})", style = MaterialTheme.typography.titleSmall)
                                    Text(subj.teacherPersonality, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                TextButton(onClick = {
                                    viewModel.createExam(subj, "TOPIC")
                                    onOpenExamForSubject()
                                }) {
                                    Text("Topic Test")
                                }
                            }
                        }
                    }
                    items(topics) { topic ->
                        TopicLearningCard(
                            topic = topic,
                            expanded = expandedTopicId == topic.id,
                            onExpand = { expandedTopicId = if (expandedTopicId == topic.id) null else topic.id },
                            onToggleComplete = { done -> viewModel.toggleTopic(topic, subj, done) },
                            onSaveNote = {
                                viewModel.addNote(subj.name, topic.title, "${topic.lessonNotes}\n\nDefinition: ${topic.definitions}", "NOTE")
                            }
                        )
                    }
                }
                1 -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (subjLogs.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Outlined.History,
                                title = "No lessons logged yet",
                                subtitle = "Mark syllabus topics complete or chat with ${subj.teacherName} to record history."
                            )
                        }
                    } else {
                        items(subjLogs) { log ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Icon(Icons.Outlined.CheckCircleOutline, null, tint = MaterialTheme.colorScheme.primary)
                                    Column(Modifier.weight(1f)) {
                                        Text(log.topicTitle, style = MaterialTheme.typography.titleSmall)
                                        Text("${log.summary} • ${log.durationMinutes} min", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> Column(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        modifier = Modifier.weight(1f).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (discussionMessages.isEmpty()) {
                            item {
                                EmptyStateView(
                                    icon = Icons.Outlined.Forum,
                                    title = "${subj.name} Discussion Room",
                                    subtitle = "Post a study question or exam revision tip for peers in your digital classroom."
                                )
                            }
                        } else {
                            items(discussionMessages) { msg ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                            Text(msg.authorName, style = MaterialTheme.typography.labelLarge)
                                            StatusPill(msg.authorRole)
                                        }
                                        Text(msg.message, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = discussionInput,
                            onValueChange = { discussionInput = it },
                            placeholder = { Text("Share a note or question...") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(24.dp),
                            singleLine = true
                        )
                        FilledIconButton(
                            onClick = {
                                viewModel.postDiscussion(subj.name, discussionInput)
                                discussionInput = ""
                            },
                            enabled = discussionInput.isNotBlank()
                        ) {
                            Icon(Icons.Outlined.Send, "Post message")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopicLearningCard(
    topic: SyllabusTopicEntity,
    expanded: Boolean,
    onExpand: () -> Unit,
    onToggleComplete: (Boolean) -> Unit,
    onSaveNote: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onExpand),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, if (topic.isCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(if (topic.isCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (topic.isCompleted) Icons.Outlined.Check else Icons.Outlined.MenuBook,
                        contentDescription = null,
                        tint = if (topic.isCompleted) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(topic.title, style = MaterialTheme.typography.titleSmall)
                    Text(topic.subtopics, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                StatusPill("${topic.masteryPercent}%")
            }

            if (expanded) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                LessonBlock("Detailed Notes", topic.lessonNotes)
                LessonBlock("Key Definition", topic.definitions)
                LessonBlock("Worked Example", topic.workedExample)
                LessonBlock("Practical Activity", topic.practicalActivity)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onToggleComplete(!topic.isCompleted) }) {
                        Text(if (topic.isCompleted) "Reopen Topic" else "Mark Mastered")
                    }
                    OutlinedButton(onClick = onSaveNote) {
                        Icon(Icons.Outlined.BookmarkAdd, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save to Notebook")
                    }
                }
            }
        }
    }
}

@Composable
private fun LessonBlock(label: String, text: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        Text(text, style = MaterialTheme.typography.bodySmall)
    }
}
