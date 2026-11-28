package com.examready.app.domain.engine

import com.examready.app.domain.model.PriorityBreakdown
import com.examready.app.domain.model.PriorityResult
import com.examready.app.domain.model.PriorityTier
import com.examready.app.domain.model.TopicRecord
import com.examready.app.domain.model.TopicStatus
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class PriorityWeights(
    val historical: Double = 0.35,
    val weakness: Double = 0.30,
    val urgency: Double = 0.15,
    val revision: Double = 0.15,
    val efficiency: Double = 0.05
)

object PriorityEngine {
    fun daysUntil(dateStr: String?): Int {
        if (dateStr.isNullOrBlank()) return 70
        return try {
            val target = LocalDate.parse(dateStr.take(10))
            val diff = ChronoUnit.DAYS.between(LocalDate.now(), target).toInt()
            max(diff, 1)
        } catch (_: Exception) {
            70
        }
    }

    fun computeTopicPriority(
        topic: TopicRecord,
        examDate: String? = null,
        weights: PriorityWeights = PriorityWeights()
    ): PriorityResult {
        val days = daysUntil(examDate)
        val maxMarks = 15.0
        val marksNorm = min(topic.historicalMarks / maxMarks, 1.0)
        val freqNorm = if (topic.totalPapersAnalyzed > 0) {
            min(topic.frequencyCount.toDouble() / topic.totalPapersAnalyzed, 1.0)
        } else {
            0.5
        }
        val historicalScore = marksNorm * 0.6 + freqNorm * 0.4
        val weaknessScore = max(0.0, min(1.0, (100 - topic.masteryScore) / 100.0))
        val urgencyScore = max(0.15, min(1.0, 1.0 - days / 120.0))

        val nowIso = Instant.now().toString()
        val isOverdueRevision = !topic.nextRevisionAt.isNullOrBlank() && topic.nextRevisionAt <= nowIso
        val revisionScore = when {
            topic.status == TopicStatus.NEEDS_REVISION.label || isOverdueRevision -> 1.0
            topic.status == TopicStatus.IN_PROGRESS.label -> 0.65
            topic.status == TopicStatus.NOT_STARTED.label -> 0.5
            topic.status == TopicStatus.MASTERED.label -> 0.05
            else -> 0.2
        }

        val efficiencyScore = min(1.0, (topic.historicalMarks / max(topic.estimatedMinutes, 15).toDouble()) * 3.5)

        val rawScore = historicalScore * weights.historical +
            weaknessScore * weights.weakness +
            urgencyScore * weights.urgency +
            revisionScore * weights.revision +
            efficiencyScore * weights.efficiency

        val isDoneHighMastery = topic.status == TopicStatus.MASTERED.label ||
            (topic.status == TopicStatus.STUDIED.label && !isOverdueRevision && topic.masteryScore >= 75)

        val finalScore = if (isDoneHighMastery) (rawScore * 35).roundToInt() else (rawScore * 100).roundToInt()

        val tier = when {
            finalScore >= 62 -> PriorityTier.HIGH
            finalScore >= 42 -> PriorityTier.MEDIUM
            else -> PriorityTier.LOWER
        }

        val reasons = mutableListOf<String>()
        if (topic.totalPapersAnalyzed > 0) {
            reasons.add("appeared in ${topic.frequencyCount} of ${topic.totalPapersAnalyzed} analysed papers (${topic.historicalMarks} marks)")
        } else {
            reasons.add("carries ${topic.historicalMarks} expected marks")
        }

        when {
            topic.status == TopicStatus.NEEDS_REVISION.label || isOverdueRevision ->
                reasons.add("revision is due (current mastery ${topic.masteryScore}%)")
            topic.lastQuizScore != null && topic.lastQuizScore < 75 ->
                reasons.add("your last quiz score was ${topic.lastQuizScore}%")
            topic.status == TopicStatus.NOT_STARTED.label ->
                reasons.add("you have not started it yet")
            else ->
                reasons.add("current mastery is ${topic.masteryScore}%")
        }

        if (days <= 45) {
            reasons.add("exam is $days days away")
        }

        return PriorityResult(
            topic = topic,
            score = finalScore,
            tier = tier,
            reason = "Recommended because it ${reasons.joinToString(", ")}.",
            breakdown = PriorityBreakdown(
                historicalWeight = (historicalScore * weights.historical * 100).roundToInt(),
                weaknessWeight = (weaknessScore * weights.weakness * 100).roundToInt(),
                urgencyWeight = (urgencyScore * weights.urgency * 100).roundToInt(),
                revisionWeight = (revisionScore * weights.revision * 100).roundToInt(),
                efficiencyWeight = (efficiencyScore * weights.efficiency * 100).roundToInt()
            )
        )
    }

    fun rankTopicsByPriority(topics: List<TopicRecord>, examDate: String? = null): List<PriorityResult> {
        return topics.map { computeTopicPriority(it, examDate) }
            .sortedWith(compareBy<PriorityResult> {
                it.topic.status == TopicStatus.MASTERED.label || it.topic.status == TopicStatus.STUDIED.label
            }.thenByDescending { it.score })
    }
}
