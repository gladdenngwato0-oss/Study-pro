package com.example.data.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.ai.AiRepository
import com.example.data.ai.CoordinatorAnalysis
import com.example.data.ai.TimetableSetupInput
import com.example.data.local.*
import com.example.data.security.SecurityUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class StudyProRepository(
    private val context: Context,
    private val dao: StudyProDao,
    val aiRepository: AiRepository,
    val sessionManager: SessionManager
) {
    // Streams
    val allStudents: Flow<List<StudentEntity>> = dao.observeAllStudents()
    val allSubjects: Flow<List<SubjectEntity>> = dao.observeAllSubjects()
    val allSyllabuses: Flow<List<SyllabusEntity>> = dao.observeAllSyllabuses()
    val allTopics: Flow<List<SyllabusTopicEntity>> = dao.observeAllTopics()
    val allExams: Flow<List<ExamEntity>> = dao.observeAllExams()
    val allScriptPhotos: Flow<List<ExamScriptPhotoEntity>> = dao.observeAllScriptPhotos()
    val allChallenges: Flow<List<ExamChallengeEntity>> = dao.observeAllChallenges()
    val announcements: Flow<List<AnnouncementEntity>> = dao.observeAnnouncements()
    val activityLogs: Flow<List<ActivityLogEntity>> = dao.observeActivityLogs()

    fun observeStudent(id: Long): Flow<StudentEntity?> = dao.observeStudentById(id)
    fun observeAdmin(id: Long): Flow<AdminEntity?> = dao.observeAdminById(id)
    fun observeTimetable(studentId: Long): Flow<List<TimetableSlotEntity>> = dao.observeTimetable(studentId)
    fun observeLessonLogs(studentId: Long): Flow<List<LessonLogEntity>> = dao.observeLessonLogs(studentId)
    fun observeAiMessages(studentId: Long, subjectName: String): Flow<List<AiMessageEntity>> =
        dao.observeAiMessages(studentId, subjectName)
    fun observeExamsForStudent(studentId: Long): Flow<List<ExamEntity>> =
        dao.observeExamsForStudent(studentId)
    fun observeScriptPhotos(examId: Long): Flow<List<ExamScriptPhotoEntity>> =
        dao.observeScriptPhotosForExam(examId)
    fun observeChallengesForStudent(studentId: Long): Flow<List<ExamChallengeEntity>> =
        dao.observeChallengesForStudent(studentId)
    fun observeNotebook(studentId: Long): Flow<List<NotebookEntryEntity>> =
        dao.observeNotebookEntries(studentId)
    fun observeDiscussions(subjectName: String): Flow<List<DiscussionMessageEntity>> =
        dao.observeDiscussions(subjectName)

    suspend fun seedIfNeeded() = withContext(Dispatchers.IO) {
        DatabaseSeeder.seedIfEmpty(dao)
    }

    suspend fun hasAdminAccount(): Boolean = withContext(Dispatchers.IO) {
        dao.countAdmins() > 0L
    }

    // File helpers (Zero-permission internal storage copies)
    suspend fun copyUriToInternalFile(uri: Uri, folder: String, defaultExt: String): Pair<String, String> =
        withContext(Dispatchers.IO) {
            val dir = File(context.filesDir, folder)
            if (!dir.exists()) dir.mkdirs()
            val displayName = resolveDisplayName(uri) ?: "file_${UUID.randomUUID()}.$defaultExt"
            val ext = displayName.substringAfterLast('.', defaultExt).take(6)
            val target = File(dir, "${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.$ext")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(target).use { output -> input.copyTo(output) }
            } ?: error("Unable to read selected file.")
            target.absolutePath to displayName
        }

    private fun resolveDisplayName(uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
        }
    }.getOrNull()

    // Student Auth & Registration
    suspend fun registerStudent(
        fullName: String,
        username: String,
        password: String,
        level: String,
        formClass: String,
        schoolName: String,
        selectedSubjects: List<String>,
        photoUri: Uri,
        recoveryQuestion: String,
        recoveryAnswer: String
    ): Result<StudentEntity> = runCatching {
        require(fullName.isNotBlank()) { "Full name is required." }
        require(username.trim().length >= 3) { "Username must be at least 3 characters." }
        require(password.length >= 6) { "Password must be at least 6 characters." }
        require(selectedSubjects.isNotEmpty()) { "Select at least one subject." }
        require(recoveryAnswer.isNotBlank()) { "Recovery answer is required." }

        val cleanUser = username.trim().lowercase()
        if (dao.getStudentByUsername(cleanUser) != null) {
            error("Username '$cleanUser' is already registered.")
        }

        val (photoPath, _) = copyUriToInternalFile(photoUri, "student_photos", "jpg")
        val hashed = SecurityUtils.hashPassword(password)
        val count = dao.countStudents()
        val studentCode = SecurityUtils.generateStudentId(count)

        val entity = StudentEntity(
            studentCode = studentCode,
            fullName = fullName.trim(),
            username = cleanUser,
            passwordHash = hashed.hashBase64,
            passwordSalt = hashed.saltBase64,
            level = level,
            formClass = formClass,
            schoolName = schoolName.trim(),
            subjectsCsv = selectedSubjects.joinToString("|"),
            photoPath = photoPath,
            registrationDate = SecurityUtils.todayFormatted(),
            status = "ACTIVE",
            recoveryQuestion = recoveryQuestion,
            recoveryAnswerHash = SecurityUtils.hashAnswerNormalized(recoveryAnswer)
        )
        val id = dao.insertStudent(entity)
        val saved = entity.copy(id = id)
        sessionManager.saveStudentSession(id)
        logActivity(saved.username, "STUDENT", "REGISTRATION", "Registered new $level student $studentCode")

        // Create initial weekly starter exams based on selected subjects (max 2 diagnostic checks)
        val subjectsList = dao.getSubjectsByLevel(level).filter { it.name in selectedSubjects }.take(2)
        subjectsList.forEach { subj ->
            val syl = dao.getSyllabusForSubject(subj.name, level)
            val topics = syl?.let { dao.getTopicsForSyllabus(it.id) } ?: emptyList()
            val exam = aiRepository.generateExam(saved, subj, "DIAGNOSTIC", topics)
            dao.insertExam(exam)
        }
        saved
    }

    suspend fun loginStudent(username: String, password: String): Result<StudentEntity> = runCatching {
        val clean = username.trim().lowercase()
        val student = dao.getStudentByUsername(clean) ?: error("No student account found for '$clean'.")
        if (!SecurityUtils.verifyPassword(password, student.passwordHash, student.passwordSalt)) {
            error("Incorrect password. Please try again.")
        }
        if (student.status == "SUSPENDED") {
            error("This account has been suspended by the Administrator Vault. Please contact your institution.")
        }
        sessionManager.saveStudentSession(student.id)
        logActivity(student.username, "STUDENT", "LOGIN", "Student signed in (${student.studentCode})")
        student
    }

    suspend fun recoverStudentPassword(
        username: String,
        recoveryAnswer: String,
        newPassword: String
    ): Result<Unit> = runCatching {
        require(newPassword.length >= 6) { "New password must be at least 6 characters." }
        val student = dao.getStudentByUsername(username.trim().lowercase())
            ?: error("Student account not found.")
        if (!SecurityUtils.verifyAnswer(recoveryAnswer, student.recoveryAnswerHash)) {
            error("Security recovery answer does not match.")
        }
        val hashed = SecurityUtils.hashPassword(newPassword)
        dao.updateStudentPassword(student.id, hashed.hashBase64, hashed.saltBase64)
        logActivity(student.username, "STUDENT", "PASSWORD_RESET", "Password recovered securely")
    }

    suspend fun getRecoveryQuestionFor(username: String): String? =
        dao.getStudentByUsername(username.trim().lowercase())?.recoveryQuestion

    suspend fun changeStudentPassword(studentId: Long, currentPassword: String, newPassword: String): Result<Unit> =
        runCatching {
            require(newPassword.length >= 6) { "New password must be at least 6 characters." }
            val student = dao.getStudentById(studentId) ?: error("Student not found.")
            if (!SecurityUtils.verifyPassword(currentPassword, student.passwordHash, student.passwordSalt)) {
                error("Current password is incorrect.")
            }
            val hashed = SecurityUtils.hashPassword(newPassword)
            dao.updateStudentPassword(studentId, hashed.hashBase64, hashed.saltBase64)
            logActivity(student.username, "STUDENT", "PASSWORD_CHANGE", "Student updated password")
        }

    suspend fun updateStudentPhoto(studentId: Long, photoUri: Uri): Result<String> = runCatching {
        val (path, _) = copyUriToInternalFile(photoUri, "student_photos", "jpg")
        dao.updateStudentPhoto(studentId, path)
        val student = dao.getStudentById(studentId)
        logActivity(student?.username ?: "student", "STUDENT", "PHOTO_UPDATE", "Updated profile photograph")
        path
    }

    // Admin Vault Auth
    suspend fun setupInitialAdmin(displayName: String, username: String, password: String): Result<AdminEntity> =
        runCatching {
            require(displayName.isNotBlank()) { "Owner display name is required." }
            require(username.trim().length >= 3) { "Username must be at least 3 characters." }
            require(password.length >= 8) { "Admin Vault password must be at least 8 characters." }
            if (dao.countAdmins() > 0L) error("Administrator Vault is already initialized.")

            val hashed = SecurityUtils.hashPassword(password)
            val entity = AdminEntity(
                username = username.trim().lowercase(),
                displayName = displayName.trim(),
                passwordHash = hashed.hashBase64,
                passwordSalt = hashed.saltBase64
            )
            val id = dao.insertAdmin(entity)
            sessionManager.saveAdminSession(id)
            logActivity(entity.username, "ADMIN", "VAULT_INIT", "Private Administrator Vault initialized")
            entity.copy(id = id)
        }

    suspend fun loginAdmin(username: String, password: String): Result<AdminEntity> = runCatching {
        val admin = dao.getAdminByUsername(username.trim().lowercase())
            ?: error("Administrator credentials not recognized.")
        if (!SecurityUtils.verifyPassword(password, admin.passwordHash, admin.passwordSalt)) {
            logActivity(username.trim(), "ADMIN", "LOGIN_FAILED", "Invalid Vault password attempt")
            error("Invalid administrator password.")
        }
        dao.updateAdminLastLogin(admin.id, System.currentTimeMillis())
        sessionManager.saveAdminSession(admin.id)
        logActivity(admin.username, "ADMIN", "VAULT_LOGIN", "Authenticated into Private Administrator Vault")
        admin
    }

    suspend fun logout() {
        sessionManager.clearSession()
    }

    // AI Teachers & Learning
    suspend fun sendAiTeacherMessage(
        student: StudentEntity,
        subject: SubjectEntity,
        language: String,
        message: String,
        topics: List<SyllabusTopicEntity>,
        recentExam: ExamEntity?
    ): Result<Unit> = runCatching {
        require(message.isNotBlank()) { "Enter a question or prompt." }
        dao.insertAiMessage(
            AiMessageEntity(
                studentId = student.id,
                subjectName = subject.name,
                teacherName = subject.teacherName,
                role = "user",
                language = language,
                content = message.trim(),
                isPreview = false
            )
        )
        val completed = topics.filter { it.isCompleted }
        val reply = aiRepository.teachMessage(student, subject, language, message.trim(), completed, recentExam)
        dao.insertAiMessage(
            AiMessageEntity(
                studentId = student.id,
                subjectName = subject.name,
                teacherName = subject.teacherName,
                role = "assistant",
                language = language,
                content = reply,
                isPreview = !aiRepository.isLiveAiConnected
            )
        )
        dao.insertLessonLog(
            LessonLogEntity(
                studentId = student.id,
                subjectName = subject.name,
                topicTitle = message.trim().take(48),
                teacherName = subject.teacherName,
                durationMinutes = 15,
                summary = "Q&A session in $language"
            )
        )
    }

    suspend fun markTopicProgress(topicId: Long, completed: Boolean, mastery: Int, student: StudentEntity, subject: SubjectEntity) {
        dao.updateTopicProgress(topicId, completed, mastery.coerceIn(0, 100))
        if (completed) {
            dao.insertLessonLog(
                LessonLogEntity(
                    studentId = student.id,
                    subjectName = subject.name,
                    topicTitle = "Topic marked completed",
                    teacherName = subject.teacherName,
                    durationMinutes = 40,
                    summary = "Mastery recorded at $mastery%"
                )
            )
        }
    }

    // Timetable
    suspend fun generateTimetable(student: StudentEntity, input: TimetableSetupInput): Result<Int> = runCatching {
        val slots = aiRepository.generateTimetable(student, input)
        dao.clearTimetable(student.id)
        dao.insertTimetableSlots(slots)
        logActivity(student.username, "STUDENT", "TIMETABLE_GEN", "Generated ${slots.size} weekly slots")
        slots.size
    }

    suspend fun toggleTimetableComplete(slot: TimetableSlotEntity) {
        dao.updateTimetableSlot(slot.copy(isCompleted = !slot.isCompleted, isMissed = false))
    }

    suspend fun reportMissedLesson(slot: TimetableSlotEntity): Result<TimetableSlotEntity> = runCatching {
        dao.updateTimetableSlot(slot.copy(isMissed = true, isCompleted = false))
        val existing = dao.getTimetable(slot.studentId)
        val rescheduled = aiRepository.rescheduleMissedSlot(slot, existing)
        val newId = dao.insertTimetableSlot(rescheduled)
        rescheduled.copy(id = newId)
    }

    // Exams & Photo Marking
    suspend fun createExam(student: StudentEntity, subject: SubjectEntity, examType: String): Result<ExamEntity> =
        runCatching {
            val syl = dao.getSyllabusForSubject(subject.name, student.level)
            val topics = syl?.let { dao.getTopicsForSyllabus(it.id) } ?: emptyList()
            val exam = aiRepository.generateExam(student, subject, examType, topics)
            val id = dao.insertExam(exam)
            logActivity(student.username, "STUDENT", "EXAM_CREATED", "Generated ${exam.examType} exam for ${subject.name}")
            exam.copy(id = id)
        }

    suspend fun submitAndMarkExamPhotos(
        student: StudentEntity,
        exam: ExamEntity,
        photoUris: List<Uri>
    ): Result<ExamEntity> = runCatching {
        require(photoUris.isNotEmpty()) { "Select at least one answer sheet photograph." }
        photoUris.forEach { uri ->
            val (path, _) = copyUriToInternalFile(uri, "exam_scripts", "jpg")
            dao.insertScriptPhoto(
                ExamScriptPhotoEntity(
                    examId = exam.id,
                    studentId = student.id,
                    filePath = path
                )
            )
        }
        val marked = aiRepository.markExamPhotos(student, exam, photoUris.size)
        val updated = exam.copy(
            status = "MARKED",
            scoreObtained = marked.scoreObtained,
            percentage = marked.percentage,
            grade = marked.grade,
            teacherComment = marked.teacherComment,
            correctSummary = marked.correctSummary,
            incorrectSummary = marked.incorrectSummary,
            unansweredSummary = marked.unansweredSummary,
            weakTopics = marked.weakTopics,
            strongTopics = marked.strongTopics
        )
        dao.updateExam(updated)
        logActivity(
            student.username,
            "STUDENT",
            "SCRIPT_SUBMITTED",
            "Uploaded ${photoUris.size} photo(s) for ${exam.subjectName} exam #${exam.id}"
        )
        updated
    }

    suspend fun challengeExamMark(exam: ExamEntity, student: StudentEntity, reason: String): Result<Unit> = runCatching {
        require(reason.isNotBlank()) { "Please describe why you are challenging this mark." }
        dao.insertChallenge(
            ExamChallengeEntity(
                examId = exam.id,
                studentId = student.id,
                reason = reason.trim()
            )
        )
        logActivity(student.username, "STUDENT", "MARK_CHALLENGE", "Challenged mark for exam #${exam.id} (${exam.subjectName})")
    }

    suspend fun analyzeAcademicCycle(
        student: StudentEntity,
        exams: List<ExamEntity>,
        missedCount: Int
    ): CoordinatorAnalysis = aiRepository.coordinateAcademicCycle(student, exams, missedCount)

    // Notebook & Study Tools
    suspend fun addNotebookEntry(
        studentId: Long,
        subjectName: String,
        title: String,
        content: String,
        entryType: String
    ): Result<Unit> = runCatching {
        require(title.isNotBlank()) { "Title is required." }
        dao.insertNotebookEntry(
            NotebookEntryEntity(
                studentId = studentId,
                subjectName = subjectName,
                title = title.trim(),
                content = content.trim(),
                entryType = entryType
            )
        )
    }

    suspend fun generateAndSaveFlashcard(student: StudentEntity, subjectName: String, topic: String): Result<Unit> =
        runCatching {
            val (q, a) = aiRepository.generateFlashcardText(subjectName, topic.ifBlank { "Key concepts" }, student.level)
            dao.insertNotebookEntry(
                NotebookEntryEntity(
                    studentId = student.id,
                    subjectName = subjectName,
                    title = q,
                    content = a,
                    entryType = "FLASHCARD"
                )
            )
        }

    suspend fun toggleNotebookDone(entry: NotebookEntryEntity) {
        dao.updateNotebookEntry(entry.copy(isDone = !entry.isDone, updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteNotebookEntry(id: Long) {
        dao.deleteNotebookEntry(id)
    }

    // Discussions
    suspend fun postDiscussion(subjectName: String, authorName: String, authorRole: String, message: String) {
        if (message.isBlank()) return
        dao.insertDiscussion(
            DiscussionMessageEntity(
                subjectName = subjectName,
                authorName = authorName,
                authorRole = authorRole,
                message = message.trim()
            )
        )
    }

    // Admin Controls
    suspend fun setStudentStatus(adminName: String, student: StudentEntity, newStatus: String) {
        dao.updateStudentStatus(student.id, newStatus)
        logActivity(adminName, "ADMIN", "ACCOUNT_$newStatus", "${student.studentCode} (${student.username}) set to $newStatus")
    }

    suspend fun sendAnnouncement(adminName: String, title: String, message: String, targetScope: String): Result<Unit> =
        runCatching {
            require(title.isNotBlank() && message.isNotBlank()) { "Title and message are required." }
            dao.insertAnnouncement(
                AnnouncementEntity(
                    title = title.trim(),
                    message = message.trim(),
                    targetScope = targetScope,
                    senderName = adminName
                )
            )
            logActivity(adminName, "ADMIN", "ANNOUNCEMENT", "Sent '$title' to $targetScope")
        }

    suspend fun uploadSyllabusPdf(
        adminName: String,
        subjectName: String,
        level: String,
        code: String,
        versionPeriod: String,
        sourceType: String,
        pdfUri: Uri
    ): Result<SyllabusEntity> = runCatching {
        val (path, fileName) = copyUriToInternalFile(pdfUri, "syllabuses", "pdf")
        val syl = SyllabusEntity(
            subjectName = subjectName.trim(),
            level = level,
            code = code.trim(),
            versionPeriod = versionPeriod.trim(),
            sourceType = sourceType,
            pdfPath = path,
            officialUrl = "https://www5.zimsec.co.zw/",
            aims = "Uploaded syllabus document: $fileName for $level $subjectName ($code).",
            objectives = "Refer to the attached PDF document for complete official objectives.",
            competencies = "Core subject competencies aligned with national curriculum.",
            practicalRequirements = "See document practical and CALA guidelines.",
            assessmentObjectives = "See document assessment objectives section."
        )
        val id = dao.insertSyllabus(syl)
        val extracted = aiRepository.extractTopicsFromPdfName(subjectName, fileName)
        dao.insertTopics(
            extracted.mapIndexed { idx, title ->
                SyllabusTopicEntity(
                    syllabusId = id,
                    title = title,
                    subtopics = "Extracted preview topic from $fileName",
                    lessonNotes = "Review full uploaded syllabus PDF for authoritative details.",
                    definitions = "Verify definitions against official document.",
                    workedExample = "Practice with your assigned AI subject teacher.",
                    practicalActivity = "Check official practical guide.",
                    orderIndex = idx
                )
            }
        )
        logActivity(adminName, "ADMIN", "SYLLABUS_UPLOAD", "Uploaded PDF '$fileName' for $subjectName ($level)")
        syl.copy(id = id)
    }

    suspend fun resolveChallenge(adminName: String, challenge: ExamChallengeEntity, response: String) {
        dao.updateChallenge(challenge.copy(status = "REVIEWED", adminResponse = response.trim()))
        logActivity(adminName, "ADMIN", "CHALLENGE_REVIEWED", "Resolved marking challenge #${challenge.id}")
    }

    suspend fun logActivity(actor: String, role: String, action: String, details: String) {
        dao.insertActivityLog(
            ActivityLogEntity(
                actor = actor,
                actorRole = role,
                action = action,
                details = details
            )
        )
    }
}
