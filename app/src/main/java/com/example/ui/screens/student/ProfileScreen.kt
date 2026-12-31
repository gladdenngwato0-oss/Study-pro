package com.example.ui.screens.student

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.pdf.PdfExporter
import com.example.ui.components.DigitalIdFullScreenDialog
import com.example.ui.components.DigitalStudentIdCard
import com.example.ui.viewmodel.StudentViewModel

@Composable
fun ProfileScreen(
    viewModel: StudentViewModel,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val student by viewModel.student.collectAsStateWithLifecycle()
    val session by viewModel.session.collectAsStateWithLifecycle()
    val st = student ?: return

    var showPasswordDialog by remember { mutableStateOf(false) }
    var showFullId by remember { mutableStateOf(false) }
    var examDate by remember(session.targetExamDate) { mutableStateOf(session.targetExamDate) }
    var goalHours by remember(session.weeklyGoalHours) { mutableStateOf(session.weeklyGoalHours.toString()) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) viewModel.updatePhoto(uri) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("My Profile & Digital ID", style = MaterialTheme.typography.displayMedium)
        }

        item {
            DigitalStudentIdCard(
                student = st,
                onExportPdf = {
                    val file = PdfExporter.exportDigitalIdPdf(context, st)
                    PdfExporter.shareOrOpenPdf(context, file)
                },
                onUpdatePhoto = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onExpandFullScreen = { showFullId = true }
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Tap the ID card to flip between your photo credentials and QR verification / enrolled subjects.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilledTonalButton(
                        onClick = { showFullId = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("profile_fullscreen_id_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.Fullscreen, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Full Screen")
                    }
                    Button(
                        onClick = {
                            val file = PdfExporter.exportDigitalIdPdf(context, st)
                            PdfExporter.shareOrOpenPdf(context, file)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("profile_export_id_pdf_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.Download, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("PDF (2-Page)")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("update_photo_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.PhotoCamera, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Update Photo")
                    }
                    OutlinedButton(
                        onClick = { showPasswordDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("change_password_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.LockReset, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Password")
                    }
                }
            }
        }

        // Study Preferences & Countdown
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Study Preferences & Reminders", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = examDate,
                        onValueChange = { examDate = it },
                        label = { Text("Target Exam Date") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = goalHours,
                        onValueChange = { goalHours = it },
                        label = { Text("Weekly Study Goal (hours)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Dark Theme", style = MaterialTheme.typography.bodyLarge)
                        Switch(checked = session.darkMode, onCheckedChange = { viewModel.setDarkMode(it) })
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Daily Learning Reminders", style = MaterialTheme.typography.bodyLarge)
                        Switch(
                            checked = session.remindersEnabled,
                            onCheckedChange = { viewModel.saveStudySettings(examDate, goalHours.toIntOrNull() ?: 20, it) }
                        )
                    }
                    Button(
                        onClick = { viewModel.saveStudySettings(examDate, goalHours.toIntOrNull() ?: 20, session.remindersEnabled) }
                    ) { Text("Save Preferences") }
                }
            }
        }

        item {
            Button(
                onClick = onLogout,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("student_logout_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.AutoMirrored.Outlined.Logout, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Sign Out")
            }
        }
    }

    if (showPasswordDialog) {
        var current by remember { mutableStateOf("") }
        var newPw by remember { mutableStateOf("") }
        var confirm by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPasswordDialog = false },
            title = { Text("Change Password") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(current, { current = it }, label = { Text("Current Password") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                    OutlinedTextField(newPw, { newPw = it }, label = { Text("New Password (min 6)") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                    OutlinedTextField(confirm, { confirm = it }, label = { Text("Confirm New Password") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.changePassword(current, newPw, confirm)
                    showPasswordDialog = false
                }) { Text("Update") }
            },
            dismissButton = { TextButton(onClick = { showPasswordDialog = false }) { Text("Cancel") } }
        )
    }

    if (showFullId) {
        DigitalIdFullScreenDialog(
            student = st,
            onDismiss = { showFullId = false },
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
