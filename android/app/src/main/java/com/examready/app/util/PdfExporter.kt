package com.examready.app.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.examready.app.domain.model.GuessPaperModel
import com.examready.app.domain.model.PastPaperRecord
import com.examready.app.domain.model.TopicRecord
import com.examready.app.domain.model.UserProfile
import java.io.File
import java.io.FileOutputStream

object PdfExporter {
    fun exportPastPaperPdf(context: Context, paper: PastPaperRecord): File {
        val lines = mutableListOf(
            "${paper.board} · ${paper.title}",
            "Subject: ${paper.subjectName} · Total Marks: ${paper.totalMarks}",
            "--------------------------------------------------"
        )
        paper.extractedQuestions.forEachIndexed { idx, q ->
            lines.add("Q${idx + 1} [${q.type} · ${q.marks} marks · ${q.chapterOrTopic}]:")
            lines.add(q.questionText)
            if (q.options.isNotEmpty()) {
                q.options.forEachIndexed { optIdx, opt ->
                    lines.add("   ${'A' + optIdx}) $opt")
                }
            }
            lines.add("")
        }
        return writePdf(context, "ExamReady_${paper.subjectName}_${paper.year}.pdf", lines)
    }

    fun exportGuessPaperPdf(context: Context, guess: GuessPaperModel): File {
        val lines = mutableListOf(
            "ExamReady Guess Paper ${guess.year} — ${guess.subjectName}",
            guess.generatedDateLabel,
            "Note: Practice estimate based on past paper frequency; study the full syllabus.",
            "--------------------------------------------------",
            "SECTION A — MCQs"
        )
        guess.sectionAMcqs.forEachIndexed { i, q ->
            lines.add("${i + 1}. [${q.sourceType}] ${q.questionText}")
        }
        lines.add("")
        lines.add("SECTION B — Short Questions")
        guess.sectionBShort.forEachIndexed { i, q ->
            lines.add("${i + 1}. [${q.likelihood}] ${q.questionText}")
        }
        lines.add("")
        lines.add("SECTION C — Long Questions")
        guess.sectionCLong.forEachIndexed { i, q ->
            lines.add("${i + 1}. [${q.marks} marks] ${q.questionText}")
        }
        return writePdf(context, "ExamReady_GuessPaper_${guess.subjectName}_${guess.year}.pdf", lines)
    }

    fun exportProgressSummaryPdf(
        context: Context,
        profile: UserProfile,
        topics: List<TopicRecord>
    ): File {
        val lines = mutableListOf(
            "ExamReady Progress Backup — ${profile.displayName}",
            "Board: ${profile.board} · ${profile.classLevel} (${profile.group})",
            "Target Exam Date: ${profile.examDate} · Daily Goal: ${profile.dailyHours} hrs",
            "--------------------------------------------------",
            "Chapter Progress Summary:"
        )
        topics.forEach { t ->
            lines.add("Ch ${t.chapterNumber} ${t.name} (${t.subjectName}) — ${t.status} | Mastery ${t.masteryScore}%")
        }
        return writePdf(context, "ExamReady_Progress_${profile.displayName.replace(" ", "_")}.pdf", lines)
    }

    fun sharePdfFile(context: Context, file: File): Boolean {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return try {
            context.startActivity(Intent.createChooser(intent, "Share or Print PDF").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    private fun writePdf(context: Context, fileName: String, lines: List<String>): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, fileName)
        val doc = PdfDocument()
        val paint = Paint().apply { textSize = 11f }
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNum).create())
        var y = 44f

        for (rawLine in lines) {
            val wrapped = rawLine.chunked(78)
            for (segment in wrapped.ifEmpty { listOf("") }) {
                if (y > 800f) {
                    doc.finishPage(page)
                    pageNum += 1
                    page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNum).create())
                    y = 44f
                }
                page.canvas.drawText(segment, 36f, y, paint)
                y += 16f
            }
        }
        doc.finishPage(page)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }
}
