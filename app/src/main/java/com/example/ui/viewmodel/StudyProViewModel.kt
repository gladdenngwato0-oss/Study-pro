package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.CoordinatorAnalysis
import com.example.data.ai.TimetableSetupInput
import com.example.data.local.*
import com.example.data.repository.StudyProRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class AppMessage(val text: String, val isError: Boolean = false)

class AuthViewModel(private val repository: StudyProRepository) : ViewModel() {
    val session: StateFlow<UserSession> = repository.sessionManager.sessionFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSession())

    val allSubjects: StateFlow<List<SubjectEntity>> = repository.allSubjects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _hasAdmin = MutableStateFlow(false)
    val hasAdmin: StateFlow<Boolean> = _hasAdmin.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedback = MutableStateFlow<AppMessage?>(null)
    val feedback: StateFlow<AppMessage?> = _feedback.asStateFlow()

    init {
        refreshAdminStatus()
    }

    fun refreshAdminStatus() {
        viewModelScope.launch {
            _hasAdmin.value = repository.hasAdminAccount()
        }
    }

    fun clearFeedback() { _feedback.value = null }

    fun registerStudent(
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
    ) {
        if (password != confirmPassword) {
            _feedback.value = AppMessage("Passwords do not match.", isError = true)
            return
        }
        if (photoUri == null) {
            _feedback.value = AppMessage("Please upload a profile photograph to generate your digital ID card.", isError = true)
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            repository.registerStudent(
                fullName, username, password, level, formClass, schoolName,
                selectedSubjects, photoUri, recoveryQuestion, recoveryAnswer
            ).onSuccess { student ->
                _feedback.value = AppMessage("Welcome ${student.fullName}! Your Student ID is ${student.studentCode}")
            }.onFailure { e ->
                _feedback.value = AppMessage(e.message ?: "Registration failed.", isError = true)
            }
            _isBusy.value = false
        }
    }

    fun loginStudent(username: String, password: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.loginStudent(username, password)
                .onSuccess { _feedback.value = null }
                .onFailure { e -> _feedback.value = AppMessage(e.message ?: "Login failed.", isError = true) }
            _isBusy.value = false
        }
    }

    suspend fun findRecoveryQuestion(username: String): String? =
        repository.getRecoveryQuestionFor(username)

    fun recoverPassword(username: String, answer: String, newPassword: String, onDone: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.recoverStudentPassword(username, answer, newPassword)
                .onSuccess {
                    _feedback.value = AppMessage("Password updated. You can now sign in.")
                    onDone()
                }.onFailure { e ->
                    _feedback.value = AppMessage(e.message ?: "Recovery failed.", isError = true)
                }
            _isBusy.value = false
        }
    }

    fun initializeAdminVault(displayName: String, username: String, password: String, confirm: String) {
        if (password != confirm) {
            _feedback.value = AppMessage("Passwords do not match.", isError = true)
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            repository.setupInitialAdmin(displayName, username, password)
                .onSuccess {
                    _hasAdmin.value = true
                    _feedback.value = null
                }.onFailure { e ->
                    _feedback.value = AppMessage(e.message ?: "Vault initialization failed.", isError = true)
                }
            _isBusy.value = false
        }
    }

    fun loginAdmin(username: String, password: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.loginAdmin(username, password)
                .onSuccess { _feedback.value = null }
                .onFailure { e -> _feedback.value = AppMessage(e.message ?: "Vault login failed.", isError = true) }
            _isBusy.value = false
        }
    }

    fun logout() {
        viewModelScope.launch { repository.logout() }
    }

    fun toggleDarkMode(enabled: Boolean) {
        viewModelScope.launch { repository.sessionManager.updateDarkMode(enabled) }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class StudentViewModel(
    private val repository: StudyProRepository,
    val studentId: Long
) : ViewModel() {
    val isLiveAi: Boolean = repository.aiRepository.isLiveAiConnected

    val student: StateFlow<StudentEntity?> = repository.observeStudent(studentId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allSubjects: StateFlow<List<SubjectEntity>> = repository.allSubjects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val syllabuses: StateFlow<List<SyllabusEntity>> = repository.allSyllabuses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val topics: StateFlow<List<SyllabusTopicEntity>> = repository.allTopics
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val timetable: StateFlow<List<TimetableSlotEntity>> = repository.observeTimetable(studentId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lessonLogs: StateFlow<List<LessonLogEntity>> = repository.observeLessonLogs(studentId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val exams: StateFlow<List<ExamEntity>> = repository.observeExamsForStudent(studentId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allScriptPhotos: StateFlow<List<ExamScriptPhotoEntity>> = repository.allScriptPhotos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val challenges: StateFlow<List<ExamChallengeEntity>> = repository.observeChallengesForStudent(studentId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notebook: StateFlow<List<NotebookEntryEntity>> = repository.observeNotebook(studentId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val announcements: StateFlow<List<AnnouncementEntity>> = repository.announcements
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val session: StateFlow<UserSession> = repository.sessionManager.sessionFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSession())

    private val _selectedChatSubject = MutableStateFlow("")
    val selectedChatSubject: StateFlow<String> = _selectedChatSubject.asStateFlow()

    val chatMessages: StateFlow<List<AiMessageEntity>> = _selectedChatSubject
        .flatMapLatest { subj ->
            if (subj.isBlank()) flowOf(emptyList())
            else repository.observeAiMessages(studentId, subj)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _discussionSubject = MutableStateFlow("")
    val discussionMessages: StateFlow<List<DiscussionMessageEntity>> = _discussionSubject
        .flatMapLatest { subj ->
            if (subj.isBlank()) flowOf(emptyList())
            else repository.observeDiscussions(subj)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _coordinator = MutableStateFlow<CoordinatorAnalysis?>(null)
    val coordinator: StateFlow<CoordinatorAnalysis?> = _coordinator.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _toast = MutableStateFlow<AppMessage?>(null)
    val toast: StateFlow<AppMessage?> = _toast.asStateFlow()

    fun clearToast() { _toast.value = null }
    fun selectChatSubject(name: String) { _selectedChatSubject.value = name }
    fun selectDiscussionSubject(name: String) { _discussionSubject.value = name }

    fun refreshCoordinator() {
        val st = student.value ?: return
        viewModelScope.launch {
            val missed = timetable.value.count { it.isMissed }
            _coordinator.value = repository.analyzeAcademicCycle(st, exams.value, missed)
        }
    }

    fun sendChat(subject: SubjectEntity, language: String, message: String) {
        val st = student.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val syl = syllabuses.value.firstOrNull { it.subjectName == subject.name && it.level == st.level }
            val subjTopics = topics.value.filter { it.syllabusId == syl?.id }
            val recentExam = exams.value.firstOrNull { it.subjectName == subject.name && it.status == "MARKED" }
            repository.sendAiTeacherMessage(st, subject, language, message, subjTopics, recentExam)
                .onFailure { _toast.value = AppMessage(it.message ?: "Could not send message", true) }
            _isBusy.value = false
        }
    }

    fun toggleTopic(topic: SyllabusTopicEntity, subject: SubjectEntity, completed: Boolean) {
        val st = student.value ?: return
        viewModelScope.launch {
            val mastery = if (completed) 85 else 20
            repository.markTopicProgress(topic.id, completed, mastery, st, subject)
            _toast.value = AppMessage(if (completed) "Topic marked complete" else "Topic reopened")
        }
    }

    fun generateTimetable(input: TimetableSetupInput, onSuccess: () -> Unit = {}) {
        val st = student.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            repository.generateTimetable(st, input)
                .onSuccess { count ->
                    _toast.value = AppMessage("Personalised timetable generated ($count sessions).")
                    onSuccess()
                }
                .onFailure { _toast.value = AppMessage(it.message ?: "Timetable failed", true) }
            _isBusy.value = false
        }
    }

    fun toggleSlotDone(slot: TimetableSlotEntity) {
        viewModelScope.launch { repository.toggleTimetableComplete(slot) }
    }

    fun reportMissedSlot(slot: TimetableSlotEntity) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.reportMissedLesson(slot)
                .onSuccess { res ->
                    _toast.value = AppMessage("Rescheduled to ${res.dayOfWeek} ${res.startTime}–${res.endTime} without conflict.")
                }
                .onFailure { _toast.value = AppMessage(it.message ?: "Rescheduling failed", true) }
            _isBusy.value = false
        }
    }

    fun createExam(subject: SubjectEntity, examType: String) {
        val st = student.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            repository.createExam(st, subject, examType)
                .onSuccess { _toast.value = AppMessage("Created ${it.examType} exam for ${subject.name}.") }
                .onFailure { _toast.value = AppMessage(it.message ?: "Exam generation failed", true) }
            _isBusy.value = false
        }
    }

    fun submitExamPhotos(exam: ExamEntity, uris: List<Uri>, onDone: (ExamEntity) -> Unit = {}) {
        val st = student.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            repository.submitAndMarkExamPhotos(st, exam, uris)
                .onSuccess { marked ->
                    refreshCoordinator()
                    _toast.value = AppMessage("Preview marking complete: ${marked.percentage}% (${marked.grade})")
                    onDone(marked)
                }
                .onFailure { _toast.value = AppMessage(it.message ?: "Upload failed", true) }
            _isBusy.value = false
        }
    }

    fun challengeMark(exam: ExamEntity, reason: String) {
        val st = student.value ?: return
        viewModelScope.launch {
            repository.challengeExamMark(exam, st, reason)
                .onSuccess { _toast.value = AppMessage("Marking challenge submitted to Administrator Vault.") }
                .onFailure { _toast.value = AppMessage(it.message ?: "Challenge failed", true) }
        }
    }

    fun addNote(subjectName: String, title: String, content: String, type: String) {
        viewModelScope.launch {
            repository.addNotebookEntry(studentId, subjectName, title, content, type)
                .onSuccess { _toast.value = AppMessage("Saved to Digital Notebook.") }
                .onFailure { _toast.value = AppMessage(it.message ?: "Could not save", true) }
        }
    }

    fun generateFlashcard(subjectName: String, topic: String) {
        val st = student.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            repository.generateAndSaveFlashcard(st, subjectName, topic)
                .onSuccess { _toast.value = AppMessage("Sample AI flashcard added.") }
                .onFailure { _toast.value = AppMessage(it.message ?: "Failed", true) }
            _isBusy.value = false
        }
    }

    fun toggleNoteDone(entry: NotebookEntryEntity) {
        viewModelScope.launch { repository.toggleNotebookDone(entry) }
    }

    fun deleteNote(id: Long) {
        viewModelScope.launch { repository.deleteNotebookEntry(id) }
    }

    fun postDiscussion(subjectName: String, message: String) {
        val st = student.value ?: return
        viewModelScope.launch {
            repository.postDiscussion(subjectName, st.fullName, "Student", message)
        }
    }

    fun updatePhoto(uri: Uri) {
        viewModelScope.launch {
            repository.updateStudentPhoto(studentId, uri)
                .onSuccess { _toast.value = AppMessage("Profile photograph updated on Digital ID.") }
                .onFailure { _toast.value = AppMessage(it.message ?: "Photo update failed", true) }
        }
    }

    fun changePassword(current: String, newPw: String, confirm: String) {
        if (newPw != confirm) {
            _toast.value = AppMessage("New passwords do not match.", true)
            return
        }
        viewModelScope.launch {
            repository.changeStudentPassword(studentId, current, newPw)
                .onSuccess { _toast.value = AppMessage("Password changed successfully.") }
                .onFailure { _toast.value = AppMessage(it.message ?: "Failed", true) }
        }
    }

    fun setLanguage(language: String) {
        viewModelScope.launch { repository.sessionManager.updateLanguage(language) }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { repository.sessionManager.updateDarkMode(enabled) }
    }

    fun saveStudySettings(examDate: String, weeklyGoalHours: Int, reminders: Boolean) {
        viewModelScope.launch {
            repository.sessionManager.updateStudySettings(examDate, weeklyGoalHours, reminders)
            _toast.value = AppMessage("Study goals & countdown saved.")
        }
    }
}

class AdminViewModel(
    private val repository: StudyProRepository,
    val adminId: Long
) : ViewModel() {
    val admin: StateFlow<AdminEntity?> = repository.observeAdmin(adminId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val students: StateFlow<List<StudentEntity>> = repository.allStudents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val subjects: StateFlow<List<SubjectEntity>> = repository.allSubjects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val syllabuses: StateFlow<List<SyllabusEntity>> = repository.allSyllabuses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val exams: StateFlow<List<ExamEntity>> = repository.allExams
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val scriptPhotos: StateFlow<List<ExamScriptPhotoEntity>> = repository.allScriptPhotos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val challenges: StateFlow<List<ExamChallengeEntity>> = repository.allChallenges
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val announcements: StateFlow<List<AnnouncementEntity>> = repository.announcements
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activityLogs: StateFlow<List<ActivityLogEntity>> = repository.activityLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _toast = MutableStateFlow<AppMessage?>(null)
    val toast: StateFlow<AppMessage?> = _toast.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    fun clearToast() { _toast.value = null }

    fun toggleStudentStatus(student: StudentEntity) {
        val adminName = admin.value?.username ?: "owner"
        val next = if (student.status == "ACTIVE") "SUSPENDED" else "ACTIVE"
        viewModelScope.launch {
            repository.setStudentStatus(adminName, student, next)
            _toast.value = AppMessage("${student.fullName} set to $next.")
        }
    }

    fun sendAnnouncement(title: String, message: String, scope: String) {
        val adminName = admin.value?.displayName ?: "Academic Office"
        viewModelScope.launch {
            repository.sendAnnouncement(adminName, title, message, scope)
                .onSuccess { _toast.value = AppMessage("Announcement sent to $scope.") }
                .onFailure { _toast.value = AppMessage(it.message ?: "Failed", true) }
        }
    }

    fun uploadSyllabusPdf(
        subjectName: String,
        level: String,
        code: String,
        versionPeriod: String,
        sourceType: String,
        pdfUri: Uri
    ) {
        val adminName = admin.value?.username ?: "owner"
        viewModelScope.launch {
            _isBusy.value = true
            repository.uploadSyllabusPdf(adminName, subjectName, level, code, versionPeriod, sourceType, pdfUri)
                .onSuccess { _toast.value = AppMessage("Syllabus PDF uploaded & preview topics extracted.") }
                .onFailure { _toast.value = AppMessage(it.message ?: "PDF upload failed", true) }
            _isBusy.value = false
        }
    }

    fun resolveChallenge(challenge: ExamChallengeEntity, response: String) {
        val adminName = admin.value?.username ?: "owner"
        viewModelScope.launch {
            repository.resolveChallenge(adminName, challenge, response)
            _toast.value = AppMessage("Marking challenge marked reviewed.")
        }
    }
}
