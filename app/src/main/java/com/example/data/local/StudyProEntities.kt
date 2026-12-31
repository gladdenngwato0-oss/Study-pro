package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "students",
    indices = [Index(value = ["username"], unique = true), Index(value = ["studentCode"], unique = true)]
)
data class StudentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentCode: String,
    val fullName: String,
    val username: String,
    val passwordHash: String,
    val passwordSalt: String,
    val level: String, // "O Level" or "A Level"
    val formClass: String, // "Form 1".."Form 4", "Lower Sixth", "Upper Sixth"
    val schoolName: String = "",
    val subjectsCsv: String,
    val photoPath: String,
    val registrationDate: String,
    val status: String = "ACTIVE", // "ACTIVE" or "SUSPENDED"
    val recoveryQuestion: String,
    val recoveryAnswerHash: String,
    val createdAt: Long = System.currentTimeMillis()
) {
    val subjects: List<String>
        get() = subjectsCsv.split("|").map { it.trim() }.filter { it.isNotBlank() }
}

@Entity(
    tableName = "admins",
    indices = [Index(value = ["username"], unique = true)]
)
data class AdminEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val username: String,
    val displayName: String,
    val passwordHash: String,
    val passwordSalt: String,
    val role: String = "OWNER",
    val createdAt: Long = System.currentTimeMillis(),
    val lastLoginAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "subjects")
data class SubjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val level: String, // "O Level", "A Level"
    val syllabusCode: String,
    val department: String,
    val teacherName: String,
    val teacherTitle: String,
    val teacherPersonality: String,
    val description: String,
    val colorHex: Long
)

@Entity(tableName = "syllabuses")
data class SyllabusEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectName: String,
    val level: String,
    val code: String,
    val versionPeriod: String,
    val sourceType: String, // "OFFICIAL_REF" or "SUPPLEMENTARY" or "UPLOADED_PDF"
    val pdfPath: String = "",
    val officialUrl: String = "https://www5.zimsec.co.zw/",
    val aims: String,
    val objectives: String,
    val competencies: String,
    val practicalRequirements: String,
    val assessmentObjectives: String,
    val uploadedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "syllabus_topics")
data class SyllabusTopicEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val syllabusId: Long,
    val title: String,
    val subtopics: String,
    val isCompleted: Boolean = false,
    val masteryPercent: Int = 0,
    val lessonNotes: String,
    val definitions: String,
    val workedExample: String,
    val practicalActivity: String,
    val orderIndex: Int = 0
)

@Entity(tableName = "timetable_slots")
data class TimetableSlotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentId: Long,
    val dayOfWeek: String, // Monday..Sunday
    val startTime: String, // 16:00
    val endTime: String,   // 16:45
    val subjectName: String,
    val topicTitle: String,
    val sessionType: String, // Study, Revision, Homework, Practical, Exam Prep, Break
    val isCompleted: Boolean = false,
    val isMissed: Boolean = false,
    val rescheduledNote: String = ""
)

@Entity(tableName = "lesson_logs")
data class LessonLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentId: Long,
    val subjectName: String,
    val topicTitle: String,
    val teacherName: String,
    val durationMinutes: Int,
    val summary: String,
    val completedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "ai_messages")
data class AiMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentId: Long,
    val subjectName: String,
    val teacherName: String,
    val role: String, // "user" or "assistant"
    val language: String = "English",
    val content: String,
    val isPreview: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "exams")
data class ExamEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentId: Long,
    val subjectName: String,
    val title: String,
    val examType: String, // TOPIC, CUMULATIVE, DIAGNOSTIC
    val dateLabel: String,
    val durationMinutes: Int,
    val totalMarks: Int,
    val instructions: String,
    val questionsText: String,
    val markingScheme: String,
    val status: String = "SCHEDULED", // SCHEDULED, SUBMITTED, MARKED
    val scoreObtained: Int = 0,
    val percentage: Int = 0,
    val grade: String = "-",
    val teacherComment: String = "",
    val correctSummary: String = "",
    val incorrectSummary: String = "",
    val unansweredSummary: String = "",
    val weakTopics: String = "",
    val strongTopics: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "exam_script_photos")
data class ExamScriptPhotoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val examId: Long,
    val studentId: Long,
    val filePath: String,
    val uploadedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "exam_challenges")
data class ExamChallengeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val examId: Long,
    val studentId: Long,
    val reason: String,
    val status: String = "PENDING", // PENDING, REVIEWED
    val adminResponse: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "notebook_entries")
data class NotebookEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentId: Long,
    val subjectName: String,
    val title: String,
    val content: String,
    val entryType: String, // NOTE, FLASHCARD, VOCAB, FORMULA, PRACTICAL, HOMEWORK, GOAL
    val isDone: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "announcements")
data class AnnouncementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val message: String,
    val targetScope: String = "ALL", // ALL, O Level, A Level, or subject name
    val senderName: String = "Academic Office",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "discussion_messages")
data class DiscussionMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectName: String,
    val authorName: String,
    val authorRole: String,
    val message: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "activity_logs")
data class ActivityLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val actor: String,
    val actorRole: String,
    val action: String,
    val details: String,
    val createdAt: Long = System.currentTimeMillis()
)
