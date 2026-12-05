package com.examready.app.ui.navigation

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.delay
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.examready.app.domain.model.MockExamConfig
import com.examready.app.ui.components.ExamReadyBottomBar
import com.examready.app.ui.components.OfflineStatusBanner
import com.examready.app.ui.components.QuickRecallDialog
import com.examready.app.ui.screens.AboutScreen
import com.examready.app.ui.screens.AccountSettingsScreen
import com.examready.app.ui.screens.AiTutorScreen
import com.examready.app.ui.screens.AnswerCheckerScreen
import com.examready.app.ui.screens.BuildPaperScreen
import com.examready.app.ui.screens.ChapterDetailScreen
import com.examready.app.ui.screens.ChapterQuizScreen
import com.examready.app.ui.screens.ChooseChaptersScreen
import com.examready.app.ui.screens.DeleteAccountScreen
import com.examready.app.ui.screens.ExamResultsScreen
import com.examready.app.ui.screens.GuessPaperActionsScreen
import com.examready.app.ui.screens.GuessPaperOverviewScreen
import com.examready.app.ui.screens.GuessPaperSectionsScreen
import com.examready.app.ui.screens.HomeScreen
import com.examready.app.ui.screens.LoginScreen
import com.examready.app.ui.screens.MockExamBriefingScreen
import com.examready.app.ui.screens.MockExamRunnerScreen
import com.examready.app.ui.screens.NotificationsScreen
import com.examready.app.ui.screens.OfflineErrorStateScreen
import com.examready.app.ui.screens.OnboardingExamStep
import com.examready.app.ui.screens.OnboardingGoalsStep
import com.examready.app.ui.screens.OnboardingPrepStep
import com.examready.app.ui.screens.PastPaperDetailScreen
import com.examready.app.ui.screens.PastPaperQuestionDetailScreen
import com.examready.app.ui.screens.PastPaperReaderScreen
import com.examready.app.ui.screens.PastPapersLibraryScreen
import com.examready.app.ui.screens.PracticeHubScreen
import com.examready.app.ui.screens.PracticeResumeScreen
import com.examready.app.ui.screens.PredictedTopicsScreen
import com.examready.app.ui.screens.PredictionMethodScreen
import com.examready.app.ui.screens.ProfileHubScreen
import com.examready.app.ui.screens.ProfileOverviewScreen
import com.examready.app.ui.screens.ProgressPlanScreen
import com.examready.app.ui.screens.QuestionEvidenceScreen
import com.examready.app.ui.screens.RemindersSettingsScreen
import com.examready.app.ui.screens.ResetPasswordScreen
import com.examready.app.ui.screens.ReviewAnswersScreen
import com.examready.app.ui.screens.SelfMarkQuestionScreen
import com.examready.app.ui.screens.SignUpScreen
import com.examready.app.ui.screens.SocialAndPortalsScreen
import com.examready.app.ui.screens.StudyOrderScreen
import com.examready.app.ui.screens.TopicQuestionsScreen
import com.examready.app.ui.theme.ExamReadyColors
import com.examready.app.ui.viewmodel.ExamReadyUiState
import com.examready.app.ui.viewmodel.ExamReadyViewModel

@Composable
fun ExamReadyNavHost(
    viewModel: ExamReadyViewModel,
    state: ExamReadyUiState
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: "signup"

    // Automatic Quick Recall pop-up while the app is open (never during a timed mock exam)
    val routeNow by rememberUpdatedState(currentRoute)
    LaunchedEffect(state.isAuthenticated) {
        if (!state.isAuthenticated) return@LaunchedEffect
        while (true) {
            delay(5 * 60 * 1000L)
            viewModel.maybeAutoRecall(isInsideTimedExam = routeNow == "mock_runner")
        }
    }

    // While the email is unverified, quietly check every few seconds so the app notices verification by itself.
    LaunchedEffect(state.isAuthenticated, state.isEmailVerified, state.isDemoMode) {
        if (!state.isAuthenticated || state.isEmailVerified || state.isDemoMode) return@LaunchedEffect
        while (true) {
            delay(6000L)
            viewModel.silentVerificationCheck()
        }
    }

    var selectedCustomChapters by remember { mutableStateOf<List<String>>(emptyList()) }
    var tempOnboardingDate by remember { mutableStateOf(state.profile.examDate) }
    var tempOnboardingHours by remember { mutableStateOf(state.profile.dailyHours) }
    var tempOnboardingReminder by remember { mutableStateOf(true) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(state.toastMessage, state.errorMessage) {
        val msg = state.toastMessage ?: state.errorMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToastAndErrors()
        }
    }

    if (state.isAuthLoading) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ExamReadyColors.Background),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("ExamReady", style = MaterialTheme.typography.headlineMedium, color = ExamReadyColors.Primary)
            Spacer(modifier = Modifier.height(8.dp))
            Text("Restoring your study workspace...", style = MaterialTheme.typography.bodyMedium, color = ExamReadyColors.OnSurfaceVariant)
            Spacer(modifier = Modifier.height(16.dp))
            CircularProgressIndicator(color = ExamReadyColors.Primary)
        }
        return
    }

    val rootTabRoutes = setOf("home", "study", "practice", "progress", "profile")
    val authRoutes = setOf("signup", "login", "reset_password")
    val showBottomBar = currentRoute in rootTabRoutes
    val startDestination = when {
        !state.isAuthenticated -> "signup"
        !state.profile.onboardingCompleted -> "onboarding_1"
        else -> "home"
    }

    LaunchedEffect(state.isAuthenticated, state.isAuthLoading, state.profile.onboardingCompleted, currentRoute) {
        if (state.isAuthLoading) return@LaunchedEffect
        if (state.isAuthenticated && currentRoute in authRoutes) {
            val dest = if (state.profile.onboardingCompleted) "home" else "onboarding_1"
            navController.navigate(dest) {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
        } else if (!state.isAuthenticated && currentRoute !in authRoutes) {
            navController.navigate("signup") {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    Scaffold(
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                androidx.compose.material3.Snackbar(
                    containerColor = androidx.compose.ui.graphics.Color(0xFF1F2937),
                    contentColor = androidx.compose.ui.graphics.Color.White,
                    actionContentColor = androidx.compose.ui.graphics.Color(0xFF93C5FD)
                ) {
                    androidx.compose.material3.Text(
                        data.visuals.message,
                        color = androidx.compose.ui.graphics.Color.White
                    )
                }
            }
        },
        bottomBar = {
            if (showBottomBar) {
                ExamReadyBottomBar(
                    currentRoute = currentRoute,
                    language = state.prefs.language,
                    onNavigate = { tab ->
                        navController.navigate(tab) {
                            popUpTo("home") { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            if (state.isOffline && currentRoute != "offline_state") {
                OfflineStatusBanner(
                    onRetry = { viewModel.setSimulatedError(false) },
                    onOpenOfflineGuide = { navController.navigate("offline_state") }
                )
            }
            if (state.loadingMessage != null) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            Box(modifier = Modifier.weight(1f)) {
                NavHost(navController = navController, startDestination = startDestination) {
                    // Screens 1–3: Auth
                    composable("signup") {
                        SignUpScreen(
                            authError = state.authError,
                            onSignUp = { name, email, pass ->
                                viewModel.signUp(name, email, pass) {
                                    navController.navigate("onboarding_1") { popUpTo("signup") { inclusive = true } }
                                }
                            },
                            onGoogleSignIn = {
                                viewModel.signInWithGoogle(context) { onboarded ->
                                    val dest = if (onboarded) "home" else "onboarding_1"
                                    navController.navigate(dest) { popUpTo("signup") { inclusive = true } }
                                }
                            },
                            onDemoLogin = {
                                viewModel.enterDemoWorkspace {
                                    navController.navigate("home") { popUpTo("signup") { inclusive = true } }
                                }
                            },
                            onGoToLogin = { navController.navigate("login") }
                        )
                    }
                    composable("login") {
                        LoginScreen(
                            authError = state.authError,
                            onBack = { navController.popBackStack() },
                            onLogin = { email, pass, keep ->
                                viewModel.logIn(email, pass, keep) { onboarded ->
                                    val dest = if (onboarded) "home" else "onboarding_1"
                                    navController.navigate(dest) { popUpTo("signup") { inclusive = true } }
                                }
                            },
                            onGoogleSignIn = {
                                viewModel.signInWithGoogle(context) { onboarded ->
                                    val dest = if (onboarded) "home" else "onboarding_1"
                                    navController.navigate(dest) { popUpTo("signup") { inclusive = true } }
                                }
                            },
                            onForgotPassword = { email ->
                                viewModel.sendPasswordReset(email) { navController.navigate("reset_password") }
                            },
                            onGoToSignUp = { navController.popBackStack() }
                        )
                    }
                    composable("reset_password") {
                        ResetPasswordScreen(
                            email = state.resetPasswordEmail.ifBlank { "hamza@example.com" },
                            onBack = { navController.popBackStack() },
                            onResend = { email -> viewModel.sendPasswordReset(email) {} },
                            onUseDifferentEmail = { navController.popBackStack() }
                        )
                    }

                    // Screens 4–6: Onboarding
                    composable("onboarding_1") {
                        OnboardingExamStep(
                            profile = state.profile,
                            subjects = state.subjects,
                            onUpdateExam = { cat, board, cls, grp, subs ->
                                viewModel.updateOnboardingExam(cat, board, cls, grp, subs)
                            },
                            onBack = { navController.popBackStack() },
                            onContinue = { navController.navigate("onboarding_2") }
                        )
                    }
                    composable("onboarding_2") {
                        OnboardingPrepStep(
                            profile = state.profile,
                            subjects = state.subjects,
                            onUpdateSubjectPrep = { id, lvl -> viewModel.updateSubjectPreparation(id, lvl) },
                            onBack = { navController.popBackStack() },
                            onContinue = { date, hrs, rem ->
                                tempOnboardingDate = date
                                tempOnboardingHours = hrs
                                tempOnboardingReminder = rem
                                navController.navigate("onboarding_3")
                            }
                        )
                    }
                    composable("onboarding_3") {
                        OnboardingGoalsStep(
                            examDate = tempOnboardingDate,
                            dailyHours = tempOnboardingHours,
                            reminderOn = tempOnboardingReminder,
                            onBack = { navController.popBackStack() },
                            onFinish = { date, hrs, rem, time, test1Day, weeklyEmail ->
                                viewModel.completeOnboarding(date, hrs, rem, time, test1Day, weeklyEmail)
                                navController.navigate("home") { popUpTo("onboarding_1") { inclusive = true } }
                            }
                        )
                    }

                    // Screens 7–8: Home
                    composable("home") {
                        HomeScreen(
                            state = state,
                            onOpenNotifications = { navController.navigate("notifications") },
                            onOpenChapter = { topicId -> navController.navigate("chapter_detail/$topicId") },
                            onOpenPastPapers = { navController.navigate("past_papers") },
                            onOpenGuessPaper = { navController.navigate("guess_paper_overview") },
                            onOpenStudyOrder = { navController.navigate("study") },
                            onOpenProgress = { navController.navigate("progress") },
                            onOpenReminders = { navController.navigate("reminders_settings") },
                            onOpenAiTutor = { navController.navigate("ai_tutor") },
                            onOpenAnswerChecker = { navController.navigate("answer_checker") },
                            onTriggerQuickRecall = { viewModel.triggerQuickRecallCheck(isInsideTimedExam = false) },
                            onOpenSocialHub = { navController.navigate("social_portals") },
                            onOpenNumericals = { navController.navigate("numerical_practice") },
                            onOpenFormulas = { navController.navigate("formula_cards") },
                            onRefreshVerification = { viewModel.refreshEmailVerification() },
                            onResendVerification = { viewModel.resendVerificationEmail() },
                            onDismissFirstLaunch = { viewModel.dismissFirstLaunchHome() }
                        )
                    }

                    // Screens 9–11: Study Order & Topic Questions
                    composable("study") {
                        StudyOrderScreen(
                            state = state,
                            onSelectSubject = { viewModel.selectStudySubject(it) },
                            onUpdateSortFilter = { s, f -> viewModel.updateStudySortAndFilter(s, f) },
                            onOpenChapter = { id -> navController.navigate("chapter_detail/$id") },
                            onOpenTopicQuestions = { id -> navController.navigate("topic_questions/$id") },
                            onAddTopic = { viewModel.addOrUpdateTopic(it) },
                            onExtractBulkSyllabus = { txt, sub -> viewModel.extractBulkSyllabus(txt, null, sub, context) },
                            onConfirmBulkSave = { sub -> viewModel.saveExtractedSyllabusTopics(sub) }
                        )
                    }
                    composable(
                        route = "topic_questions/{topicId}",
                        arguments = listOf(navArgument("topicId") { type = NavType.StringType })
                    ) { entry ->
                        val topicId = entry.arguments?.getString("topicId")
                        TopicQuestionsScreen(
                            state = state,
                            initialTopicId = topicId,
                            onBack = { navController.popBackStack() },
                            onPracticeQuestionSet = { chapter, questions ->
                                viewModel.prepareMockExam(
                                    MockExamConfig("$chapter Set", state.selectedStudySubject, "custom_test", listOf(chapter), "Practice set", 0, questions)
                                )
                                navController.navigate("mock_briefing")
                            },
                            onOpenQuestionDetail = { qId -> navController.navigate("past_paper_question/$qId") }
                        )
                    }

                    // Screens 12, 13, 19: Chapter Detail
                    composable(
                        route = "chapter_detail/{topicId}",
                        arguments = listOf(navArgument("topicId") { type = NavType.StringType })
                    ) { entry ->
                        val topicId = entry.arguments?.getString("topicId").orEmpty()
                        ChapterDetailScreen(
                            state = state,
                            topicId = topicId,
                            onBack = { navController.popBackStack() },
                            onStartQuiz = { id ->
                                viewModel.startChapterQuiz(id)
                                navController.navigate("chapter_quiz/$id")
                            },
                            onGenerateAiQuiz = { id ->
                                viewModel.generateAiChapterQuiz(id) {
                                    navController.navigate("chapter_quiz/$id")
                                }
                            },
                            onMarkDone = { id -> viewModel.markChapterDone(id) },
                            onOpenSelfMarkLong = { navController.navigate("self_mark/long") },
                            onOpenSelfMarkShort = { navController.navigate("self_mark/short") },
                            onStartTimer = { m, id -> viewModel.startPomodoroTimer(m, id) },
                            onToggleTimerPause = { viewModel.pauseOrResumeTimer() },
                            onCompleteTimer = { viewModel.completeTimerSession() },
                            onLoadResources = { sub, top -> viewModel.fetchGroundedLearningResources(sub, top) }
                        )
                    }

                    // Screens 14–18: Quiz & Self-Marking
                    composable("chapter_quiz") {
                        LaunchedEffect(state.topics.size) {
                            if (state.activeChapterQuiz == null) {
                                val fallbackId = state.topics.firstOrNull()?.id.orEmpty()
                                viewModel.startChapterQuiz(fallbackId)
                            }
                        }
                        ChapterQuizScreen(
                            state = state,
                            onSelectOption = { viewModel.selectChapterQuizOption(it) },
                            onToggleHint = { viewModel.toggleQuizHint() },
                            onCheckAnswer = { viewModel.checkChapterQuizAnswer() },
                            onNextQuestion = { skip -> viewModel.nextChapterQuizQuestion(skip) },
                            onSaveAndExit = { navController.popBackStack() },
                            onRetakeQuiz = {
                                val tid = state.activeChapterQuiz?.topicId.orEmpty()
                                viewModel.startChapterQuiz(tid)
                            },
                            onMarkChapterDone = { viewModel.markChapterDone(it) }
                        )
                    }
                    composable(
                        route = "chapter_quiz/{topicId}",
                        arguments = listOf(navArgument("topicId") { type = NavType.StringType })
                    ) { entry ->
                        val topicId = entry.arguments?.getString("topicId").orEmpty()
                        LaunchedEffect(topicId, state.topics.size) {
                            if (topicId.isNotBlank() && state.activeChapterQuiz?.topicId != topicId) {
                                viewModel.startChapterQuiz(topicId)
                            }
                        }
                        ChapterQuizScreen(
                            state = state,
                            onSelectOption = { viewModel.selectChapterQuizOption(it) },
                            onToggleHint = { viewModel.toggleQuizHint() },
                            onCheckAnswer = { viewModel.checkChapterQuizAnswer() },
                            onNextQuestion = { skip -> viewModel.nextChapterQuizQuestion(skip) },
                            onSaveAndExit = { navController.popBackStack() },
                            onRetakeQuiz = {
                                val tid = state.activeChapterQuiz?.topicId?.ifBlank { topicId } ?: topicId
                                viewModel.startChapterQuiz(tid)
                            },
                            onMarkChapterDone = { viewModel.markChapterDone(it) }
                        )
                    }
                    composable(
                        route = "self_mark/{mode}",
                        arguments = listOf(navArgument("mode") { type = NavType.StringType })
                    ) { entry ->
                        val isLong = entry.arguments?.getString("mode") == "long"
                        SelfMarkQuestionScreen(
                            state = state,
                            isLongMode = isLong,
                            onBack = { navController.popBackStack() },
                            onSaveScore = { ch, earned, total -> viewModel.recordSelfMarkedScore(ch, earned, total) }
                        )
                    }

                    // Screens 20–24: Practice Hub & Past Papers
                    composable("practice") {
                        PracticeHubScreen(
                            state = state,
                            onOpenPastPapers = { navController.navigate("past_papers") },
                            onOpenGuessPaper = { navController.navigate("guess_paper_overview") },
                            onOpenPredictedTopics = { navController.navigate("predicted_topics") },
                            onOpenBuildPaper = { navController.navigate("build_paper") },
                            onOpenChapterQuizzes = {
                                val firstId = state.topics.firstOrNull()?.id.orEmpty()
                                viewModel.startChapterQuiz(firstId)
                                if (firstId.isNotBlank()) {
                                    navController.navigate("chapter_quiz/$firstId")
                                } else {
                                    navController.navigate("chapter_quiz")
                                }
                            },
                            onGenerateAiQuiz = {
                                val targetId = state.topPriorityTopic?.topic?.id
                                    ?: state.topics.firstOrNull()?.id.orEmpty()
                                viewModel.generateAiChapterQuiz(targetId) {
                                    if (targetId.isNotBlank()) {
                                        navController.navigate("chapter_quiz/$targetId")
                                    } else {
                                        navController.navigate("chapter_quiz")
                                    }
                                }
                            },
                            onOpenShortLongQuestions = { navController.navigate("self_mark/long") },
                            onOpenResumeScreen = { navController.navigate("practice_resume") }
                        )
                    }
                    composable("past_papers") {
                        PastPapersLibraryScreen(
                            state = state,
                            onBack = { navController.popBackStack() },
                            onOpenPaperDetail = { id -> navController.navigate("past_paper_detail/$id") },
                            onOpenTopicQuestions = { navController.navigate("topic_questions/top_phy_ch12_0") },
                            onAnalyzePaperText = { sub, yr, txt -> viewModel.analyzePastPaperWithAi(sub, yr, txt, null, context) }
                        )
                    }
                    composable(
                        route = "past_paper_detail/{paperId}",
                        arguments = listOf(navArgument("paperId") { type = NavType.StringType })
                    ) { entry ->
                        val paperId = entry.arguments?.getString("paperId").orEmpty()
                        PastPaperDetailScreen(
                            state = state,
                            paperId = paperId,
                            onBack = { navController.popBackStack() },
                            onReadPaper = { id -> navController.navigate("past_paper_reader/$id") },
                            onAttemptTimed = { id ->
                                val paper = state.pastPapers.firstOrNull { it.id == id }
                                val subject = paper?.subjectName ?: "Physics"
                                val qs = state.questionBank.filter { it.subjectName == subject }.ifEmpty { state.questionBank }
                                viewModel.prepareMockExam(
                                    MockExamConfig(paper?.title ?: "Physics Past Paper", subject, "past_paper", emptyList(), "Full paper", 180, qs)
                                )
                                navController.navigate("mock_briefing")
                            },
                            onViewMarkingScheme = { id ->
                                val paper = state.pastPapers.firstOrNull { it.id == id }
                                val paperSubject = paper?.subjectName ?: "Physics"
                                val matchingQId = state.questionBank.firstOrNull {
                                    it.subjectName == paperSubject && (it.type == "Long" || it.type == "Short")
                                }?.id ?: state.questionBank.firstOrNull { it.subjectName == paperSubject }?.id
                                    ?: "q_phy_ce_long_1"
                                navController.navigate("past_paper_question/$matchingQId")
                            }
                        )
                    }
                    composable(
                        route = "past_paper_reader/{paperId}",
                        arguments = listOf(navArgument("paperId") { type = NavType.StringType })
                    ) { entry ->
                        PastPaperReaderScreen(
                            state = state,
                            paperId = entry.arguments?.getString("paperId").orEmpty(),
                            onBack = { navController.popBackStack() },
                            onOpenQuestionDetail = { qId -> navController.navigate("past_paper_question/$qId") }
                        )
                    }
                    composable(
                        route = "past_paper_question/{questionId}",
                        arguments = listOf(navArgument("questionId") { type = NavType.StringType })
                    ) { entry ->
                        PastPaperQuestionDetailScreen(
                            state = state,
                            questionId = entry.arguments?.getString("questionId").orEmpty(),
                            onBack = { navController.popBackStack() },
                            onPractiseQuestion = { qType ->
                                navController.navigate(if (qType == "Short") "self_mark/short" else "self_mark/long")
                            },
                            onStudyChapter = { tId -> navController.navigate("chapter_detail/$tId") }
                        )
                    }

                    // Screens 25–32: Predictions & Guess Paper
                    composable("predicted_topics") {
                        PredictedTopicsScreen(
                            state = state,
                            onBack = { navController.popBackStack() },
                            onSelectSubject = { viewModel.selectPredictionSubject(it) },
                            onOpenPredictionMethod = { tId -> navController.navigate("prediction_method/$tId") },
                            onBuildFromPrediction = { navController.navigate("build_paper") },
                            onOpenGuessPaper = { navController.navigate("guess_paper_overview") }
                        )
                    }
                    composable(
                        route = "prediction_method/{topicId}",
                        arguments = listOf(navArgument("topicId") { type = NavType.StringType })
                    ) { entry ->
                        PredictionMethodScreen(
                            state = state,
                            topicId = entry.arguments?.getString("topicId").orEmpty(),
                            onBack = { navController.popBackStack() },
                            onStudyChapter = { tId -> navController.navigate("chapter_detail/$tId") }
                        )
                    }
                    composable("guess_paper_overview") {
                        GuessPaperOverviewScreen(
                            state = state,
                            onBack = { navController.popBackStack() },
                            onSelectSubject = { viewModel.selectPredictionSubject(it) },
                            onOpenGuessSections = { navController.navigate("guess_paper_sections") },
                            onPractiseTimed = {
                                val g = state.guessPaper
                                viewModel.prepareMockExam(
                                    MockExamConfig("${g.subjectName} Guess Paper ${g.year}", g.subjectName, "guess_paper", emptyList(), "Full paper", 180, g.sectionAMcqs + g.sectionBShort + g.sectionCLong)
                                )
                                navController.navigate("mock_briefing")
                            },
                            onOpenActions = { navController.navigate("guess_paper_actions") }
                        )
                    }
                    composable("guess_paper_sections") {
                        GuessPaperSectionsScreen(
                            state = state,
                            onBack = { navController.popBackStack() },
                            onOpenQuestionEvidence = { qId -> navController.navigate("question_evidence/$qId") },
                            onPractiseSectionC = { navController.navigate("self_mark/long") }
                        )
                    }
                    composable(
                        route = "question_evidence/{questionId}",
                        arguments = listOf(navArgument("questionId") { type = NavType.StringType })
                    ) { entry ->
                        QuestionEvidenceScreen(
                            state = state,
                            questionId = entry.arguments?.getString("questionId").orEmpty(),
                            onBack = { navController.popBackStack() },
                            onOpenModelAnswer = { qId -> navController.navigate("past_paper_question/$qId") },
                            onStudyChapter = { tId -> navController.navigate("chapter_detail/$tId") }
                        )
                    }
                    composable("guess_paper_actions") {
                        GuessPaperActionsScreen(
                            state = state,
                            onBack = { navController.popBackStack() },
                            onPractiseTimed = {
                                val g = state.guessPaper
                                viewModel.prepareMockExam(
                                    MockExamConfig("${g.subjectName} Guess Paper ${g.year}", g.subjectName, "guess_paper", emptyList(), "Full paper", 180, g.sectionAMcqs + g.sectionBShort + g.sectionCLong)
                                )
                                navController.navigate("mock_briefing")
                            },
                            onPractiseBySection = { navController.navigate("guess_paper_sections") },
                            onStudyTopicsFirst = { navController.navigate("study") },
                            onToggleAutoUpdate = { viewModel.setAutoUpdateGuessPaper(it) }
                        )
                    }

                    // Screens 33–40: Custom Paper, Mock Exam Runner, Resume, Results & Review
                    composable("build_paper") {
                        BuildPaperScreen(
                            state = state,
                            onBack = { navController.popBackStack() },
                            onUsePastPaper = { navController.navigate("past_papers") },
                            onUseGuessPaper = { navController.navigate("guess_paper_overview") },
                            onOpenChooseChapters = { sub -> navController.navigate("choose_chapters/$sub") },
                            selectedCustomChapters = selectedCustomChapters,
                            onStartPaper = { cfg ->
                                viewModel.prepareMockExam(cfg)
                                navController.navigate("mock_briefing")
                            }
                        )
                    }
                    composable(
                        route = "choose_chapters/{subject}",
                        arguments = listOf(navArgument("subject") { type = NavType.StringType })
                    ) { entry ->
                        ChooseChaptersScreen(
                            state = state,
                            subjectName = entry.arguments?.getString("subject") ?: "Physics",
                            initialSelected = selectedCustomChapters,
                            onCancel = { navController.popBackStack() },
                            onConfirm = { picked ->
                                selectedCustomChapters = picked
                                navController.popBackStack()
                            }
                        )
                    }
                    composable("mock_briefing") {
                        MockExamBriefingScreen(
                            state = state,
                            onBack = { navController.popBackStack() },
                            onStartNow = { navController.navigate("mock_runner") }
                        )
                    }
                    composable("mock_runner") {
                        MockExamRunnerScreen(
                            state = state,
                            onStartTimer = { viewModel.startMockExamTimer() },
                            onSelectMcq = { qId, idx -> viewModel.updateMockMcqAnswer(qId, idx) },
                            onUpdateText = { qId, txt -> viewModel.updateMockTextAnswer(qId, txt) },
                            onToggleFlag = { qId -> viewModel.toggleMockFlag(qId) },
                            onNavigateQuestion = { idx -> viewModel.navigateMockQuestion(idx) },
                            onPauseAndExit = {
                                viewModel.pauseMockExam()
                                navController.navigate("practice_resume") { popUpTo("practice") }
                            },
                            onSubmitPaper = {
                                viewModel.submitMockExam()
                                navController.navigate("exam_results") { popUpTo("practice") }
                            }
                        )
                    }
                    composable("practice_resume") {
                        PracticeResumeScreen(
                            state = state,
                            onBack = { navController.popBackStack() },
                            onResumePaper = {
                                if (viewModel.resumeMockExam()) navController.navigate("mock_runner")
                            },
                            onStartOver = {
                                if (viewModel.restartMockExam()) {
                                    navController.navigate("mock_runner")
                                } else {
                                    navController.navigate("build_paper")
                                }
                            },
                            onBuildNewPaper = { navController.navigate("build_paper") },
                            onOpenPredicted = { navController.navigate("predicted_topics") }
                        )
                    }
                    composable("exam_results") {
                        ExamResultsScreen(
                            state = state,
                            onBack = { navController.popBackStack() },
                            onAddRevisionToPlan = { weak -> viewModel.addWeakChaptersRevisionToPlan(weak) },
                            onReviewMissed = { navController.navigate("review_answers") },
                            onOpenGuessPaper = { navController.navigate("guess_paper_overview") }
                        )
                    }
                    composable("review_answers") {
                        ReviewAnswersScreen(state = state, onBack = { navController.popBackStack() })
                    }

                    // Screens 41–43: Progress & Study Plan
                    composable("progress") {
                        ProgressPlanScreen(
                            state = state,
                            onOpenChapter = { tId -> navController.navigate("chapter_detail/$tId") },
                            onToggleSessionDone = { sId -> viewModel.togglePlanSessionStatus(sId) },
                            onMoveSessionDate = { sId, d -> viewModel.movePlanSessionDate(sId, d) },
                            onAddCustomSession = { sub, top, type, mins, date -> viewModel.addCustomPlanSession(sub, top, type, mins, date) },
                            onRebuildPlan = { hrs -> viewModel.rebuildStudyPlan(hrs) },
                            onToggleChapterDone = { tId, isDone ->
                                if (isDone) viewModel.undoChapterStatus(tId, "In Progress") else viewModel.markChapterDone(tId)
                            },
                            onOpenPastPapers = { navController.navigate("past_papers") }
                        )
                    }

                    // Screens 44–45: Notifications & Reminders
                    composable("notifications") {
                        NotificationsScreen(
                            state = state,
                            onBack = { navController.popBackStack() },
                            onMarkAllRead = { viewModel.markAllNotificationsRead() },
                            onStartRoute = { route ->
                                if (!route.isNullOrBlank()) {
                                    val ok = runCatching { navController.navigate(route) }.isSuccess
                                    if (!ok) {
                                        viewModel.showMessage("Could not open notification destination.")
                                    }
                                }
                            },
                            onSnooze = { viewModel.snoozeNotification(it) },
                            onDismiss = { viewModel.dismissNotification(it) },
                            onOpenReminderSettings = { navController.navigate("reminders_settings") }
                        )
                    }
                    composable("reminders_settings") {
                        RemindersSettingsScreen(
                            state = state,
                            onBack = { navController.popBackStack() },
                            onRequestNotificationPermission = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            onSave = { studyOn, missedDayOn, time, t1d, t1h, weekly, quiet, recallOn, recallMax ->
                                viewModel.saveReminderPreferences(studyOn, missedDayOn, time, t1d, t1h, weekly, quiet, recallOn, recallMax)
                            }
                        )
                    }

                    // Screens 46–51: Profile, Account, Delete, About, Offline
                    composable("profile") {
                        ProfileHubScreen(
                            state = state,
                            onOpenOverview = { navController.navigate("profile_overview") },
                            onChangeExamDetails = { navController.navigate("onboarding_1") },
                            onOpenReminders = { navController.navigate("reminders_settings") },
                            onOpenAccountSettings = { navController.navigate("account_settings") },
                            onOpenAbout = { navController.navigate("about") },
                            onOpenOfflineGuide = { navController.navigate("offline_state") },
                            onOpenSocialAndPortals = { navController.navigate("social_portals") },
                            onExportProgress = { viewModel.exportProgressPdf(context) },
                            onResetProgress = { viewModel.resetProgress() },
                            onLogOut = {
                                viewModel.logOut {
                                    navController.navigate("signup") { popUpTo(0) { inclusive = true } }
                                }
                            },
                            onOpenDeleteAccount = { navController.navigate("delete_account") }
                        )
                    }
                    composable("profile_overview") {
                        ProfileOverviewScreen(
                            state = state,
                            onBack = { navController.popBackStack() },
                            onOpenEditAccount = { navController.navigate("account_settings") },
                            onOpenSettings = { navController.navigate("reminders_settings") }
                        )
                    }
                    composable("account_settings") {
                        AccountSettingsScreen(
                            state = state,
                            onBack = { navController.popBackStack() },
                            onSave = { name, lang, large -> viewModel.updateAccountSettings(name, lang, large) },
                            onSendResetPassword = {
                                viewModel.sendPasswordReset(state.profile.email.ifBlank { "hamza@example.com" }) {
                                    navController.navigate("reset_password")
                                }
                            },
                            onDownloadProgress = { viewModel.exportProgressPdf(context) },
                            onResetProgress = { viewModel.resetProgress() },
                            onOpenDeleteAccount = { navController.navigate("delete_account") }
                        )
                    }
                    composable("delete_account") {
                        DeleteAccountScreen(
                            state = state,
                            onBack = { navController.popBackStack() },
                            onDownloadProgress = { viewModel.exportProgressPdf(context) },
                            onConfirmDelete = {
                                viewModel.deleteAccount {
                                    navController.navigate("signup") { popUpTo(0) { inclusive = true } }
                                }
                            }
                        )
                    }
                    composable("about") {
                        AboutScreen(
                            onBack = { navController.popBackStack() },
                            onReportProblem = { msg -> viewModel.reportContent("paper", "app_about", msg) }
                        )
                    }
                    composable("offline_state") {
                        OfflineErrorStateScreen(
                            state = state,
                            onBack = { navController.popBackStack() },
                            onRetryConnection = { viewModel.setSimulatedError(false) },
                            onGoHome = { navController.navigate("home") { popUpTo("home") { inclusive = true } } },
                            onToggleSimulateError = { viewModel.setSimulatedError(it) }
                        )
                    }

                    // Extended Ecosystem Screens: AI Tutor, Answer Checker, Social & Portals
                    composable("ai_tutor") {
                        AiTutorScreen(
                            state = state,
                            onBack = { navController.popBackStack() },
                            onExtractOcr = { uri, sub, ctx -> viewModel.runAiTutorOcr(uri, sub, ctx) },
                            onSolveConfirmed = { txt, sub, ch, t -> viewModel.solveConfirmedQuestion(txt, sub, ch, t) }
                        )
                    }
                    composable("answer_checker") {
                        AnswerCheckerScreen(
                            state = state,
                            onBack = { navController.popBackStack() },
                            onExtractHandwriting = { uris, sub, q, ctx -> viewModel.runAnswerCheckerOcr(uris, sub, q, ctx) },
                            onEvaluateConfirmed = { sub, ch, q, txt, m -> viewModel.evaluateConfirmedHandwriting(sub, ch, q, txt, m) }
                        )
                    }
                    composable("numerical_practice") {
                        com.examready.app.ui.screens.NumericalPracticeScreen(onBack = { navController.popBackStack() })
                    }
                    composable("formula_cards") {
                        com.examready.app.ui.screens.FormulaCardsScreen(onBack = { navController.popBackStack() })
                    }
                    composable("social_portals") {
                        LaunchedEffect(Unit) {
                            viewModel.loadSocialAndPortalsData()
                        }
                        SocialAndPortalsScreen(
                            state = state,
                            onBack = { navController.popBackStack() },
                            onToggleSocial = { viewModel.toggleSocialFeatures(it) },
                            onPostQuestion = { s, c, t, b -> viewModel.postCommunityQuestion(s, c, t, b) },
                            onPostAnswer = { qId, body -> viewModel.postCommunityAnswer(qId, body) },
                            onAiDraftAnswer = { viewModel.generateAiCommunityDraft(it) },
                            onAddFriendCode = { viewModel.addFriendByInviteCode(it) },
                            onRespondFriendRequest = { id, accept -> viewModel.respondToFriendRequest(id, accept) },
                            onCreateChallenge = { oppUid, oppName, sub, top -> viewModel.createQuizChallenge(oppUid, oppName, sub, top) },
                            onCompleteChallenge = { id, score, secs -> viewModel.completeChallengeAttempt(id, score, secs) },
                            onAddSharedViewer = { em, r, s1, s2, s3, s4 -> viewModel.addSharedViewer(em, r, s1, s2, s3, s4) },
                            onRevokeViewer = { viewModel.revokeSharedViewer(it) },
                            onVerifyAnswer = { qId, aId, badge -> viewModel.verifyAnswerAsAdmin(qId, aId, badge) },
                            onReport = { tt, tid, reason -> viewModel.reportContent(tt, tid, reason) }
                        )
                    }
                }
            }
        }
    }

    // Quick Recall dialog — never interrupts active timed mock exams
    val quickRecall = state.quickRecallQuestion
    if (quickRecall != null && currentRoute != "mock_runner") {
        QuickRecallDialog(
            question = quickRecall,
            onAnswer = { idx -> viewModel.answerQuickRecall(quickRecall, idx) },
            onDismiss = { viewModel.dismissQuickRecall() }
        )
    }
}
