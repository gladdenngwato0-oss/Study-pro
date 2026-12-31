package com.example.data.pdf

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.local.ExamEntity
import com.example.data.local.StudentEntity
import com.example.data.local.SyllabusEntity
import com.example.data.local.SyllabusTopicEntity
import com.example.data.security.SecurityUtils
import java.io.File
import java.io.FileOutputStream

object PdfExporter {
    private val EMERALD = Color.rgb(13, 59, 46)
    private val GOLD = Color.rgb(179, 134, 30)
    private val PAPER = Color.rgb(247, 248, 245)
    private val INK = Color.rgb(20, 33, 29)
    private val MUTED = Color.rgb(79, 100, 93)

    private fun outputDir(context: Context): File {
        val dir = File(context.filesDir, "exported_pdfs")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun exportDigitalIdPdf(context: Context, student: StudentEntity): File {
        val doc = PdfDocument()

        // --- PAGE 1: FRONT ---
        val frontPage = doc.startPage(PdfDocument.PageInfo.Builder(595, 420, 1).create())
        val c = frontPage.canvas

        val bgPaint = Paint().apply { color = PAPER }
        c.drawRect(0f, 0f, 595f, 420f, bgPaint)

        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        c.drawRoundRect(RectF(40f, 40f, 555f, 380f), 20f, 20f, cardPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = EMERALD
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        c.drawRoundRect(RectF(40f, 40f, 555f, 380f), 20f, 20f, borderPaint)

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = EMERALD }
        c.drawRect(40f, 40f, 555f, 118f, headerPaint)
        val goldStripe = Paint().apply { color = GOLD }
        c.drawRect(40f, 118f, 555f, 124f, goldStripe)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 24f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        c.drawText("STUDY PRO ACADEMY", 68f, 80f, titlePaint)

        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(245, 224, 163)
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        c.drawText("OFFICIAL DIGITAL STUDENT IDENTIFICATION CARD • FRONT", 68f, 102f, subtitlePaint)

        // Status Pill
        val statusColor = if (student.status == "ACTIVE") Color.rgb(217, 243, 228) else Color.rgb(252, 232, 230)
        val statusTextColor = if (student.status == "ACTIVE") Color.rgb(14, 83, 47) else Color.rgb(140, 29, 24)
        c.drawRoundRect(RectF(452f, 64f, 532f, 88f), 12f, 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = statusColor })
        c.drawText(student.status, 468f, 80f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = statusTextColor; textSize = 10.5f; typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        })

        // Student Photo
        val photoRect = RectF(68f, 148f, 188f, 290f)
        val photoFile = File(student.photoPath)
        if (student.photoPath.isNotBlank() && photoFile.exists()) {
            val bmp = BitmapFactory.decodeFile(photoFile.absolutePath)
            if (bmp != null) {
                c.drawBitmap(bmp, null, photoRect, null)
                bmp.recycle()
            } else {
                drawPlaceholderBox(c, photoRect)
            }
        } else {
            drawPlaceholderBox(c, photoRect)
        }
        c.drawRect(photoRect, Paint().apply {
            color = GOLD
            style = Paint.Style.STROKE
            strokeWidth = 2f
        })

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = MUTED; textSize = 10f }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK
            textSize = 14f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = EMERALD
            textSize = 15f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }

        val x = 216f
        c.drawText("FULL NAME", x, 162f, labelPaint)
        c.drawText(student.fullName, x, 180f, valuePaint)

        c.drawText("STUDY PRO STUDENT ID", x, 206f, labelPaint)
        c.drawText(student.studentCode, x, 224f, monoPaint)

        c.drawText("USERNAME", x, 250f, labelPaint)
        c.drawText("@${student.username}", x, 268f, valuePaint)

        c.drawText("LEVEL & CLASS", x + 165f, 250f, labelPaint)
        c.drawText("${student.level} • ${student.formClass}", x + 165f, 268f, valuePaint)

        c.drawText("REGISTERED", x, 294f, labelPaint)
        c.drawText(student.registrationDate, x, 312f, valuePaint)

        if (student.schoolName.isNotBlank()) {
            c.drawText("SCHOOL", x + 165f, 294f, labelPaint)
            c.drawText(student.schoolName.take(22), x + 165f, 312f, valuePaint)
        }

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = MUTED; textSize = 9.5f }
        c.drawLine(68f, 338f, 527f, 338f, Paint().apply { color = Color.LTGRAY; strokeWidth = 1f })
        c.drawText(student.schoolName.ifBlank { "Study Pro Digital Academy • Zimbabwe" }, 68f, 358f, footerPaint)
        c.drawText("Issued ${SecurityUtils.todayFormatted()} • Page 1/2", 385f, 358f, footerPaint)
        doc.finishPage(frontPage)

        // --- PAGE 2: BACK (Verification Matrix, Barcode & Subjects) ---
        val backPage = doc.startPage(PdfDocument.PageInfo.Builder(595, 420, 2).create())
        val bc = backPage.canvas

        bc.drawRect(0f, 0f, 595f, 420f, bgPaint)
        bc.drawRoundRect(RectF(40f, 40f, 555f, 380f), 20f, 20f, cardPaint)
        bc.drawRoundRect(RectF(40f, 40f, 555f, 380f), 20f, 20f, borderPaint)

        bc.drawRect(40f, 40f, 555f, 92f, headerPaint)
        bc.drawRect(40f, 92f, 555f, 97f, goldStripe)
        bc.drawText("OFFICIAL VERIFICATION & ENROLMENT • BACK", 68f, 72f, Paint(subtitlePaint).apply { textSize = 12f })

        // QR-style verification matrix
        val qrSize = 126f
        val qrLeft = 68f
        val qrTop = 122f
        val gridCount = 15
        val cell = qrSize / gridCount
        val seed = "${student.studentCode}:${student.username}".hashCode()
        val qrPaint = Paint().apply { color = EMERALD }
        bc.drawRoundRect(
            RectF(qrLeft - 8f, qrTop - 8f, qrLeft + qrSize + 8f, qrTop + qrSize + 8f),
            10f, 10f, Paint().apply { color = PAPER }
        )
        for (r in 0 until gridCount) {
            for (col in 0 until gridCount) {
                val isCorner = (r < 4 && col < 4) || (r < 4 && col >= gridCount - 4) || (r >= gridCount - 4 && col < 4)
                val filled = if (isCorner) {
                    val lr = if (r >= gridCount - 4) r - (gridCount - 4) else r
                    val lc = if (col >= gridCount - 4) col - (gridCount - 4) else col
                    lr == 0 || lr == 3 || lc == 0 || lc == 3 || (lr in 1..2 && lc in 1..2 && (lr + lc) % 2 == 0)
                } else {
                    (((seed xor (r * 31 + col * 17)) * 2654435761L) and 0x7) < 4L
                }
                if (filled) {
                    bc.drawRect(qrLeft + col * cell, qrTop + r * cell, qrLeft + (col + 1) * cell - 1f, qrTop + (r + 1) * cell - 1f, qrPaint)
                }
            }
        }
        bc.drawText(student.studentCode, qrLeft + 10f, qrTop + qrSize + 24f, Paint(monoPaint).apply { textSize = 11f })

        // Subjects & Authorization column
        val rx = 230f
        bc.drawText("ENROLLED SUBJECTS (${student.subjects.size})", rx, 134f, labelPaint)
        drawWrappedText(
            bc,
            student.subjects.joinToString("  •  ").ifBlank { "No subjects listed" },
            rx, 154f, 296f, 16f,
            Paint(valuePaint).apply { textSize = 11.5f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL) }
        )

        bc.drawText("AUTHORIZATION", rx, 240f, labelPaint)
        drawWrappedText(
            bc,
            "This digital identification card certifies active enrolment at Study Pro Digital Academy (${student.level} • ${student.formClass}). Present this ID for online assessments and academic verification.",
            rx, 256f, 296f, 14f,
            Paint(footerPaint).apply { color = INK; textSize = 10f }
        )

        // Barcode strip
        val barTop = 312f
        val barBottom = 342f
        val barPaint = Paint().apply { color = INK }
        var bx = 68f
        val barSeed = "${student.studentCode}-${student.id}"
        var bi = 0
        while (bx < 520f) {
            val ch = barSeed[bi % barSeed.length].code
            val bw = if ((ch + bi) % 3 == 0) 4f else 2f
            bc.drawRect(bx, barTop, bx + bw, barBottom, barPaint)
            bx += bw + if ((ch xor bi) % 2 == 0) 3f else 2f
            bi++
        }
        bc.drawText("VERIFICATION CODE: ${student.studentCode}  •  STATUS: ${student.status}  •  Page 2/2", 68f, 362f, footerPaint)

        doc.finishPage(backPage)
        val file = File(outputDir(context), "StudyPro_ID_${student.studentCode}.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    fun exportSyllabusPdf(
        context: Context,
        syllabus: SyllabusEntity,
        topics: List<SyllabusTopicEntity>
    ): File {
        val doc = PdfDocument()
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNum).create())
        var c = page.canvas
        var y = 60f

        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = EMERALD
            textSize = 20f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = GOLD
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = EMERALD
            textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK
            textSize = 10.5f
        }

        fun checkPageBreak(needed: Float) {
            if (y + needed > 790f) {
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNum).create())
                c = page.canvas
                y = 54f
            }
        }

        c.drawRect(0f, 0f, 595f, 92f, Paint().apply { color = EMERALD })
        c.drawRect(0f, 92f, 595f, 96f, Paint().apply { color = GOLD })
        c.drawText("STUDY PRO SYLLABUS GUIDE", 44f, 44f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; textSize = 18f; typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        })
        c.drawText(
            "${syllabus.subjectName} (${syllabus.level}) • Code: ${syllabus.code} • ${syllabus.versionPeriod}",
            44f, 70f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(245, 224, 163); textSize = 11f }
        )

        y = 122f
        val sourceLabel = when (syllabus.sourceType) {
            "OFFICIAL_REF" -> "Verified Reference Guide (Official PDF available via zimsec.co.zw)"
            "UPLOADED_PDF" -> "Administrator Uploaded Syllabus Document"
            else -> "Supplementary Learning Material (Not an official ZIMSEC reproduction)"
        }
        c.drawText(sourceLabel, 44f, y, subPaint)
        y += 22f

        val blocks = listOf(
            "AIMS" to syllabus.aims,
            "OBJECTIVES" to syllabus.objectives,
            "REQUIRED COMPETENCIES" to syllabus.competencies,
            "PRACTICAL REQUIREMENTS" to syllabus.practicalRequirements,
            "ASSESSMENT OBJECTIVES" to syllabus.assessmentObjectives
        )
        for ((title, text) in blocks) {
            checkPageBreak(60f)
            c.drawText(title, 44f, y, sectionPaint)
            y += 16f
            y = drawWrappedText(c, text, 44f, y, 505f, 14f, bodyPaint)
            y += 14f
        }

        checkPageBreak(40f)
        c.drawText("SYLLABUS TOPICS & SUBTOPICS", 44f, y, sectionPaint)
        y += 18f
        topics.forEachIndexed { idx, topic ->
            checkPageBreak(48f)
            c.drawText("${idx + 1}. ${topic.title}", 44f, y, Paint(bodyPaint).apply {
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            })
            y += 14f
            y = drawWrappedText(c, "Subtopics: ${topic.subtopics}", 56f, y, 490f, 13.5f, bodyPaint)
            y += 10f
        }

        y += 10f
        checkPageBreak(28f)
        c.drawText("Official portal: ${syllabus.officialUrl}", 44f, y, Paint(bodyPaint).apply { color = MUTED; textSize = 9.5f })

        doc.finishPage(page)
        val safeName = syllabus.subjectName.replace(Regex("[^A-Za-z0-9]"), "_")
        val file = File(outputDir(context), "Syllabus_${safeName}_${syllabus.code}.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    fun exportAcademicReportPdf(
        context: Context,
        student: StudentEntity,
        exams: List<ExamEntity>,
        coordinatorSummary: String
    ): File {
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        val c = page.canvas

        c.drawRect(0f, 0f, 595f, 100f, Paint().apply { color = EMERALD })
        c.drawRect(0f, 100f, 595f, 105f, Paint().apply { color = GOLD })
        c.drawText("CONSOLIDATED ACADEMIC REPORT", 44f, 48f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; textSize = 20f; typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        })
        c.drawText("STUDY PRO • ${student.level} (${student.formClass}) • ${SecurityUtils.todayFormatted()}",
            44f, 74f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(245, 224, 163); textSize = 11f })

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = MUTED; textSize = 10f }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK; textSize = 11f }
        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK; textSize = 11f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        var y = 132f
        c.drawText("Student: ${student.fullName}    |    ID: ${student.studentCode}    |    School: ${student.schoolName.ifBlank { "Study Pro Digital Academy" }}", 44f, y, boldPaint)
        y += 28f

        // Table Header
        c.drawRect(44f, y - 14f, 551f, y + 10f, Paint().apply { color = PAPER })
        c.drawText("SUBJECT", 52f, y + 2f, boldPaint)
        c.drawText("MARKS", 260f, y + 2f, boldPaint)
        c.drawText("%", 340f, y + 2f, boldPaint)
        c.drawText("GRADE", 400f, y + 2f, boldPaint)
        c.drawText("DATE", 465f, y + 2f, boldPaint)
        y += 26f

        val marked = exams.filter { it.status == "MARKED" }.sortedByDescending { it.percentage }
        if (marked.isEmpty()) {
            c.drawText("No marked examinations recorded yet.", 52f, y, bodyPaint)
            y += 24f
        } else {
            marked.forEach { ex ->
                c.drawText(ex.subjectName.take(28), 52f, y, bodyPaint)
                c.drawText("${ex.scoreObtained}/${ex.totalMarks}", 260f, y, bodyPaint)
                c.drawText("${ex.percentage}%", 340f, y, boldPaint)
                c.drawText(ex.grade, 400f, y, Paint(boldPaint).apply { color = EMERALD })
                c.drawText(ex.dateLabel.take(12), 465f, y, labelPaint)
                y += 20f
                c.drawLine(44f, y - 6f, 551f, y - 6f, Paint().apply { color = Color.rgb(230, 234, 231) })
            }
            val avg = marked.map { it.percentage }.average().toInt()
            y += 14f
            c.drawText("Overall Average: $avg%   |   Strongest: ${marked.first().subjectName}   |   Needs Attention: ${marked.last().subjectName}", 44f, y, boldPaint)
            y += 26f
        }

        c.drawText("AI ACADEMIC COORDINATOR ANALYSIS", 44f, y, Paint(boldPaint).apply { color = EMERALD; textSize = 12f })
        y += 18f
        drawWrappedText(c, coordinatorSummary, 44f, y, 505f, 15f, bodyPaint)

        c.drawText(
            "Notice: AI comments and practice exams are sample previews until Firebase AI Logic is enabled.",
            44f, 800f, Paint(labelPaint).apply { textSize = 9f }
        )

        doc.finishPage(page)
        val file = File(outputDir(context), "Academic_Report_${student.studentCode}.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    fun exportCertificatePdf(context: Context, student: StudentEntity, achievementTitle: String, detail: String): File {
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(842, 595, 1).create())
        val c = page.canvas

        c.drawRect(0f, 0f, 842f, 595f, Paint().apply { color = PAPER })
        c.drawRect(24f, 24f, 818f, 571f, Paint().apply {
            color = EMERALD; style = Paint.Style.STROKE; strokeWidth = 6f
        })
        c.drawRect(36f, 36f, 806f, 559f, Paint().apply {
            color = GOLD; style = Paint.Style.STROKE; strokeWidth = 2f
        })

        val center = 421f
        val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }

        centerPaint.color = GOLD; centerPaint.textSize = 13f
        centerPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        c.drawText("STUDY PRO DIGITAL ACADEMY • ZIMBABWE", center, 118f, centerPaint)

        centerPaint.color = EMERALD; centerPaint.textSize = 40f
        centerPaint.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        c.drawText("Certificate of Achievement", center, 190f, centerPaint)

        centerPaint.color = MUTED; centerPaint.textSize = 15f
        centerPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        c.drawText("This proudly certifies that", center, 245f, centerPaint)

        centerPaint.color = INK; centerPaint.textSize = 32f
        centerPaint.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        c.drawText(student.fullName, center, 298f, centerPaint)

        c.drawLine(220f, 314f, 622f, 314f, Paint().apply { color = GOLD; strokeWidth = 1.5f })

        centerPaint.color = EMERALD; centerPaint.textSize = 18f
        centerPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        c.drawText(achievementTitle, center, 362f, centerPaint)

        centerPaint.color = MUTED; centerPaint.textSize = 13f
        centerPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        c.drawText(detail, center, 396f, centerPaint)

        centerPaint.color = INK; centerPaint.textSize = 12f
        c.drawText("Student ID: ${student.studentCode}  •  ${student.level} (${student.formClass})", center, 456f, centerPaint)
        c.drawText("Issued on ${SecurityUtils.todayFormatted()}", center, 480f, centerPaint)

        doc.finishPage(page)
        val file = File(outputDir(context), "Certificate_${student.studentCode}.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    private fun drawPlaceholderBox(c: Canvas, rect: RectF) {
        c.drawRect(rect, Paint().apply { color = Color.rgb(225, 232, 228) })
        c.drawText("PHOTO", rect.centerX() - 18f, rect.centerY() + 4f, Paint().apply {
            color = MUTED; textSize = 11f; typeface = Typeface.DEFAULT_BOLD
        })
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        x: Float,
        startY: Float,
        maxWidth: Float,
        lineHeight: Float,
        paint: Paint
    ): Float {
        var y = startY
        text.split("\n").forEach { paragraph ->
            val words = paragraph.split(" ")
            var line = ""
            words.forEach { word ->
                val test = if (line.isEmpty()) word else "$line $word"
                if (paint.measureText(test) > maxWidth && line.isNotEmpty()) {
                    canvas.drawText(line, x, y, paint)
                    y += lineHeight
                    line = word
                } else {
                    line = test
                }
            }
            if (line.isNotEmpty()) {
                canvas.drawText(line, x, y, paint)
                y += lineHeight
            }
        }
        return y
    }

    fun shareOrOpenPdf(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(viewIntent, "Open PDF with...")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(chooser) }.onFailure {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Share PDF").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}
