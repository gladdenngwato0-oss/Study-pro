package com.example.ui.screens.student

import androidx.compose.foundation.BorderStroke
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
import com.example.data.pdf.PdfExporter
import com.example.ui.components.AiPreviewNoticeBanner
import com.example.ui.components.EmptyStateView
import com.example.ui.components.PerformanceBarChartCanvas
import com.example.ui.components.StatusPill
import com.example.ui.viewmodel.StudentViewModel

@Composable
fun ResultsScreen(viewModel: StudentViewModel) {
    val exams by viewModel.exams.collectAsStateWithLifecycle()
    val challenges by viewModel.challenges.collectAsStateWithLifecycle()
    val marked = remember(exams) { exams.filter { it.status == "MARKED" } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Examination Results", style = MaterialTheme.typography.displayMedium)
            Text(
                "Subject scores, grading scale outcomes, teacher feedback & marking appeals.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (!viewModel.isLiveAi) {
            item { AiPreviewNoticeBanner(compact = true) }
        }
        if (marked.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Outlined.Grade,
                    title = "No marked results yet",
                    subtitle = "Upload handwritten script photos on any exam paper to generate your detailed result breakdown."
                )
            }
        } else {
            items(marked) { exam ->
                val examChallenges = challenges.filter { it.examId == exam.id }
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(exam.subjectName, style = MaterialTheme.typography.titleMedium)
                                Text(exam.title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusPill("${exam.percentage}% • Grade ${exam.grade}")
                        }
                        Text("Score: ${exam.scoreObtained} / ${exam.totalMarks} • Date: ${exam.dateLabel}", style = MaterialTheme.typography.labelMedium)
                        Text(exam.teacherComment, style = MaterialTheme.typography.bodySmall)
                        Text("Correct: ${exam.correctSummary}", style = MaterialTheme.typography.bodySmall)
                        Text("To improve: ${exam.incorrectSummary}", style = MaterialTheme.typography.bodySmall)
                        if (examChallenges.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            examChallenges.forEach { ch ->
                                Text(
                                    "Appeal (${ch.status}): ${ch.reason}" +
                                        if (ch.adminResponse.isNotBlank()) " — Vault: ${ch.adminResponse}" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AcademicReportsScreen(viewModel: StudentViewModel) {
    val context = LocalContext.current
    val student by viewModel.student.collectAsStateWithLifecycle()
    val exams by viewModel.exams.collectAsStateWithLifecycle()
    val coordinator by viewModel.coordinator.collectAsStateWithLifecycle()
    val st = student ?: return

    LaunchedEffect(st.id, exams.size) { viewModel.refreshCoordinator() }

    val marked = remember(exams) { exams.filter { it.status == "MARKED" }.sortedByDescending { it.percentage } }
    val chartData = remember(marked) { marked.map { it.subjectName to it.percentage } }
    val avg = if (marked.isEmpty()) 0 else marked.map { it.percentage }.average().toInt()
    val summaryText = coordinator?.summary
        ?: "Complete weekly examinations to unlock consolidated AI academic coordinator analysis."

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Academic Reports", style = MaterialTheme.typography.displayMedium)
            Text(
                "Consolidated performance ranking, strengths/weaknesses, downloadable PDF reports & certificates.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (!viewModel.isLiveAi) {
            item { AiPreviewNoticeBanner(compact = true) }
        }

        // Consolidated Summary Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${st.fullName} • ${st.studentCode}", style = MaterialTheme.typography.titleMedium)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Overall Average", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(if (marked.isEmpty()) "—" else "$avg%", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Marked Subjects", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${marked.size}", style = MaterialTheme.typography.headlineLarge)
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text("Subject Performance Ranking", style = MaterialTheme.typography.titleSmall)
                    PerformanceBarChartCanvas(chartData)
                    if (marked.isNotEmpty()) {
                        Text("Strongest: ${marked.first().subjectName} (${marked.first().percentage}%)", style = MaterialTheme.typography.bodySmall)
                        Text("Needs Attention: ${marked.last().subjectName} (${marked.last().percentage}%)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        // AI Coordinator Report
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("AI Academic Coordinator Review", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    Text(summaryText, style = MaterialTheme.typography.bodySmall)
                    if (coordinator != null) {
                        Text("Next Cycle Recommendation: ${coordinator!!.recommendedExtraSessions}", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        // Export Actions
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        val file = PdfExporter.exportAcademicReportPdf(context, st, exams, summaryText)
                        PdfExporter.shareOrOpenPdf(context, file)
                    },
                    modifier = Modifier.weight(1f).testTag("download_report_pdf_button")
                ) {
                    Icon(Icons.Outlined.PictureAsPdf, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export Report PDF")
                }
                OutlinedButton(
                    onClick = {
                        val file = PdfExporter.exportCertificatePdf(
                            context = context,
                            student = st,
                            achievementTitle = if (avg >= 70) "Academic Distinction Award" else "Active Learner Certificate",
                            detail = "Completed ${marked.size} assessed examination(s) with Study Pro Digital Academy."
                        )
                        PdfExporter.shareOrOpenPdf(context, file)
                    },
                    modifier = Modifier.weight(1f).testTag("download_certificate_pdf_button")
                ) {
                    Icon(Icons.Outlined.WorkspacePremium, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Certificate PDF")
                }
            }
        }
    }
}
