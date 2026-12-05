package com.examready.app.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import android.util.Base64
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.examready.app.AppContainer
import com.examready.app.data.local.AiTutorSessionEntity
import com.examready.app.data.local.AnswerEvaluationEntity
import com.examready.app.data.local.ExamDraftEntity
import com.examready.app.data.local.LocalUserPreferences
import com.examready.app.data.local.NotificationEntity
import com.examready.app.data.local.PaperBundleEntity
import com.examready.app.data.local.QuizAttemptEntity
import com.examready.app.data.local.StudyPlanEntity
import com.examready.app.data.local.StudySessionEntity
import com.examready.app.data.local.SubjectEntity
import com.examready.app.data.local.TopicEntity
import com.examready.app.data.remote.AnalyzePaperRequest
import com.examready.app.data.remote.CommunityDraftRequest
import com.examready.app.data.remote.EvaluateAnswerRequest
import com.examready.app.data.remote.ExamTemplates
import com.examready.app.data.remote.ExtractSyllabusRequest
import com.examready.app.data.remote.ExtractedSyllabusTopicDto
import com.examready.app.data.remote.GenerateQuizRequest
import com.examready.app.data.remote.ImagePayload
import com.examready.app.data.remote.LearningResourcesRequest
import com.examready.app.data.remote.SolveQuestionRequest
import com.examready.app.domain.engine.ConstraintScheduler
import com.examready.app.domain.engine.LearningSignal
import com.examready.app.domain.engine.PredictionAndGuessEngine
import com.examready.app.domain.engine.PriorityEngine
import com.examready.app.domain.engine.Sm2RetentionEngine
import com.examready.app.domain.model.AiTutorSessionRecord
import com.examready.app.domain.model.AnswerEvaluationRecord
import com.examready.app.domain.model.ChallengeQuestion
import com.examready.app.domain.model.ChallengeRecord
import com.examready.app.domain.model.CommunityAnswerRecord
import com.examready.app.domain.model.CommunityQuestionRecord
import com.examready.app.domain.model.ExamAnswerReviewItem
import com.examready.app.domain.model.ExtractedPaperQuestion
import com.examready.app.domain.model.FriendRequestRecord
import com.examready.app.domain.model.GuessPaperModel
import com.examready.app.domain.model.LearningResourcesBundle
import com.examready.app.domain.model.MockExamConfig
import com.examready.app.domain.model.MockExamDraft
import com.examready.app.domain.model.MockExamResult
import com.examready.app.domain.model.ModerationReportRecord
import com.examready.app.domain.model.NotificationRecord
import com.examready.app.domain.model.PastPaperRecord
import com.examready.app.domain.model.PredictedTopicSummary
import com.examready.app.domain.model.PriorityResult
import com.examready.app.domain.model.QuestionBankItem
import com.examready.app.domain.model.QuizAttemptRecord
import com.examready.app.domain.model.ReadinessBreakdown
import com.examready.app.domain.model.RubricCriterion
import com.examready.app.domain.model.SchedulePlanSummary
import com.examready.app.domain.model.SharedAccessRecord
import com.examready.app.domain.model.SharedPortalSnapshot
import com.examready.app.domain.model.SimilarQuestionDto
import com.examready.app.domain.model.StudyPlanItem
import com.examready.app.domain.model.StudySessionRecord
import com.examready.app.domain.model.SubjectRecord
import com.examready.app.domain.model.TopicRecord
import com.examready.app.domain.model.TopicStatus
import com.examready.app.domain.model.UserProfile
import com.examready.app.util.GoogleSignInHelper
import com.examready.app.util.PdfExporter
import com.examready.app.worker.ReminderScheduler
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.io.File
import java.time.LocalDate
import java.util.UUID
import kotlin.math.roundToInt

enum class StudySortOption(val label: String) {
    STUDY_ORDER("Study order"),
    MARKS("Marks"),
    CHAPTER_NUMBER("Chapter number")
}

enum class StudyFilterOption(val label: String) {
    ALL("All"),
    NOT_STARTED("Not started"),
    DONE("Done")
}

data class ActiveChapterQuizState(
    val topicId: String = "",
    val topicName: String = "",
    val subjectName: String = "",
    val questions: List<QuestionBankItem> = emptyList(),
    val currentIndex: Int = 0,
    val selectedOptionIndex: Int? = null,
    val checked: Boolean = false,
    val showHint: Boolean = false,
    val answers: Map<String, Int> = emptyMap(),
    val completed: Boolean = false,
    val correctCount: Int = 0,
    val previousBestPct: Int = 60,
    val wrongItems: List<QuestionBankItem> = emptyList()
)

data class ExamReadyUiState(
    val isAuthenticated: Boolean = false,
    val isAuthLoading: Boolean = false,
    val isEmailVerified: Boolean = true,
    val isDemoMode: Boolean = false,
    val isAdmin: Boolean = false,
    val isFirstLaunchHome: Boolean = false,
    val isOffline: Boolean = false,
    val simulateErrorState: Boolean = false,
    val loadingMessage: String? = null,
    val errorMessage: String? = null,
    val toastMessage: String? = null,

    // Auth UI state
    val resetPasswordEmail: String = "",
    val authError: String? = null,

    // Profile & preferences
    val profile: UserProfile = UserProfile(),
    val prefs: LocalUserPreferences = LocalUserPreferences(),

    // Study & Planning
    val subjects: List<SubjectRecord> = emptyList(),
    val topics: List<TopicRecord> = emptyList(),
    val studyPlan: List<StudyPlanItem> = emptyList(),
    val planSummary: SchedulePlanSummary? = null,
    val studySessions: List<StudySessionRecord> = emptyList(),
    val selectedStudySubject: String = "Physics",
    val studySort: StudySortOption = StudySortOption.STUDY_ORDER,
    val studyFilter: StudyFilterOption = StudyFilterOption.ALL,

    // Assessments & Practice
    val questionBank: List<QuestionBankItem> = ExamTemplates.SAMPLE_QUESTION_BANK,
    val pastPapers: List<PastPaperRecord> = emptyList(),
    val quizAttempts: List<QuizAttemptRecord> = emptyList(),
    val activeChapterQuiz: ActiveChapterQuizState? = null,
    val activeMockConfig: MockExamConfig? = null,
    val activeMockDraft: MockExamDraft? = null,
    val latestExamResult: MockExamResult? = null,

    // Predictions & Guess Paper
    val selectedPredictionSubject: String = "Physics",
    val predictedTopics: List<PredictedTopicSummary> = emptyList(),
    val guessPaper: GuessPaperModel = PredictionAndGuessEngine.buildGuessPaper2027("Physics", ExamTemplates.SAMPLE_QUESTION_BANK),

    // Notifications
    val notifications: List<NotificationRecord> = emptyList(),
    val quickRecallQuestion: QuestionBankItem? = null,

    // AI Tutor & Handwritten Answer Checker & Resources
    val aiTutorOcrText: String = "",
    val aiTutorClarityNote: String? = null,
    val aiTutorPendingBase64: String? = null,
    val aiTutorPendingMime: String? = null,
    val aiTutorResult: AiTutorSessionRecord? = null,
    val aiTutorHistory: List<AiTutorSessionRecord> = emptyList(),

    val checkerOcrText: String = "",
    val checkerClarityNote: String? = null,
    val checkerPendingImages: List<ImagePayload> = emptyList(),
    val checkerResult: AnswerEvaluationRecord? = null,
    val checkerHistory: List<AnswerEvaluationRecord> = emptyList(),

    val extractedSyllabusPreview: List<ExtractedSyllabusTopicDto> = emptyList(),
    val learningResourcesBundle: LearningResourcesBundle? = null,

    // Pomodoro Timer
    val timerRunning: Boolean = false,
    val timerSecondsLeft: Int = 25 * 60,
    val timerTotalMinutes: Int = 25,
    val timerTopicId: String? = null,

    // Social & Portals
    val inviteCode: String = "DEMO-HAMZA",
    val friends: List<FriendRequestRecord> = emptyList(),
    val challenges: List<ChallengeRecord> = emptyList(),
    val communityQuestions: List<CommunityQuestionRecord> = emptyList(),
    val communityAnswers: Map<String, List<CommunityAnswerRecord>> = emptyMap(),
    val sharedAccessList: List<SharedAccessRecord> = emptyList(),
    val incomingSharedPortals: List<SharedAccessRecord> = emptyList(),
    val moderationReports: List<ModerationReportRecord> = emptyList()
) {
    val rankedTopics: List<PriorityResult>
        get() = PriorityEngine.rankTopicsByPriority(topics, profile.examDate)

    val topPriorityTopic: PriorityResult?
        get() = rankedTopics.firstOrNull()

    val daysToExam: Int
        get() = PriorityEngine.daysUntil(profile.examDate)

    val syllabusCoveredPct: Int
        get() {
            if (topics.isEmpty()) return 0
            val done = topics.count {
                it.status == TopicStatus.STUDIED.label || it.status == TopicStatus.MASTERED.label
            }
            return ((done.toDouble() / topics.size) * 100).roundToInt()
        }

    val averageScorePct: Int
        get() {
            if (quizAttempts.isEmpty()) return 0
            return (quizAttempts.sumOf { it.percentage }.toDouble() / quizAttempts.size).roundToInt()
        }

    val readiness: ReadinessBreakdown
        get() {
            val writtenAvg = if (checkerHistory.isEmpty()) 0
            else (checkerHistory.sumOf { (it.estimatedMarks / it.totalMarks.coerceAtLeast(1)) * 100 } / checkerHistory.size).roundToInt()
            return Sm2RetentionEngine.computeReadinessScore(topics, quizAttempts.size, averageScorePct, writtenAvg)
        }

    val unreadNotificationCount: Int
        get() = notifications.count { !it.read }
}

class ExamReadyViewModel(
    application: Application,
    private val container: AppContainer
) : AndroidViewModel(application) {

    private val gson = Gson()
    private val _uiState = MutableStateFlow(ExamReadyUiState())
    val uiState: StateFlow<ExamReadyUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var mockTimerJob: Job? = null

    init {
        observeConnectivityAndPrefs()
        observeRoomCaches()
        resolveColdStartAuth()
    }

    private fun observeConnectivityAndPrefs() {
        viewModelScope.launch {
            combine(
                container.connectivityObserver.isOnline,
                container.preferencesStore.preferences
            ) { online, prefs -> online to prefs }.collect { (online, prefs) ->
                _uiState.update { state ->
                    state.copy(
                        isOffline = !online,
                        prefs = prefs,
                        profile = state.profile.copy(
                            language = prefs.language,
                            textSize = if (prefs.largeText) "large" else "normal",
                            quietHoursEnabled = prefs.quietHoursEnabled,
                            reminderTime = prefs.studyReminderTime,
                            testReminder1Day = prefs.testReminder1Day,
                            testReminder1Hour = prefs.testReminder1Hour,
                            weeklySummaryEmail = prefs.weeklySummaryEmail,
                            surpriseEnabled = prefs.quickRecallEnabled,
                            surpriseDailyMax = prefs.quickRecallDailyMax,
                            autoUpdateGuessPaper = prefs.autoUpdateGuessPaper
                        )
                    )
                }
            }
        }
    }

    private fun canSyncRemote(): Boolean =
        !_uiState.value.isDemoMode &&
            _uiState.value.isEmailVerified &&
            container.auth.currentUser != null

    private fun ensureAiAccessOrError(): Boolean {
        val state = _uiState.value
        return when {
            state.isDemoMode || container.auth.currentUser == null -> {
                _uiState.update { it.copy(errorMessage = "Sign in with an account to use AI features.") }
                false
            }
            !state.isEmailVerified -> {
                _uiState.update { it.copy(errorMessage = "Verify your email from Home to unlock AI tools.") }
                false
            }
            else -> true
        }
    }

    private fun observeRoomCaches() {
        val db = container.database
        viewModelScope.launch {
            db.examDraftDao().observeLatestDraft().collect { entity ->
                val currentUid = _uiState.value.profile.uid
                val scopedEntity = entity?.takeIf {
                    currentUid.isBlank() || it.ownerId.isBlank() || it.ownerId == currentUid
                }
                val draft = scopedEntity?.let {
                    val mcqMap: Map<String, Int> = gson.fromJson(
                        it.mcqAnswersJson,
                        object : TypeToken<Map<String, Int>>() {}.type
                    ) ?: emptyMap()
                    val textMap: Map<String, String> = gson.fromJson(
                        it.textAnswersJson,
                        object : TypeToken<Map<String, String>>() {}.type
                    ) ?: emptyMap()
                    val flagSet: Set<String> = gson.fromJson(
                        it.flaggedIdsJson,
                        object : TypeToken<Set<String>>() {}.type
                    ) ?: emptySet()
                    val secsAgo = ((System.currentTimeMillis() - it.savedAtMillis) / 1000).coerceAtLeast(1)
                    MockExamDraft(
                        draftId = it.draftId,
                        configTitle = it.configTitle,
                        subjectName = it.subjectName,
                        remainingSeconds = it.remainingSeconds,
                        currentQuestionIndex = it.currentQuestionIndex,
                        mcqAnswers = mcqMap,
                        textAnswers = textMap,
                        flaggedIds = flagSet,
                        savedAgoLabel = if (secsAgo < 60) "Saved ${secsAgo}s ago" else "Saved ${secsAgo / 60}m ago",
                        isPaused = it.isPaused
                    )
                }
                _uiState.update { it.copy(activeMockDraft = draft) }
            }
        }
    }

    // ------------------------------------------------------------------
    // Authentication & Onboarding (Screens 1–6)
    // ------------------------------------------------------------------
    fun signUp(fullName: String, email: String, password: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(loadingMessage = "Creating your account...", authError = null) }
            try {
                val res = container.auth.createUserWithEmailAndPassword(email.trim(), password).await()
                val user = res.user ?: throw IllegalStateException("Account creation failed.")
                val cleanName = fullName.trim().ifEmpty { "Student" }
                runCatching {
                    user.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(cleanName).build()).await()
                }
                runCatching { user.sendEmailVerification().await() }
                val profile = UserProfile(
                    uid = user.uid,
                    displayName = cleanName,
                    email = email.trim(),
                    onboardingCompleted = false,
                    studyStreak = 0
                )
                container.preferencesStore.setOnboardedUid("")
                if (user.isEmailVerified) {
                    runCatching { container.firestoreRepo.saveUserProfile(profile) }
                }
                initializeCleanNewUserWorkspace(profile)
                _uiState.update {
                    it.copy(
                        loadingMessage = null,
                        isAuthenticated = true,
                        isAuthLoading = false,
                        isEmailVerified = user.isEmailVerified,
                        isDemoMode = false,
                        isAdmin = false,
                        isFirstLaunchHome = true,
                        toastMessage = if (!user.isEmailVerified) "Verification email sent to ${user.email}" else null
                    )
                }
                onSuccess()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        loadingMessage = null,
                        authError = e.message ?: "Could not create account. Check your details."
                    )
                }
            }
        }
    }

    fun logIn(email: String, password: String, keepLoggedIn: Boolean, onSuccess: (Boolean) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(loadingMessage = "Signing in...", authError = null) }
            try {
                container.preferencesStore.setKeepLoggedIn(keepLoggedIn)
                val res = container.auth.signInWithEmailAndPassword(email.trim(), password).await()
                val user = res.user ?: throw IllegalStateException("Login failed.")
                runCatching { user.reload().await() }
                val remoteProfile = if (user.isEmailVerified) {
                    runCatching { container.firestoreRepo.fetchUserProfile(user.uid) }.getOrNull()
                } else null
                val localPrefs = container.preferencesStore.preferences.first()
                val onboarded = remoteProfile?.onboardingCompleted ?: (localPrefs.onboardedUid == user.uid)
                val profile = remoteProfile ?: UserProfile(
                    uid = user.uid,
                    displayName = user.displayName ?: "Student",
                    email = user.email ?: email.trim(),
                    onboardingCompleted = onboarded,
                    studyStreak = 0
                )
                val isAdmin = container.firestoreRepo.checkIsAdmin(user.uid, user.email)
                _uiState.update {
                    it.copy(
                        profile = profile,
                        isAuthenticated = true,
                        isAuthLoading = false,
                        isEmailVerified = user.isEmailVerified,
                        isDemoMode = false,
                        isAdmin = isAdmin
                    )
                }
                restoreExistingUserWorkspace(user.uid, profile, user.isEmailVerified)
                syncVerifiedAccount()
                _uiState.update { it.copy(loadingMessage = null) }
                onSuccess(_uiState.value.profile.onboardingCompleted)
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        loadingMessage = null,
                        authError = e.message ?: "Incorrect email or password."
                    )
                }
            }
        }
    }

    fun signInWithGoogle(context: Context, onSuccess: (Boolean) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(loadingMessage = "Connecting Google account...", authError = null) }
            val tokenResult = GoogleSignInHelper.getGoogleIdToken(context)
            val idToken = tokenResult.getOrElse { err ->
                _uiState.update {
                    it.copy(
                        loadingMessage = null,
                        authError = err.message ?: "Google Sign-In failed."
                    )
                }
                return@launch
            }
            try {
                container.preferencesStore.setKeepLoggedIn(true)
                val cred = GoogleAuthProvider.getCredential(idToken, null)
                val res = container.auth.signInWithCredential(cred).await()
                val user = res.user ?: throw IllegalStateException("Google authentication failed.")
                runCatching { user.reload().await() }
                val remoteProfile = if (user.isEmailVerified) {
                    runCatching { container.firestoreRepo.fetchUserProfile(user.uid) }.getOrNull()
                } else null
                val localPrefs = container.preferencesStore.preferences.first()
                val onboarded = remoteProfile?.onboardingCompleted ?: (localPrefs.onboardedUid == user.uid)
                val profile = remoteProfile ?: UserProfile(
                    uid = user.uid,
                    displayName = user.displayName ?: "Student",
                    email = user.email ?: "",
                    onboardingCompleted = onboarded,
                    studyStreak = 0
                )
                if (remoteProfile == null && user.isEmailVerified) {
                    runCatching { container.firestoreRepo.saveUserProfile(profile) }
                }
                val isAdmin = container.firestoreRepo.checkIsAdmin(user.uid, user.email)
                _uiState.update {
                    it.copy(
                        profile = profile,
                        isAuthenticated = true,
                        isAuthLoading = false,
                        isEmailVerified = user.isEmailVerified,
                        isDemoMode = false,
                        isAdmin = isAdmin,
                        toastMessage = "Signed in as ${profile.displayName}"
                    )
                }
                if (profile.onboardingCompleted || remoteProfile != null) {
                    restoreExistingUserWorkspace(user.uid, profile, user.isEmailVerified)
                } else {
                    initializeCleanNewUserWorkspace(profile)
                }
                syncVerifiedAccount()
                _uiState.update { it.copy(loadingMessage = null) }
                onSuccess(_uiState.value.profile.onboardingCompleted)
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        loadingMessage = null,
                        authError = e.message ?: "Could not sign in with Google."
                    )
                }
            }
        }
    }

    fun enterDemoWorkspace(onSuccess: (Boolean) -> Unit) {
        val demoProfile = UserProfile(
            uid = "demo_hamza_raza",
            displayName = "Hamza Raza",
            email = "hamza.raza@student.pk",
            board = "Punjab (BISE Lahore)",
            classLevel = "Part 2 (Class 12)",
            group = "Pre-Engineering",
            examDate = LocalDate.now().plusDays(70).toString(),
            dailyHours = 3.0,
            onboardingCompleted = true,
            studyStreak = 9
        )
        loadDemoWorkspace(demoProfile)
        _uiState.update {
            it.copy(
                isAuthenticated = true,
                isAuthLoading = false,
                isEmailVerified = true,
                isDemoMode = true,
                isAdmin = false,
                authError = null
            )
        }
        onSuccess(true)
    }

    fun sendPasswordReset(email: String, onSent: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(loadingMessage = "Sending reset link...", authError = null) }
            try {
                val trimmed = email.trim()
                if (trimmed.isBlank() || !trimmed.contains("@")) {
                    throw IllegalArgumentException("Enter a valid email address to reset your password.")
                }
                container.auth.sendPasswordResetEmail(trimmed).await()
                _uiState.update { it.copy(loadingMessage = null, resetPasswordEmail = trimmed, toastMessage = "Password reset email sent.") }
                onSent()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        loadingMessage = null,
                        authError = e.message ?: "Could not send password reset link."
                    )
                }
            }
        }
    }

    fun refreshEmailVerification() {
        val user = container.auth.currentUser ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(loadingMessage = "Checking verification status...") }
            runCatching { user.reload().await() }
            val verified = user.isEmailVerified
            val isAdmin = if (verified) container.firestoreRepo.checkIsAdmin(user.uid, user.email) else false
            _uiState.update {
                it.copy(
                    loadingMessage = null,
                    isEmailVerified = verified,
                    isAdmin = isAdmin,
                    toastMessage = if (verified) "Email verified! Cloud sync & AI tools unlocked." else "Email is not verified yet. Check your inbox."
                )
            }
            if (verified) {
                val current = _uiState.value
                runCatching {
                    container.firestoreRepo.saveUserProfile(current.profile)
                    container.firestoreRepo.saveSubjectsBatch(user.uid, current.subjects)
                    container.firestoreRepo.saveTopicsBatch(user.uid, current.topics)
                    if (current.studyPlan.isNotEmpty()) {
                        container.firestoreRepo.saveStudyPlanBatch(user.uid, current.studyPlan)
                    }
                    container.firestoreRepo.saveNotificationsBatch(user.uid, current.notifications)
                    current.pastPapers.forEach { container.firestoreRepo.savePastPaper(user.uid, it) }
                }
                loadSocialAndPortalsData()
            }
        }
    }

    fun resendVerificationEmail() {
        val user = container.auth.currentUser ?: return
        viewModelScope.launch {
            runCatching { user.sendEmailVerification().await() }
                .onSuccess { _uiState.update { it.copy(toastMessage = "Verification link sent to ${user.email}.") } }
                .onFailure { e -> _uiState.update { it.copy(errorMessage = e.message ?: "Could not resend verification email.") } }
        }
    }

    fun dismissFirstLaunchHome() {
        _uiState.update { it.copy(isFirstLaunchHome = false) }
    }

    fun updateOnboardingExam(
        category: String,
        board: String,
        classLevel: String,
        group: String,
        includedSubjectNames: List<String> = emptyList()
    ) {
        val uid = _uiState.value.profile.uid.ifEmpty { "demo_hamza_raza" }
        val allSubjects = ExamTemplates.seedSubjects(uid, group)
        val filteredSubjects = if (includedSubjectNames.isEmpty()) {
            allSubjects
        } else {
            allSubjects.filter { it.name in includedSubjectNames }.ifEmpty { allSubjects }
        }
        _uiState.update {
            it.copy(
                profile = it.profile.copy(
                    examCategory = category,
                    board = board,
                    classLevel = classLevel,
                    group = group
                ),
                subjects = filteredSubjects,
                selectedStudySubject = filteredSubjects.firstOrNull()?.name ?: it.selectedStudySubject,
                selectedPredictionSubject = filteredSubjects.firstOrNull()?.name ?: it.selectedPredictionSubject
            )
        }
    }

    fun updateSubjectPreparation(subjectId: String, level: String) {
        _uiState.update { state ->
            state.copy(
                subjects = state.subjects.map {
                    if (it.id == subjectId) it.copy(preparationLevel = level) else it
                }
            )
        }
    }

    fun completeOnboarding(
        examDate: String,
        dailyHours: Double,
        reminderEnabled: Boolean,
        reminderTime: String,
        testReminder1Day: Boolean = true,
        weeklySummaryEmail: Boolean = false
    ) {
        viewModelScope.launch {
            val current = _uiState.value.profile
            val uid = current.uid.ifEmpty { "demo_hamza_raza" }
            val updated = current.copy(
                examDate = examDate,
                dailyHours = dailyHours,
                reminderTime = reminderTime,
                testReminder1Day = testReminder1Day,
                weeklySummaryEmail = weeklySummaryEmail,
                onboardingCompleted = true
            )
            container.preferencesStore.updateReminderSettings(
                studyEnabled = reminderEnabled,
                missedDayEnabled = _uiState.value.prefs.missedDayReminderEnabled,
                reminderTime = reminderTime,
                test1Day = testReminder1Day,
                test1Hour = updated.testReminder1Hour,
                weeklyEmail = weeklySummaryEmail,
                quietHours = updated.quietHoursEnabled,
                quickRecallEnabled = updated.surpriseEnabled,
                quickRecallMax = updated.surpriseDailyMax
            )
            if (reminderEnabled) {
                ReminderScheduler.scheduleDaily(getApplication())
            } else {
                ReminderScheduler.cancel(getApplication())
            }
            container.preferencesStore.setOnboardedUid(uid)
            val subjects = _uiState.value.subjects.ifEmpty {
                ExamTemplates.seedSubjects(uid, updated.group)
            }
            val topics = _uiState.value.topics.ifEmpty {
                ExamTemplates.seedTopics(uid, subjects)
            }
            val papers = _uiState.value.pastPapers.ifEmpty {
                ExamTemplates.seedPastPapers(uid)
            }
            val notifs = _uiState.value.notifications.ifEmpty {
                ExamTemplates.seedNotifications(uid)
            }
            val schedule = ConstraintScheduler.generateStudySchedule(
                ownerId = uid,
                topics = topics,
                dailyHours = dailyHours,
                examDate = examDate
            )
            _uiState.update {
                it.copy(
                    profile = updated,
                    subjects = subjects,
                    topics = topics,
                    studyPlan = schedule.items,
                    planSummary = schedule,
                    pastPapers = papers,
                    notifications = notifs,
                    predictedTopics = PredictionAndGuessEngine.buildPredictedTopics(topics, it.selectedPredictionSubject),
                    guessPaper = PredictionAndGuessEngine.buildGuessPaper2027(it.selectedPredictionSubject, it.questionBank),
                    isFirstLaunchHome = true
                )
            }
            persistSubjectsToRoom(subjects)
            persistTopicsToRoom(topics)
            persistPastPapersToRoom(papers)
            persistNotificationsToRoom(notifs)
            persistStudyPlanToRoomAndRemote(uid, schedule.items)
            if (canSyncRemote()) {
                runCatching {
                    container.firestoreRepo.saveUserProfile(updated)
                    container.firestoreRepo.saveSubjectsBatch(uid, subjects)
                    container.firestoreRepo.saveTopicsBatch(uid, topics)
                    container.firestoreRepo.saveNotificationsBatch(uid, notifs)
                    papers.forEach { container.firestoreRepo.savePastPaper(uid, it) }
                }
            }
        }
    }

    /**
     * Makes sure a VERIFIED account has its profile saved in Firestore and an invite code.
     * Runs after sign-in, on app start and as soon as verification is detected.
     */
    private suspend fun syncVerifiedAccount() {
        val user = container.auth.currentUser ?: return
        if (!canSyncRemote()) return
        val repo = container.firestoreRepo
        val fetched = runCatching { repo.fetchUserProfile(user.uid) }
        if (fetched.isSuccess && fetched.getOrNull() == null) {
            val current = _uiState.value
            val base = current.profile.copy(
                uid = user.uid,
                displayName = current.profile.displayName.ifBlank { user.displayName ?: "Student" },
                email = current.profile.email.ifBlank { user.email ?: "" }
            )
            runCatching { repo.saveUserProfile(base) }
            runCatching { repo.saveSubjectsBatch(user.uid, current.subjects) }
            runCatching { repo.saveTopicsBatch(user.uid, current.topics) }
            if (current.studyPlan.isNotEmpty()) runCatching { repo.saveStudyPlanBatch(user.uid, current.studyPlan) }
        }
        loadSocialAndPortalsData()
    }

    /** Called every few seconds while the email is still unverified, so the app notices by itself. */
    fun silentVerificationCheck() {
        val user = container.auth.currentUser ?: return
        if (_uiState.value.isEmailVerified || _uiState.value.isDemoMode) return
        viewModelScope.launch {
            runCatching { user.reload().await() }
            if (user.isEmailVerified) refreshEmailVerification()
        }
    }

    private fun resolveColdStartAuth() {
        val currentUser = container.auth.currentUser
        if (currentUser == null) {
            _uiState.update { it.copy(isAuthLoading = false, isAuthenticated = false) }
            return
        }
        _uiState.update { it.copy(isAuthLoading = true) }
        viewModelScope.launch {
            val prefs = container.preferencesStore.preferences.first()
            if (!prefs.keepLoggedIn) {
                container.auth.signOut()
                _uiState.update { it.copy(isAuthLoading = false, isAuthenticated = false) }
                return@launch
            }
            val reloadRes = runCatching { currentUser.reload().await() }
            if (reloadRes.exceptionOrNull() is FirebaseAuthInvalidUserException) {
                container.auth.signOut()
                _uiState.update { it.copy(isAuthLoading = false, isAuthenticated = false) }
                return@launch
            }
            val remote = if (currentUser.isEmailVerified) {
                runCatching { container.firestoreRepo.fetchUserProfile(currentUser.uid) }.getOrNull()
            } else null
            val onboarded = remote?.onboardingCompleted ?: (prefs.onboardedUid == currentUser.uid)
            val profile = remote ?: UserProfile(
                uid = currentUser.uid,
                displayName = currentUser.displayName ?: "Student",
                email = currentUser.email ?: "",
                board = "Punjab (BISE Lahore)",
                classLevel = "Part 2 (Class 12)",
                group = "Pre-Engineering",
                examDate = LocalDate.now().plusDays(70).toString(),
                dailyHours = 3.0,
                onboardingCompleted = onboarded,
                studyStreak = 0
            )
            val isAdmin = container.firestoreRepo.checkIsAdmin(currentUser.uid, currentUser.email)
            _uiState.update {
                it.copy(
                    profile = profile,
                    isAuthenticated = true,
                    isEmailVerified = currentUser.isEmailVerified,
                    isDemoMode = false,
                    isAdmin = isAdmin
                )
            }
            if (profile.onboardingCompleted || remote != null) {
                restoreExistingUserWorkspace(currentUser.uid, profile, currentUser.isEmailVerified)
            } else {
                initializeCleanNewUserWorkspace(profile)
            }
            syncVerifiedAccount()
            _uiState.update { it.copy(isAuthLoading = false) }
        }
    }

    private suspend fun initializeCleanNewUserWorkspace(profile: UserProfile) {
        val uid = profile.uid
        _uiState.update {
            it.copy(
                profile = profile,
                isFirstLaunchHome = true,
                subjects = emptyList(),
                topics = emptyList(),
                studyPlan = emptyList(),
                planSummary = null,
                studySessions = emptyList(),
                pastPapers = emptyList(),
                quizAttempts = emptyList(),
                notifications = emptyList(),
                aiTutorHistory = emptyList(),
                checkerHistory = emptyList(),
                predictedTopics = emptyList(),
                communityQuestions = emptyList(),
                communityAnswers = emptyMap(),
                sharedAccessList = emptyList()
            )
        }
        if (uid.isNotBlank()) {
            val roomSubjects = container.database.subjectDao().getByOwner(uid)
            if (roomSubjects.isNotEmpty()) {
                restoreWorkspaceFromRoom(uid, profile)
            }
        }
    }

    private suspend fun restoreExistingUserWorkspace(uid: String, profile: UserProfile, isVerified: Boolean) {
        restoreWorkspaceFromRoom(uid, profile)
        if (isVerified) {
            syncWorkspaceFromFirestore(uid, profile)
        }
        // Only if onboarding was marked completed but both Room & Firestore had zero topics,
        // initialize the user's curriculum once without injecting fake quiz attempts.
        val current = _uiState.value
        if (current.profile.onboardingCompleted && current.topics.isEmpty()) {
            val subjects = current.subjects.ifEmpty { ExamTemplates.seedSubjects(uid, current.profile.group) }
            val topics = ExamTemplates.seedTopics(uid, subjects)
            val papers = current.pastPapers.ifEmpty { ExamTemplates.seedPastPapers(uid) }
            val notifs = current.notifications.ifEmpty { ExamTemplates.seedNotifications(uid) }
            val schedule = ConstraintScheduler.generateStudySchedule(uid, topics, current.profile.dailyHours, current.profile.examDate)
            _uiState.update {
                it.copy(
                    subjects = subjects,
                    topics = topics,
                    studyPlan = schedule.items,
                    planSummary = schedule,
                    pastPapers = papers,
                    notifications = notifs,
                    predictedTopics = PredictionAndGuessEngine.buildPredictedTopics(topics, it.selectedPredictionSubject),
                    guessPaper = PredictionAndGuessEngine.buildGuessPaper2027(it.selectedPredictionSubject, it.questionBank)
                )
            }
            persistSubjectsToRoom(subjects)
            persistTopicsToRoom(topics)
            persistPastPapersToRoom(papers)
            persistNotificationsToRoom(notifs)
            persistStudyPlanToRoomAndRemote(uid, schedule.items)
            if (isVerified) {
                runCatching {
                    container.firestoreRepo.saveSubjectsBatch(uid, subjects)
                    container.firestoreRepo.saveTopicsBatch(uid, topics)
                    container.firestoreRepo.saveNotificationsBatch(uid, notifs)
                }
            }
        }
    }

    private suspend fun restoreWorkspaceFromRoom(uid: String, profile: UserProfile) {
        val db = container.database
        val subjects = db.subjectDao().getByOwner(uid).map {
            SubjectRecord(it.id, it.ownerId, it.name, it.colorHex, it.examDate, it.targetMarks, it.preparationLevel)
        }
        val topics = db.topicDao().getByOwner(uid).map {
            TopicRecord(
                id = it.id,
                ownerId = it.ownerId,
                subjectId = it.subjectId,
                subjectName = it.subjectName,
                chapterNumber = it.chapterNumber,
                name = it.name,
                description = it.description,
                difficulty = it.difficulty,
                estimatedMinutes = it.estimatedMinutes,
                actualMinutes = it.actualMinutes,
                historicalMarks = it.historicalMarks,
                frequencyCount = it.frequencyCount,
                totalPapersAnalyzed = it.totalPapersAnalyzed,
                status = it.status,
                confidenceRating = it.confidenceRating,
                masteryScore = it.masteryScore,
                lastQuizScore = it.lastQuizScore,
                lastWrittenScore = it.lastWrittenScore,
                sm2Interval = it.sm2Interval,
                sm2EaseFactor = it.sm2EaseFactor,
                sm2Repetitions = it.sm2Repetitions,
                nextRevisionAt = it.nextRevisionAt,
                lastRevisedAt = it.lastRevisedAt,
                weakConcepts = gson.fromJson(it.weakConceptsJson, object : TypeToken<List<String>>() {}.type) ?: emptyList(),
                keyPoints = gson.fromJson(it.keyPointsJson, object : TypeToken<List<String>>() {}.type) ?: emptyList()
            )
        }
        val planItems = db.studyPlanDao().getByOwner(uid).map {
            StudyPlanItem(
                it.id, it.ownerId, it.subjectId, it.subjectName, it.topicId, it.topicName,
                it.scheduledDate, it.scheduledTime, it.durationMinutes, it.type, it.status,
                it.priorityScore, it.reason
            )
        }
        val notifs = db.notificationDao().getByOwner(uid).map {
            NotificationRecord(it.id, it.ownerId, it.category, it.title, it.body, it.actionRoute, it.read, it.snoozedUntilIso, it.createdAtLabel)
        }
        val papers = db.paperBundleDao().getByOwner(uid).map {
            PaperBundleEntityMapper.toDomain(it, gson)
        }
        val attempts = db.quizAttemptDao().getByOwner(uid).map {
            QuizAttemptRecord(
                it.id, it.ownerId, it.title, it.mode, it.subjectName, it.topicId,
                it.score, it.totalMarks, it.percentage, it.correctCount, it.incorrectCount,
                it.unattemptedCount, it.timeTakenSeconds,
                gson.fromJson(it.weakTopicsJson, object : TypeToken<List<String>>() {}.type) ?: emptyList(),
                it.createdAtIso
            )
        }
        val sessions = db.studySessionDao().getByOwner(uid).map {
            StudySessionRecord(it.id, it.ownerId, it.subjectName, it.topicId, it.topicName, it.durationMinutes, it.mode, it.createdAtIso)
        }
        val tutorHistory = db.aiTutorSessionDao().getByOwner(uid).map {
            AiTutorSessionRecord(
                it.id, it.ownerId, it.subjectName, it.chapterName, it.questionType,
                it.extractedQuestion, it.conceptRequired,
                gson.fromJson(it.stepsJson, object : TypeToken<List<String>>() {}.type) ?: emptyList(),
                it.finalAnswer,
                gson.fromJson(it.commonMistakesJson, object : TypeToken<List<String>>() {}.type) ?: emptyList(),
                it.similarQuestionJson?.let { j -> runCatching { gson.fromJson(j, SimilarQuestionDto::class.java) }.getOrNull() },
                it.createdAtIso
            )
        }
        val evalHistory = db.answerEvaluationDao().getByOwner(uid).map {
            AnswerEvaluationRecord(
                it.id, it.ownerId, it.examType, it.board, it.subjectName, it.chapterName,
                it.questionText, it.extractedHandwriting, it.totalMarks, it.estimatedMarks,
                it.rubricSourceLabel,
                gson.fromJson(it.rubricBreakdownJson, object : TypeToken<List<RubricCriterion>>() {}.type) ?: emptyList(),
                gson.fromJson(it.correctPointsJson, object : TypeToken<List<String>>() {}.type) ?: emptyList(),
                gson.fromJson(it.missedPointsJson, object : TypeToken<List<String>>() {}.type) ?: emptyList(),
                gson.fromJson(it.incorrectPointsJson, object : TypeToken<List<String>>() {}.type) ?: emptyList(),
                it.examinerExpectations,
                gson.fromJson(it.improvementTipsJson, object : TypeToken<List<String>>() {}.type) ?: emptyList(),
                it.modelAnswer,
                it.createdAtIso
            )
        }

        val planSummary = if (planItems.isNotEmpty() && topics.isNotEmpty()) {
            ConstraintScheduler.generateStudySchedule(uid, topics, profile.dailyHours, profile.examDate).copy(items = planItems)
        } else null
        val activeSub = subjects.firstOrNull()?.name ?: _uiState.value.selectedStudySubject

        _uiState.update {
            it.copy(
                profile = profile,
                isFirstLaunchHome = !profile.onboardingCompleted,
                subjects = subjects,
                topics = topics,
                studyPlan = planItems,
                planSummary = planSummary,
                studySessions = sessions,
                pastPapers = papers,
                quizAttempts = attempts,
                notifications = notifs,
                aiTutorHistory = tutorHistory,
                checkerHistory = evalHistory,
                selectedStudySubject = activeSub,
                selectedPredictionSubject = activeSub,
                predictedTopics = if (topics.isNotEmpty()) PredictionAndGuessEngine.buildPredictedTopics(topics, activeSub) else emptyList(),
                guessPaper = PredictionAndGuessEngine.buildGuessPaper2027(activeSub, it.questionBank)
            )
        }
    }

    private suspend fun syncWorkspaceFromFirestore(uid: String, fallbackProfile: UserProfile) {
        val repo = container.firestoreRepo
        val remoteProfile = runCatching { repo.fetchUserProfile(uid) }.getOrNull() ?: fallbackProfile
        val remoteSubjects = runCatching { repo.fetchSubjects(uid) }.getOrNull()
        val remoteTopics = runCatching { repo.fetchTopics(uid) }.getOrNull()
        val remotePlan = runCatching { repo.fetchStudyPlan(uid) }.getOrNull()
        val remoteAttempts = runCatching { repo.fetchQuizAttempts(uid) }.getOrNull()
        val remoteSessions = runCatching { repo.fetchStudySessions(uid) }.getOrNull()
        val remoteTutor = runCatching { repo.fetchAiTutorSessions(uid) }.getOrNull()
        val remoteEvals = runCatching { repo.fetchAnswerEvaluations(uid) }.getOrNull()
        val remotePapers = runCatching { repo.fetchPastPapers(uid) }.getOrNull()
        val remoteNotifs = runCatching { repo.fetchNotifications(uid) }.getOrNull()

        val subjects = remoteSubjects?.takeIf { it.isNotEmpty() } ?: _uiState.value.subjects
        val topics = remoteTopics?.takeIf { it.isNotEmpty() } ?: _uiState.value.topics
        val planItems = remotePlan?.takeIf { it.isNotEmpty() } ?: _uiState.value.studyPlan
        val attempts = remoteAttempts ?: _uiState.value.quizAttempts
        val sessions = remoteSessions ?: _uiState.value.studySessions
        val tutor = remoteTutor ?: _uiState.value.aiTutorHistory
        val evals = remoteEvals ?: _uiState.value.checkerHistory
        val papers = remotePapers?.takeIf { it.isNotEmpty() } ?: _uiState.value.pastPapers
        val notifs = remoteNotifs?.takeIf { it.isNotEmpty() } ?: _uiState.value.notifications

        val activeSub = subjects.firstOrNull()?.name ?: _uiState.value.selectedStudySubject
        val planSummary = if (planItems.isNotEmpty() && topics.isNotEmpty()) {
            ConstraintScheduler.generateStudySchedule(uid, topics, remoteProfile.dailyHours, remoteProfile.examDate).copy(items = planItems)
        } else _uiState.value.planSummary

        _uiState.update {
            it.copy(
                profile = remoteProfile,
                isFirstLaunchHome = !remoteProfile.onboardingCompleted,
                subjects = subjects,
                topics = topics,
                studyPlan = planItems,
                planSummary = planSummary,
                studySessions = sessions,
                pastPapers = papers,
                quizAttempts = attempts,
                notifications = notifs,
                aiTutorHistory = tutor,
                checkerHistory = evals,
                selectedStudySubject = activeSub,
                selectedPredictionSubject = activeSub,
                predictedTopics = if (topics.isNotEmpty()) PredictionAndGuessEngine.buildPredictedTopics(topics, activeSub) else emptyList(),
                guessPaper = PredictionAndGuessEngine.buildGuessPaper2027(activeSub, it.questionBank)
            )
        }

        if (remoteProfile.onboardingCompleted) {
            container.preferencesStore.setOnboardedUid(uid)
        }
        persistSubjectsToRoom(subjects)
        persistTopicsToRoom(topics)
        persistStudyPlanToRoomOnly(planItems)
        persistPastPapersToRoom(papers)
        persistNotificationsToRoom(notifs)
        persistQuizAttemptsToRoom(attempts)
        persistStudySessionsToRoom(sessions)
        persistAiTutorSessionsToRoom(tutor)
        persistAnswerEvaluationsToRoom(evals)
        loadSocialAndPortalsData()
    }

    private fun loadDemoWorkspace(profile: UserProfile) {
        val uid = profile.uid
        val subjects = ExamTemplates.seedSubjects(uid, profile.group)
        val topics = ExamTemplates.seedTopics(uid, subjects)
        val planSummary = ConstraintScheduler.generateStudySchedule(uid, topics, profile.dailyHours, profile.examDate)
        val papers = ExamTemplates.seedPastPapers(uid)
        val notifs = ExamTemplates.seedNotifications(uid)
        val attempts = listOf(
            QuizAttemptRecord("qa_1", uid, "Electrostatics Quiz", "chapter_quiz", "Physics", "top_phy_ch11_5", 8, 10, 80, 8, 2, 0, 320),
            QuizAttemptRecord("qa_2", uid, "Current Electricity Quiz", "chapter_quiz", "Physics", "top_phy_ch12_0", 7, 10, 70, 7, 3, 0, 410),
            QuizAttemptRecord("qa_3", uid, "Physics 2024 Past Paper", "past_paper", "Physics", null, 31, 50, 62, 12, 17, 0, 2900)
        )
        val sampleCommunity = listOf(
            CommunityQuestionRecord(
                id = "cq_1",
                authorId = "student_ali",
                authorName = "Ali Hassan",
                subjectName = "Physics",
                chapterName = "Current Electricity",
                title = "Sign convention in Kirchhoff's Loop Rule?",
                body = "When moving from negative to positive terminal across a cell, should ΔV be taken as +E or -E?",
                status = "answered",
                answerCount = 2
            )
        )
        val sampleAnswers = mapOf(
            "cq_1" to listOf(
                CommunityAnswerRecord(
                    id = "ca_1",
                    questionId = "cq_1",
                    authorId = "teacher_sana",
                    authorName = "Prof. Sana Tariq",
                    body = "Going from negative (-) to positive (+) terminal is a potential rise, so take +E. Crossing a resistor in the direction of current gives -IR.",
                    verificationLabel = "Checked by Teacher"
                ),
                CommunityAnswerRecord(
                    id = "ca_2",
                    questionId = "cq_1",
                    authorId = "ai_helper",
                    authorName = "ExamReady AI Draft",
                    body = "Remember: trace the loop consistently clockwise or counter-clockwise. Potential rise (+E) vs potential drop (-IR).",
                    verificationLabel = "AI Suggested Answer - Not Verified"
                )
            )
        )
        val sampleShared = listOf(
            SharedAccessRecord(
                id = "share_parent_1",
                studentId = uid,
                studentName = profile.displayName,
                viewerEmail = "parent@examready.pk",
                viewerRole = "parent",
                shareScores = true,
                shareStudyHours = true,
                shareWeakTopics = true,
                shareSchedule = true,
                active = true,
                snapshot = SharedPortalSnapshot(
                    board = profile.board,
                    classLevel = profile.classLevel,
                    examDate = profile.examDate,
                    syllabusCoveredPct = 21,
                    studyStreak = profile.studyStreak,
                    totalHoursThisWeek = 9.5,
                    averageQuizScore = 72,
                    weakTopics = listOf("Current Electricity (52%)", "Integration (40%)"),
                    upcomingSessions = listOf("Current Electricity · 6:00 PM Today", "Electromagnetic Induction · Tomorrow")
                )
            )
        )

        _uiState.update {
            it.copy(
                profile = profile,
                isFirstLaunchHome = false,
                subjects = subjects,
                topics = topics,
                studyPlan = planSummary.items,
                planSummary = planSummary,
                pastPapers = papers,
                quizAttempts = attempts,
                notifications = notifs,
                predictedTopics = PredictionAndGuessEngine.buildPredictedTopics(topics, "Physics"),
                guessPaper = PredictionAndGuessEngine.buildGuessPaper2027("Physics", it.questionBank),
                communityQuestions = sampleCommunity,
                communityAnswers = sampleAnswers,
                sharedAccessList = sampleShared
            )
        }

        viewModelScope.launch {
            persistSubjectsToRoom(subjects)
            persistTopicsToRoom(topics)
            persistStudyPlanToRoomOnly(planSummary.items)
            persistNotificationsToRoom(notifs)
            persistPastPapersToRoom(papers)
            persistQuizAttemptsToRoom(attempts)
        }
    }

    // ------------------------------------------------------------------
    // Study Order, Subjects/Topics CRUD, Timer, Bulk Import
    // ------------------------------------------------------------------
    fun selectStudySubject(subject: String) {
        _uiState.update { it.copy(selectedStudySubject = subject) }
    }

    fun updateStudySortAndFilter(sort: StudySortOption, filter: StudyFilterOption) {
        _uiState.update { it.copy(studySort = sort, studyFilter = filter) }
    }

    fun addOrUpdateTopic(topic: TopicRecord) {
        viewModelScope.launch {
            val uid = _uiState.value.profile.uid.ifEmpty { "demo_hamza_raza" }
            val updatedList = _uiState.value.topics.let { list ->
                if (list.any { it.id == topic.id }) list.map { if (it.id == topic.id) topic else it }
                else list + topic
            }
            _uiState.update {
                it.copy(
                    topics = updatedList,
                    predictedTopics = PredictionAndGuessEngine.buildPredictedTopics(updatedList, it.selectedPredictionSubject),
                    toastMessage = "Saved chapter: ${topic.name}"
                )
            }
            persistTopicsToRoom(updatedList)
            if (canSyncRemote()) {
                runCatching { container.firestoreRepo.saveTopic(uid, topic) }
            }
        }
    }

    fun addSubject(name: String, colorHex: String, targetMarks: Int) {
        viewModelScope.launch {
            val uid = _uiState.value.profile.uid.ifEmpty { "demo_hamza_raza" }
            val sub = SubjectRecord(
                id = "sub_${UUID.randomUUID().toString().take(8)}",
                ownerId = uid,
                name = name.trim(),
                colorHex = colorHex,
                targetMarks = targetMarks
            )
            val updated = _uiState.value.subjects + sub
            _uiState.update { it.copy(subjects = updated, toastMessage = "Added subject ${sub.name}") }
            persistSubjectsToRoom(updated)
            if (canSyncRemote()) {
                runCatching { container.firestoreRepo.saveSubject(uid, sub) }
            }
        }
    }

    fun markChapterDone(topicId: String) {
        val existing = _uiState.value.topics.firstOrNull { it.id == topicId } ?: return
        val updated = existing.copy(
            status = TopicStatus.STUDIED.label,
            masteryScore = maxOf(existing.masteryScore, 75)
        )
        addOrUpdateTopic(updated)
    }

    fun undoChapterStatus(topicId: String, previousStatus: String) {
        val existing = _uiState.value.topics.firstOrNull { it.id == topicId } ?: return
        addOrUpdateTopic(existing.copy(status = previousStatus))
    }

    fun startPomodoroTimer(minutes: Int, topicId: String?) {
        timerJob?.cancel()
        _uiState.update {
            it.copy(
                timerRunning = true,
                timerTotalMinutes = minutes,
                timerSecondsLeft = minutes * 60,
                timerTopicId = topicId
            )
        }
        timerJob = viewModelScope.launch {
            while (_uiState.value.timerSecondsLeft > 0 && _uiState.value.timerRunning) {
                delay(1000L)
                _uiState.update { it.copy(timerSecondsLeft = (it.timerSecondsLeft - 1).coerceAtLeast(0)) }
            }
            if (_uiState.value.timerSecondsLeft == 0) {
                completeTimerSession()
            }
        }
    }

    fun pauseOrResumeTimer() {
        val running = !_uiState.value.timerRunning
        _uiState.update { it.copy(timerRunning = running) }
        if (running) {
            timerJob?.cancel()
            timerJob = viewModelScope.launch {
                while (_uiState.value.timerSecondsLeft > 0 && _uiState.value.timerRunning) {
                    delay(1000L)
                    _uiState.update { it.copy(timerSecondsLeft = (it.timerSecondsLeft - 1).coerceAtLeast(0)) }
                }
            }
        }
    }

    fun completeTimerSession() {
        timerJob?.cancel()
        val state = _uiState.value
        val elapsedMins = ((state.timerTotalMinutes * 60 - state.timerSecondsLeft) / 60).coerceAtLeast(1)
        val topic = state.topics.firstOrNull { it.id == state.timerTopicId }
        val uid = state.profile.uid.ifEmpty { "demo_hamza_raza" }
        val session = StudySessionRecord(
            id = "sess_${UUID.randomUUID().toString().take(8)}",
            ownerId = uid,
            subjectName = topic?.subjectName ?: state.selectedStudySubject,
            topicId = topic?.id,
            topicName = topic?.name ?: "Focused Revision",
            durationMinutes = elapsedMins,
            mode = if (state.timerTotalMinutes == 25) "pomodoro" else "custom"
        )
        _uiState.update {
            it.copy(
                timerRunning = false,
                studySessions = listOf(session) + it.studySessions,
                toastMessage = "Logged $elapsedMins min study session"
            )
        }
        if (topic != null) {
            addOrUpdateTopic(topic.copy(actualMinutes = topic.actualMinutes + elapsedMins))
        }
        viewModelScope.launch {
            persistStudySessionsToRoom(listOf(session))
            if (canSyncRemote()) {
                runCatching { container.firestoreRepo.saveStudySession(uid, session) }
            }
        }
    }

    fun extractBulkSyllabus(rawText: String, fileUri: Uri?, subjectName: String, context: Context) {
        if (!ensureAiAccessOrError()) return
        viewModelScope.launch {
            _uiState.update { it.copy(loadingMessage = "Extracting chapters with AI...", errorMessage = null) }
            try {
                val (b64, mime) = fileUri?.let { encodeUriToBase64(context, it) } ?: (null to null)
                val res = container.aiApi.extractSyllabus(
                    ExtractSyllabusRequest(
                        text = rawText.ifBlank { null },
                        fileBase64 = b64,
                        mimeType = mime,
                        subjectName = subjectName,
                        board = _uiState.value.profile.board,
                        classLevel = _uiState.value.profile.classLevel
                    )
                )
                _uiState.update {
                    it.copy(
                        loadingMessage = null,
                        extractedSyllabusPreview = res.topics,
                        toastMessage = "Extracted ${res.topics.size} chapters — review before saving"
                    )
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(loadingMessage = null, errorMessage = e.message ?: "Syllabus extraction failed.") }
            }
        }
    }

    fun saveExtractedSyllabusTopics(subjectName: String) {
        val preview = _uiState.value.extractedSyllabusPreview
        if (preview.isEmpty()) return
        val uid = _uiState.value.profile.uid.ifEmpty { "demo_hamza_raza" }
        val subjectId = _uiState.value.subjects.firstOrNull { it.name == subjectName }?.id ?: "sub_${subjectName.lowercase()}"
        val newTopics = preview.mapIndexed { idx, dto ->
            TopicRecord(
                id = "top_${UUID.randomUUID().toString().take(8)}_$idx",
                ownerId = uid,
                subjectId = subjectId,
                subjectName = subjectName,
                chapterNumber = dto.chapterNumber,
                name = dto.name,
                description = dto.description,
                difficulty = dto.difficulty,
                estimatedMinutes = dto.estimatedMinutes,
                keyPoints = dto.keyPoints
            )
        }
        val merged = _uiState.value.topics + newTopics
        _uiState.update {
            it.copy(
                topics = merged,
                extractedSyllabusPreview = emptyList(),
                predictedTopics = PredictionAndGuessEngine.buildPredictedTopics(merged, it.selectedPredictionSubject),
                toastMessage = "Added ${newTopics.size} chapters to $subjectName"
            )
        }
        viewModelScope.launch {
            persistTopicsToRoom(merged)
            if (canSyncRemote()) {
                runCatching { container.firestoreRepo.saveTopicsBatch(uid, newTopics) }
            }
        }
    }

    // ------------------------------------------------------------------
    // Study Plan & Rescheduling (Screens 41–43)
    // ------------------------------------------------------------------
    fun rebuildStudyPlan(dailyHours: Double) {
        viewModelScope.launch {
            val uid = _uiState.value.profile.uid.ifEmpty { "demo_hamza_raza" }
            val updatedProfile = _uiState.value.profile.copy(dailyHours = dailyHours)
            val summary = ConstraintScheduler.generateStudySchedule(
                ownerId = uid,
                topics = _uiState.value.topics,
                dailyHours = dailyHours,
                examDate = updatedProfile.examDate
            )
            _uiState.update {
                it.copy(
                    profile = updatedProfile,
                    studyPlan = summary.items,
                    planSummary = summary,
                    toastMessage = "Study plan rebuilt for ${dailyHours}h/day"
                )
            }
            persistStudyPlanToRoomAndRemote(uid, summary.items)
        }
    }

    fun movePlanSessionDate(itemId: String, newDate: String) {
        viewModelScope.launch {
            val uid = _uiState.value.profile.uid.ifEmpty { "demo_hamza_raza" }
            val updated = ConstraintScheduler.rescheduleItemToDate(_uiState.value.studyPlan, itemId, newDate)
            _uiState.update { it.copy(studyPlan = updated, toastMessage = "Session moved to $newDate") }
            persistStudyPlanToRoomAndRemote(uid, updated)
        }
    }

    fun togglePlanSessionStatus(itemId: String) {
        viewModelScope.launch {
            val uid = _uiState.value.profile.uid.ifEmpty { "demo_hamza_raza" }
            val updated = _uiState.value.studyPlan.map {
                if (it.id == itemId) it.copy(status = if (it.status == "done") "planned" else "done")
                else it
            }
            _uiState.update { it.copy(studyPlan = updated) }
            persistStudyPlanToRoomAndRemote(uid, updated)
        }
    }

    fun addCustomPlanSession(subjectName: String, topicName: String, type: String, durationMinutes: Int, date: String) {
        viewModelScope.launch {
            val uid = _uiState.value.profile.uid.ifEmpty { "demo_hamza_raza" }
            val item = StudyPlanItem(
                id = "plan_custom_${UUID.randomUUID().toString().take(8)}",
                ownerId = uid,
                subjectName = subjectName,
                topicName = topicName,
                scheduledDate = date,
                durationMinutes = durationMinutes,
                type = type,
                status = "planned",
                reason = "Added manually to your study schedule"
            )
            val updated = listOf(item) + _uiState.value.studyPlan
            _uiState.update { it.copy(studyPlan = updated, toastMessage = "Added session: $topicName") }
            persistStudyPlanToRoomAndRemote(uid, updated)
        }
    }

    fun addWeakChaptersRevisionToPlan(weakChapters: List<String>) {
        if (weakChapters.isEmpty()) return
        weakChapters.forEachIndexed { idx, ch ->
            addCustomPlanSession(
                subjectName = _uiState.value.latestExamResult?.subjectName ?: "Physics",
                topicName = "$ch (Revision)",
                type = "revision",
                durationMinutes = 45,
                date = LocalDate.now().plusDays((idx + 1).toLong()).toString()
            )
        }
        _uiState.update { it.copy(toastMessage = "Added 3-day weak-chapter revision to your plan") }
    }

    // ------------------------------------------------------------------
    // Chapter Quiz & Self-Marking (Screens 14–18)
    // ------------------------------------------------------------------
    fun startChapterQuiz(topicId: String) {
        val topic = _uiState.value.topics.firstOrNull { it.id == topicId }
        val pool = _uiState.value.questionBank.filter {
            it.type == "MCQ" && (topic == null || it.chapterName.equals(topic.name, ignoreCase = true) || it.subjectName == topic.subjectName)
        }.ifEmpty { _uiState.value.questionBank.filter { it.type == "MCQ" } }

        _uiState.update {
            it.copy(
                activeChapterQuiz = ActiveChapterQuizState(
                    topicId = topicId,
                    topicName = topic?.name ?: "Current Electricity",
                    subjectName = topic?.subjectName ?: "Physics",
                    questions = pool.take(10),
                    previousBestPct = topic?.lastQuizScore ?: 60
                )
            )
        }
    }

    fun generateAiChapterQuiz(
        topicId: String,
        count: Int = 5,
        difficulty: String = "Medium",
        onReady: () -> Unit = {}
    ) {
        if (!ensureAiAccessOrError()) return
        val state = _uiState.value
        val topic = state.topics.firstOrNull { it.id == topicId } ?: state.topics.firstOrNull()
        val subjectName = topic?.subjectName ?: state.selectedStudySubject
        val topicName = topic?.name ?: "Current Electricity"
        val resolvedTopicId = topic?.id ?: topicId

        viewModelScope.launch {
            _uiState.update { it.copy(loadingMessage = "Generating AI practice quiz...", errorMessage = null) }
            try {
                val res = container.aiApi.generateQuiz(
                    GenerateQuizRequest(
                        subjectName = subjectName,
                        topicName = topicName,
                        examProfile = state.profile.classLevel,
                        count = count.coerceIn(1, 15),
                        difficulty = difficulty
                    )
                )
                val generated = res.questions.mapIndexedNotNull { idx, dto ->
                    if (dto.question.isBlank() || dto.options.size < 2) return@mapIndexedNotNull null
                    val safeIdx = dto.correctIndex.coerceIn(0, dto.options.lastIndex)
                    QuestionBankItem(
                        id = "ai_q_${UUID.randomUUID().toString().take(8)}_$idx",
                        subjectName = subjectName,
                        chapterName = topicName,
                        subtopic = dto.subtopic.ifBlank { topicName },
                        type = "MCQ",
                        questionText = dto.question,
                        options = dto.options,
                        correctIndex = safeIdx,
                        explanation = dto.explanation,
                        commonMistake = dto.commonMistake,
                        modelAnswer = dto.options.getOrElse(safeIdx) { "" },
                        marks = 1,
                        sourceType = "AI-drafted"
                    )
                }
                if (generated.isEmpty()) {
                    throw IllegalStateException("AI could not draft questions for $topicName.")
                }
                _uiState.update { current ->
                    current.copy(
                        loadingMessage = null,
                        questionBank = generated + current.questionBank,
                        activeChapterQuiz = ActiveChapterQuizState(
                            topicId = resolvedTopicId,
                            topicName = topicName,
                            subjectName = subjectName,
                            questions = generated,
                            previousBestPct = topic?.lastQuizScore ?: 0
                        ),
                        toastMessage = "Generated ${generated.size} AI questions for $topicName"
                    )
                }
                onReady()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        loadingMessage = null,
                        errorMessage = e.message ?: "Could not generate AI quiz."
                    )
                }
            }
        }
    }

    fun selectChapterQuizOption(optionIdx: Int) {
        _uiState.update { state ->
            val quiz = state.activeChapterQuiz ?: return@update state
            if (quiz.checked) return@update state
            state.copy(activeChapterQuiz = quiz.copy(selectedOptionIndex = optionIdx))
        }
    }

    fun toggleQuizHint() {
        _uiState.update { state ->
            val quiz = state.activeChapterQuiz ?: return@update state
            state.copy(activeChapterQuiz = quiz.copy(showHint = !quiz.showHint))
        }
    }

    fun checkChapterQuizAnswer() {
        _uiState.update { state ->
            val quiz = state.activeChapterQuiz ?: return@update state
            val q = quiz.questions.getOrNull(quiz.currentIndex) ?: return@update state
            val sel = quiz.selectedOptionIndex ?: return@update state
            val isCorrect = sel == q.correctIndex
            val newAnswers = quiz.answers + (q.id to sel)
            val newWrong = if (isCorrect) quiz.wrongItems else quiz.wrongItems + q
            state.copy(
                activeChapterQuiz = quiz.copy(
                    checked = true,
                    answers = newAnswers,
                    correctCount = if (isCorrect) quiz.correctCount + 1 else quiz.correctCount,
                    wrongItems = newWrong
                )
            )
        }
    }

    fun nextChapterQuizQuestion(skip: Boolean = false) {
        val state = _uiState.value
        val quiz = state.activeChapterQuiz ?: return
        val currentQ = quiz.questions.getOrNull(quiz.currentIndex)
        val wrongUpdated = if (skip && currentQ != null && !quiz.checked) quiz.wrongItems + currentQ else quiz.wrongItems
        val nextIdx = quiz.currentIndex + 1

        if (nextIdx >= quiz.questions.size) {
            val total = quiz.questions.size.coerceAtLeast(1)
            val pct = ((quiz.correctCount.toDouble() / total) * 100).roundToInt()
            val uid = state.profile.uid.ifEmpty { "demo_hamza_raza" }
            val attempt = QuizAttemptRecord(
                id = "qa_${UUID.randomUUID().toString().take(8)}",
                ownerId = uid,
                title = "${quiz.topicName} Quiz",
                mode = "chapter_quiz",
                subjectName = quiz.subjectName,
                topicId = quiz.topicId,
                score = quiz.correctCount,
                totalMarks = total,
                percentage = pct,
                correctCount = quiz.correctCount,
                incorrectCount = wrongUpdated.size
            )
            // Apply SM-2 learning signal
            val existingTopic = state.topics.firstOrNull { it.id == quiz.topicId }
            if (existingTopic != null) {
                val sm2Updated = Sm2RetentionEngine.updateTopicMasteryAndSM2(
                    existingTopic,
                    LearningSignal(quizScorePct = pct)
                )
                addOrUpdateTopic(sm2Updated)
            }
            _uiState.update {
                it.copy(
                    quizAttempts = listOf(attempt) + it.quizAttempts,
                    activeChapterQuiz = quiz.copy(completed = true, wrongItems = wrongUpdated)
                )
            }
            viewModelScope.launch {
                persistQuizAttemptsToRoom(listOf(attempt))
                if (canSyncRemote()) {
                    runCatching { container.firestoreRepo.saveQuizAttempt(uid, attempt) }
                }
            }
        } else {
            _uiState.update {
                it.copy(
                    activeChapterQuiz = quiz.copy(
                        currentIndex = nextIdx,
                        selectedOptionIndex = null,
                        checked = false,
                        showHint = false,
                        wrongItems = wrongUpdated
                    )
                )
            }
        }
    }

    fun recordSelfMarkedScore(topicName: String, earned: Int, total: Int) {
        val pct = ((earned.toDouble() / total.coerceAtLeast(1)) * 100).roundToInt()
        val topic = _uiState.value.topics.firstOrNull { it.name.equals(topicName, ignoreCase = true) }
        if (topic != null) {
            val updated = Sm2RetentionEngine.updateTopicMasteryAndSM2(
                topic,
                LearningSignal(writtenScorePct = pct)
            )
            addOrUpdateTopic(updated)
        }
        _uiState.update {
            it.copy(
                toastMessage = if (pct < 60) "Score $earned of $total · added to revision list"
                else "Score $earned of $total saved"
            )
        }
    }

    // ------------------------------------------------------------------
    // Predictions, Guess Paper, Mock Exam Runner & Resume (Screens 25–40)
    // ------------------------------------------------------------------
    fun selectPredictionSubject(subject: String) {
        _uiState.update {
            it.copy(
                selectedPredictionSubject = subject,
                predictedTopics = PredictionAndGuessEngine.buildPredictedTopics(it.topics, subject),
                guessPaper = PredictionAndGuessEngine.buildGuessPaper2027(subject, it.questionBank)
            )
        }
    }

    fun prepareMockExam(config: MockExamConfig) {
        val draft = MockExamDraft(
            draftId = "draft_${config.subjectName.lowercase()}_${System.currentTimeMillis()}",
            configTitle = config.title,
            subjectName = config.subjectName,
            remainingSeconds = if (config.durationMinutes > 0) config.durationMinutes * 60 else 0,
            currentQuestionIndex = 0,
            mcqAnswers = emptyMap(),
            textAnswers = emptyMap(),
            flaggedIds = emptySet(),
            isPaused = false
        )
        _uiState.update {
            it.copy(
                activeMockConfig = config,
                activeMockDraft = draft
            )
        }
        saveDraftToRoom(draft)
    }

    fun startMockExamTimer() {
        mockTimerJob?.cancel()
        val config = _uiState.value.activeMockConfig ?: return
        if (config.durationMinutes <= 0) return
        mockTimerJob = viewModelScope.launch {
            while ((_uiState.value.activeMockDraft?.remainingSeconds ?: 0) > 0) {
                delay(1000L)
                val draft = _uiState.value.activeMockDraft ?: break
                if (draft.isPaused) break
                val updated = draft.copy(remainingSeconds = (draft.remainingSeconds - 1).coerceAtLeast(0))
                _uiState.update { it.copy(activeMockDraft = updated) }
                if (updated.remainingSeconds % 5 == 0) {
                    saveDraftToRoom(updated)
                }
            }
        }
    }

    fun updateMockMcqAnswer(questionId: String, optionIdx: Int) {
        val draft = _uiState.value.activeMockDraft ?: return
        val updated = draft.copy(
            mcqAnswers = draft.mcqAnswers + (questionId to optionIdx),
            savedAgoLabel = "Saved just now"
        )
        _uiState.update { it.copy(activeMockDraft = updated) }
        saveDraftToRoom(updated)
    }

    fun updateMockTextAnswer(questionId: String, text: String) {
        val draft = _uiState.value.activeMockDraft ?: return
        val updated = draft.copy(
            textAnswers = draft.textAnswers + (questionId to text),
            savedAgoLabel = "Saved just now"
        )
        _uiState.update { it.copy(activeMockDraft = updated) }
        saveDraftToRoom(updated)
    }

    fun toggleMockFlag(questionId: String) {
        val draft = _uiState.value.activeMockDraft ?: return
        val flags = if (questionId in draft.flaggedIds) draft.flaggedIds - questionId else draft.flaggedIds + questionId
        val updated = draft.copy(flaggedIds = flags)
        _uiState.update { it.copy(activeMockDraft = updated) }
        saveDraftToRoom(updated)
    }

    fun navigateMockQuestion(newIndex: Int) {
        val draft = _uiState.value.activeMockDraft ?: return
        val maxIdx = ((_uiState.value.activeMockConfig?.questions?.size ?: 1) - 1).coerceAtLeast(0)
        val updated = draft.copy(currentQuestionIndex = newIndex.coerceIn(0, maxIdx))
        _uiState.update { it.copy(activeMockDraft = updated) }
    }

    fun pauseMockExam() {
        mockTimerJob?.cancel()
        val draft = _uiState.value.activeMockDraft ?: return
        val paused = draft.copy(isPaused = true, savedAgoLabel = "Paused · saved")
        _uiState.update { it.copy(activeMockDraft = paused) }
        saveDraftToRoom(paused)
    }

    fun resumeMockExam(): Boolean {
        val draft = _uiState.value.activeMockDraft ?: return false
        val config = _uiState.value.activeMockConfig ?: MockExamConfig(
            title = draft.configTitle,
            subjectName = draft.subjectName,
            sourceMode = "past_paper",
            chapterNames = emptyList(),
            sectionType = "Full paper",
            durationMinutes = (draft.remainingSeconds / 60).coerceAtLeast(30),
            questions = _uiState.value.questionBank.filter { it.subjectName == draft.subjectName }
                .ifEmpty { _uiState.value.questionBank }
        )
        _uiState.update {
            it.copy(
                activeMockConfig = config,
                activeMockDraft = draft.copy(isPaused = false)
            )
        }
        startMockExamTimer()
        return true
    }

    fun restartMockExam(): Boolean {
        mockTimerJob?.cancel()
        val oldDraftId = _uiState.value.activeMockDraft?.draftId
        if (!oldDraftId.isNullOrBlank()) {
            viewModelScope.launch { container.database.examDraftDao().deleteDraft(oldDraftId) }
        }
        val config = _uiState.value.activeMockConfig ?: run {
            _uiState.update { it.copy(activeMockDraft = null) }
            return false
        }
        prepareMockExam(config)
        return true
    }

    fun setAutoUpdateGuessPaper(enabled: Boolean) {
        viewModelScope.launch {
            container.preferencesStore.setAutoUpdateGuessPaper(enabled)
            _uiState.update {
                it.copy(
                    profile = it.profile.copy(autoUpdateGuessPaper = enabled),
                    toastMessage = if (enabled) "Guess paper auto-updates enabled" else "Guess paper auto-updates paused"
                )
            }
        }
    }

    fun submitMockExam(): MockExamResult {
        mockTimerJob?.cancel()
        val state = _uiState.value
        val config = state.activeMockConfig ?: MockExamConfig(
            title = "Physics Mock Paper",
            subjectName = "Physics",
            sourceMode = "custom",
            chapterNames = emptyList(),
            sectionType = "Full paper",
            durationMinutes = 180,
            questions = state.questionBank.take(6)
        )
        val draft = state.activeMockDraft ?: MockExamDraft(
            draftId = "draft_tmp",
            configTitle = config.title,
            subjectName = config.subjectName,
            remainingSeconds = 0,
            currentQuestionIndex = 0,
            mcqAnswers = emptyMap(),
            textAnswers = emptyMap(),
            flaggedIds = emptySet()
        )

        var earnedTotal = 0
        var maxTotal = 0
        val sectionScores = mutableMapOf<String, Pair<Int, Int>>()
        val chapterScores = mutableMapOf<String, Pair<Int, Int>>()
        val reviews = mutableListOf<ExamAnswerReviewItem>()

        config.questions.forEach { q ->
            maxTotal += q.marks
            val isCorrect: Boolean
            val earned: Int
            if (q.type == "MCQ") {
                val chosen = draft.mcqAnswers[q.id]
                isCorrect = chosen != null && chosen == q.correctIndex
                earned = if (isCorrect) q.marks else 0
            } else {
                val written = draft.textAnswers[q.id]?.trim().orEmpty()
                val wordCount = written.split(Regex("\\s+")).filter { it.isNotBlank() }.size
                earned = when {
                    wordCount >= 25 -> q.marks
                    wordCount >= 8 -> (q.marks / 2).coerceAtLeast(1)
                    else -> 0
                }
                isCorrect = earned >= q.marks
            }
            earnedTotal += earned

            val secKey = when (q.type) {
                "MCQ" -> "Section A (MCQs)"
                "Short" -> "Section B (Short)"
                else -> "Section C (Long)"
            }
            val prevSec = sectionScores[secKey] ?: (0 to 0)
            sectionScores[secKey] = (prevSec.first + earned) to (prevSec.second + q.marks)

            val prevCh = chapterScores[q.chapterName] ?: (0 to 0)
            chapterScores[q.chapterName] = (prevCh.first + earned) to (prevCh.second + q.marks)

            reviews.add(
                ExamAnswerReviewItem(
                    question = q,
                    userMcqIndex = draft.mcqAnswers[q.id],
                    userText = draft.textAnswers[q.id],
                    earnedMarks = earned,
                    isCorrect = isCorrect
                )
            )
        }

        val pct = if (maxTotal > 0) ((earnedTotal.toDouble() / maxTotal) * 100).roundToInt() else 0
        val prevPct = state.quizAttempts.firstOrNull { it.subjectName == config.subjectName }?.percentage ?: 54
        val weakChapters = chapterScores.filter { (_, pair) ->
            pair.second > 0 && ((pair.first.toDouble() / pair.second) * 100) < 60
        }.keys.toList()

        val result = MockExamResult(
            title = config.title,
            subjectName = config.subjectName,
            score = earnedTotal,
            totalMarks = maxTotal,
            percentage = pct,
            previousPercentage = prevPct,
            sectionBreakdown = sectionScores,
            chapterBreakdown = chapterScores,
            weakChapters = weakChapters,
            reviews = reviews
        )

        val uid = state.profile.uid.ifEmpty { "demo_hamza_raza" }
        val attempt = QuizAttemptRecord(
            id = "mock_${UUID.randomUUID().toString().take(8)}",
            ownerId = uid,
            title = config.title,
            mode = config.sourceMode,
            subjectName = config.subjectName,
            score = earnedTotal,
            totalMarks = maxTotal.coerceAtLeast(1),
            percentage = pct,
            correctCount = reviews.count { it.isCorrect },
            incorrectCount = reviews.count { !it.isCorrect },
            weakTopics = weakChapters
        )

        viewModelScope.launch {
            container.database.examDraftDao().deleteDraft(draft.draftId)
            persistQuizAttemptsToRoom(listOf(attempt))
            if (canSyncRemote()) {
                runCatching { container.firestoreRepo.saveQuizAttempt(uid, attempt) }
            }
        }

        _uiState.update {
            it.copy(
                latestExamResult = result,
                activeMockDraft = null,
                quizAttempts = listOf(attempt) + it.quizAttempts
            )
        }
        return result
    }

    private fun saveDraftToRoom(draft: MockExamDraft) {
        val ownerId = _uiState.value.profile.uid.ifEmpty { "demo_hamza_raza" }
        viewModelScope.launch {
            container.database.examDraftDao().saveDraft(
                ExamDraftEntity(
                    draftId = draft.draftId,
                    ownerId = ownerId,
                    configTitle = draft.configTitle,
                    subjectName = draft.subjectName,
                    remainingSeconds = draft.remainingSeconds,
                    currentQuestionIndex = draft.currentQuestionIndex,
                    mcqAnswersJson = gson.toJson(draft.mcqAnswers),
                    textAnswersJson = gson.toJson(draft.textAnswers),
                    flaggedIdsJson = gson.toJson(draft.flaggedIds),
                    savedAtMillis = System.currentTimeMillis(),
                    isPaused = draft.isPaused
                )
            )
        }
    }

    // ------------------------------------------------------------------
    // Notifications & Quick Recall (Screens 44–45)
    // ------------------------------------------------------------------
    fun markAllNotificationsRead() {
        val updated = _uiState.value.notifications.map { it.copy(read = true) }
        val uid = _uiState.value.profile.uid
        _uiState.update { it.copy(notifications = updated) }
        viewModelScope.launch {
            persistNotificationsToRoom(updated)
            if (canSyncRemote() && uid.isNotBlank()) {
                runCatching { container.firestoreRepo.markAllNotificationsRead(uid, updated.map { it.id }) }
            }
        }
    }

    fun dismissNotification(id: String) {
        val uid = _uiState.value.profile.uid
        _uiState.update { state ->
            state.copy(notifications = state.notifications.filterNot { it.id == id })
        }
        viewModelScope.launch {
            container.database.notificationDao().deleteById(id)
            if (canSyncRemote() && uid.isNotBlank()) {
                runCatching { container.firestoreRepo.deleteNotification(uid, id) }
            }
        }
    }

    fun snoozeNotification(id: String) {
        val uid = _uiState.value.profile.uid
        val updated = _uiState.value.notifications.map {
            if (it.id == id) it.copy(read = true, snoozedUntilIso = LocalDate.now().toString(), createdAtLabel = "Snoozed for 1 hour") else it
        }
        _uiState.update {
            it.copy(
                notifications = updated,
                toastMessage = "Snoozed for 1 hour"
            )
        }
        viewModelScope.launch {
            persistNotificationsToRoom(updated)
            if (canSyncRemote() && uid.isNotBlank()) {
                runCatching { container.firestoreRepo.markNotificationRead(uid, id, true) }
            }
        }
    }

    /** Smart pick: questions you got wrong come back more often, then weak chapters, then anything. */
    private fun pickRecallQuestion(): QuestionBankItem? {
        val state = _uiState.value
        val mcqs = state.questionBank.filter { it.type == "MCQ" }
        if (mcqs.isEmpty()) return null
        val store = getApplication<Application>().getSharedPreferences("recall_state", Context.MODE_PRIVATE)
        val wrongIds = store.getStringSet("wrong_ids", emptySet()) ?: emptySet()
        val weakChapters = state.topics.sortedBy { it.masteryScore }.take(3).map { it.name.lowercase() }.toSet()
        val missed = mcqs.filter { it.id in wrongIds }
        val weak = mcqs.filter { it.chapterName.lowercase() in weakChapters }
        val roll = kotlin.random.Random.nextInt(100)
        return when {
            roll < 50 && missed.isNotEmpty() -> missed.random()
            roll < 80 && weak.isNotEmpty() -> weak.random()
            else -> mcqs.random()
        }
    }

    fun triggerQuickRecallCheck(isInsideTimedExam: Boolean) {
        val state = _uiState.value
        if (isInsideTimedExam || !state.prefs.quickRecallEnabled) return
        val mcq = pickRecallQuestion() ?: return
        _uiState.update { it.copy(quickRecallQuestion = mcq) }
    }

    /** Called periodically while the app is open: pops a recall question up on its own. */
    fun maybeAutoRecall(isInsideTimedExam: Boolean) {
        val state = _uiState.value
        if (isInsideTimedExam || !state.isAuthenticated || !state.prefs.quickRecallEnabled) return
        if (state.quickRecallQuestion != null) return
        val hour = java.time.LocalTime.now().hour
        if (state.prefs.quietHoursEnabled && (hour >= 22 || hour < 7)) return

        val store = getApplication<Application>().getSharedPreferences("recall_state", Context.MODE_PRIVATE)
        val today = LocalDate.now().toString()
        val count = if (store.getString("auto_day", "") == today) store.getInt("auto_count", 0) else 0
        if (count >= state.prefs.quickRecallDailyMax) return
        val now = System.currentTimeMillis()
        if (now - store.getLong("auto_last", 0L) < 20 * 60 * 1000L) return

        val mcq = pickRecallQuestion() ?: return
        store.edit().putString("auto_day", today).putInt("auto_count", count + 1).putLong("auto_last", now).apply()
        _uiState.update { it.copy(quickRecallQuestion = mcq) }
    }

    fun answerQuickRecall(question: QuestionBankItem, chosenIndex: Int) {
        val correct = chosenIndex == question.correctIndex
        run {
            val store = getApplication<Application>().getSharedPreferences("recall_state", Context.MODE_PRIVATE)
            val wrong = (store.getStringSet("wrong_ids", emptySet()) ?: emptySet()).toMutableSet()
            if (correct) wrong.remove(question.id) else wrong.add(question.id)
            store.edit().putStringSet("wrong_ids", wrong).apply()
        }
        val topic = _uiState.value.topics.firstOrNull { it.name.equals(question.chapterName, ignoreCase = true) }
        if (topic != null) {
            addOrUpdateTopic(Sm2RetentionEngine.updateTopicMasteryAndSM2(topic, LearningSignal(recallCorrect = correct)))
        }
        _uiState.update {
            it.copy(
                quickRecallQuestion = null,
                toastMessage = if (correct) "Spot on! Retention interval extended." else "Marked for earlier revision."
            )
        }
    }

    fun dismissQuickRecall() {
        _uiState.update { it.copy(quickRecallQuestion = null) }
    }

    fun saveReminderPreferences(
        studyEnabled: Boolean,
        missedDayEnabled: Boolean,
        reminderTime: String,
        test1Day: Boolean,
        test1Hour: Boolean,
        weeklyEmail: Boolean,
        quietHours: Boolean,
        quickRecallEnabled: Boolean,
        quickRecallMax: Int
    ) {
        viewModelScope.launch {
            container.preferencesStore.updateReminderSettings(
                studyEnabled, missedDayEnabled, reminderTime, test1Day, test1Hour,
                weeklyEmail, quietHours, quickRecallEnabled, quickRecallMax
            )
            val updatedProfile = _uiState.value.profile.copy(
                reminderTime = reminderTime,
                quietHoursEnabled = quietHours,
                testReminder1Day = test1Day,
                testReminder1Hour = test1Hour,
                weeklySummaryEmail = weeklyEmail,
                surpriseEnabled = quickRecallEnabled,
                surpriseDailyMax = quickRecallMax
            )
            _uiState.update {
                it.copy(
                    profile = updatedProfile,
                    toastMessage = "Reminder preferences saved"
                )
            }
            if (studyEnabled) {
                ReminderScheduler.scheduleDaily(getApplication())
            } else {
                ReminderScheduler.cancel(getApplication())
            }
            if (canSyncRemote()) {
                runCatching { container.firestoreRepo.saveUserProfile(updatedProfile) }
            }
        }
    }

    // ------------------------------------------------------------------
    // AI Tutor, Handwritten Answer Checker, Grounded Resources
    // ------------------------------------------------------------------
    fun runAiTutorOcr(uri: Uri, subjectName: String, context: Context) {
        if (!ensureAiAccessOrError()) return
        viewModelScope.launch {
            _uiState.update { it.copy(loadingMessage = "Extracting question text...", errorMessage = null) }
            try {
                val (b64, mime) = encodeUriToBase64(context, uri)
                val res = container.aiApi.solveQuestion(
                    SolveQuestionRequest(
                        imageBase64 = b64,
                        mimeType = mime,
                        subjectName = subjectName,
                        mode = "ocr-only"
                    )
                )
                _uiState.update {
                    it.copy(
                        loadingMessage = null,
                        aiTutorOcrText = res.extractedQuestion,
                        aiTutorClarityNote = if (res.isReadable) res.clarityNote else "Low clarity: ${res.clarityNote}",
                        aiTutorPendingBase64 = b64,
                        aiTutorPendingMime = mime
                    )
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(loadingMessage = null, errorMessage = e.message ?: "OCR extraction failed.") }
            }
        }
    }

    fun solveConfirmedQuestion(confirmedText: String, subjectName: String, chapterName: String, questionType: String) {
        if (!ensureAiAccessOrError()) return
        viewModelScope.launch {
            _uiState.update { it.copy(loadingMessage = "Solving step by step...", errorMessage = null) }
            try {
                val res = container.aiApi.solveQuestion(
                    SolveQuestionRequest(
                        imageBase64 = _uiState.value.aiTutorPendingBase64,
                        mimeType = _uiState.value.aiTutorPendingMime,
                        questionText = confirmedText,
                        subjectName = subjectName,
                        chapterName = chapterName.ifBlank { null },
                        questionType = questionType,
                        mode = "solve"
                    )
                )
                val uid = _uiState.value.profile.uid.ifEmpty { "demo_hamza_raza" }
                val record = AiTutorSessionRecord(
                    id = "tutor_${UUID.randomUUID().toString().take(8)}",
                    ownerId = uid,
                    subjectName = subjectName,
                    chapterName = chapterName,
                    questionType = questionType,
                    extractedQuestion = res.extractedQuestion.ifBlank { confirmedText },
                    conceptRequired = res.conceptRequired,
                    steps = res.steps,
                    finalAnswer = res.finalAnswer,
                    commonMistakes = res.commonMistakes,
                    similarQuestion = res.similarQuestion
                )
                _uiState.update {
                    it.copy(
                        loadingMessage = null,
                        aiTutorResult = record,
                        aiTutorHistory = listOf(record) + it.aiTutorHistory,
                        aiTutorPendingBase64 = null,
                        aiTutorPendingMime = null
                    )
                }
                persistAiTutorSessionsToRoom(listOf(record))
                if (canSyncRemote()) {
                    runCatching { container.firestoreRepo.saveAiTutorSession(uid, record) }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(loadingMessage = null, errorMessage = e.message ?: "AI tutor request failed.") }
            }
        }
    }

    fun runAnswerCheckerOcr(uris: List<Uri>, subjectName: String, questionText: String, context: Context) {
        if (!ensureAiAccessOrError()) return
        viewModelScope.launch {
            _uiState.update { it.copy(loadingMessage = "Reading handwritten pages...", errorMessage = null) }
            try {
                val payloads = uris.take(4).map { uri ->
                    val (b64, mime) = encodeUriToBase64(context, uri)
                    ImagePayload(b64, mime)
                }
                val res = container.aiApi.evaluateAnswer(
                    EvaluateAnswerRequest(
                        images = payloads,
                        subjectName = subjectName,
                        questionText = questionText,
                        mode = "ocr-only"
                    )
                )
                _uiState.update {
                    it.copy(
                        loadingMessage = null,
                        checkerOcrText = res.extractedHandwriting,
                        checkerClarityNote = res.clarityNote,
                        checkerPendingImages = payloads
                    )
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(loadingMessage = null, errorMessage = e.message ?: "Handwriting OCR failed.") }
            }
        }
    }

    fun evaluateConfirmedHandwriting(
        subjectName: String,
        chapterName: String,
        questionText: String,
        confirmedText: String,
        totalMarks: Int
    ) {
        if (!ensureAiAccessOrError()) return
        viewModelScope.launch {
            _uiState.update { it.copy(loadingMessage = "Evaluating against board rubric...", errorMessage = null) }
            try {
                val res = container.aiApi.evaluateAnswer(
                    EvaluateAnswerRequest(
                        images = _uiState.value.checkerPendingImages,
                        handwrittenTextOverride = confirmedText,
                        board = _uiState.value.profile.board,
                        examType = _uiState.value.profile.examCategory,
                        subjectName = subjectName,
                        chapterName = chapterName.ifBlank { null },
                        questionText = questionText,
                        totalMarks = totalMarks,
                        mode = "evaluate"
                    )
                )
                val uid = _uiState.value.profile.uid.ifEmpty { "demo_hamza_raza" }
                val eval = AnswerEvaluationRecord(
                    id = "eval_${UUID.randomUUID().toString().take(8)}",
                    ownerId = uid,
                    examType = _uiState.value.profile.examCategory,
                    board = _uiState.value.profile.board,
                    subjectName = subjectName,
                    chapterName = chapterName,
                    questionText = questionText,
                    extractedHandwriting = res.extractedHandwriting.ifBlank { confirmedText },
                    totalMarks = totalMarks,
                    estimatedMarks = res.estimatedMarks,
                    rubricSourceLabel = res.rubricSourceLabel,
                    rubricBreakdown = res.rubricBreakdown,
                    correctPoints = res.correctPoints,
                    missedPoints = res.missedPoints,
                    incorrectPoints = res.incorrectPoints,
                    examinerExpectations = res.examinerExpectations,
                    improvementTips = res.improvementTips,
                    modelAnswer = res.modelAnswer
                )
                _uiState.update {
                    it.copy(
                        loadingMessage = null,
                        checkerResult = eval,
                        checkerHistory = listOf(eval) + it.checkerHistory,
                        checkerPendingImages = emptyList()
                    )
                }
                if (chapterName.isNotBlank()) {
                    recordSelfMarkedScore(chapterName, res.estimatedMarks.roundToInt(), totalMarks)
                }
                persistAnswerEvaluationsToRoom(listOf(eval))
                if (canSyncRemote()) {
                    runCatching { container.firestoreRepo.saveAnswerEvaluation(uid, eval) }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(loadingMessage = null, errorMessage = e.message ?: "Evaluation failed.") }
            }
        }
    }

    fun fetchGroundedLearningResources(subjectName: String, topicName: String) {
        if (!ensureAiAccessOrError()) return
        viewModelScope.launch {
            _uiState.update { it.copy(loadingMessage = "Finding verified study guides...", errorMessage = null) }
            try {
                val res = container.aiApi.learningResources(
                    LearningResourcesRequest(
                        subjectName = subjectName,
                        topicName = topicName,
                        classLevel = _uiState.value.profile.classLevel,
                        language = _uiState.value.prefs.language
                    )
                )
                _uiState.update {
                    it.copy(
                        loadingMessage = null,
                        learningResourcesBundle = LearningResourcesBundle(res.summary, res.resources)
                    )
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(loadingMessage = null, errorMessage = e.message ?: "Could not load learning resources.") }
            }
        }
    }

    fun analyzePastPaperWithAi(subjectName: String, year: Int, rawText: String, fileUri: Uri?, context: Context) {
        if (!ensureAiAccessOrError()) return
        viewModelScope.launch {
            _uiState.update { it.copy(loadingMessage = "Analysing past paper with AI...", errorMessage = null) }
            try {
                val (b64, mime) = fileUri?.let { encodeUriToBase64(context, it) } ?: (null to null)
                val res = container.aiApi.analyzePaper(
                    AnalyzePaperRequest(
                        text = rawText.ifBlank { null },
                        fileBase64 = b64,
                        mimeType = mime,
                        board = _uiState.value.profile.board,
                        examType = _uiState.value.profile.classLevel,
                        subjectName = subjectName,
                        year = year
                    )
                )
                val uid = _uiState.value.profile.uid.ifEmpty { "demo_hamza_raza" }
                val counts = res.questions.groupingBy { it.chapterOrTopic }.eachCount()
                val paper = PastPaperRecord(
                    id = "paper_ai_${UUID.randomUUID().toString().take(8)}",
                    ownerId = uid,
                    board = _uiState.value.profile.board,
                    subjectName = subjectName,
                    year = year,
                    title = "$subjectName $year (Uploaded Paper)",
                    totalMarks = res.questions.sumOf { it.marks }.coerceAtLeast(10),
                    questionsCount = res.questions.size,
                    extractedQuestions = res.questions.map {
                        ExtractedPaperQuestion(
                            it.type, it.questionText, it.chapterOrTopic, it.marks, it.options, it.modelAnswer
                        )
                    },
                    topicCounts = counts,
                    status = "Not attempted"
                )
                _uiState.update {
                    it.copy(
                        loadingMessage = null,
                        pastPapers = listOf(paper) + it.pastPapers,
                        toastMessage = "Imported ${res.questions.size} questions from $year paper"
                    )
                }
                persistPastPapersToRoom(listOf(paper))
                if (canSyncRemote()) {
                    runCatching { container.firestoreRepo.savePastPaper(uid, paper) }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(loadingMessage = null, errorMessage = e.message ?: "Paper analysis failed.") }
            }
        }
    }

    // ------------------------------------------------------------------
    // Social, Challenges & Portals (Privacy-first, Firestore-backed)
    // ------------------------------------------------------------------
    fun loadSocialAndPortalsData() {
        if (!canSyncRemote()) return
        val state = _uiState.value
        val uid = state.profile.uid
        if (uid.isBlank()) return
        viewModelScope.launch {
            val repo = container.firestoreRepo
            val code = runCatching { repo.ensureInviteCode(uid, state.profile.displayName) }.getOrNull()
            val friends = runCatching { repo.fetchFriendRequests(uid) }.getOrNull()
            val challenges = runCatching { repo.fetchChallenges(uid) }.getOrNull()
            val questions = runCatching { repo.fetchCommunityQuestions() }.getOrNull()
            val answersMap = if (questions != null) {
                buildMap<String, List<CommunityAnswerRecord>> {
                    questions.take(15).forEach { q ->
                        val ans = runCatching { repo.fetchCommunityAnswers(q.id) }.getOrDefault(emptyList())
                        put(q.id, ans)
                    }
                }
            } else null
            val outgoingShares = runCatching { repo.fetchOutgoingSharedAccess(uid) }.getOrNull()
            val incomingShares = runCatching { repo.fetchIncomingSharedPortals(state.profile.email) }.getOrNull()
            val reports = if (state.isAdmin) runCatching { repo.fetchModerationReports() }.getOrNull() else emptyList()

            _uiState.update { current ->
                current.copy(
                    inviteCode = code ?: current.inviteCode,
                    friends = friends ?: current.friends,
                    challenges = challenges ?: current.challenges,
                    communityQuestions = questions ?: current.communityQuestions,
                    communityAnswers = answersMap ?: current.communityAnswers,
                    sharedAccessList = outgoingShares ?: current.sharedAccessList,
                    incomingSharedPortals = incomingShares ?: current.incomingSharedPortals,
                    moderationReports = reports ?: current.moderationReports
                )
            }
        }
    }

    fun toggleSocialFeatures(enabled: Boolean) {
        val updated = _uiState.value.profile.copy(socialEnabled = enabled)
        _uiState.update { it.copy(profile = updated, toastMessage = if (enabled) "Social Q&A enabled" else "Social features hidden") }
        if (canSyncRemote()) {
            viewModelScope.launch { runCatching { container.firestoreRepo.saveUserProfile(updated) } }
            if (enabled) loadSocialAndPortalsData()
        }
    }

    fun addFriendByInviteCode(code: String) {
        val clean = code.trim()
        if (clean.isBlank()) return
        val state = _uiState.value
        val uid = state.profile.uid
        if (state.isDemoMode) {
            val req = FriendRequestRecord(
                id = "fr_${UUID.randomUUID().toString().take(8)}",
                fromUid = uid.ifEmpty { "demo_hamza_raza" },
                fromName = state.profile.displayName,
                toUid = "demo_${clean.lowercase().replace(Regex("[^a-z0-9]"), "")}",
                toName = "Study Partner (${clean.uppercase()})",
                status = "accepted"
            )
            _uiState.update { it.copy(friends = listOf(req) + it.friends, toastMessage = "Connected with ${req.toName}") }
            return
        }
        if (!canSyncRemote()) {
            _uiState.update { it.copy(errorMessage = "Verify your email to connect with friends.") }
            return
        }
        viewModelScope.launch {
            val found = runCatching { container.firestoreRepo.lookupInviteCode(clean) }.getOrNull()
            if (found == null) {
                _uiState.update { it.copy(errorMessage = "Invite code not found or inactive.") }
                return@launch
            }
            val (partnerUid, partnerName) = found
            if (partnerUid == uid) {
                _uiState.update { it.copy(errorMessage = "You cannot add your own invite code.") }
                return@launch
            }
            val req = FriendRequestRecord(
                id = "fr_${UUID.randomUUID().toString().take(10)}",
                fromUid = uid,
                fromName = state.profile.displayName.ifBlank { "Student" },
                toUid = partnerUid,
                toName = partnerName,
                status = "pending"
            )
            runCatching { container.firestoreRepo.createFriendRequest(req) }
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            friends = listOf(req) + it.friends,
                            toastMessage = "Friend request sent to $partnerName"
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(errorMessage = e.message ?: "Could not send friend request.") }
                }
        }
    }

    fun respondToFriendRequest(reqId: String, accept: Boolean) {
        val nextStatus = if (accept) "accepted" else "rejected"
        _uiState.update { state ->
            state.copy(
                friends = state.friends.map { if (it.id == reqId) it.copy(status = nextStatus) else it },
                toastMessage = if (accept) "Friend request accepted" else "Friend request declined"
            )
        }
        if (canSyncRemote()) {
            viewModelScope.launch {
                runCatching { container.firestoreRepo.respondToFriendRequest(reqId, nextStatus) }
            }
        }
    }

    fun createQuizChallenge(opponentUid: String, opponentName: String, subjectName: String, topicName: String) {
        val state = _uiState.value
        val uid = state.profile.uid.ifEmpty { "demo_hamza_raza" }
        val mcqs = state.questionBank.filter { it.type == "MCQ" && it.subjectName == subjectName }
            .ifEmpty { state.questionBank.filter { it.type == "MCQ" } }
            .take(3)
            .map { ChallengeQuestion(it.questionText, it.options, it.correctIndex, it.explanation) }

        if (mcqs.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "No MCQ questions available for $subjectName challenge.") }
            return
        }

        if (!state.isDemoMode && !canSyncRemote()) {
            _uiState.update { it.copy(errorMessage = "Verify your email to create friend challenges.") }
            return
        }
        if (!state.isDemoMode && opponentUid.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Accept a friend connection first to send a challenge.") }
            return
        }

        val challenge = ChallengeRecord(
            id = "ch_${UUID.randomUUID().toString().take(10)}",
            creatorId = uid,
            creatorName = state.profile.displayName.ifBlank { "Student" },
            opponentId = opponentUid.ifBlank { "demo_partner" },
            opponentName = opponentName.ifBlank { "Study Partner" },
            subjectName = subjectName,
            topicName = topicName,
            questions = mcqs,
            creatorCompleted = false,
            opponentScore = if (state.isDemoMode) 67 else null,
            opponentCompleted = state.isDemoMode,
            status = if (state.isDemoMode) "active" else "pending"
        )
        _uiState.update { it.copy(challenges = listOf(challenge) + it.challenges, toastMessage = "Challenge created!") }
        if (canSyncRemote()) {
            viewModelScope.launch {
                runCatching { container.firestoreRepo.createChallenge(challenge) }
                    .onFailure { e -> _uiState.update { it.copy(errorMessage = e.message ?: "Failed to save challenge.") } }
            }
        }
    }

    fun completeChallengeAttempt(challengeId: String, scorePct: Int, timeSeconds: Int = 60) {
        val state = _uiState.value
        val uid = state.profile.uid
        val target = state.challenges.firstOrNull { it.id == challengeId } ?: return
        val isCreator = state.isDemoMode || target.creatorId == uid
        val otherCompleted = if (isCreator) target.opponentCompleted else target.creatorCompleted

        _uiState.update { cur ->
            cur.copy(
                challenges = cur.challenges.map { ch ->
                    if (ch.id != challengeId) ch
                    else if (isCreator) ch.copy(
                        creatorScore = scorePct,
                        creatorTimeSeconds = timeSeconds,
                        creatorCompleted = true,
                        status = if (ch.opponentCompleted) "completed" else "active"
                    ) else ch.copy(
                        opponentScore = scorePct,
                        opponentTimeSeconds = timeSeconds,
                        opponentCompleted = true,
                        status = if (ch.creatorCompleted) "completed" else "active"
                    )
                },
                toastMessage = "Challenge attempt ($scorePct%) submitted!"
            )
        }
        if (canSyncRemote()) {
            viewModelScope.launch {
                runCatching {
                    container.firestoreRepo.updateChallengeAttempt(
                        challengeId = challengeId,
                        isCreator = isCreator,
                        scorePct = scorePct,
                        timeSeconds = timeSeconds,
                        otherSideCompleted = otherCompleted
                    )
                }.onFailure { e ->
                    _uiState.update { it.copy(errorMessage = e.message ?: "Failed to sync challenge score.") }
                }
            }
        }
    }

    fun postCommunityQuestion(subjectName: String, chapterName: String, title: String, body: String) {
        val state = _uiState.value
        if (!state.isDemoMode && !canSyncRemote()) {
            _uiState.update { it.copy(errorMessage = "Verify your email to post in Academic Q&A.") }
            return
        }
        val uid = state.profile.uid.ifEmpty { "demo_hamza_raza" }
        val q = CommunityQuestionRecord(
            id = "cq_${UUID.randomUUID().toString().take(10)}",
            authorId = uid,
            authorName = state.profile.displayName.ifBlank { "Student" },
            subjectName = subjectName,
            chapterName = chapterName,
            title = title.trim(),
            body = body.trim()
        )
        _uiState.update { it.copy(communityQuestions = listOf(q) + it.communityQuestions, toastMessage = "Question posted") }
        if (canSyncRemote()) {
            viewModelScope.launch {
                runCatching { container.firestoreRepo.createCommunityQuestion(q) }
                    .onFailure { e -> _uiState.update { it.copy(errorMessage = e.message ?: "Could not publish question.") } }
            }
        }
    }

    fun postCommunityAnswer(questionId: String, body: String, verificationLabel: String = "Student Answer - Not Checked") {
        val state = _uiState.value
        if (!state.isDemoMode && !canSyncRemote()) {
            _uiState.update { it.copy(errorMessage = "Verify your email to answer community questions.") }
            return
        }
        val uid = state.profile.uid.ifEmpty { "demo_hamza_raza" }
        val ans = CommunityAnswerRecord(
            id = "ca_${UUID.randomUUID().toString().take(10)}",
            questionId = questionId,
            authorId = uid,
            authorName = state.profile.displayName.ifBlank { "Student" },
            body = body.trim(),
            verificationLabel = verificationLabel
        )
        _uiState.update { cur ->
            val current = cur.communityAnswers[questionId].orEmpty()
            cur.copy(
                communityAnswers = cur.communityAnswers + (questionId to (current + ans)),
                communityQuestions = cur.communityQuestions.map {
                    if (it.id == questionId) it.copy(answerCount = it.answerCount + 1, status = "answered") else it
                }
            )
        }
        if (canSyncRemote()) {
            viewModelScope.launch {
                runCatching { container.firestoreRepo.createCommunityAnswer(questionId, ans) }
                    .onFailure { e -> _uiState.update { it.copy(errorMessage = e.message ?: "Could not sync answer.") } }
            }
        }
    }

    fun generateAiCommunityDraft(question: CommunityQuestionRecord) {
        if (!ensureAiAccessOrError()) return
        viewModelScope.launch {
            _uiState.update { it.copy(loadingMessage = "Drafting AI explanation...") }
            try {
                val res = container.aiApi.communityDraft(
                    CommunityDraftRequest(
                        subjectName = question.subjectName,
                        chapterName = question.chapterName.ifBlank { null },
                        title = question.title,
                        body = question.body
                    )
                )
                postCommunityAnswer(question.id, res.draftAnswer, "AI Suggested Answer - Not Verified")
                _uiState.update { it.copy(loadingMessage = null) }
            } catch (e: Exception) {
                _uiState.update { it.copy(loadingMessage = null, errorMessage = e.message) }
            }
        }
    }

    fun addSharedViewer(viewerEmail: String, role: String, shareScores: Boolean, shareHours: Boolean, shareWeak: Boolean, sharePlan: Boolean) {
        val state = _uiState.value
        if (!state.isDemoMode && !canSyncRemote()) {
            _uiState.update { it.copy(errorMessage = "Verify your email to share read-only portals.") }
            return
        }
        val uid = state.profile.uid.ifEmpty { "demo_hamza_raza" }
        val access = SharedAccessRecord(
            id = "share_${UUID.randomUUID().toString().take(10)}",
            studentId = uid,
            studentName = state.profile.displayName.ifBlank { "Student" },
            viewerEmail = viewerEmail.trim(),
            viewerRole = role,
            shareScores = shareScores,
            shareStudyHours = shareHours,
            shareWeakTopics = shareWeak,
            shareSchedule = sharePlan,
            active = true,
            snapshot = SharedPortalSnapshot(
                board = state.profile.board,
                classLevel = state.profile.classLevel,
                examDate = state.profile.examDate,
                syllabusCoveredPct = state.syllabusCoveredPct,
                studyStreak = state.profile.studyStreak,
                totalHoursThisWeek = state.studySessions.sumOf { it.durationMinutes } / 60.0,
                averageQuizScore = state.averageScorePct,
                weakTopics = state.topics.filter { it.masteryScore < 60 }.map { "${it.name} (${it.masteryScore}%)" },
                upcomingSessions = state.studyPlan.take(3).map { "${it.topicName} · ${it.scheduledDate}" }
            )
        )
        _uiState.update { it.copy(sharedAccessList = listOf(access) + it.sharedAccessList, toastMessage = "Read-only access granted to $viewerEmail") }
        if (canSyncRemote()) {
            viewModelScope.launch {
                runCatching { container.firestoreRepo.createSharedAccess(access) }
                    .onFailure { e -> _uiState.update { it.copy(errorMessage = e.message ?: "Could not save portal link.") } }
            }
        }
    }

    fun revokeSharedViewer(id: String) {
        _uiState.update { state ->
            state.copy(sharedAccessList = state.sharedAccessList.filterNot { it.id == id }, toastMessage = "Sharing access revoked")
        }
        if (canSyncRemote()) {
            viewModelScope.launch {
                runCatching { container.firestoreRepo.revokeSharedAccess(id) }
            }
        }
    }

    fun reportContent(targetType: String, targetId: String, reason: String) {
        val state = _uiState.value
        val uid = state.profile.uid.ifEmpty { "demo_hamza_raza" }
        val report = ModerationReportRecord(
            id = "rep_${UUID.randomUUID().toString().take(10)}",
            reporterId = uid,
            targetType = targetType,
            targetId = targetId,
            reason = reason.trim().ifBlank { "Needs moderation review" }
        )
        _uiState.update { it.copy(moderationReports = listOf(report) + it.moderationReports, toastMessage = "Report submitted for review") }
        if (canSyncRemote()) {
            viewModelScope.launch {
                runCatching { container.firestoreRepo.createModerationReport(report) }
            }
        }
    }

    fun verifyAnswerAsAdmin(questionId: String, answerId: String, badge: String) {
        if (!_uiState.value.isAdmin) {
            _uiState.update { it.copy(errorMessage = "Admin permissions required to verify answers.") }
            return
        }
        _uiState.update { state ->
            val updated = state.communityAnswers[questionId].orEmpty().map {
                if (it.id == answerId) it.copy(verificationLabel = badge) else it
            }
            state.copy(communityAnswers = state.communityAnswers + (questionId to updated), toastMessage = "Updated verification badge")
        }
        if (canSyncRemote()) {
            viewModelScope.launch {
                runCatching { container.firestoreRepo.verifyCommunityAnswer(questionId, answerId, badge) }
            }
        }
    }

    // ------------------------------------------------------------------
    // Profile, Settings, Accessibility, Export & Delete Account (Screens 46–51)
    // ------------------------------------------------------------------
    fun updateAccountSettings(displayName: String, language: String, largeText: Boolean) {
        viewModelScope.launch {
            container.preferencesStore.setLanguage(language)
            container.preferencesStore.setLargeText(largeText)
            val updated = _uiState.value.profile.copy(
                displayName = displayName.trim().ifEmpty { _uiState.value.profile.displayName },
                language = language,
                textSize = if (largeText) "large" else "normal"
            )
            _uiState.update { it.copy(profile = updated, toastMessage = "Settings saved") }
            if (container.auth.currentUser != null) {
                runCatching { container.firestoreRepo.saveUserProfile(updated) }
            }
        }
    }

    fun exportProgressPdf(context: Context): File {
        val file = PdfExporter.exportProgressSummaryPdf(context, _uiState.value.profile, _uiState.value.topics)
        PdfExporter.sharePdfFile(context, file)
        return file
    }

    fun resetProgress() {
        val uid = _uiState.value.profile.uid
        val resetTopics = _uiState.value.topics.map {
            it.copy(status = TopicStatus.NOT_STARTED.label, masteryScore = 0, lastQuizScore = null, lastWrittenScore = null)
        }
        _uiState.update {
            it.copy(
                topics = resetTopics,
                quizAttempts = emptyList(),
                studySessions = emptyList(),
                toastMessage = "Progress reset cleanly"
            )
        }
        viewModelScope.launch {
            if (uid.isNotBlank()) {
                container.database.quizAttemptDao().clearByOwner(uid)
                container.database.studySessionDao().clearByOwner(uid)
            }
            persistTopicsToRoom(resetTopics)
            if (canSyncRemote() && uid.isNotBlank()) {
                runCatching { container.firestoreRepo.resetUserProgress(uid, resetTopics) }
            }
        }
    }

    fun logOut(onDone: () -> Unit) {
        container.auth.signOut()
        viewModelScope.launch { container.preferencesStore.setOnboardedUid("") }
        _uiState.update {
            ExamReadyUiState(
                isAuthenticated = false,
                isAuthLoading = false,
                isEmailVerified = true,
                isDemoMode = false,
                isAdmin = false
            )
        }
        onDone()
    }

    fun deleteAccount(onDeleted: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(loadingMessage = "Deleting account & progress...") }
            val uid = container.auth.currentUser?.uid
            if (uid != null) {
                runCatching { container.firestoreRepo.deleteAllUserData(uid) }
                runCatching { container.auth.currentUser?.delete()?.await() }
            }
            container.preferencesStore.setOnboardedUid("")
            container.database.subjectDao().clearAll()
            container.database.topicDao().clearAll()
            container.database.studyPlanDao().clearAll()
            container.database.examDraftDao().clearAll()
            container.database.notificationDao().clearAll()
            container.database.paperBundleDao().clearAll()
            container.database.quizAttemptDao().clearAll()
            container.database.studySessionDao().clearAll()
            container.database.aiTutorSessionDao().clearAll()
            container.database.answerEvaluationDao().clearAll()
            _uiState.update {
                ExamReadyUiState(isAuthenticated = false, isAuthLoading = false, toastMessage = "Account deleted")
            }
            onDeleted()
        }
    }

    fun setSimulatedError(showError: Boolean) {
        _uiState.update { it.copy(simulateErrorState = showError) }
    }

    fun showMessage(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    fun clearToastAndErrors() {
        _uiState.update { it.copy(toastMessage = null, errorMessage = null, authError = null) }
    }

    private suspend fun persistSubjectsToRoom(subjects: List<SubjectRecord>) {
        if (subjects.isEmpty()) return
        container.database.subjectDao().upsertAll(
            subjects.map {
                SubjectEntity(it.id, it.ownerId, it.name, it.colorHex, it.examDate, it.targetMarks, it.preparationLevel)
            }
        )
    }

    private suspend fun persistTopicsToRoom(topics: List<TopicRecord>) {
        if (topics.isEmpty()) return
        container.database.topicDao().upsertAll(
            topics.map {
                TopicEntity(
                    it.id, it.ownerId, it.subjectId, it.subjectName, it.chapterNumber, it.name,
                    it.description, it.difficulty, it.estimatedMinutes, it.actualMinutes,
                    it.historicalMarks, it.frequencyCount, it.totalPapersAnalyzed, it.status,
                    it.confidenceRating, it.masteryScore, it.lastQuizScore, it.lastWrittenScore,
                    it.sm2Interval, it.sm2EaseFactor, it.sm2Repetitions, it.nextRevisionAt,
                    it.lastRevisedAt, gson.toJson(it.weakConcepts), gson.toJson(it.keyPoints)
                )
            }
        )
    }

    private suspend fun persistStudyPlanToRoomOnly(items: List<StudyPlanItem>) {
        val uid = _uiState.value.profile.uid
        if (uid.isNotBlank()) container.database.studyPlanDao().clearByOwner(uid)
        if (items.isNotEmpty()) {
            container.database.studyPlanDao().upsertAll(
                items.map {
                    StudyPlanEntity(
                        it.id, it.ownerId, it.subjectId, it.subjectName, it.topicId, it.topicName,
                        it.scheduledDate, it.scheduledTime, it.durationMinutes, it.type, it.status,
                        it.priorityScore, it.reason
                    )
                }
            )
        }
    }

    private suspend fun persistStudyPlanToRoomAndRemote(uid: String, items: List<StudyPlanItem>) {
        persistStudyPlanToRoomOnly(items)
        if (canSyncRemote() && uid.isNotBlank()) {
            runCatching { container.firestoreRepo.saveStudyPlanBatch(uid, items) }
        }
    }

    private suspend fun persistNotificationsToRoom(notifs: List<NotificationRecord>) {
        if (notifs.isEmpty()) return
        container.database.notificationDao().upsertAll(
            notifs.map {
                NotificationEntity(it.id, it.ownerId, it.category, it.title, it.body, it.actionRoute, it.read, it.snoozedUntilIso, it.createdAtLabel)
            }
        )
    }

    private suspend fun persistPastPapersToRoom(papers: List<PastPaperRecord>) {
        if (papers.isEmpty()) return
        container.database.paperBundleDao().upsertAll(
            papers.map {
                PaperBundleEntity(
                    it.id, it.ownerId, it.board, it.examType, it.subjectName, it.year, it.paperType,
                    it.title, it.totalMarks, it.questionsCount,
                    gson.toJson(it.extractedQuestions), gson.toJson(it.topicCounts), it.status
                )
            }
        )
    }

    private suspend fun persistQuizAttemptsToRoom(attempts: List<QuizAttemptRecord>) {
        if (attempts.isEmpty()) return
        container.database.quizAttemptDao().upsertAll(
            attempts.map {
                QuizAttemptEntity(
                    it.id, it.ownerId, it.title, it.mode, it.subjectName, it.topicId,
                    it.score, it.totalMarks, it.percentage, it.correctCount, it.incorrectCount,
                    it.unattemptedCount, it.timeTakenSeconds, gson.toJson(it.weakTopics), it.createdAtIso
                )
            }
        )
    }

    private suspend fun persistStudySessionsToRoom(sessions: List<StudySessionRecord>) {
        if (sessions.isEmpty()) return
        container.database.studySessionDao().upsertAll(
            sessions.map {
                StudySessionEntity(it.id, it.ownerId, it.subjectName, it.topicId, it.topicName, it.durationMinutes, it.mode, it.createdAtIso)
            }
        )
    }

    private suspend fun persistAiTutorSessionsToRoom(sessions: List<AiTutorSessionRecord>) {
        if (sessions.isEmpty()) return
        container.database.aiTutorSessionDao().upsertAll(
            sessions.map {
                AiTutorSessionEntity(
                    it.id, it.ownerId, it.subjectName, it.chapterName, it.questionType,
                    it.extractedQuestion, it.conceptRequired, gson.toJson(it.steps),
                    it.finalAnswer, gson.toJson(it.commonMistakes),
                    it.similarQuestion?.let { s -> gson.toJson(s) }, it.createdAtIso
                )
            }
        )
    }

    private suspend fun persistAnswerEvaluationsToRoom(evals: List<AnswerEvaluationRecord>) {
        if (evals.isEmpty()) return
        container.database.answerEvaluationDao().upsertAll(
            evals.map {
                AnswerEvaluationEntity(
                    it.id, it.ownerId, it.examType, it.board, it.subjectName, it.chapterName,
                    it.questionText, it.extractedHandwriting, it.totalMarks, it.estimatedMarks,
                    it.rubricSourceLabel, gson.toJson(it.rubricBreakdown), gson.toJson(it.correctPoints),
                    gson.toJson(it.missedPoints), gson.toJson(it.incorrectPoints),
                    it.examinerExpectations, gson.toJson(it.improvementTips), it.modelAnswer, it.createdAtIso
                )
            }
        )
    }

    private object PaperBundleEntityMapper {
        fun toDomain(it: PaperBundleEntity, gson: Gson): PastPaperRecord {
            val extracted: List<ExtractedPaperQuestion> =
                gson.fromJson(it.extractedQuestionsJson, object : TypeToken<List<ExtractedPaperQuestion>>() {}.type) ?: emptyList()
            val counts: Map<String, Int> =
                gson.fromJson(it.topicCountsJson, object : TypeToken<Map<String, Int>>() {}.type) ?: emptyMap()
            return PastPaperRecord(
                it.id, it.ownerId, it.board, it.examType, it.subjectName, it.year, it.paperType,
                it.title, it.totalMarks, it.questionsCount, extracted, counts, it.status
            )
        }
    }

    private fun encodeUriToBase64(context: Context, uri: Uri): Pair<String, String> {
        val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Could not read selected file.")
        return Base64.encodeToString(bytes, Base64.NO_WRAP) to mime
    }

    class Factory(
        private val application: Application,
        private val container: AppContainer
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ExamReadyViewModel(application, container) as T
        }
    }
}
