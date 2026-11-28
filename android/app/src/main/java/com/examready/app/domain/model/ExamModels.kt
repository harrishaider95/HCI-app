package com.examready.app.domain.model

enum class UserRole(val value: String) {
    STUDENT("student"),
    TEACHER("teacher"),
    PARENT("parent"),
    ADMIN("admin")
}

enum class PreparationLevel(val label: String) {
    JUST_STARTING("Just starting"),
    SOME_DONE("Some done"),
    MOSTLY_DONE("Mostly done"),
    REVISING("Revising");

    companion object {
        fun fromLabel(raw: String?): PreparationLevel =
            entries.firstOrNull { it.label == raw } ?: SOME_DONE
    }
}

enum class TopicStatus(val label: String) {
    NOT_STARTED("Not Started"),
    IN_PROGRESS("In Progress"),
    STUDIED("Studied"),
    NEEDS_REVISION("Needs Revision"),
    MASTERED("Mastered");

    companion object {
        fun fromLabel(raw: String?): TopicStatus =
            entries.firstOrNull { it.label == raw } ?: NOT_STARTED
    }
}

enum class DifficultyLevel(val label: String) {
    EASY("Easy"),
    MEDIUM("Medium"),
    HARD("Hard");

    companion object {
        fun fromLabel(raw: String?): DifficultyLevel =
            entries.firstOrNull { it.label == raw } ?: MEDIUM
    }
}

enum class PriorityTier(val label: String) {
    HIGH("High"),
    MEDIUM("Medium"),
    LOWER("Lower")
}

data class UserProfile(
    val uid: String = "",
    val displayName: String = "Hamza Raza",
    val email: String = "",
    val role: String = "student",
    val examCategory: String = "Pakistani Board",
    val board: String = "Punjab (BISE Lahore)",
    val classLevel: String = "Part 2 (Class 12)",
    val group: String = "Pre-Engineering",
    val examDate: String = "2027-04-15",
    val examYear: Int = 2027,
    val dailyHours: Double = 3.0,
    val targetMarks: Int = 520,
    val language: String = "en",
    val textSize: String = "normal",
    val onboardingCompleted: Boolean = false,
    val socialEnabled: Boolean = false,
    val studyStreak: Int = 9,
    val reminderTime: String = "18:00",
    val quietHoursEnabled: Boolean = true,
    val testReminder1Day: Boolean = true,
    val testReminder1Hour: Boolean = true,
    val weeklySummaryEmail: Boolean = false,
    val surpriseEnabled: Boolean = true,
    val surpriseDailyMax: Int = 2,
    val autoUpdateGuessPaper: Boolean = true
)

data class SubjectRecord(
    val id: String,
    val ownerId: String,
    val name: String,
    val colorHex: String,
    val examDate: String? = null,
    val targetMarks: Int = 85,
    val preparationLevel: String = PreparationLevel.SOME_DONE.label
)

data class TopicRecord(
    val id: String,
    val ownerId: String,
    val subjectId: String,
    val subjectName: String,
    val chapterNumber: Int = 1,
    val name: String,
    val description: String = "",
    val difficulty: String = DifficultyLevel.MEDIUM.label,
    val estimatedMinutes: Int = 45,
    val actualMinutes: Int = 0,
    val historicalMarks: Int = 8,
    val frequencyCount: Int = 4,
    val totalPapersAnalyzed: Int = 6,
    val status: String = TopicStatus.NOT_STARTED.label,
    val confidenceRating: Int? = null,
    val masteryScore: Int = 45,
    val lastQuizScore: Int? = null,
    val lastWrittenScore: Int? = null,
    val sm2Interval: Int = 1,
    val sm2EaseFactor: Double = 2.5,
    val sm2Repetitions: Int = 0,
    val nextRevisionAt: String? = null,
    val lastRevisedAt: String? = null,
    val weakConcepts: List<String> = emptyList(),
    val keyPoints: List<String> = emptyList()
)

data class PriorityBreakdown(
    val historicalWeight: Int,
    val weaknessWeight: Int,
    val urgencyWeight: Int,
    val revisionWeight: Int,
    val efficiencyWeight: Int
)

data class PriorityResult(
    val topic: TopicRecord,
    val score: Int,
    val tier: PriorityTier,
    val reason: String,
    val breakdown: PriorityBreakdown
)

data class StudyPlanItem(
    val id: String,
    val ownerId: String,
    val subjectId: String? = null,
    val subjectName: String,
    val topicId: String? = null,
    val topicName: String,
    val scheduledDate: String,
    val scheduledTime: String = "6:00 PM",
    val durationMinutes: Int = 45,
    val type: String = "study", // study, revision, quiz, paper
    val status: String = "planned", // planned, in_progress, done, missed
    val priorityScore: Int = 0,
    val reason: String = ""
)

data class SchedulePlanSummary(
    val items: List<StudyPlanItem>,
    val feasible: Boolean,
    val requiredHours: Double,
    val availableHours: Double,
    val equalDistributionNote: String,
    val weightedPriorityNote: String,
    val constraintBasedNote: String,
    val suggestions: List<String>
)

data class StudySessionRecord(
    val id: String,
    val ownerId: String,
    val subjectName: String,
    val topicId: String? = null,
    val topicName: String,
    val durationMinutes: Int,
    val mode: String = "pomodoro",
    val createdAtIso: String = ""
)

data class MarkingPoint(
    val point: String,
    val marks: Int
)

data class QuestionBankItem(
    val id: String,
    val subjectName: String,
    val chapterName: String,
    val subtopic: String = "",
    val type: String, // MCQ, Short, Long, Numerical
    val questionText: String,
    val options: List<String> = emptyList(),
    val correctIndex: Int = 0,
    val explanation: String = "",
    val commonMistake: String = "",
    val hint: String = "",
    val modelAnswer: String = "",
    val markingScheme: List<MarkingPoint> = emptyList(),
    val marks: Int = 1,
    val sourceType: String = "Past paper", // Past paper | AI-drafted
    val boardYear: String? = null,
    val yearsAsked: List<Int> = emptyList(),
    val likelihood: String = "High"
)

data class QuizAttemptRecord(
    val id: String,
    val ownerId: String,
    val title: String,
    val mode: String, // chapter_quiz, past_paper, mock_test, custom_test, guess_paper, surprise_recall
    val subjectName: String,
    val topicId: String? = null,
    val score: Int,
    val totalMarks: Int,
    val percentage: Int,
    val correctCount: Int = 0,
    val incorrectCount: Int = 0,
    val unattemptedCount: Int = 0,
    val timeTakenSeconds: Int = 0,
    val weakTopics: List<String> = emptyList(),
    val createdAtIso: String = ""
)

data class RubricCriterion(
    val criterion: String,
    val maxMarks: Double,
    val awardedMarks: Double,
    val comment: String
)

data class AnswerEvaluationRecord(
    val id: String,
    val ownerId: String,
    val examType: String = "Board Exam",
    val board: String = "BISE Lahore",
    val subjectName: String,
    val chapterName: String = "",
    val questionText: String,
    val extractedHandwriting: String = "",
    val totalMarks: Int,
    val estimatedMarks: Double,
    val rubricSourceLabel: String = "",
    val rubricBreakdown: List<RubricCriterion> = emptyList(),
    val correctPoints: List<String> = emptyList(),
    val missedPoints: List<String> = emptyList(),
    val incorrectPoints: List<String> = emptyList(),
    val examinerExpectations: String = "",
    val improvementTips: List<String> = emptyList(),
    val modelAnswer: String = "",
    val createdAtIso: String = ""
)

data class SimilarQuestionDto(
    val question: String = "",
    val options: List<String> = emptyList(),
    val correctIndex: Int = 0,
    val explanation: String = ""
)

data class AiTutorSessionRecord(
    val id: String,
    val ownerId: String,
    val subjectName: String,
    val chapterName: String = "",
    val questionType: String = "Numerical",
    val extractedQuestion: String,
    val conceptRequired: String = "",
    val steps: List<String> = emptyList(),
    val finalAnswer: String,
    val commonMistakes: List<String> = emptyList(),
    val similarQuestion: SimilarQuestionDto? = null,
    val createdAtIso: String = ""
)

data class ExtractedPaperQuestion(
    val type: String,
    val questionText: String,
    val chapterOrTopic: String,
    val marks: Int,
    val options: List<String> = emptyList(),
    val modelAnswer: String = ""
)

data class PastPaperRecord(
    val id: String,
    val ownerId: String,
    val board: String,
    val examType: String = "Part 2 (Class 12)",
    val subjectName: String,
    val year: Int,
    val paperType: String = "Annual",
    val title: String,
    val totalMarks: Int = 50,
    val questionsCount: Int = 34,
    val extractedQuestions: List<ExtractedPaperQuestion> = emptyList(),
    val topicCounts: Map<String, Int> = emptyMap(),
    val status: String = "Not attempted"
)

data class NotificationRecord(
    val id: String,
    val ownerId: String,
    val category: String, // lesson, test, revision, recall, challenge, community, progress
    val title: String,
    val body: String,
    val actionRoute: String? = null,
    val read: Boolean = false,
    val snoozedUntilIso: String? = null,
    val createdAtLabel: String = "Today"
)

data class FriendRequestRecord(
    val id: String,
    val fromUid: String,
    val fromName: String,
    val toUid: String,
    val toName: String,
    val status: String // pending, accepted, rejected, blocked
)

data class ChallengeQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class ChallengeRecord(
    val id: String,
    val creatorId: String,
    val creatorName: String,
    val opponentId: String,
    val opponentName: String,
    val subjectName: String,
    val topicName: String,
    val questions: List<ChallengeQuestion> = emptyList(),
    val creatorScore: Int? = null,
    val creatorTimeSeconds: Int? = null,
    val creatorCompleted: Boolean = false,
    val opponentScore: Int? = null,
    val opponentTimeSeconds: Int? = null,
    val opponentCompleted: Boolean = false,
    val status: String = "pending"
)

data class CommunityQuestionRecord(
    val id: String,
    val authorId: String,
    val authorName: String,
    val subjectName: String,
    val chapterName: String = "",
    val topicName: String = "",
    val title: String,
    val body: String,
    val status: String = "open", // open, answered, flagged
    val answerCount: Int = 0
)

data class CommunityAnswerRecord(
    val id: String,
    val questionId: String,
    val authorId: String,
    val authorName: String,
    val body: String,
    val verificationLabel: String = "Student Answer - Not Checked"
)

data class SharedPortalSnapshot(
    val board: String = "Punjab (BISE Lahore)",
    val classLevel: String = "Part 2 (Class 12)",
    val examDate: String = "2027-04-15",
    val syllabusCoveredPct: Int = 21,
    val studyStreak: Int = 9,
    val totalHoursThisWeek: Double = 9.5,
    val averageQuizScore: Int = 72,
    val averageWrittenScore: Int = 68,
    val weakTopics: List<String> = emptyList(),
    val upcomingSessions: List<String> = emptyList(),
    val updatedLabel: String = "Just now"
)

data class SharedAccessRecord(
    val id: String,
    val studentId: String,
    val studentName: String,
    val viewerEmail: String,
    val viewerRole: String, // teacher | parent
    val shareScores: Boolean = true,
    val shareStudyHours: Boolean = true,
    val shareWeakTopics: Boolean = true,
    val shareSchedule: Boolean = false,
    val active: Boolean = true,
    val snapshot: SharedPortalSnapshot = SharedPortalSnapshot()
)

data class ModerationReportRecord(
    val id: String,
    val reporterId: String,
    val targetType: String,
    val targetId: String,
    val reason: String,
    val status: String = "open"
)

data class ReadinessBreakdown(
    val total: Int = 0,
    val coverage: Int = 0,
    val retention: Int = 0,
    val quiz: Int = 0,
    val written: Int = 0,
    val consistency: Int = 0
)

data class MockExamConfig(
    val title: String,
    val subjectName: String,
    val sourceMode: String, // past_paper, guess_paper, custom, topic_set
    val chapterNames: List<String>,
    val sectionType: String, // Full paper, MCQs only, Short only, Long only
    val durationMinutes: Int, // 0 = untimed
    val questions: List<QuestionBankItem>
)

data class MockExamDraft(
    val draftId: String,
    val configTitle: String,
    val subjectName: String,
    val remainingSeconds: Int,
    val currentQuestionIndex: Int,
    val mcqAnswers: Map<String, Int>,
    val textAnswers: Map<String, String>,
    val flaggedIds: Set<String>,
    val savedAgoLabel: String = "Saved just now",
    val isPaused: Boolean = false
)

data class ExamAnswerReviewItem(
    val question: QuestionBankItem,
    val userMcqIndex: Int?,
    val userText: String?,
    val earnedMarks: Int,
    val isCorrect: Boolean
)

data class MockExamResult(
    val title: String,
    val subjectName: String,
    val score: Int,
    val totalMarks: Int,
    val percentage: Int,
    val previousPercentage: Int,
    val sectionBreakdown: Map<String, Pair<Int, Int>>,
    val chapterBreakdown: Map<String, Pair<Int, Int>>,
    val weakChapters: List<String>,
    val reviews: List<ExamAnswerReviewItem>
)

data class PredictedTopicSummary(
    val topic: TopicRecord,
    val likelihood: PriorityTier,
    val confidencePct: Int,
    val yearsAppeared: List<Int>,
    val rationale: String,
    val evidenceSteps: List<String>
)

data class GuessPaperModel(
    val year: Int = 2027,
    val subjectName: String,
    val generatedDateLabel: String = "Updated today",
    val sectionAMcqs: List<QuestionBankItem>,
    val sectionBShort: List<QuestionBankItem>,
    val sectionCLong: List<QuestionBankItem>
)

data class LearningResourceItem(
    val title: String,
    val url: String,
    val source: String,
    val type: String
)

data class LearningResourcesBundle(
    val summary: String,
    val resources: List<LearningResourceItem>
)
