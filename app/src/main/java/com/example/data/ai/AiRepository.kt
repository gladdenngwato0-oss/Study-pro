package com.example.data.ai

import com.example.data.local.ExamEntity
import com.example.data.local.StudentEntity
import com.example.data.local.SubjectEntity
import com.example.data.local.SyllabusTopicEntity
import com.example.data.local.TimetableSlotEntity
import kotlinx.coroutines.delay

data class TimetableSetupInput(
    val schoolStart: String,
    val schoolEnd: String,
    val availableFrom: String,
    val availableTo: String,
    val weakSubjects: List<String>,
    val strongSubjects: List<String>,
    val difficultTopics: String,
    val examDatesNote: String,
    val preferredTime: String, // Morning, Afternoon, Evening
    val sessionMinutes: Int,
    val breakMinutes: Int,
    val personalGoals: String
)

data class MarkedScriptResult(
    val scoreObtained: Int,
    val percentage: Int,
    val grade: String,
    val teacherComment: String,
    val correctSummary: String,
    val incorrectSummary: String,
    val unansweredSummary: String,
    val weakTopics: String,
    val strongTopics: String
)

data class CoordinatorAnalysis(
    val summary: String,
    val weakestSubject: String,
    val strongestSubject: String,
    val recommendedExtraSessions: String
)

/**
 * Single AI abstraction layer for all Study Pro AI features.
 * Currently backed by [PlaceholderAiRepository] because Firebase setup was declined.
 * When Firebase AI Logic is enabled, swap in a Gemini-backed implementation here.
 */
interface AiRepository {
    val isLiveAiConnected: Boolean

    suspend fun teachMessage(
        student: StudentEntity,
        subject: SubjectEntity,
        language: String,
        studentMessage: String,
        completedTopics: List<SyllabusTopicEntity>,
        recentExam: ExamEntity?
    ): String

    suspend fun generateTimetable(
        student: StudentEntity,
        input: TimetableSetupInput
    ): List<TimetableSlotEntity>

    suspend fun rescheduleMissedSlot(
        missedSlot: TimetableSlotEntity,
        existingSlots: List<TimetableSlotEntity>
    ): TimetableSlotEntity

    suspend fun generateExam(
        student: StudentEntity,
        subject: SubjectEntity,
        examType: String,
        topics: List<SyllabusTopicEntity>
    ): ExamEntity

    suspend fun markExamPhotos(
        student: StudentEntity,
        exam: ExamEntity,
        photoCount: Int
    ): MarkedScriptResult

    suspend fun coordinateAcademicCycle(
        student: StudentEntity,
        exams: List<ExamEntity>,
        missedCount: Int
    ): CoordinatorAnalysis

    suspend fun generateFlashcardText(
        subjectName: String,
        topic: String,
        level: String
    ): Pair<String, String>

    suspend fun extractTopicsFromPdfName(
        subjectName: String,
        fileName: String
    ): List<String>
}

class PlaceholderAiRepository : AiRepository {
    override val isLiveAiConnected: Boolean = false

    override suspend fun teachMessage(
        student: StudentEntity,
        subject: SubjectEntity,
        language: String,
        studentMessage: String,
        completedTopics: List<SyllabusTopicEntity>,
        recentExam: ExamEntity?
    ): String {
        delay(350)
        val greeting = when (language) {
            "Shona" -> "Mhoro ${student.fullName.substringBefore(" ")}! Ndini ${subject.teacherName}, mudzidzisi wako we${subject.name}."
            "Ndebele" -> "Salibonani ${student.fullName.substringBefore(" ")}! Ngingu${subject.teacherName}, utitshala wakho we${subject.name}."
            else -> "Hello ${student.fullName.substringBefore(" ")}! I am ${subject.teacherName}, your ${subject.name} tutor (${student.level})."
        }
        val historyNote = if (recentExam != null && recentExam.status == "MARKED") {
            "Last result: ${recentExam.percentage}% (${recentExam.grade}). Weak focus: ${recentExam.weakTopics.ifBlank { "core application" }}."
        } else {
            "Completed topics tracked: ${completedTopics.size}."
        }
        val lower = studentMessage.lowercase()
        val body = when {
            "exercise" in lower || "quiz" in lower || "question" in lower ->
                """
                Practice Exercise (NOT an official ZIMSEC past-paper question):
                1. Define the key concept behind "$studentMessage" in ${subject.name}. [2 marks]
                2. State one practical application relevant to Zimbabwean contexts. [3 marks]
                3. Work through one structured example showing every intermediate step. [5 marks]
                
                Reply with your working and I will guide you step-by-step.
                """.trimIndent()
            "formula" in lower || "example" in lower ->
                """
                Worked Approach:
                Step 1: Identify given quantities and syllabus definitions.
                Step 2: Write the core principle or formula before substituting values.
                Step 3: Show clean intermediate steps with correct SI units.
                Step 4: Double-check reasonableness against the question stem.
                """.trimIndent()
            else ->
                """
                Understanding Your Question: "$studentMessage"
                • Core Concept: Break the idea into definition, mechanism/rule, and real-world Zimbabwean example.
                • Exam Strategy (${student.level}): Always answer command words ("State", "Explain", "Evaluate", "Calculate") directly.
                • Quick Check: Can you explain this idea back in two short sentences without looking at notes?
                """.trimIndent()
        }
        val langNote = if (language != "English") "\nLanguage mode requested: $language (full live bilingual tutoring requires Firebase AI Logic)." else ""
        return "[Sample AI Preview — Enable Firebase for Live Gemini]\n\n$greeting\n$historyNote\n\n$body$langNote"
    }

    override suspend fun generateTimetable(
        student: StudentEntity,
        input: TimetableSetupInput
    ): List<TimetableSlotEntity> {
        delay(450)
        val days = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
        val subjects = student.subjects.ifEmpty { listOf("Mathematics", "English Language") }
        val weighted = buildList {
            // Allocate extra weight to weak subjects
            subjects.forEach { subj ->
                add(subj)
                if (subj in input.weakSubjects) {
                    add(subj)
                    add(subj)
                }
            }
        }
        val slots = mutableListOf<TimetableSlotEntity>()
        val startHour = when (input.preferredTime) {
            "Morning" -> 5
            "Afternoon" -> 15
            else -> 17
        }
        val duration = input.sessionMinutes.coerceIn(30, 90)
        val brk = input.breakMinutes.coerceIn(5, 30)

        var idx = 0
        days.forEachIndexed { dayIndex, day ->
            var minuteCursor = if (day == "Saturday" || day == "Sunday") 9 * 60 else startHour * 60
            val sessionsToday = if (day == "Saturday") 4 else if (day == "Sunday") 2 else 3
            repeat(sessionsToday) { s ->
                val subj = weighted[idx % weighted.size]
                idx++
                val sType = when {
                    day == "Sunday" && s == 0 -> "Weekly Exam Prep"
                    subj in input.weakSubjects && s == 0 -> "Weak Topic Recovery"
                    s == sessionsToday - 1 -> "Homework & Revision"
                    day == "Saturday" && s == 1 -> "Practical Revision"
                    else -> "Guided Study"
                }
                val startStr = formatMinutes(minuteCursor)
                val endStr = formatMinutes(minuteCursor + duration)
                slots.add(
                    TimetableSlotEntity(
                        studentId = student.id,
                        dayOfWeek = day,
                        startTime = startStr,
                        endTime = endStr,
                        subjectName = subj,
                        topicTitle = if (subj in input.weakSubjects && input.difficultTopics.isNotBlank())
                            input.difficultTopics.take(40) else "Core Syllabus Progress",
                        sessionType = sType
                    )
                )
                minuteCursor += duration
                if (s < sessionsToday - 1) {
                    slots.add(
                        TimetableSlotEntity(
                            studentId = student.id,
                            dayOfWeek = day,
                            startTime = formatMinutes(minuteCursor),
                            endTime = formatMinutes(minuteCursor + brk),
                            subjectName = "Break",
                            topicTitle = "Rest, hydrate & stretch",
                            sessionType = "Break"
                        )
                    )
                    minuteCursor += brk
                }
            }
        }
        return slots
    }

    override suspend fun rescheduleMissedSlot(
        missedSlot: TimetableSlotEntity,
        existingSlots: List<TimetableSlotEntity>
    ): TimetableSlotEntity {
        delay(250)
        val sundaySlots = existingSlots.filter { it.dayOfWeek == "Sunday" && !it.isMissed }
        val latestEnd = sundaySlots.maxOfOrNull { parseMinutes(it.endTime) } ?: (14 * 60)
        val newStart = latestEnd + 15
        return missedSlot.copy(
            id = 0,
            dayOfWeek = "Sunday",
            startTime = formatMinutes(newStart),
            endTime = formatMinutes(newStart + 45),
            sessionType = "Catch-up Revision",
            isMissed = false,
            isCompleted = false,
            rescheduledNote = "[Sample AI Coordinator] Auto-moved from ${missedSlot.dayOfWeek} ${missedSlot.startTime} to avoid conflict."
        )
    }

    override suspend fun generateExam(
        student: StudentEntity,
        subject: SubjectEntity,
        examType: String,
        topics: List<SyllabusTopicEntity>
    ): ExamEntity {
        delay(400)
        val topicLabel = topics.firstOrNull { it.isCompleted }?.title
            ?: topics.firstOrNull()?.title
            ?: "Core Fundamentals"
        val effectiveType = if (topics.none { it.isCompleted } && examType != "DIAGNOSTIC") "DIAGNOSTIC" else examType
        val total = 50
        return ExamEntity(
            studentId = student.id,
            subjectName = subject.name,
            title = "${subject.name} $effectiveType Check — $topicLabel",
            examType = effectiveType,
            dateLabel = "Upcoming Weekly Slot",
            durationMinutes = 60,
            totalMarks = total,
            instructions = "SAMPLE AI PREVIEW EXAM (Not an official ZIMSEC past paper). Answer all questions on paper clearly, number every part, show full working, and upload clear photos of your script.",
            questionsText = """
                SECTION A — Multiple Choice & Definitions [10 marks]
                1. Define the foundational principle studied in "$topicLabel". [4]
                2. Give two distinguishing terms used in ${subject.name} (${subject.syllabusCode}). [6]
                
                SECTION B — Structured & Calculation Questions [20 marks]
                3. (a) State the formula, law, or framework governing "$topicLabel". [4]
                   (b) Apply it step-by-step to a worked scenario relevant to ${student.formClass}. [8]
                   (c) Identify one common student misconception and explain how to avoid it. [8]
                
                SECTION C — Extended Response / Practical Application [20 marks]
                4. Discuss two practical real-world applications of "$topicLabel" in Zimbabwe, supporting your answer with labeled diagrams or structured points. [20]
            """.trimIndent(),
            markingScheme = """
                Marking Guide (Preview — $total marks):
                Q1 [4]: Clear syllabus-aligned definition (2), precision & example (2).
                Q2 [6]: 3 marks per accurate term + concise explanation.
                Q3 [20]: Principle/formula (4); correct method & intermediate steps (6); accurate conclusion (2); misconception identified & corrected clearly (8).
                Q4 [20]: Two well-explained applications (2 x 6 = 12); diagram/structure labels (4); clarity & terminology (4).
            """.trimIndent(),
            status = "SCHEDULED"
        )
    }

    override suspend fun markExamPhotos(
        student: StudentEntity,
        exam: ExamEntity,
        photoCount: Int
    ): MarkedScriptResult {
        delay(600)
        // Clearly labeled sample preview evaluation (NOT reading real handwriting without Gemini Vision)
        val total = exam.totalMarks.coerceAtLeast(1)
        val samplePct = (62 + (photoCount * 4)).coerceAtMost(78)
        val obtained = (total * samplePct) / 100
        val grade = computeGrade(samplePct, student.level)
        return MarkedScriptResult(
            scoreObtained = obtained,
            percentage = samplePct,
            grade = grade,
            teacherComment = "[Sample AI Marking Preview] Received $photoCount uploaded script photo(s). Live handwriting & diagram OCR requires Firebase AI Logic (Gemini Vision). This sample report demonstrates the structured marking workflow — please review and challenge if needed.",
            correctSummary = "Q1 (Definitions — full method credit), Q2 (Key terms well structured).",
            incorrectSummary = "Q3(b) — Missing intermediate step label; double-check units/justification.",
            unansweredSummary = if (photoCount < 2) "Possible continuation on missing page — please upload all pages if handwritten answer continues." else "None flagged in sample preview.",
            weakTopics = "${exam.subjectName} — Structured Justification & Diagram Labelling",
            strongTopics = "${exam.subjectName} — Core Definitions & Recall"
        )
    }

    override suspend fun coordinateAcademicCycle(
        student: StudentEntity,
        exams: List<ExamEntity>,
        missedCount: Int
    ): CoordinatorAnalysis {
        delay(300)
        val marked = exams.filter { it.status == "MARKED" }
        if (marked.isEmpty()) {
            return CoordinatorAnalysis(
                summary = "[Sample AI Coordinator Preview] No marked exams yet. Complete your first weekly exam and upload answer sheet photos to activate full cycle analysis: Learning → Revision → Weekly Exam → Photo Upload → Marking → Coordinator Timetable Adjustment.",
                weakestSubject = "Pending first assessment",
                strongestSubject = "Pending first assessment",
                recommendedExtraSessions = "Focus evenly across registered subjects (${student.subjects.size})."
            )
        }
        val avg = marked.map { it.percentage }.average().toInt()
        val best = marked.maxByOrNull { it.percentage }!!
        val worst = marked.minByOrNull { it.percentage }!!
        return CoordinatorAnalysis(
            summary = "[Sample AI Coordinator Preview] Based on ${marked.size} marked assessment(s), overall average is $avg% ($missedCount missed lesson(s) noted). Next learning cycle prioritizes extra revision in ${worst.subjectName} (${worst.percentage}%) while maintaining momentum in ${best.subjectName} (${best.percentage}%).",
            weakestSubject = worst.subjectName,
            strongestSubject = best.subjectName,
            recommendedExtraSessions = "Add +2 revision sessions for ${worst.subjectName} (${worst.weakTopics.ifBlank { "structured practice" }}) and schedule a follow-up topic check."
        )
    }

    override suspend fun generateFlashcardText(
        subjectName: String,
        topic: String,
        level: String
    ): Pair<String, String> {
        delay(250)
        val q = "[Sample] ($subjectName • $level) Explain the key concept of '$topic' and state one exam tip."
        val a = "Preview Answer: State the formal definition clearly first, give a worked step or diagram label, and link directly to the command word. Enable Firebase AI Logic for custom Gemini-generated flashcards."
        return q to a
    }

    override suspend fun extractTopicsFromPdfName(
        subjectName: String,
        fileName: String
    ): List<String> {
        delay(300)
        return listOf(
            "Introduction & Overview ($subjectName)",
            "Core Concepts from ${fileName.take(24)}",
            "Worked Examples & Calculations",
            "Practical Investigations & Application",
            "Examination Revision Checklist"
        )
    }

    private fun computeGrade(percentage: Int, level: String): String =
        if (level == "A Level") {
            when {
                percentage >= 80 -> "A"
                percentage >= 70 -> "B"
                percentage >= 60 -> "C"
                percentage >= 50 -> "D"
                percentage >= 40 -> "E"
                percentage >= 30 -> "O"
                else -> "F"
            }
        } else {
            when {
                percentage >= 75 -> "A"
                percentage >= 60 -> "B"
                percentage >= 50 -> "C"
                percentage >= 40 -> "D"
                percentage >= 30 -> "E"
                else -> "U"
            }
        }

    private fun formatMinutes(total: Int): String {
        val h = (total / 60) % 24
        val m = total % 60
        return "%02d:%02d".format(h, m)
    }

    private fun parseMinutes(hhmm: String): Int {
        val parts = hhmm.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 16
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return h * 60 + m
    }
}
