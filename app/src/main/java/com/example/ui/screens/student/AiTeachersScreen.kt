package com.example.ui.screens.student

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.AiPreviewNoticeBanner
import com.example.ui.components.StatusPill
import com.example.ui.viewmodel.StudentViewModel

@Composable
fun AiTeachersScreen(
    viewModel: StudentViewModel,
    initialSubjectName: String? = null
) {
    val student by viewModel.student.collectAsStateWithLifecycle()
    val allSubjects by viewModel.allSubjects.collectAsStateWithLifecycle()
    val messages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val session by viewModel.session.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val st = student ?: return
    val enrolled = remember(allSubjects, st) {
        allSubjects.filter { it.level == st.level && it.name in st.subjects }
    }
    var activeSubjectName by remember(initialSubjectName, enrolled) {
        mutableStateOf(
            initialSubjectName?.takeIf { n -> enrolled.any { it.name == n } }
                ?: enrolled.firstOrNull()?.name
                ?: ""
        )
    }
    val activeSubject = enrolled.firstOrNull { it.name == activeSubjectName }
    var promptText by remember { mutableStateOf("") }

    LaunchedEffect(activeSubjectName) {
        if (activeSubjectName.isNotBlank()) viewModel.selectChatSubject(activeSubjectName)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Teacher selector bar
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("AI Subject Teachers", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "Consistent personal tutors with syllabus & exam history access",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    enrolled.forEach { subj ->
                        FilterChip(
                            selected = activeSubjectName == subj.name,
                            onClick = { activeSubjectName = subj.name },
                            label = { Text("${subj.teacherName} • ${subj.name}") }
                        )
                    }
                }
                // Language switcher: English / Shona / Ndebele
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Outlined.Translate, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    Text("Language:", style = MaterialTheme.typography.labelSmall)
                    listOf("English", "Shona", "Ndebele").forEach { lang ->
                        FilterChip(
                            selected = session.preferredLanguage == lang,
                            onClick = { viewModel.setLanguage(lang) },
                            label = { Text(lang, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        }

        if (activeSubject == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Enroll in at least one subject to unlock your AI tutor.")
            }
            return
        }

        LazyColumn(
            modifier = Modifier.weight(1f).padding(horizontal = 14.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!viewModel.isLiveAi) {
                item { AiPreviewNoticeBanner(compact = false) }
            }

            // Teacher Profile Header
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                ) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(Color(activeSubject.colorHex)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                activeSubject.teacherName.split(" ").mapNotNull { it.firstOrNull() }.take(2).joinToString(""),
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White
                            )
                        }
                        Column(Modifier.weight(1f)) {
                            Text("${activeSubject.teacherName} — ${activeSubject.teacherTitle}", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${activeSubject.name} (${activeSubject.syllabusCode}) • ${activeSubject.teacherPersonality}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Quick Study Prompts
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "Explain the next topic step by step",
                        "Give me a practice exercise",
                        "Show a worked example and formula",
                        "Common exam mistakes to avoid"
                    ).forEach { chip ->
                        AssistChip(
                            onClick = { viewModel.sendChat(activeSubject, session.preferredLanguage, chip) },
                            label = { Text(chip, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }

            if (messages.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text(
                            "Start a conversation with ${activeSubject.teacherName}. Ask about definitions, worked examples, practical applications, or request practice questions in ${session.preferredLanguage}.",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(messages) { msg ->
                    val isUser = msg.role == "user"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            modifier = Modifier.widthIn(max = 310.dp),
                            shape = RoundedCornerShape(
                                topStart = 16.dp, topEnd = 16.dp,
                                bottomStart = if (isUser) 16.dp else 4.dp,
                                bottomEnd = if (isUser) 4.dp else 16.dp
                            ),
                            color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                            border = if (isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (!isUser && msg.isPreview) {
                                    StatusPill("SAMPLE PREVIEW")
                                }
                                Text(
                                    text = msg.content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
            if (isBusy) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text("${activeSubject.teacherName} is preparing a response...", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        // Message composer
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 3.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = promptText,
                    onValueChange = { promptText = it },
                    placeholder = { Text("Ask ${activeSubject.teacherName} (${session.preferredLanguage})...") },
                    modifier = Modifier.weight(1f).testTag("ai_chat_input"),
                    shape = RoundedCornerShape(24.dp),
                    maxLines = 3
                )
                FilledIconButton(
                    onClick = {
                        viewModel.sendChat(activeSubject, session.preferredLanguage, promptText)
                        promptText = ""
                    },
                    enabled = !isBusy && promptText.isNotBlank(),
                    modifier = Modifier.testTag("ai_chat_send_button")
                ) {
                    Icon(Icons.Outlined.Send, "Send question")
                }
            }
        }
    }
}
