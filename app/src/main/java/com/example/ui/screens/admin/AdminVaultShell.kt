package com.example.ui.screens.admin

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.local.ExamChallengeEntity
import com.example.data.local.StudentEntity
import com.example.data.pdf.PdfExporter
import com.example.data.security.SecurityUtils
import com.example.ui.components.DigitalStudentIdCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.PerformanceBarChartCanvas
import com.example.ui.components.StatusPill
import com.example.ui.components.StudentPhotoAvatar
import com.example.ui.viewmodel.AdminViewModel
import java.io.File

private enum class VaultTab(val label: String, val icon: ImageVector) {
    OVERVIEW("Overview", Icons.Outlined.Dashboard),
    STUDENTS("Students", Icons.Outlined.Groups),
    ACADEMICS("Academics", Icons.Outlined.MenuBook),
    EXAMS("Exams", Icons.Outlined.Assignment),
    BROADCAST("Broadcast", Icons.Outlined.Campaign),
    SECURITY("Security", Icons.Outlined.Shield)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminVaultShell(
    viewModel: AdminViewModel,
    onLogout: () -> Unit
) {
    val admin by viewModel.admin.collectAsStateWithLifecycle()
    val toast by viewModel.toast.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var tab by remember { mutableStateOf(VaultTab.OVERVIEW) }

    LaunchedEffect(toast) {
        toast?.let {
            snackbarHostState.showSnackbar(it.text)
            viewModel.clearToast()
        }
    }

    BackHandler(enabled = tab != VaultTab.OVERVIEW) { tab = VaultTab.OVERVIEW }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Administrator Vault", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Owner: ${admin?.displayName ?: "Vault"} • Restricted Oversight",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onLogout, modifier = Modifier.testTag("admin_logout_button")) {
                        Icon(Icons.AutoMirrored.Outlined.Logout, "Lock & Sign Out")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            NavigationBar(windowInsets = WindowInsets.navigationBars) {
                VaultTab.entries.take(5).forEach { t ->
                    NavigationBarItem(
                        selected = tab == t,
                        onClick = { tab = t },
                        icon = { Icon(t.icon, t.label) },
                        label = { Text(t.label, maxLines = 1) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding)) {
            // Secondary quick chip row for Security tab access on compact screens
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VaultTab.entries.forEach { t ->
                    FilterChip(
                        selected = tab == t,
                        onClick = { tab = t },
                        label = { Text(t.label) },
                        leadingIcon = { Icon(t.icon, null, Modifier.size(16.dp)) }
                    )
                }
            }

            Box(Modifier.weight(1f)) {
                when (tab) {
                    VaultTab.OVERVIEW -> VaultOverviewTab(viewModel)
                    VaultTab.STUDENTS -> VaultStudentsTab(viewModel)
                    VaultTab.ACADEMICS -> VaultAcademicsTab(viewModel)
                    VaultTab.EXAMS -> VaultExamsTab(viewModel)
                    VaultTab.BROADCAST -> VaultBroadcastTab(viewModel)
                    VaultTab.SECURITY -> VaultSecurityTab(viewModel, onLogout)
                }
            }
        }
    }
}

@Composable
private fun VaultOverviewTab(viewModel: AdminViewModel) {
    val students by viewModel.students.collectAsStateWithLifecycle()
    val subjects by viewModel.subjects.collectAsStateWithLifecycle()
    val exams by viewModel.exams.collectAsStateWithLifecycle()
    val challenges by viewModel.challenges.collectAsStateWithLifecycle()
    val syllabuses by viewModel.syllabuses.collectAsStateWithLifecycle()

    val active = students.count { it.status == "ACTIVE" }
    val suspended = students.count { it.status == "SUSPENDED" }
    val oLevel = students.count { it.level == "O Level" }
    val aLevel = students.count { it.level == "A Level" }
    val markedExams = exams.filter { it.status == "MARKED" }
    val subjectRanking = remember(markedExams) {
        markedExams.groupBy { it.subjectName }
            .map { (subj, list) -> subj to list.map { it.percentage }.average().toInt() }
            .sortedByDescending { it.second }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                VaultStatCard("Total Students", "${students.size}", "$active active", Modifier.weight(1f))
                VaultStatCard("Suspended", "$suspended", "Accounts", Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                VaultStatCard("O Level / A Level", "$oLevel / $aLevel", "By level", Modifier.weight(1f))
                VaultStatCard("Exams / Appeals", "${exams.size} / ${challenges.count { it.status == "PENDING" }}", "Pending review", Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                VaultStatCard("Subjects", "${subjects.size}", "O & A Level", Modifier.weight(1f))
                VaultStatCard("Syllabuses", "${syllabuses.size}", "Library docs", Modifier.weight(1f))
            }
        }
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Institution Subject Performance", style = MaterialTheme.typography.titleMedium)
                    PerformanceBarChartCanvas(subjectRanking)
                }
            }
        }
    }
}

@Composable
private fun VaultStatCard(label: String, value: String, subtitle: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun VaultStudentsTab(viewModel: AdminViewModel) {
    val context = LocalContext.current
    val students by viewModel.students.collectAsStateWithLifecycle()
    val exams by viewModel.exams.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("ALL") }
    var inspecting by remember { mutableStateOf<StudentEntity?>(null) }

    val filtered = remember(students, query, statusFilter) {
        students.filter { st ->
            (statusFilter == "ALL" || st.status == statusFilter) &&
                (query.isBlank() || st.fullName.contains(query, true) || st.studentCode.contains(query, true) || st.username.contains(query, true))
        }
    }

    if (inspecting != null) {
        val st = students.firstOrNull { it.id == inspecting!!.id } ?: inspecting!!
        val stExams = exams.filter { it.studentId == st.id }
        BackHandler { inspecting = null }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                TextButton(onClick = { inspecting = null }) { Text("← Back to Directory") }
                DigitalStudentIdCard(
                    student = st,
                    onExportPdf = {
                        val f = PdfExporter.exportDigitalIdPdf(context, st)
                        PdfExporter.shareOrOpenPdf(context, f)
                    }
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { viewModel.toggleStudentStatus(st) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (st.status == "ACTIVE") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (st.status == "ACTIVE") "Suspend Account" else "Restore Account")
                    }
                    OutlinedButton(
                        onClick = {
                            val file = PdfExporter.exportAcademicReportPdf(
                                context, st, stExams,
                                "Exported from Study Pro Private Administrator Vault."
                            )
                            PdfExporter.shareOrOpenPdf(context, file)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Export Report")
                    }
                }
            }
            item {
                Text("Enrolled Subjects: ${st.subjects.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                Text("Examination History (${stExams.size})", style = MaterialTheme.typography.titleMedium)
            }
            items(stExams) { ex ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text(ex.title, style = MaterialTheme.typography.titleSmall)
                            Text(ex.subjectName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill(if (ex.status == "MARKED") "${ex.percentage}% (${ex.grade})" else ex.status)
                    }
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search name, ID or username...") },
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("ALL", "ACTIVE", "SUSPENDED").forEach { s ->
                    FilterChip(selected = statusFilter == s, onClick = { statusFilter = s }, label = { Text(s) })
                }
            }
        }
        if (filtered.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Outlined.Groups,
                    title = "No registered students match",
                    subtitle = "Students registered through the portal appear here automatically with their photo and Digital ID."
                )
            }
        } else {
            items(filtered) { st ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { inspecting = st },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StudentPhotoAvatar(st.photoPath, st.fullName, size = 48.dp)
                        Column(Modifier.weight(1f)) {
                            Text(st.fullName, style = MaterialTheme.typography.titleSmall)
                            Text("${st.studentCode} • ${st.level} (${st.formClass})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${st.subjects.size} subjects • Joined ${st.registrationDate}", style = MaterialTheme.typography.labelSmall)
                        }
                        StatusPill(st.status)
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultAcademicsTab(viewModel: AdminViewModel) {
    val syllabuses by viewModel.syllabuses.collectAsStateWithLifecycle()
    val subjects by viewModel.subjects.collectAsStateWithLifecycle()
    var showUpload by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Syllabus & Teacher Management", style = MaterialTheme.typography.titleMedium)
                Button(onClick = { showUpload = true }, modifier = Modifier.testTag("admin_upload_syllabus_button")) {
                    Icon(Icons.Outlined.UploadFile, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Upload PDF")
                }
            }
        }
        item { Text("AI Subject Teachers (${subjects.size})", style = MaterialTheme.typography.labelLarge) }
        items(subjects.take(8)) { subj ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text("${subj.teacherName} • ${subj.name}", style = MaterialTheme.typography.titleSmall)
                        Text("${subj.level} (${subj.syllabusCode})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    StatusPill(subj.department)
                }
            }
        }
        item { Text("Managed Syllabuses (${syllabuses.size})", style = MaterialTheme.typography.labelLarge) }
        items(syllabuses) { syl ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text("${syl.subjectName} (${syl.code})", style = MaterialTheme.typography.titleSmall)
                        Text("${syl.level} • ${syl.versionPeriod}", style = MaterialTheme.typography.bodySmall)
                    }
                    StatusPill(syl.sourceType)
                }
            }
        }
    }

    if (showUpload) {
        var subjectName by remember { mutableStateOf("Mathematics") }
        var level by remember { mutableStateOf("O Level") }
        var code by remember { mutableStateOf("4004") }
        var version by remember { mutableStateOf("2024–2030 Official") }
        var sourceType by remember { mutableStateOf("UPLOADED_PDF") }
        var pdfUri by remember { mutableStateOf<Uri?>(null) }

        val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) pdfUri = uri
        }

        AlertDialog(
            onDismissRequest = { showUpload = false },
            title = { Text("Import Syllabus PDF") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(subjectName, { subjectName = it }, label = { Text("Subject Name") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("O Level", "A Level").forEach { l ->
                            FilterChip(selected = level == l, onClick = { level = l }, label = { Text(l) })
                        }
                    }
                    OutlinedTextField(code, { code = it }, label = { Text("Syllabus Code") }, singleLine = true)
                    OutlinedTextField(version, { version = it }, label = { Text("Exam Cycle / Version") }, singleLine = true)
                    OutlinedButton(onClick = { pdfPicker.launch(arrayOf("application/pdf")) }) {
                        Text(if (pdfUri == null) "Select PDF Document" else "PDF Selected")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pdfUri?.let {
                            viewModel.uploadSyllabusPdf(subjectName, level, code, version, sourceType, it)
                        }
                        showUpload = false
                    },
                    enabled = pdfUri != null && subjectName.isNotBlank()
                ) { Text("Upload & Extract") }
            },
            dismissButton = { TextButton(onClick = { showUpload = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun VaultExamsTab(viewModel: AdminViewModel) {
    val exams by viewModel.exams.collectAsStateWithLifecycle()
    val photos by viewModel.scriptPhotos.collectAsStateWithLifecycle()
    val challenges by viewModel.challenges.collectAsStateWithLifecycle()
    var reviewing by remember { mutableStateOf<ExamChallengeEntity?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text("Marking Challenges (${challenges.size})", style = MaterialTheme.typography.titleMedium) }
        if (challenges.isEmpty()) {
            item { Text("No student appeals submitted.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(challenges) { ch ->
                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Exam #${ch.examId}", style = MaterialTheme.typography.titleSmall)
                            StatusPill(ch.status)
                        }
                        Text(ch.reason, style = MaterialTheme.typography.bodySmall)
                        if (ch.status == "PENDING") {
                            TextButton(onClick = { reviewing = ch }) { Text("Record Review Decision") }
                        } else {
                            Text("Decision: ${ch.adminResponse}", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
        item { Text("All Examinations (${exams.size})", style = MaterialTheme.typography.titleMedium) }
        items(exams) { ex ->
            val exPhotos = photos.filter { it.examId == ex.id }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(ex.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        StatusPill(if (ex.status == "MARKED") "${ex.percentage}% (${ex.grade})" else ex.status)
                    }
                    if (exPhotos.isNotEmpty()) {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            exPhotos.forEach { p ->
                                AsyncImage(
                                    model = File(p.filePath),
                                    contentDescription = "Submitted student script photo",
                                    modifier = Modifier.size(64.dp).clip(RoundedCornerShape(10.dp)),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (reviewing != null) {
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { reviewing = null },
            title = { Text("Resolve Marking Challenge") },
            text = { OutlinedTextField(note, { note = it }, label = { Text("Owner Decision / Remark") }, minLines = 3) },
            confirmButton = {
                Button(onClick = {
                    viewModel.resolveChallenge(reviewing!!, note)
                    reviewing = null
                }, enabled = note.isNotBlank()) { Text("Save Decision") }
            },
            dismissButton = { TextButton(onClick = { reviewing = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun VaultBroadcastTab(viewModel: AdminViewModel) {
    val announcements by viewModel.announcements.collectAsStateWithLifecycle()
    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var scope by remember { mutableStateOf("ALL") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Send Institutional Announcement", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("ALL", "O Level", "A Level", "Mathematics").forEach { s ->
                            FilterChip(selected = scope == s, onClick = { scope = s }, label = { Text(s) })
                        }
                    }
                    OutlinedTextField(title, { title = it }, label = { Text("Announcement Title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(message, { message = it }, label = { Text("Message Body") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                    Button(
                        onClick = {
                            viewModel.sendAnnouncement(title, message, scope)
                            title = ""
                            message = ""
                        },
                        enabled = title.isNotBlank() && message.isNotBlank()
                    ) {
                        Icon(Icons.Outlined.Send, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Broadcast to $scope")
                    }
                }
            }
        }
        items(announcements) { ann ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(ann.title, style = MaterialTheme.typography.titleSmall)
                        StatusPill(ann.targetScope)
                    }
                    Text(ann.message, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun VaultSecurityTab(viewModel: AdminViewModel, onLogout: () -> Unit) {
    val logs by viewModel.activityLogs.collectAsStateWithLifecycle()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Security & Audit Controls", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Passwords hashed with salted PBKDF2-HMAC-SHA256. No hardcoded owner passwords exist in source code. Storage is device-local Room SQLite because Firebase was declined.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(onClick = onLogout, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) {
                        Text("Lock Vault Session")
                    }
                }
            }
        }
        item { Text("Activity Audit Log (${logs.size})", style = MaterialTheme.typography.titleMedium) }
        items(logs) { log ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(Modifier.fillMaxWidth().padding(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${log.action} • ${log.actor}", style = MaterialTheme.typography.labelLarge)
                        StatusPill(log.actorRole)
                    }
                    Text(log.details, style = MaterialTheme.typography.bodySmall)
                    Text(SecurityUtils.dateTimeFormatted(log.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
