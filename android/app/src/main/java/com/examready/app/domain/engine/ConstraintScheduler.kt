package com.examready.app.domain.engine

import com.examready.app.domain.model.ReadinessBreakdown
import com.examready.app.domain.model.SchedulePlanSummary
import com.examready.app.domain.model.StudyPlanItem
import com.examready.app.domain.model.TopicRecord
import com.examready.app.domain.model.TopicStatus
import java.time.LocalDate
import java.util.UUID
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object ConstraintScheduler {
    fun generateStudySchedule(
        ownerId: String,
        topics: List<TopicRecord>,
        dailyHours: Double,
        examDate: String?,
        startDate: LocalDate = LocalDate.now()
    ): SchedulePlanSummary {
        val daysRemaining = min(PriorityEngine.daysUntil(examDate), 90)
        val effectiveDailyMinutes = max(dailyHours, 0.5) * 60.0
        val studyCapacityPerDay = (effectiveDailyMinutes * 0.8).roundToInt()
        val availableHours = ((daysRemaining * effectiveDailyMinutes) / 60.0 * 10).roundToInt() / 10.0

        val ranked = PriorityEngine.rankTopicsByPriority(topics, examDate)
            .filter { it.topic.status != TopicStatus.MASTERED.label }

        val requiredMinutes = ranked.sumOf { it.topic.estimatedMinutes } * 1.2
        val requiredHours = ((requiredMinutes / 60.0) * 10).roundToInt() / 10.0
        val feasible = requiredHours <= availableHours

        val items = mutableListOf<StudyPlanItem>()
        var dayOffset = 0
        var dayUsedMinutes = 0

        ranked.take(21).forEachIndexed { idx, priorityResult ->
            val duration = min(max(priorityResult.topic.estimatedMinutes, 30), 90)
            if (dayUsedMinutes + duration > studyCapacityPerDay && dayUsedMinutes > 0) {
                dayOffset += 1
                dayUsedMinutes = 0
            }
            val dateStr = startDate.plusDays(dayOffset.toLong()).toString()
            items.add(
                StudyPlanItem(
                    id = "plan_${UUID.randomUUID().toString().take(8)}_$idx",
                    ownerId = ownerId,
                    subjectId = priorityResult.topic.subjectId,
                    subjectName = priorityResult.topic.subjectName,
                    topicId = priorityResult.topic.id,
                    topicName = priorityResult.topic.name,
                    scheduledDate = dateStr,
                    scheduledTime = "6:00 PM",
                    durationMinutes = duration,
                    type = if (priorityResult.topic.status == TopicStatus.NEEDS_REVISION.label) "revision" else "study",
                    status = if (dayOffset == 0) "in_progress" else "planned",
                    priorityScore = priorityResult.score.coerceIn(0, 1000),
                    reason = priorityResult.reason
                )
            )
            dayUsedMinutes += duration
        }

        val suggestions = mutableListOf<String>()
        if (!feasible) {
            val neededDaily = ceil((requiredHours / max(daysRemaining, 1)) * 2.0) / 2.0
            suggestions.add("Increase daily study time from ${dailyHours}h to ${neededDaily}h/day.")
            suggestions.add("Prioritise High-priority chapters first (representing ~70% of historical marks).")
            suggestions.add("Trim lower-frequency chapters into rapid MCQ revision blocks.")
        }

        return SchedulePlanSummary(
            items = items,
            feasible = feasible,
            requiredHours = requiredHours,
            availableHours = availableHours,
            equalDistributionNote = "Equal distribution assigns ~${(effectiveDailyMinutes / max(ranked.size, 1)).roundToInt()}m/topic regardless of marks.",
            weightedPriorityNote = "Weighted-priority orders topics by marks & weakness without capping daily load.",
            constraintBasedNote = "Constraint-based scheduling (active) caps daily blocks at ${studyCapacityPerDay}m and keeps a 20% revision buffer.",
            suggestions = suggestions
        )
    }

    fun rescheduleItemToDate(
        items: List<StudyPlanItem>,
        itemId: String,
        targetDate: String
    ): List<StudyPlanItem> = items.map { item ->
        if (item.id == itemId) item.copy(scheduledDate = targetDate, status = "planned")
        else item
    }
}

data class LearningSignal(
    val quizScorePct: Int? = null,
    val writtenScorePct: Int? = null,
    val recallCorrect: Boolean? = null,
    val confidenceRating: Int? = null
)

object Sm2RetentionEngine {
    fun updateTopicMasteryAndSM2(topic: TopicRecord, signal: LearningSignal): TopicRecord {
        val quiz = signal.quizScorePct ?: topic.lastQuizScore ?: topic.masteryScore
        val written = signal.writtenScorePct ?: topic.lastWrittenScore ?: quiz
        val recall = when (signal.recallCorrect) {
            null -> quiz
            true -> 95
            false -> 25
        }
        val conf = ((signal.confidenceRating ?: topic.confidenceRating ?: 3) / 5.0) * 100.0

        var newMastery = (quiz * 0.40 + written * 0.25 + recall * 0.20 + conf * 0.15).roundToInt()
        if (signal.recallCorrect == false) newMastery = min(newMastery, 58)
        if (signal.writtenScorePct != null && signal.writtenScorePct < 50) newMastery = min(newMastery, 60)

        val effectiveScore = when {
            signal.recallCorrect == false -> 25
            signal.writtenScorePct != null -> signal.writtenScorePct
            signal.quizScorePct != null -> signal.quizScorePct
            else -> newMastery
        }

        val quality = when {
            effectiveScore >= 90 -> 5
            effectiveScore >= 75 -> 4
            effectiveScore >= 60 -> 3
            effectiveScore >= 40 -> 2
            else -> 1
        }

        var repetitions = topic.sm2Repetitions
        var easeFactor = topic.sm2EaseFactor
        var interval = topic.sm2Interval

        if (quality < 3) {
            repetitions = 0
            interval = 1
        } else {
            interval = when (repetitions) {
                0 -> 1
                1 -> 6
                else -> (interval * easeFactor).roundToInt()
            }
            repetitions += 1
        }

        easeFactor = max(
            1.3,
            ((easeFactor + (0.1 - (5 - quality) * (0.08 + (5 - quality) * 0.02))) * 100).roundToInt() / 100.0
        )

        val nextDate = LocalDate.now().plusDays(interval.toLong()).toString()
        val nextStatus = when {
            quality < 3 || newMastery < 60 -> TopicStatus.NEEDS_REVISION.label
            newMastery >= 85 && repetitions >= 2 -> TopicStatus.MASTERED.label
            topic.status == TopicStatus.NOT_STARTED.label -> TopicStatus.STUDIED.label
            else -> topic.status
        }

        return topic.copy(
            masteryScore = newMastery.coerceIn(0, 100),
            sm2Interval = interval,
            sm2EaseFactor = easeFactor,
            sm2Repetitions = repetitions,
            lastRevisedAt = LocalDate.now().toString(),
            nextRevisionAt = nextDate,
            status = nextStatus,
            lastQuizScore = signal.quizScorePct ?: topic.lastQuizScore,
            lastWrittenScore = signal.writtenScorePct ?: topic.lastWrittenScore,
            confidenceRating = signal.confidenceRating ?: topic.confidenceRating
        )
    }

    fun computeReadinessScore(
        topics: List<TopicRecord>,
        quizAttemptsCount: Int,
        avgQuizPct: Int,
        avgWrittenPct: Int
    ): ReadinessBreakdown {
        if (topics.isEmpty()) return ReadinessBreakdown()
        val studiedCount = topics.count {
            it.status == TopicStatus.STUDIED.label || it.status == TopicStatus.MASTERED.label
        }
        val coverage = ((studiedCount.toDouble() / topics.size) * 100).roundToInt()
        val avgMastery = (topics.sumOf { it.masteryScore }.toDouble() / topics.size).roundToInt()
        val consistency = min(100, quizAttemptsCount * 15)
        val written = if (avgWrittenPct > 0) avgWrittenPct else (avgMastery * 0.9).roundToInt()
        val quiz = if (avgQuizPct > 0) avgQuizPct else avgMastery

        val total = (coverage * 0.25 + avgMastery * 0.25 + quiz * 0.25 + written * 0.15 + consistency * 0.10).roundToInt()
        return ReadinessBreakdown(
            total = total.coerceIn(0, 100),
            coverage = coverage,
            retention = avgMastery,
            quiz = quiz,
            written = written,
            consistency = consistency
        )
    }
}
