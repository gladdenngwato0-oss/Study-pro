package com.example.ui.screens.student

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusPill
import com.example.ui.viewmodel.StudentViewModel

@Composable
fun NotebookAndToolsScreen(viewModel: StudentViewModel) {
    val student by viewModel.student.collectAsStateWithLifecycle()
    val entries by viewModel.notebook.collectAsStateWithLifecycle()
    val session by viewModel.session.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val st = student ?: return
    val types = listOf("ALL", "NOTE", "FLASHCARD", "VOCAB", "FORMULA", "PRACTICAL", "HOMEWORK", "GOAL")
    var selectedType by remember { mutableStateOf("ALL") }
    var showAddDialog by remember { mutableStateOf(false) }
    var flippedIds by remember { mutableStateOf(setOf<Long>()) }

    val filtered = remember(entries, selectedType) {
        if (selectedType == "ALL") entries else entries.filter { it.entryType == selectedType }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Digital Notebook & Tools", style = MaterialTheme.typography.displayMedium)
                    Text(
                        "Notes, flashcards, formulas, vocab, practicals, homework & goals.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.testTag("add_notebook_entry_fab")
                ) {
                    Icon(Icons.Outlined.Add, "Add entry")
                }
            }
        }

        // Countdown & AI Flashcard Quick Generator
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Revision & Exam Countdown", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        Text("Target Exam Date: ${session.targetExamDate}", style = MaterialTheme.typography.bodySmall)
                    }
                    FilledTonalButton(
                        onClick = {
                            viewModel.generateFlashcard(st.subjects.firstOrNull() ?: "Mathematics", "Exam Technique")
                        },
                        enabled = !isBusy
                    ) {
                        Icon(Icons.Outlined.Style, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("AI Flashcard")
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                types.forEach { t ->
                    FilterChip(
                        selected = selectedType == t,
                        onClick = { selectedType = t },
                        label = { Text(t.lowercase().replaceFirstChar { it.uppercase() }) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Outlined.EditNote,
                    title = "Notebook section is empty",
                    subtitle = "Save notes, formulas, lab experiments, homework tasks, or generate flashcards.",
                    actionLabel = "Create Entry",
                    onAction = { showAddDialog = true }
                )
            }
        } else {
            items(filtered, key = { it.id }) { entry ->
                val isFlashcard = entry.entryType == "FLASHCARD"
                val isFlipped = entry.id in flippedIds
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = isFlashcard) {
                            flippedIds = if (isFlipped) flippedIds - entry.id else flippedIds + entry.id
                        },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            StatusPill("${entry.entryType} • ${entry.subjectName}")
                            Row {
                                if (entry.entryType == "HOMEWORK" || entry.entryType == "GOAL") {
                                    IconButton(onClick = { viewModel.toggleNoteDone(entry) }) {
                                        Icon(
                                            if (entry.isDone) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                            "Toggle done",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                IconButton(onClick = { viewModel.deleteNote(entry.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, "Delete entry")
                                }
                            }
                        }
                        if (isFlashcard) {
                            Text(if (isFlipped) "ANSWER" else "QUESTION (Tap to flip)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text(if (isFlipped) entry.content else entry.title, style = MaterialTheme.typography.bodyLarge)
                        } else {
                            Text(entry.title, style = MaterialTheme.typography.titleSmall)
                            if (entry.content.isNotBlank()) {
                                Text(entry.content, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var content by remember { mutableStateOf("") }
        var entryType by remember { mutableStateOf("NOTE") }
        var subj by remember { mutableStateOf(st.subjects.firstOrNull() ?: "General") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add to Notebook") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("NOTE", "FLASHCARD", "VOCAB", "FORMULA", "PRACTICAL", "HOMEWORK", "GOAL").forEach { t ->
                            FilterChip(selected = entryType == t, onClick = { entryType = t }, label = { Text(t) })
                        }
                    }
                    OutlinedTextField(subj, { subj = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(title, { title = it }, label = { Text(if (entryType == "FLASHCARD") "Question" else "Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(content, { content = it }, label = { Text(if (entryType == "FLASHCARD") "Answer" else "Details / Formula / Notes") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.addNote(subj, title, content, entryType)
                    showAddDialog = false
                }, enabled = title.isNotBlank()) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } }
        )
    }
}
