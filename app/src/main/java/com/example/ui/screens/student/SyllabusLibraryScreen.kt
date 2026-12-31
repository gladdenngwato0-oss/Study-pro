package com.example.ui.screens.student

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.SyllabusEntity
import com.example.data.pdf.PdfExporter
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusPill
import com.example.ui.viewmodel.StudentViewModel
import java.io.File

@Composable
fun SyllabusLibraryScreen(viewModel: StudentViewModel) {
    val context = LocalContext.current
    val student by viewModel.student.collectAsStateWithLifecycle()
    val syllabuses by viewModel.syllabuses.collectAsStateWithLifecycle()
    val allTopics by viewModel.topics.collectAsStateWithLifecycle()

    var query by remember { mutableStateOf("") }
    var levelFilter by remember { mutableStateOf(student?.level ?: "All") }
    var readingSyllabus by remember { mutableStateOf<SyllabusEntity?>(null) }

    val filtered = remember(syllabuses, query, levelFilter) {
        syllabuses.filter { s ->
            (levelFilter == "All" || s.level == levelFilter) &&
                (query.isBlank() || s.subjectName.contains(query, true) || s.code.contains(query, true))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Download Syllabuses", style = MaterialTheme.typography.displayMedium)
            Text(
                "ZIMSEC O Level (Forms 1–4) & A Level (Lower/Upper Sixth) syllabus library. Verified official references link directly to zimsec.co.zw.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search subject or syllabus code (e.g. 4004)...") },
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("syllabus_search_input"),
                shape = RoundedCornerShape(14.dp)
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("All", "O Level", "A Level").forEach { lvl ->
                    FilterChip(
                        selected = levelFilter == lvl,
                        onClick = { levelFilter = lvl },
                        label = { Text(lvl) }
                    )
                }
            }
        }

        // Authentic Past Papers notice card
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Outlined.VerifiedUser, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                    Column(Modifier.weight(1f)) {
                        Text("Official ZIMSEC Portal & Past Papers", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Copyrighted documents are never reproduced without permission. Open official downloads directly on zimsec.co.zw.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    TextButton(onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www5.zimsec.co.zw/"))
                        runCatching { context.startActivity(intent) }
                    }) {
                        Text("Open")
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Outlined.MenuBook,
                    title = "No matching syllabuses",
                    subtitle = "Try clearing the search query or switching education levels."
                )
            }
        } else {
            items(filtered) { syl ->
                val topics = allTopics.filter { it.syllabusId == syl.id }
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { readingSyllabus = syl },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            StatusPill("${syl.level} • ${syl.code}")
                            StatusPill(
                                label = when (syl.sourceType) {
                                    "OFFICIAL_REF" -> "VERIFIED REF"
                                    "UPLOADED_PDF" -> "ADMIN PDF"
                                    else -> "SUPPLEMENTARY"
                                },
                                containerColor = if (syl.sourceType == "SUPPLEMENTARY")
                                    MaterialTheme.colorScheme.secondaryContainer
                                else MaterialTheme.colorScheme.primaryContainer
                            )
                        }
                        Text(syl.subjectName, style = MaterialTheme.typography.titleMedium)
                        Text(syl.versionPeriod, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${topics.size} topics mapped", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val file = if (syl.pdfPath.isNotBlank() && File(syl.pdfPath).exists()) {
                                        File(syl.pdfPath)
                                    } else {
                                        PdfExporter.exportSyllabusPdf(context, syl, topics)
                                    }
                                    PdfExporter.shareOrOpenPdf(context, file)
                                },
                                modifier = Modifier.testTag("download_syllabus_${syl.code}")
                            ) {
                                Icon(Icons.Outlined.Download, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Download PDF")
                            }
                            OutlinedButton(onClick = { readingSyllabus = syl }) {
                                Text("View Inside App")
                            }
                        }
                    }
                }
            }
        }
    }

    if (readingSyllabus != null) {
        val syl = readingSyllabus!!
        val topics = allTopics.filter { it.syllabusId == syl.id }
        AlertDialog(
            onDismissRequest = { readingSyllabus = null },
            title = { Text("${syl.subjectName} (${syl.code})") },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        Text("AIMS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(syl.aims, style = MaterialTheme.typography.bodySmall)
                    }
                    item {
                        Text("OBJECTIVES", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(syl.objectives, style = MaterialTheme.typography.bodySmall)
                    }
                    item {
                        Text("COMPETENCIES", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(syl.competencies, style = MaterialTheme.typography.bodySmall)
                    }
                    item {
                        Text("PRACTICAL REQUIREMENTS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(syl.practicalRequirements, style = MaterialTheme.typography.bodySmall)
                    }
                    item {
                        Text("ASSESSMENT OBJECTIVES", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(syl.assessmentObjectives, style = MaterialTheme.typography.bodySmall)
                    }
                    item {
                        Text("TOPICS & SUBTOPICS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    items(topics) { t ->
                        Text("• ${t.title}: ${t.subtopics}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val file = if (syl.pdfPath.isNotBlank() && File(syl.pdfPath).exists()) File(syl.pdfPath)
                    else PdfExporter.exportSyllabusPdf(context, syl, topics)
                    PdfExporter.shareOrOpenPdf(context, file)
                }) { Text("Download PDF") }
            },
            dismissButton = { TextButton(onClick = { readingSyllabus = null }) { Text("Close") } }
        )
    }
}
