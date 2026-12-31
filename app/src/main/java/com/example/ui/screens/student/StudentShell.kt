package com.example.ui.screens.student

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.StudentPhotoAvatar
import com.example.ui.components.StudyProBrandMark
import com.example.ui.viewmodel.StudentViewModel
import kotlinx.coroutines.launch

enum class StudentSection(val title: String, val shortLabel: String, val icon: ImageVector) {
    DASHBOARD("Dashboard", "Home", Icons.Outlined.Dashboard),
    SUBJECTS("My Subjects", "Subjects", Icons.Outlined.MenuBook),
    AI_TEACHERS("AI Teachers", "Tutors", Icons.Outlined.AutoAwesome),
    TIMETABLE("Study Timetable", "Schedule", Icons.Outlined.CalendarMonth),
    EXAMINATIONS("Examinations", "Exams", Icons.Outlined.Assignment),
    RESULTS("Results", "Results", Icons.Outlined.Grade),
    SYLLABUSES("Download Syllabuses", "Syllabus", Icons.Outlined.Download),
    NOTEBOOK("Digital Notebook", "Notes", Icons.Outlined.EditNote),
    REPORTS("Academic Reports", "Reports", Icons.Outlined.Analytics),
    PROFILE("My Profile", "Profile", Icons.Outlined.Badge)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentPortalShell(
    viewModel: StudentViewModel,
    onLogout: () -> Unit
) {
    val student by viewModel.student.collectAsStateWithLifecycle()
    val toast by viewModel.toast.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    var currentSection by remember { mutableStateOf(StudentSection.DASHBOARD) }
    var targetSubject by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(toast) {
        toast?.let {
            snackbarHostState.showSnackbar(it.text)
            viewModel.clearToast()
        }
    }

    BackHandler(enabled = currentSection != StudentSection.DASHBOARD) {
        currentSection = StudentSection.DASHBOARD
    }

    val primaryTabs = listOf(
        StudentSection.DASHBOARD,
        StudentSection.SUBJECTS,
        StudentSection.AI_TEACHERS,
        StudentSection.EXAMINATIONS,
        StudentSection.PROFILE
    )

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.width(290.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 16.dp)
                ) {
                    Box(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                        StudyProBrandMark(size = 42.dp)
                    }
                    student?.let { st ->
                        Row(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StudentPhotoAvatar(st.photoPath, st.fullName, size = 40.dp)
                            Column {
                                Text(st.fullName, style = MaterialTheme.typography.titleSmall)
                                Text(st.studentCode, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    StudentSection.entries.forEach { section ->
                        NavigationDrawerItem(
                            icon = { Icon(section.icon, contentDescription = null) },
                            label = { Text(section.title) },
                            selected = currentSection == section,
                            onClick = {
                                currentSection = section
                                scope.launch { drawerState.close() }
                            },
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                    }
                }
            }
        }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 700.dp
            Row(modifier = Modifier.fillMaxSize()) {
                if (isWide) {
                    NavigationRail(
                        header = {
                            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                Icon(Icons.Outlined.Menu, "Open all sections")
                            }
                        }
                    ) {
                        primaryTabs.forEach { sec ->
                            NavigationRailItem(
                                selected = currentSection == sec,
                                onClick = { currentSection = sec },
                                icon = { Icon(sec.icon, sec.title) },
                                label = { Text(sec.shortLabel) }
                            )
                        }
                    }
                }
                Scaffold(
                    modifier = Modifier.weight(1f),
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets.safeDrawing,
                    topBar = {
                        TopAppBar(
                            title = { Text(currentSection.title, style = MaterialTheme.typography.titleMedium) },
                            navigationIcon = {
                                IconButton(
                                    onClick = { scope.launch { drawerState.open() } },
                                    modifier = Modifier.testTag("open_student_drawer_button")
                                ) {
                                    Icon(Icons.Outlined.Menu, contentDescription = "Open navigation menu")
                                }
                            },
                            actions = {
                                IconButton(onClick = { currentSection = StudentSection.SYLLABUSES }) {
                                    Icon(Icons.Outlined.Download, contentDescription = "Download syllabuses")
                                }
                                IconButton(onClick = { currentSection = StudentSection.PROFILE }) {
                                    student?.let {
                                        StudentPhotoAvatar(it.photoPath, it.fullName, size = 30.dp)
                                    } ?: Icon(Icons.Outlined.Person, "Profile")
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
                        )
                    },
                    bottomBar = {
                        if (!isWide) {
                            NavigationBar(windowInsets = WindowInsets.navigationBars) {
                                primaryTabs.forEach { sec ->
                                    NavigationBarItem(
                                        selected = currentSection == sec,
                                        onClick = { currentSection = sec },
                                        icon = { Icon(sec.icon, contentDescription = sec.title) },
                                        label = { Text(sec.shortLabel) }
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                        when (currentSection) {
                            StudentSection.DASHBOARD -> DashboardScreen(
                                viewModel = viewModel,
                                onNavigateSection = { currentSection = it },
                                onOpenSubject = { subj ->
                                    targetSubject = subj
                                    currentSection = StudentSection.SUBJECTS
                                },
                                onOpenAiTeacher = { subj ->
                                    targetSubject = subj
                                    currentSection = StudentSection.AI_TEACHERS
                                }
                            )
                            StudentSection.SUBJECTS -> SubjectsScreen(
                                viewModel = viewModel,
                                initialSubjectName = targetSubject,
                                onClearInitialSubject = { targetSubject = null },
                                onOpenAiTeacher = { subj ->
                                    targetSubject = subj
                                    currentSection = StudentSection.AI_TEACHERS
                                },
                                onOpenExamForSubject = { currentSection = StudentSection.EXAMINATIONS }
                            )
                            StudentSection.AI_TEACHERS -> AiTeachersScreen(
                                viewModel = viewModel,
                                initialSubjectName = targetSubject
                            )
                            StudentSection.TIMETABLE -> TimetableScreen(viewModel)
                            StudentSection.EXAMINATIONS -> ExamsScreen(viewModel)
                            StudentSection.RESULTS -> ResultsScreen(viewModel)
                            StudentSection.SYLLABUSES -> SyllabusLibraryScreen(viewModel)
                            StudentSection.NOTEBOOK -> NotebookAndToolsScreen(viewModel)
                            StudentSection.REPORTS -> AcademicReportsScreen(viewModel)
                            StudentSection.PROFILE -> ProfileScreen(viewModel, onLogout)
                        }
                    }
                }
            }
        }
    }
}
