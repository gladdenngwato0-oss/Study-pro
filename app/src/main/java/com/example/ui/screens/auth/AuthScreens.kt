package com.example.ui.screens.auth

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.SubjectEntity
import com.example.ui.components.AiPreviewNoticeBanner
import com.example.ui.components.StudyProBrandMark
import com.example.ui.theme.GoldAccent
import com.example.ui.viewmodel.AuthViewModel
import kotlinx.coroutines.launch

private enum class AuthRoute { LANDING, STUDENT_LOGIN, STUDENT_REGISTER, PASSWORD_RECOVERY, ADMIN_VAULT }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthPortalHost(
    viewModel: AuthViewModel,
    darkMode: Boolean,
    onToggleDarkMode: (Boolean) -> Unit
) {
    val subjects by viewModel.allSubjects.collectAsStateWithLifecycle()
    val hasAdmin by viewModel.hasAdmin.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()

    var route by remember { mutableStateOf(AuthRoute.LANDING) }

    BackHandler(enabled = route != AuthRoute.LANDING) {
        viewModel.clearFeedback()
        route = AuthRoute.LANDING
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (route) {
                AuthRoute.LANDING -> LandingScreen(
                    darkMode = darkMode,
                    onToggleDarkMode = onToggleDarkMode,
                    onStudentLogin = { viewModel.clearFeedback(); route = AuthRoute.STUDENT_LOGIN },
                    onStudentRegister = { viewModel.clearFeedback(); route = AuthRoute.STUDENT_REGISTER },
                    onAdminVault = {
                        viewModel.clearFeedback()
                        viewModel.refreshAdminStatus()
                        route = AuthRoute.ADMIN_VAULT
                    }
                )
                AuthRoute.STUDENT_LOGIN -> StudentLoginScreen(
                    isBusy = isBusy,
                    feedbackText = feedback?.text,
                    feedbackError = feedback?.isError == true,
                    onBack = { viewModel.clearFeedback(); route = AuthRoute.LANDING },
                    onLogin = { u, p -> viewModel.loginStudent(u, p) },
                    onRegisterLink = { viewModel.clearFeedback(); route = AuthRoute.STUDENT_REGISTER },
                    onForgotLink = { viewModel.clearFeedback(); route = AuthRoute.PASSWORD_RECOVERY }
                )
                AuthRoute.STUDENT_REGISTER -> StudentRegisterScreen(
                    allSubjects = subjects,
                    isBusy = isBusy,
                    feedbackText = feedback?.text,
                    feedbackError = feedback?.isError == true,
                    onBack = { viewModel.clearFeedback(); route = AuthRoute.LANDING },
                    onSubmit = { full, user, pw, confirm, level, form, school, picked, photo, q, a ->
                        viewModel.registerStudent(
                            full, user, pw, confirm, level, form, school, picked, photo, q, a
                        )
                    }
                )
                AuthRoute.PASSWORD_RECOVERY -> PasswordRecoveryScreen(
                    isBusy = isBusy,
                    feedbackText = feedback?.text,
                    feedbackError = feedback?.isError == true,
                    onBack = { viewModel.clearFeedback(); route = AuthRoute.STUDENT_LOGIN },
                    onLookupQuestion = { viewModel.findRecoveryQuestion(it) },
                    onRecover = { u, ans, newPw ->
                        viewModel.recoverPassword(u, ans, newPw) {
                            route = AuthRoute.STUDENT_LOGIN
                        }
                    }
                )
                AuthRoute.ADMIN_VAULT -> AdminVaultLoginScreen(
                    hasAdmin = hasAdmin,
                    isBusy = isBusy,
                    feedbackText = feedback?.text,
                    feedbackError = feedback?.isError == true,
                    onBack = { viewModel.clearFeedback(); route = AuthRoute.LANDING },
                    onInitializeOwner = { name, user, pw, confirm ->
                        viewModel.initializeAdminVault(name, user, pw, confirm)
                    },
                    onLoginAdmin = { user, pw -> viewModel.loginAdmin(user, pw) }
                )
            }
        }
    }
}

@Composable
private fun LandingScreen(
    darkMode: Boolean,
    onToggleDarkMode: (Boolean) -> Unit,
    onStudentLogin: () -> Unit,
    onStudentRegister: () -> Unit,
    onAdminVault: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 600.dp)
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StudyProBrandMark(size = 44.dp)
                IconButton(
                    onClick = { onToggleDarkMode(!darkMode) },
                    modifier = Modifier.testTag("toggle_theme_button")
                ) {
                    Icon(
                        if (darkMode) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                        contentDescription = "Toggle theme"
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.4f))
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(235.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_auth_welcome),
                        contentDescription = "Zimbabwean students studying together",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color(0xCC0D3B2E))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = GoldAccent
                        ) {
                            Text(
                                "O LEVEL & A LEVEL • ZIMSEC",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF1F1600),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            "Your Personal Digital Academy",
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color.White
                        )
                        Text(
                            "Subject tutors, tailored timetables, weekly exams, handwritten script submissions & digital IDs.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFE7F0EC)
                        )
                    }
                }
            }
        }

        item {
            AiPreviewNoticeBanner(compact = true)
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = onStudentRegister,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("open_student_register_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Register as a Student (Instant Access)")
                }

                OutlinedButton(
                    onClick = onStudentLogin,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("open_student_login_button"),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Icon(Icons.Outlined.Login, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Student Sign In")
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FeaturePillCard(Icons.Outlined.School, "12+ AI Tutors", "Eng • Shona • Ndebele", Modifier.weight(1f))
                FeaturePillCard(Icons.Outlined.MenuBook, "ZIMSEC Library", "Forms 1–6 Refs", Modifier.weight(1f))
                FeaturePillCard(Icons.Outlined.AssignmentTurnedIn, "Photo Marking", "Paper to Report", Modifier.weight(1f))
            }
        }

        item {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(4.dp))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onAdminVault)
                    .testTag("open_admin_vault_button"),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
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
                        Icon(
                            Icons.Outlined.AdminPanelSettings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Private Administrator Vault", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Separate owner portal • Restricted access",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.Outlined.ChevronRight, contentDescription = null)
                }
            }
        }
    }
}

@Composable
private fun FeaturePillCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            Text(title, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun FeedbackBanner(text: String?, isError: Boolean) {
    AnimatedVisibility(visible = !text.isNullOrBlank()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    if (isError) Icons.Outlined.ErrorOutline else Icons.Outlined.CheckCircleOutline,
                    contentDescription = null,
                    tint = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = text.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}

@Composable
private fun StudentLoginScreen(
    isBusy: Boolean,
    feedbackText: String?,
    feedbackError: Boolean,
    onBack: () -> Unit,
    onLogin: (String, String) -> Unit,
    onRegisterLink: () -> Unit,
    onForgotLink: () -> Unit
) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPw by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        contentPadding = PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
            }
            Text("Student Sign In", style = MaterialTheme.typography.displayMedium)
            Text(
                "Return to your personal subjects, AI teachers, timetable, and exam reports.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item { FeedbackBanner(feedbackText, feedbackError) }
        item {
            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("Username") },
                leadingIcon = { Icon(Icons.Outlined.AlternateEmail, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("login_username_input"),
                shape = RoundedCornerShape(14.dp)
            )
        }
        item {
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password") },
                leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                trailingIcon = {
                    IconButton(onClick = { showPw = !showPw }) {
                        Icon(if (showPw) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, "Toggle password")
                    }
                },
                visualTransformation = if (showPw) VisualTransformation.None else PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("login_password_input"),
                shape = RoundedCornerShape(14.dp)
            )
        }
        item {
            Button(
                onClick = { onLogin(username, password) },
                enabled = !isBusy && username.isNotBlank() && password.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("login_submit_button"),
                shape = RoundedCornerShape(16.dp)
            ) {
                if (isBusy) CircularProgressIndicator(Modifier.size(22.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                else Text("Sign In to Dashboard")
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = onForgotLink) { Text("Forgot Password?") }
                TextButton(onClick = onRegisterLink) { Text("Create Account") }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudentRegisterScreen(
    allSubjects: List<SubjectEntity>,
    isBusy: Boolean,
    feedbackText: String?,
    feedbackError: Boolean,
    onBack: () -> Unit,
    onSubmit: (
        fullName: String,
        username: String,
        password: String,
        confirmPassword: String,
        level: String,
        formClass: String,
        schoolName: String,
        selectedSubjects: List<String>,
        photoUri: Uri?,
        recoveryQuestion: String,
        recoveryAnswer: String
    ) -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var level by remember { mutableStateOf("O Level") }
    var formClass by remember { mutableStateOf("Form 4") }
    var schoolName by remember { mutableStateOf("") }
    var selectedSubjects by remember { mutableStateOf(setOf("Mathematics", "English Language")) }
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    var recoveryQuestion by remember { mutableStateOf("What is the name of your primary school?") }
    var recoveryAnswer by remember { mutableStateOf("") }

    val formOptions = if (level == "O Level")
        listOf("Form 1", "Form 2", "Form 3", "Form 4")
    else
        listOf("Lower Sixth", "Upper Sixth")

    val levelSubjects = remember(allSubjects, level) {
        allSubjects.filter { it.level == level }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) photoUri = uri }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        contentPadding = PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
            }
            Text("Student Registration", style = MaterialTheme.typography.displayMedium)
            Text(
                "Instant independent enrollment — no administrator approval needed. Your Digital ID card is generated immediately.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item { FeedbackBanner(feedbackText, feedbackError) }

        // Mandatory Profile Photograph Picker
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                    .testTag("register_photo_picker"),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.5.dp, if (photoUri == null) GoldAccent else MaterialTheme.colorScheme.primary)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .border(1.5.dp, GoldAccent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (photoUri != null) {
                            AsyncImage(
                                model = photoUri,
                                contentDescription = "Selected student photograph",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Icon(Icons.Outlined.AddAPhoto, contentDescription = "Upload photo", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (photoUri == null) "Upload Profile Photograph *" else "Profile Photograph Ready",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            "Required for your official Study Pro Digital Student ID Card. Tap to choose a photo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it },
                label = { Text("Full Name *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("register_fullname_input"),
                shape = RoundedCornerShape(14.dp)
            )
        }
        item {
            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("Username *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("register_username_input"),
                shape = RoundedCornerShape(14.dp)
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password *") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("register_password_input"),
                    shape = RoundedCornerShape(14.dp)
                )
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = { Text("Confirm *") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("register_confirm_input"),
                    shape = RoundedCornerShape(14.dp)
                )
            }
        }

        // Level & Form selector
        item {
            Text("Education Level", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf("O Level", "A Level").forEach { option ->
                    FilterChip(
                        selected = level == option,
                        onClick = {
                            level = option
                            formClass = if (option == "O Level") "Form 4" else "Lower Sixth"
                            selectedSubjects = allSubjects.filter { it.level == option }.take(2).map { it.name }.toSet()
                        },
                        label = { Text(option) },
                        leadingIcon = if (level == option) {
                            { Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("Form / Class", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                formOptions.forEach { f ->
                    FilterChip(
                        selected = formClass == f,
                        onClick = { formClass = f },
                        label = { Text(f) }
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = schoolName,
                onValueChange = { schoolName = it },
                label = { Text("School Name (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
        }

        // Subject Multi-Select
        item {
            Text(
                "Select Subjects (${selectedSubjects.size} chosen)",
                style = MaterialTheme.typography.labelLarge
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                levelSubjects.forEach { subj ->
                    val chosen = subj.name in selectedSubjects
                    FilterChip(
                        selected = chosen,
                        onClick = {
                            selectedSubjects = if (chosen) selectedSubjects - subj.name else selectedSubjects + subj.name
                        },
                        label = { Text("${subj.name} (${subj.syllabusCode})") }
                    )
                }
            }
        }

        // Password Recovery
        item {
            OutlinedTextField(
                value = recoveryQuestion,
                onValueChange = { recoveryQuestion = it },
                label = { Text("Password Recovery Question") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = recoveryAnswer,
                onValueChange = { recoveryAnswer = it },
                label = { Text("Recovery Answer *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
        }

        item {
            Button(
                onClick = {
                    onSubmit(
                        fullName, username, password, confirmPassword, level, formClass,
                        schoolName, selectedSubjects.toList(), photoUri, recoveryQuestion, recoveryAnswer
                    )
                },
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("register_submit_button"),
                shape = RoundedCornerShape(16.dp)
            ) {
                if (isBusy) CircularProgressIndicator(Modifier.size(22.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                else Text("Create Account & Generate Digital ID")
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun PasswordRecoveryScreen(
    isBusy: Boolean,
    feedbackText: String?,
    feedbackError: Boolean,
    onBack: () -> Unit,
    onLookupQuestion: suspend (String) -> String?,
    onRecover: (String, String, String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var username by remember { mutableStateOf("") }
    var question by remember { mutableStateOf<String?>(null) }
    var answer by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
        }
        Text("Password Recovery", style = MaterialTheme.typography.displayMedium)
        FeedbackBanner(feedbackText, feedbackError)
        OutlinedTextField(
            value = username,
            onValueChange = { username = it },
            label = { Text("Student Username") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        )
        FilledTonalButton(
            onClick = {
                scope.launch { question = onLookupQuestion(username) ?: "No account found for that username." }
            },
            enabled = username.isNotBlank()
        ) { Text("Load Security Question") }

        if (question != null) {
            Text(question!!, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            OutlinedTextField(
                value = answer,
                onValueChange = { answer = it },
                label = { Text("Your Answer") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
            OutlinedTextField(
                value = newPassword,
                onValueChange = { newPassword = it },
                label = { Text("New Password (min 6 chars)") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
            Button(
                onClick = { onRecover(username, answer, newPassword) },
                enabled = !isBusy && answer.isNotBlank() && newPassword.length >= 6,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) { Text("Reset Password") }
        }
    }
}

@Composable
private fun AdminVaultLoginScreen(
    hasAdmin: Boolean,
    isBusy: Boolean,
    feedbackText: String?,
    feedbackError: Boolean,
    onBack: () -> Unit,
    onInitializeOwner: (String, String, String, String) -> Unit,
    onLoginAdmin: (String, String) -> Unit
) {
    var displayName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        contentPadding = PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                }
                Column {
                    Text("Administrator Vault", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        if (hasAdmin) "Owner Authentication Required" else "First-Time Private Owner Setup",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Text(
                    if (hasAdmin)
                        "This portal is strictly separated from student registration. All sign-ins and actions are recorded in the Vault Security Audit Log."
                    else
                        "No hardcoded administrator password is stored in the app. Create your private platform-owner credentials now (hashed with salted PBKDF2).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
        item { FeedbackBanner(feedbackText, feedbackError) }
        if (!hasAdmin) {
            item {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Owner Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_setup_name"),
                    shape = RoundedCornerShape(14.dp)
                )
            }
        }
        item {
            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("Administrator Username") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("admin_username_input"),
                shape = RoundedCornerShape(14.dp)
            )
        }
        item {
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text(if (hasAdmin) "Vault Password" else "Vault Password (min 8 chars)") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("admin_password_input"),
                shape = RoundedCornerShape(14.dp)
            )
        }
        if (!hasAdmin) {
            item {
                OutlinedTextField(
                    value = confirm,
                    onValueChange = { confirm = it },
                    label = { Text("Confirm Vault Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_confirm_input"),
                    shape = RoundedCornerShape(14.dp)
                )
            }
        }
        item {
            Button(
                onClick = {
                    if (hasAdmin) onLoginAdmin(username, password)
                    else onInitializeOwner(displayName, username, password, confirm)
                },
                enabled = !isBusy && username.isNotBlank() && password.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("admin_submit_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
            ) {
                if (isBusy) CircularProgressIndicator(Modifier.size(22.dp), color = MaterialTheme.colorScheme.onSecondary, strokeWidth = 2.dp)
                else Text(if (hasAdmin) "Unlock Administrator Vault" else "Initialize Private Vault")
            }
        }
    }
}
