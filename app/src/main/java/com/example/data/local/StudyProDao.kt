package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface StudyProDao {
    // Students
    @Query("SELECT * FROM students ORDER BY createdAt DESC")
    fun observeAllStudents(): Flow<List<StudentEntity>>

    @Query("SELECT * FROM students WHERE id = :id LIMIT 1")
    fun observeStudentById(id: Long): Flow<StudentEntity?>

    @Query("SELECT * FROM students WHERE id = :id LIMIT 1")
    suspend fun getStudentById(id: Long): StudentEntity?

    @Query("SELECT * FROM students WHERE LOWER(username) = LOWER(:username) LIMIT 1")
    suspend fun getStudentByUsername(username: String): StudentEntity?

    @Query("SELECT COUNT(*) FROM students")
    suspend fun countStudents(): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertStudent(student: StudentEntity): Long

    @Update
    suspend fun updateStudent(student: StudentEntity)

    @Query("UPDATE students SET photoPath = :photoPath WHERE id = :studentId")
    suspend fun updateStudentPhoto(studentId: Long, photoPath: String)

    @Query("UPDATE students SET passwordHash = :hash, passwordSalt = :salt WHERE id = :studentId")
    suspend fun updateStudentPassword(studentId: Long, hash: String, salt: String)

    @Query("UPDATE students SET status = :status WHERE id = :studentId")
    suspend fun updateStudentStatus(studentId: Long, status: String)

    // Admins
    @Query("SELECT COUNT(*) FROM admins")
    suspend fun countAdmins(): Long

    @Query("SELECT * FROM admins WHERE LOWER(username) = LOWER(:username) LIMIT 1")
    suspend fun getAdminByUsername(username: String): AdminEntity?

    @Query("SELECT * FROM admins WHERE id = :id LIMIT 1")
    fun observeAdminById(id: Long): Flow<AdminEntity?>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAdmin(admin: AdminEntity): Long

    @Query("UPDATE admins SET lastLoginAt = :millis WHERE id = :adminId")
    suspend fun updateAdminLastLogin(adminId: Long, millis: Long)

    // Subjects
    @Query("SELECT * FROM subjects ORDER BY level, name")
    fun observeAllSubjects(): Flow<List<SubjectEntity>>

    @Query("SELECT * FROM subjects WHERE level = :level ORDER BY name")
    suspend fun getSubjectsByLevel(level: String): List<SubjectEntity>

    @Query("SELECT COUNT(*) FROM subjects")
    suspend fun countSubjects(): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubjects(subjects: List<SubjectEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubject(subject: SubjectEntity): Long

    @Update
    suspend fun updateSubject(subject: SubjectEntity)

    // Syllabuses & Topics
    @Query("SELECT * FROM syllabuses ORDER BY level, subjectName")
    fun observeAllSyllabuses(): Flow<List<SyllabusEntity>>

    @Query("SELECT * FROM syllabuses WHERE id = :id LIMIT 1")
    suspend fun getSyllabusById(id: Long): SyllabusEntity?

    @Query("SELECT * FROM syllabuses WHERE subjectName = :subjectName AND level = :level LIMIT 1")
    suspend fun getSyllabusForSubject(subjectName: String, level: String): SyllabusEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSyllabus(syllabus: SyllabusEntity): Long

    @Update
    suspend fun updateSyllabus(syllabus: SyllabusEntity)

    @Query("SELECT * FROM syllabus_topics ORDER BY syllabusId, orderIndex")
    fun observeAllTopics(): Flow<List<SyllabusTopicEntity>>

    @Query("SELECT * FROM syllabus_topics WHERE syllabusId = :syllabusId ORDER BY orderIndex")
    fun observeTopicsForSyllabus(syllabusId: Long): Flow<List<SyllabusTopicEntity>>

    @Query("SELECT * FROM syllabus_topics WHERE syllabusId = :syllabusId ORDER BY orderIndex")
    suspend fun getTopicsForSyllabus(syllabusId: Long): List<SyllabusTopicEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTopics(topics: List<SyllabusTopicEntity>)

    @Query("UPDATE syllabus_topics SET isCompleted = :completed, masteryPercent = :mastery WHERE id = :topicId")
    suspend fun updateTopicProgress(topicId: Long, completed: Boolean, mastery: Int)

    // Timetable
    @Query("SELECT * FROM timetable_slots WHERE studentId = :studentId ORDER BY id")
    fun observeTimetable(studentId: Long): Flow<List<TimetableSlotEntity>>

    @Query("SELECT * FROM timetable_slots WHERE studentId = :studentId")
    suspend fun getTimetable(studentId: Long): List<TimetableSlotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTimetableSlots(slots: List<TimetableSlotEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTimetableSlot(slot: TimetableSlotEntity): Long

    @Update
    suspend fun updateTimetableSlot(slot: TimetableSlotEntity)

    @Query("DELETE FROM timetable_slots WHERE studentId = :studentId")
    suspend fun clearTimetable(studentId: Long)

    // Lesson Logs
    @Query("SELECT * FROM lesson_logs WHERE studentId = :studentId ORDER BY completedAt DESC")
    fun observeLessonLogs(studentId: Long): Flow<List<LessonLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLessonLog(log: LessonLogEntity): Long

    // AI Chat Messages
    @Query("SELECT * FROM ai_messages WHERE studentId = :studentId AND subjectName = :subjectName ORDER BY createdAt ASC")
    fun observeAiMessages(studentId: Long, subjectName: String): Flow<List<AiMessageEntity>>

    @Query("SELECT * FROM ai_messages WHERE studentId = :studentId ORDER BY createdAt DESC LIMIT 50")
    fun observeRecentAiMessages(studentId: Long): Flow<List<AiMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAiMessage(message: AiMessageEntity): Long

    // Exams & Scripts & Challenges
    @Query("SELECT * FROM exams ORDER BY createdAt DESC")
    fun observeAllExams(): Flow<List<ExamEntity>>

    @Query("SELECT * FROM exams WHERE studentId = :studentId ORDER BY createdAt DESC")
    fun observeExamsForStudent(studentId: Long): Flow<List<ExamEntity>>

    @Query("SELECT * FROM exams WHERE id = :id LIMIT 1")
    suspend fun getExamById(id: Long): ExamEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExam(exam: ExamEntity): Long

    @Update
    suspend fun updateExam(exam: ExamEntity)

    @Query("SELECT * FROM exam_script_photos WHERE examId = :examId ORDER BY uploadedAt ASC")
    fun observeScriptPhotosForExam(examId: Long): Flow<List<ExamScriptPhotoEntity>>

    @Query("SELECT * FROM exam_script_photos ORDER BY uploadedAt DESC")
    fun observeAllScriptPhotos(): Flow<List<ExamScriptPhotoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScriptPhoto(photo: ExamScriptPhotoEntity): Long

    @Query("SELECT * FROM exam_challenges ORDER BY createdAt DESC")
    fun observeAllChallenges(): Flow<List<ExamChallengeEntity>>

    @Query("SELECT * FROM exam_challenges WHERE studentId = :studentId ORDER BY createdAt DESC")
    fun observeChallengesForStudent(studentId: Long): Flow<List<ExamChallengeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChallenge(challenge: ExamChallengeEntity): Long

    @Update
    suspend fun updateChallenge(challenge: ExamChallengeEntity)

    // Notebook & Study Tools
    @Query("SELECT * FROM notebook_entries WHERE studentId = :studentId ORDER BY updatedAt DESC")
    fun observeNotebookEntries(studentId: Long): Flow<List<NotebookEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotebookEntry(entry: NotebookEntryEntity): Long

    @Update
    suspend fun updateNotebookEntry(entry: NotebookEntryEntity)

    @Query("DELETE FROM notebook_entries WHERE id = :id")
    suspend fun deleteNotebookEntry(id: Long)

    // Announcements
    @Query("SELECT * FROM announcements ORDER BY createdAt DESC")
    fun observeAnnouncements(): Flow<List<AnnouncementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnnouncement(announcement: AnnouncementEntity): Long

    // Subject Discussions
    @Query("SELECT * FROM discussion_messages WHERE subjectName = :subjectName ORDER BY createdAt ASC")
    fun observeDiscussions(subjectName: String): Flow<List<DiscussionMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDiscussion(message: DiscussionMessageEntity): Long

    // Activity Logs
    @Query("SELECT * FROM activity_logs ORDER BY createdAt DESC LIMIT 150")
    fun observeActivityLogs(): Flow<List<ActivityLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivityLog(log: ActivityLogEntity): Long
}
