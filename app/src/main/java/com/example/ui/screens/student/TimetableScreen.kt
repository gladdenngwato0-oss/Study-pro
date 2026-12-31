package com.example.ui.screens.student

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ai.TimetableSetupInput
import com.example.ui.components.AiPreviewNoticeBanner
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusPill
import com.example.ui.viewmodel.StudentViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimetableScreen(viewModel: StudentViewModel) {
    val student by viewModel.student.collectAsStateWithLifecycle()
    val timetable by viewModel.timetable.collectAsStateWithLifecycle()
    val session by viewModel.session.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val st = student ?: return
    val days = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
    var viewMode by remember { mutableIntStateOf(0) } // 0 = Daily, 1 = Weekly
    var selectedDay by remember { mutableStateOf("Monday") }
    var showSetupDialog by remember { mutableStateOf(false) }

    val displayed = remember(timetable, viewMode, selectedDay) {
        if (viewMode == 0) timetable.filter { it.dayOfWeek == selectedDay } else timetable
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Study Timetable", style = MaterialTheme.typography.displayMedium)
                    Text(
                        "Target Exam: ${session.targetExamDate} • Weekly Goal: ${session.weeklyGoalHours} hrs",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { showSetupDialog = true },
                    modifier = Modifier.testTag("open_timetable_generator_button")
                ) {
                    Icon(Icons.Outlined.AutoAwesome, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (timetable.isEmpty()) "Generate" else "Adjust")
                }
            }
        }

        if (!viewModel.isLiveAi) {
            item { AiPreviewNoticeBanner(compact = true) }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = viewMode == 0, onClick = { viewMode = 0 }, label = { Text("Daily View") })
                FilterChip(selected = viewMode == 1, onClick = { viewMode = 1 }, label = { Text("Weekly View") })
            }
            if (viewMode == 0) {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    days.forEach { d ->
                        FilterChip(
                            selected = selectedDay == d,
                            onClick = { selectedDay = d },
                            label = { Text(d.take(3)) }
                        )
                    }
                }
            }
        }

        if (isBusy) {
            item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        }

        if (displayed.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Outlined.CalendarMonth,
                    title = "No timetable generated yet",
                    subtitle = "Provide your school hours, weak subjects, preferred session length & goals to generate a conflict-free study plan.",
                    actionLabel = "Launch Generator",
                    onAction = { showSetupDialog = true }
                )
            }
        } else {
            items(displayed) { slot ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = when {
                            slot.sessionType == "Break" -> MaterialTheme.colorScheme.surfaceContainerLow
                            slot.isMissed -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                            slot.isCompleted -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                            else -> MaterialTheme.colorScheme.surface
                        }
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${if (viewMode == 1) "${slot.dayOfWeek.take(3)} • " else ""}${slot.startTime} – ${slot.endTime}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            StatusPill(
                                when {
                                    slot.isCompleted -> "COMPLETED"
                                    slot.isMissed -> "MISSED"
                                    slot.sessionType == "Break" -> "BREAK"
                                    else -> slot.sessionType.uppercase()
                                }
                            )
                        }
                        Text(slot.subjectName, style = MaterialTheme.typography.titleMedium)
                        Text(slot.topicTitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (slot.rescheduledNote.isNotBlank()) {
                            Text(
                                slot.rescheduledNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        if (slot.sessionType != "Break") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { viewModel.toggleSlotDone(slot) }) {
                                    Icon(
                                        if (slot.isCompleted) Icons.Outlined.Replay else Icons.Outlined.CheckCircleOutline,
                                        null, Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (slot.isCompleted) "Undo" else "Mark Done")
                                }
                                if (!slot.isCompleted && !slot.isMissed) {
                                    TextButton(onClick = { viewModel.reportMissedSlot(slot) }) {
                                        Icon(Icons.Outlined.EventBusy, null, Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Missed? Reschedule")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showSetupDialog) {
        var schoolStart by remember { mutableStateOf("07:30") }
        var schoolEnd by remember { mutableStateOf("15:00") }
        var availableFrom by remember { mutableStateOf("16:30") }
        var availableTo by remember { mutableStateOf("20:30") }
        var preferredTime by remember { mutableStateOf("Evening") }
        var sessionMins by remember { mutableStateOf("45") }
        var breakMins by remember { mutableStateOf("10") }
        var difficultTopics by remember { mutableStateOf("") }
        var goals by remember { mutableStateOf("Achieve strong passes across all registered subjects") }
        var weakSubjects by remember { mutableStateOf(st.subjects.take(1).toSet()) }

        AlertDialog(
            onDismissRequest = { showSetupDialog = false },
            title = { Text("Timetable Generator") },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.heightIn(max = 420.dp)) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(schoolStart, { schoolStart = it }, label = { Text("School Start") }, modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(schoolEnd, { schoolEnd = it }, label = { Text("School End") }, modifier = Modifier.weight(1f), singleLine = true)
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(sessionMins, { sessionMins = it }, label = { Text("Session (min)") }, modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(breakMins, { breakMins = it }, label = { Text("Break (min)") }, modifier = Modifier.weight(1f), singleLine = true)
                        }
                    }
                    item {
                        Text("Preferred Study Time", style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Morning", "Afternoon", "Evening").forEach { t ->
                                FilterChip(selected = preferredTime == t, onClick = { preferredTime = t }, label = { Text(t) })
                            }
                        }
                    }
                    item {
                        Text("Weak Subjects (extra allocation)", style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            st.subjects.forEach { s ->
                                FilterChip(
                                    selected = s in weakSubjects,
                                    onClick = { weakSubjects = if (s in weakSubjects) weakSubjects - s else weakSubjects + s },
                                    label = { Text(s) }
                                )
                            }
                        }
                    }
                    item {
                        OutlinedTextField(difficultTopics, { difficultTopics = it }, label = { Text("Difficult Topics") }, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        OutlinedTextField(goals, { goals = it }, label = { Text("Personal Study Goals") }, modifier = Modifier.fillMaxWidth())
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.generateTimetable(
                        TimetableSetupInput(
                            schoolStart = schoolStart,
                            schoolEnd = schoolEnd,
                            availableFrom = availableFrom,
                            availableTo = availableTo,
                            weakSubjects = weakSubjects.toList(),
                            strongSubjects = st.subjects.filterNot { it in weakSubjects },
                            difficultTopics = difficultTopics,
                            examDatesNote = session.targetExamDate,
                            preferredTime = preferredTime,
                            sessionMinutes = sessionMins.toIntOrNull() ?: 45,
                            breakMinutes = breakMins.toIntOrNull() ?: 10,
                            personalGoals = goals
                        )
                    ) { showSetupDialog = false }
                }) { Text("Generate Plan") }
            },
            dismissButton = { TextButton(onClick = { showSetupDialog = false }) { Text("Cancel") } }
        )
    }
}
